package dev.travelboy.tomscreativecrafting.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.tom.storagemod.tile.AbstractInventoryCableConnectorBlockEntity;

import dev.travelboy.tomscreativecrafting.toms.InterfaceRegistry;

/** Loaded Inventory Cable Connectors register so terminals can find packagers on them, and check their Stock Links. */
@Mixin(value = AbstractInventoryCableConnectorBlockEntity.class, remap = false)
public abstract class CableConnectorBlockEntityMixin {
	@Inject(method = "updateServer", at = @At("HEAD"))
	private void tcc$register(CallbackInfo ci) {
		AbstractInventoryCableConnectorBlockEntity self = (AbstractInventoryCableConnectorBlockEntity) (Object) this;
		if (self.getLevel() == null)
			return;
		long time = self.getLevel().getGameTime();
		if (time % 20 == 0)
			InterfaceRegistry.add(self);
		if (time % dev.travelboy.tomscreativecrafting.Config.ARRIVAL_CHECK_INTERVAL.get() == 0)
			dev.travelboy.tomscreativecrafting.logistics.InterfaceLinks.refresh(self);
	}
}
