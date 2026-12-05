package dev.travelboy.tomscreativecrafting.logistics;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import javax.annotation.Nullable;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packager.PackagingRequest;
import com.tom.storagemod.block.entity.IInventoryConnector;
import com.tom.storagemod.block.entity.InventoryInterfaceBlockEntity;

import dev.travelboy.tomscreativecrafting.toms.InterfaceRegistry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Station packagers: a Create Packager on a Tom's Inventory Interface, with a sign naming an address. When a gauge
 * recipe with that address sends its ingredients, they are packed by the station packager instead of the network's
 * linked one, so the package comes out right at the machine (a chute under it carries it into the machine's own
 * packager). No hoppers or filters are needed. Every interface on one storage shows the same items, so any of them
 * can pack the order.
 */
public final class StationPackagers {
	private StationPackagers() {}

	/** Moves the requests to the station packager for {@code address}, if there is one on the same Tom's storage. */
	public static Multimap<PackagerBlockEntity, PackagingRequest> redirect(Level level,
		Multimap<PackagerBlockEntity, PackagingRequest> requests, String address) {
		if (requests.isEmpty() || address == null || address.isBlank())
			return requests;
		Set<IInventoryConnector> storages = Collections.newSetFromMap(new IdentityHashMap<>());
		for (PackagerBlockEntity p : requests.keySet()) {
			IInventoryConnector c = storageOf(level, p);
			if (c == null)
				return requests; // a packager not on Tom's storage takes part: leave the request as Create planned it
			storages.add(c);
		}
		if (storages.size() != 1)
			return requests;
		PackagerBlockEntity station = find(level, storages.iterator().next(), address);
		if (station == null || (requests.keySet().size() == 1 && requests.containsKey(station)))
			return requests;
		Multimap<PackagerBlockEntity, PackagingRequest> out = ArrayListMultimap.create();
		out.putAll(station, requests.values());
		return out;
	}

	@Nullable
	private static IInventoryConnector storageOf(Level level, PackagerBlockEntity p) {
		if (p.targetInventory == null)
			return null;
		BlockPos target = p.targetInventory.getTarget().getConnectedPos();
		return level.getBlockEntity(target) instanceof InventoryInterfaceBlockEntity iface ? iface.getConnectorRef() : null;
	}

	/** A packager on an Inventory Interface of this storage whose sign matches the address. */
	@Nullable
	public static PackagerBlockEntity find(Level level, IInventoryConnector storage, String address) {
		for (InventoryInterfaceBlockEntity iface : InterfaceRegistry.loaded(level)) {
			if (iface.getConnectorRef() != storage)
				continue;
			for (Direction d : Direction.values()) {
				BlockPos pp = iface.getBlockPos().relative(d);
				if (!level.isLoaded(pp) || !(level.getBlockEntity(pp) instanceof PackagerBlockEntity p))
					continue;
				if (p.signBasedAddress == null || p.signBasedAddress.isBlank() || p.targetInventory == null
					|| !iface.getBlockPos().equals(p.targetInventory.getTarget().getConnectedPos()))
					continue;
				if (PackageItem.matchAddress(address, p.signBasedAddress))
					return p;
			}
		}
		return null;
	}
}
