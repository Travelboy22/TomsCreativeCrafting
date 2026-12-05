package dev.travelboy.tomscreativecrafting.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packager.PackagingRequest;

import dev.travelboy.tomscreativecrafting.logistics.InterfaceLinks;

/**
 * Packagers with a sign register so Interface Links can find them by address; requests a link handed straight to a
 * packager are delivered from the storage instead of being packed out of the packager's own inventory.
 */
@Mixin(value = PackagerBlockEntity.class, remap = false)
public abstract class PackagerSendMixin {
	@Inject(method = "lazyTick", at = @At("HEAD"))
	private void tcc$track(CallbackInfo ci) {
		PackagerBlockEntity self = (PackagerBlockEntity) (Object) this;
		if (self.signBasedAddress != null && !self.signBasedAddress.isBlank())
			InterfaceLinks.track(self);
	}

	@Inject(method = "updateSignAddress", at = @At("TAIL"))
	private void tcc$trackSign(CallbackInfo ci) {
		PackagerBlockEntity self = (PackagerBlockEntity) (Object) this;
		if (self.signBasedAddress != null && !self.signBasedAddress.isBlank())
			InterfaceLinks.track(self);
	}

	/**
	 * Delivers the direct requests and takes them off Create's list (Create calls again until its list is empty); the
	 * packager only packs what is left, and nothing if nothing is.
	 */
	@Inject(method = "attemptToSend", at = @At("HEAD"), cancellable = true)
	private void tcc$direct(List<PackagingRequest> requests, CallbackInfo ci) {
		List<PackagingRequest> rest = InterfaceLinks.takeDirect((PackagerBlockEntity) (Object) this, requests);
		if (rest == requests)
			return;
		requests.clear();
		requests.addAll(rest);
		if (requests.isEmpty())
			ci.cancel();
	}
}
