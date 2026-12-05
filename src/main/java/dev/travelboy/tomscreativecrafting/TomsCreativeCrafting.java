package dev.travelboy.tomscreativecrafting;

import dev.travelboy.tomscreativecrafting.logistics.GaugeRegistry;
import dev.travelboy.tomscreativecrafting.net.Network;
import dev.travelboy.tomscreativecrafting.order.OrderManager;
import dev.travelboy.tomscreativecrafting.toms.InterfaceRegistry;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;

/**
 * Mod entry point: registers the configs, packets, the guide book recipe and the server tick that runs orders.
 * With Tom's Applicable Energies installed it hands ordering to that mod and joins its gauges to it (see TaeBridge).
 */
@Mod(TomsCreativeCrafting.MOD_ID)
public class TomsCreativeCrafting {
	public static final String MOD_ID = "tomscreativecrafting";

	public TomsCreativeCrafting() {
		ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, Config.SPEC);
		ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
		Network.register();
		dev.travelboy.tomscreativecrafting.book.LedgerBook.register(net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
		MinecraftForge.EVENT_BUS.addListener(TomsCreativeCrafting::serverTick);
		MinecraftForge.EVENT_BUS.addListener(TomsCreativeCrafting::serverStopped);
		if (dev.travelboy.tomscreativecrafting.compat.TaeCompat.ACTIVE)
			dev.travelboy.tomscreativecrafting.compat.TaeBridge.register();
	}

	private static void serverTick(TickEvent.ServerTickEvent event) {
		if (event.phase != TickEvent.Phase.END)
			return;
		GaugeRegistry.tick(event.getServer().getTickCount());
		// with Tom's Applicable Energies installed, that mod runs the orders (our gauges are added to it)
		if (!dev.travelboy.tomscreativecrafting.compat.TaeCompat.ACTIVE)
			OrderManager.get(event.getServer()).tick(event.getServer());
	}

	private static void serverStopped(ServerStoppedEvent event) {
		GaugeRegistry.clear();
		InterfaceRegistry.clear();
		OrderManager.serverStopped();
	}
}
