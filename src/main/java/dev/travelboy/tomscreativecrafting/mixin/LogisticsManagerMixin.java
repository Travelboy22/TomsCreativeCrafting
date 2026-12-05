package dev.travelboy.tomscreativecrafting.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.simibubi.create.api.packager.InventoryIdentifier;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.simibubi.create.content.logistics.packagerLink.LogisticsManager;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import com.tom.storagemod.tile.AbstractInventoryCableConnectorBlockEntity;

import dev.travelboy.tomscreativecrafting.logistics.InterfaceLinks;

/** Stock Links on Tom's storage are told apart by storage, so each storage counts once however many links it has. */
@Mixin(value = LogisticsManager.class, remap = false)
public abstract class LogisticsManagerMixin {
	@Inject(method = "getInventoryIdentifierFromLink", at = @At("HEAD"), cancellable = true)
	private static void tcc$storageIdentifier(LogisticallyLinkedBehaviour link, CallbackInfoReturnable<InventoryIdentifier> cir) {
		if (link.blockEntity instanceof PackagerLinkBlockEntity plbe) {
			AbstractInventoryCableConnectorBlockEntity iface = InterfaceLinks.attached(plbe);
			if (iface != null)
				cir.setReturnValue(InterfaceLinks.identifier(iface));
		}
	}
}
