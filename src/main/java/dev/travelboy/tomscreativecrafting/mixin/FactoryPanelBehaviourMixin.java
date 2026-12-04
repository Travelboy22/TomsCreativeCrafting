package dev.travelboy.tomscreativecrafting.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;

import dev.travelboy.tomscreativecrafting.logistics.GaugeRegistry;

/** Loaded gauges report themselves so terminals can list what they craft. */
@Mixin(value = FactoryPanelBehaviour.class, remap = false)
public abstract class FactoryPanelBehaviourMixin {
	@Inject(method = "tick", at = @At("HEAD"))
	private void tcc$register(CallbackInfo ci) {
		FactoryPanelBehaviour self = (FactoryPanelBehaviour) (Object) this;
		if (self.getWorld() != null && !self.getWorld().isClientSide() && self.active)
			GaugeRegistry.touch(self);
	}
}
