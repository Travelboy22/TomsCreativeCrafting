package dev.travelboy.tomscreativecrafting.client.ponder;

import dev.travelboy.tomscreativecrafting.TomsCreativeCrafting;

import net.createmod.ponder.foundation.PonderIndex;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Registers this mod's Ponder scenes and tag with Create's Ponder on the client.
 */
@Mod.EventBusSubscriber(modid = TomsCreativeCrafting.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class TccPonderClient {
	private TccPonderClient() {}

	@SubscribeEvent
	public static void onClientSetup(FMLClientSetupEvent event) {
		PonderIndex.addPlugin(new TccPonderPlugin());
	}
}
