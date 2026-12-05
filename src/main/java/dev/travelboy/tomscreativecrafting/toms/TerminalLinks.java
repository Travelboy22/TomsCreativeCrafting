package dev.travelboy.tomscreativecrafting.toms;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import com.tom.storagemod.block.AbstractStorageTerminalBlock.TerminalPos;
import com.tom.storagemod.block.AbstractStorageTerminalBlock;
import com.tom.storagemod.tile.AbstractInventoryCableConnectorBlockEntity;
import com.tom.storagemod.tile.InventoryConnectorBlockEntity;

import dev.travelboy.tomscreativecrafting.mixin.CableConnectorAccessor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Finds the Create logistics networks a Tom's terminal reaches: a Stock Link placed straight on a Tom's Inventory
 * Cable Connector of the terminal's storage network (the cable connector exposes the whole network), or a Create
 * Packager against such a cable connector with a Stock Link on the packager.
 */
public final class TerminalLinks {
	private TerminalLinks() {}

	/** The Inventory Connector whose storage the terminal at this position shows, or null. */
	@Nullable
	public static InventoryConnectorBlockEntity connectorFor(Level level, BlockPos terminalPos) {
		BlockState st = level.getBlockState(terminalPos);
		if (!(st.getBlock() instanceof AbstractStorageTerminalBlock))
			return null;
		Direction d = st.getValue(AbstractStorageTerminalBlock.FACING);
		TerminalPos p = st.getValue(AbstractStorageTerminalBlock.TERMINAL_POS);
		if (p == TerminalPos.UP)
			d = Direction.UP;
		if (p == TerminalPos.DOWN)
			d = Direction.DOWN;
		BlockPos front = terminalPos.relative(d);
		if (!level.isLoaded(front))
			return null;
		BlockEntity be = level.getBlockEntity(front);
		if (be instanceof InventoryConnectorBlockEntity c)
			return c;
		if (be instanceof AbstractInventoryCableConnectorBlockEntity cc)
			return ((CableConnectorAccessor) cc).tcc$getMaster();
		return null;
	}

	/** Create network ids linked to the storage this terminal shows. */
	public static Set<UUID> networksFor(Level level, BlockPos terminalPos) {
		Set<UUID> out = new LinkedHashSet<>();
		InventoryConnectorBlockEntity master = connectorFor(level, terminalPos);
		if (master == null || master.isRemoved())
			return out;
		for (AbstractInventoryCableConnectorBlockEntity cc : InterfaceRegistry.loaded(level)) {
			if (((CableConnectorAccessor) cc).tcc$getMaster() == master)
				networksAt(level, cc.getBlockPos(), out);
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
