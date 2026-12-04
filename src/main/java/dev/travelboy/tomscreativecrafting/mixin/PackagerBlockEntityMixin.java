package dev.travelboy.tomscreativecrafting.mixin;

import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlock;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlockEntity;

import dev.travelboy.tomscreativecrafting.logistics.FactoryLogisticsCompat;
import dev.travelboy.tomscreativecrafting.order.OrderManager;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Only with Create: Factory Logistics installed. CFL replaces {@code getAvailableItems}, and its arrival check
 * never reports items that were not in the inventory before, so Create's promises (and our orders) never see
 * crafted products come back. This compares the awaited outputs' counts before and after each rescan instead.
 * Priority above CFL's so this injects into CFL's version of the method.
 */
@Mixin(value = PackagerBlockEntity.class, priority = 1500, remap = false)
public abstract class PackagerBlockEntityMixin {
	@Shadow
	private InventorySummary availableItems;

	@Unique
	@Nullable
	private InventorySummary tcc$before;
	@Unique
	@Nullable
	private UUID tcc$network;
	@Unique
	@Nullable
	private List<ItemStack> tcc$awaited;
	@Unique
	@Nullable
	private int[] tcc$counts;

	@Inject(method = "getAvailableItems", at = @At("HEAD"))
	private void tcc$beforeScan(CallbackInfoReturnable<InventorySummary> cir) {
		tcc$before = null;
		if (!FactoryLogisticsCompat.active() || availableItems == null)
			return;
		UUID network = tcc$linkedNetwork();
		if (network == null)
			return;
		List<ItemStack> awaited = OrderManager.awaited(network);
		if (awaited.isEmpty())
			return;
		int[] counts = new int[awaited.size()];
		for (int i = 0; i < counts.length; i++)
			counts[i] = availableItems.getCountOf(awaited.get(i));
		tcc$before = availableItems;
		tcc$network = network;
		tcc$awaited = awaited;
		tcc$counts = counts;
	}

	@Inject(method = "getAvailableItems", at = @At("RETURN"))
	private void tcc$afterScan(CallbackInfoReturnable<InventorySummary> cir) {
		InventorySummary before = tcc$before;
		tcc$before = null;
		InventorySummary after = cir.getReturnValue();
		if (before == null || after == null || after == before)
			return; // no rescan happened
		for (int i = 0; i < tcc$counts.length; i++) {
			ItemStack item = tcc$awaited.get(i);
			int gained = after.getCountOf(item) - tcc$counts[i];
			if (gained > 0)
				OrderManager.onPackagerArrivals(tcc$network, item, gained);
		}
	}

	/** The network of a Stock Link attached to this packager, as Create finds it for promises. */
	@Unique
	@Nullable
	private UUID tcc$linkedNetwork() {
		BlockEntity self = (BlockEntity) (Object) this;
		Level level = self.getLevel();
		if (level == null || level.isClientSide)
			return null;
		for (Direction d : Direction.values()) {
			BlockPos pos = self.getBlockPos().relative(d);
			if (!level.isLoaded(pos))
				continue;
			BlockState state = level.getBlockState(pos);
			if (AllBlocks.STOCK_LINK.has(state) && PackagerLinkBlock.getConnectedDirection(state) == d
				&& level.getBlockEntity(pos) instanceof PackagerLinkBlockEntity link)
				return link.behaviour.freqId;
		}
		return null;
	}
}
