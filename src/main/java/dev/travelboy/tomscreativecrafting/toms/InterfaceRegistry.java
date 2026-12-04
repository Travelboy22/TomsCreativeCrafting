package dev.travelboy.tomscreativecrafting.toms;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import com.tom.storagemod.tile.AbstractInventoryCableConnectorBlockEntity;

import net.minecraft.world.level.Level;

/** Loaded Tom's Inventory Cable Connectors, per level. Filled by CableConnectorBlockEntityMixin. */
public final class InterfaceRegistry {
	private static final Map<Level, Set<AbstractInventoryCableConnectorBlockEntity>> BY_LEVEL = new WeakHashMap<>();

	private InterfaceRegistry() {}

	public static synchronized void add(AbstractInventoryCableConnectorBlockEntity be) {
		if (be.getLevel() == null)
			return;
		BY_LEVEL.computeIfAbsent(be.getLevel(), $ -> Collections.newSetFromMap(new WeakHashMap<>())).add(be);
	}

	public static synchronized List<AbstractInventoryCableConnectorBlockEntity> loaded(Level level) {
		Set<AbstractInventoryCableConnectorBlockEntity> set = BY_LEVEL.get(level);
		if (set == null)
			return List.of();
		set.removeIf(be -> be.isRemoved() || be.getLevel() != level);
		return new ArrayList<>(set);
	}

	public static synchronized void clear() {
		BY_LEVEL.clear();
	}
}
