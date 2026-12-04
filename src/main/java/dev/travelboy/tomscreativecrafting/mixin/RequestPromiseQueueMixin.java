package dev.travelboy.tomscreativecrafting.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.simibubi.create.content.logistics.packagerLink.RequestPromiseQueue;

import dev.travelboy.tomscreativecrafting.order.OrderManager;

import net.minecraft.world.item.ItemStack;

/** Counts arriving items against running orders, at the moment Create settles its own promises. */
@Mixin(value = RequestPromiseQueue.class, remap = false)
public abstract class RequestPromiseQueueMixin {
	@Inject(method = "itemEnteredSystem", at = @At("HEAD"))
	private void tcc$itemEntered(ItemStack stack, int amount, CallbackInfo ci) {
		OrderManager.onItemEntered((RequestPromiseQueue) (Object) this, stack, amount);
	}
}
