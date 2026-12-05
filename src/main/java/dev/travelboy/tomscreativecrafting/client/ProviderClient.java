package dev.travelboy.tomscreativecrafting.client;

import dev.travelboy.tomscreativecrafting.TomsCreativeCrafting;
import dev.travelboy.tomscreativecrafting.provider.ProviderContent;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = TomsCreativeCrafting.MOD_ID, value = Dist.CLIENT)
public final class ProviderClient {
	private ProviderClient() {}

	@SubscribeEvent
	public static void screens(RegisterMenuScreensEvent event) {
		event.register(ProviderContent.PROVIDER_MENU.get(), PatternProviderScreen::new);
	}
}
