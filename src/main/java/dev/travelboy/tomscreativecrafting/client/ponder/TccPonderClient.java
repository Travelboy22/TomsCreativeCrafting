package dev.travelboy.tomscreativecrafting.client.ponder;

import dev.travelboy.tomscreativecrafting.TomsCreativeCrafting;

import net.createmod.ponder.foundation.PonderIndex;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid = TomsCreativeCrafting.MOD_ID, value = Dist.CLIENT)
public final class TccPonderClient {
	private TccPonderClient() {}

	@SubscribeEvent
	public static void onClientSetup(FMLClientSetupEvent event) {
		PonderIndex.addPlugin(new TccPonderPlugin());
	}
}
