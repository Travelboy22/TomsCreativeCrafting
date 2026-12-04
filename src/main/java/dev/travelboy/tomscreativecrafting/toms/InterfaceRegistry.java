package dev.travelboy.tomscreativecrafting.toms;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import com.tom.storagemod.block.entity.InventoryInterfaceBlockEntity;

import net.minecraft.world.level.Level;

/** Loaded Tom's Inventory Interfaces, per level. Filled by InventoryInterfaceBlockEntityMixin. */
public final class InterfaceRegistry {
	private static final Map<Level, Set<InventoryInterfaceBlockEntity>> BY_LEVEL = new WeakHashMap<>();

	private InterfaceRegistry() {}

	public static synchronized void add(InventoryInterfaceBlockEntity be) {
		if (be.getLevel() == null)
			return;
		BY_LEVEL.computeIfAbsent(be.getLevel(), $ -> Collections.newSetFromMap(new WeakHashMap<>())).add(be);
	}

	public static synchronized List<InventoryInterfaceBlockEntity> loaded(Level level) {
		Set<InventoryInterfaceBlockEntity> set = BY_LEVEL.get(level);
		if (set == null)
			return List.of();
		set.removeIf(be -> be.isRemoved() || be.getLevel() != level);
		return new ArrayList<>(set);
	}

	public static synchronized void clear() {
		BY_LEVEL.clear();
	}
}
