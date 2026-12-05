package dev.travelboy.tomscreativecrafting.mixin;

import org.apache.commons.lang3.mutable.MutableBoolean;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.simibubi.create.content.logistics.packager.IdentifiedInventory;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packager.PackagingRequest;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import com.tom.storagemod.tile.AbstractInventoryCableConnectorBlockEntity;

import dev.travelboy.tomscreativecrafting.logistics.InterfaceLinks;

import net.createmod.catnip.data.Pair;
import net.minecraft.world.item.ItemStack;

/** A Stock Link placed on a Tom's Inventory Cable Connector works with the whole storage instead of a packager. */
@Mixin(value = PackagerLinkBlockEntity.class, remap = false)
public abstract class PackagerLinkBlockEntityMixin {
	@Inject(method = "fetchSummaryFromPackager", at = @At("HEAD"), cancellable = true)
	private void tcc$storageSummary(IdentifiedInventory ignored, CallbackInfoReturnable<InventorySummary> cir) {
		PackagerLinkBlockEntity self = (PackagerLinkBlockEntity) (Object) this;
		AbstractInventoryCableConnectorBlockEntity iface = InterfaceLinks.attached(self);
		if (iface != null)
			cir.setReturnValue(InterfaceLinks.summary(self, iface, ignored));
	}

	@Inject(method = "processRequest", at = @At("HEAD"), cancellable = true)
	private void tcc$storageRequest(ItemStack stack, int amount, String address, int linkIndex, MutableBoolean finalLink, int orderId,
		PackageOrderWithCrafts context, IdentifiedInventory ignored, CallbackInfoReturnable<Pair<PackagerBlockEntity, PackagingRequest>> cir) {
		PackagerLinkBlockEntity self = (PackagerLinkBlockEntity) (Object) this;
		AbstractInventoryCableConnectorBlockEntity iface = InterfaceLinks.attached(self);
		if (iface != null)
			cir.setReturnValue(InterfaceLinks.processRequest(self, iface, stack, amount, address, linkIndex, finalLink, orderId, context, ignored));
	}
}
