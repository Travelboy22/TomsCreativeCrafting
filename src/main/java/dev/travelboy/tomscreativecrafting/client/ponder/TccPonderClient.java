package dev.travelboy.tomscreativecrafting.client.ponder;

import dev.travelboy.tomscreativecrafting.TomsCreativeCrafting;

import net.createmod.ponder.foundation.PonderIndex;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Registers this mod's Ponder scenes and tag with Create's Ponder on the client.
 */
@EventBusSubscriber(modid = TomsCreativeCrafting.MOD_ID, value = Dist.CLIENT)
public final class TccPonderClient {
	private TccPonderClient() {}

	@SubscribeEvent
	public static void onClientSetup(FMLClientSetupEvent event) {
		PonderIndex.addPlugin(new TccPonderPlugin());
	}
}
