package dev.travelboy.tomscreativecrafting.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.tom.storagemod.block.entity.InventoryInterfaceBlockEntity;

import dev.travelboy.tomscreativecrafting.toms.InterfaceRegistry;

/** Loaded Inventory Interfaces register so terminals can find packagers on them, and check their Stock Links. */
@Mixin(value = InventoryInterfaceBlockEntity.class, remap = false)
public abstract class InventoryInterfaceBlockEntityMixin {
	@Inject(method = "updateServer", at = @At("HEAD"))
	private void tcc$register(CallbackInfo ci) {
		InventoryInterfaceBlockEntity self = (InventoryInterfaceBlockEntity) (Object) this;
		if (self.getLevel() == null)
			return;
		long time = self.getLevel().getGameTime();
		if (time % 20 == 0)
			InterfaceRegistry.add(self);
		if (time % dev.travelboy.tomscreativecrafting.Config.ARRIVAL_CHECK_INTERVAL.get() == 0)
			dev.travelboy.tomscreativecrafting.logistics.InterfaceLinks.refresh(self);
	}
}
