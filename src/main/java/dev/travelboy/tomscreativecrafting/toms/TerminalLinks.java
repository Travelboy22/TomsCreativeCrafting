package dev.travelboy.tomscreativecrafting.toms;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import com.tom.storagemod.block.entity.IInventoryConnector;
import com.tom.storagemod.block.entity.InventoryInterfaceBlockEntity;
import com.tom.storagemod.inventory.InventoryCableNetwork;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Finds the Create logistics networks a Tom's terminal reaches: a Stock Link placed straight on a Tom's Inventory
 * Interface on the terminal's storage network, or a Create Packager against such an interface with a Stock Link on
 * the packager.
 */
public final class TerminalLinks {
	private TerminalLinks() {}

	/** The storage connectors a terminal at this position uses (including linked connectors). */
	public static Set<IInventoryConnector> connectorsFor(Level level, BlockPos terminalPos) {
		Set<IInventoryConnector> out = Collections.newSetFromMap(new IdentityHashMap<>());
		for (BlockPos p : InventoryCableNetwork.getNetwork(level).getNetworkNodes(terminalPos)) {
			if (!level.isLoaded(p))
				continue;
			if (level.getBlockEntity(p) instanceof IInventoryConnector c && c.hasConnectedInventories())
				addWithLinked(c, out);
		}
		for (Direction d : Direction.values()) {
			BlockPos p = terminalPos.relative(d);
			if (level.isLoaded(p) && level.getBlockEntity(p) instanceof IInventoryConnector c && c.hasConnectedInventories())
				addWithLinked(c, out);
		}
		return out;
	}

	private static void addWithLinked(IInventoryConnector c, Set<IInventoryConnector> out) {
		if (!out.add(c))
			return;
		for (IInventoryConnector linked : c.getConnectedConnectors())
			if (linked != null)
				addWithLinked(linked, out);
	}

	/** Create network ids linked to the storage this terminal shows. */
	public static Set<UUID> networksFor(Level level, BlockPos terminalPos) {
		Set<UUID> out = new LinkedHashSet<>();
		Set<IInventoryConnector> connectors = connectorsFor(level, terminalPos);
		if (connectors.isEmpty())
			return out;
		for (InventoryInterfaceBlockEntity iface : InterfaceRegistry.loaded(level)) {
			IInventoryConnector ref = iface.getConnectorRef();
			if (ref == null || !connectors.contains(ref))
				continue;
			networksAt(level, iface.getBlockPos(), out);
		}
		return out;
	}

	/** Networks of the stock links on packagers that point into the block at {@code inventoryPos}. */
	public static void networksAt(Level level, BlockPos inventoryPos, Set<UUID> out) {
		for (Direction d : Direction.values()) {
			// a Stock Link straight on the interface (an Interface Link)
			BlockPos lp0 = inventoryPos.relative(d);
			if (level.isLoaded(lp0) && level.getBlockEntity(lp0) instanceof PackagerLinkBlockEntity link && link.behaviour != null
				&& link.behaviour.freqId != null && dev.travelboy.tomscreativecrafting.logistics.InterfaceLinks.attached(link) != null
				&& inventoryPos.equals(dev.travelboy.tomscreativecrafting.logistics.InterfaceLinks.attached(link).getBlockPos()))
				out.add(link.behaviour.freqId);
		}
		for (Direction d : Direction.values()) {
			BlockPos pp = inventoryPos.relative(d);
			if (!level.isLoaded(pp) || !(level.getBlockEntity(pp) instanceof PackagerBlockEntity packager))
				continue;
			if (packager.targetInventory == null || !inventoryPos.equals(packager.targetInventory.getTarget().getConnectedPos()))
				continue;
			for (Direction d2 : Direction.values()) {
				BlockPos lp = pp.relative(d2);
				if (!level.isLoaded(lp))
					continue;
				BlockEntity be = level.getBlockEntity(lp);
				if (be instanceof PackagerLinkBlockEntity link && link.behaviour != null && link.behaviour.freqId != null
					&& link.getPackager() == packager)
					out.add(link.behaviour.freqId);
			}
		}
	}
}
