package dev.travelboy.tomscreativecrafting.logistics;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.UUID;

import javax.annotation.Nullable;

import org.slf4j.Logger;

import com.google.common.collect.Multimap;
import com.mojang.logging.LogUtils;
import com.simibubi.create.content.logistics.packager.IdentifiedInventory;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour.RequestType;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;

/**
 * Create: Factory Logistics (zznty) overwrites {@code PackagerBlockEntity#attemptToSend} so that any non-null
 * request list throws, and sends through its own generic path instead. When that overwrite is present, requests
 * must go through {@code GenericLogisticsManager} from create_factory_abstractions. Reached by reflection so
 * neither mod is needed to build or run.
 */
public final class FactoryLogisticsCompat {
	private static final Logger LOG = LogUtils.getLogger();
	private static final String PKG = "ru.zznty.create_factory_abstractions.generic.support.";

	@Nullable
	private static final Api API = load();

	private FactoryLogisticsCompat() {}

	/** {@code tooBusy} is null when the request targets are packagers themselves (CFL 1.4 on 1.20.1). */
	record Api(Method orderOf, Method find, Method perform, @Nullable Method tooBusy) {}

	public static boolean active() {
		return API != null;
	}

	@Nullable
	private static Api load() {
		try {
			PackagerBlockEntity.class.getMethod("attemptToSendGeneric", Collection.class);
		} catch (NoSuchMethodException e) {
			return null; // CFL's packager overwrite is not applied: Create's own path works
		}
		try {
			ClassLoader cl = PackagerBlockEntity.class.getClassLoader();
			Class<?> order = Class.forName(PKG + "GenericOrder", true, cl);
			Class<?> manager = Class.forName(PKG + "GenericLogisticsManager", true, cl);
			Method tooBusy = null;
			try {
				tooBusy = Class.forName(PKG + "GenericPackageTarget", true, cl).getMethod("isTooBusyFor", RequestType.class);
			} catch (ClassNotFoundException e) {
				// older abstractions key requests by PackagerBlockEntity
			}
			Api api = new Api(
				order.getMethod("of", PackageOrderWithCrafts.class),
				manager.getMethod("findPackagersForRequest", UUID.class, order, IdentifiedInventory.class, String.class),
				manager.getMethod("performPackageRequests", Multimap.class),
				tooBusy);
			LOG.info("Create: Factory Logistics found; factory gauge orders use its generic packager path");
			return api;
		} catch (ReflectiveOperationException | LinkageError e) {
			LOG.error("Create: Factory Logistics changed packagers, but its request API was not found", e);
			return null;
		}
	}

	/** Packager requests for one network, as CFL's opaque multimap (target to requests). */
	static Multimap<?, ?> find(UUID network, PackageOrderWithCrafts order, String address) {
		Object generic = call(API.orderOf(), null, order);
		return (Multimap<?, ?>) call(API.find(), null, network, generic, null, address);
	}

	static boolean tooBusy(Multimap<?, ?> requests) {
		for (Object target : requests.keySet())
			if (API.tooBusy() == null ? ((PackagerBlockEntity) target).isTooBusyFor(RequestType.RESTOCK)
				: (Boolean) call(API.tooBusy(), target, RequestType.RESTOCK))
				return true;
		return false;
	}

	static void perform(Multimap<?, ?> requests) {
		call(API.perform(), null, requests);
	}

	private static Object call(Method m, @Nullable Object self, Object... args) {
		try {
			return m.invoke(self, args);
		} catch (InvocationTargetException e) {
			if (e.getCause() instanceof RuntimeException re)
				throw re;
			throw new IllegalStateException(e.getCause());
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}
}
