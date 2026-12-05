package dev.travelboy.tomscreativecrafting;

import dev.travelboy.tomscreativecrafting.logistics.GaugeRegistry;
import dev.travelboy.tomscreativecrafting.net.Payloads;
import dev.travelboy.tomscreativecrafting.net.ServerHandlers;
import dev.travelboy.tomscreativecrafting.order.OrderManager;
import dev.travelboy.tomscreativecrafting.toms.InterfaceRegistry;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Mod entry point: registers the configs, packets, the guide book recipe and the server tick that runs orders.
 * With Tom's Applicable Energies installed it hands ordering to that mod and joins its gauges to it (see TaeBridge).
 */
@Mod(TomsCreativeCrafting.MOD_ID)
public class TomsCreativeCrafting {
	public static final String MOD_ID = "tomscreativecrafting";

	public TomsCreativeCrafting(IEventBus modBus, ModContainer container) {
		container.registerConfig(ModConfig.Type.SERVER, Config.SPEC);
		container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
		modBus.addListener(TomsCreativeCrafting::registerPayloads);
		dev.travelboy.tomscreativecrafting.book.LedgerBook.register(modBus);
		if (dev.travelboy.tomscreativecrafting.compat.TaeCompat.ACTIVE)
			dev.travelboy.tomscreativecrafting.compat.TaeBridge.register();
		NeoForge.EVENT_BUS.addListener(TomsCreativeCrafting::serverTick);
		NeoForge.EVENT_BUS.addListener(TomsCreativeCrafting::serverStopped);
	}

	private static void registerPayloads(RegisterPayloadHandlersEvent event) {
		PayloadRegistrar r = event.registrar("1");
		r.playToClient(Payloads.Craftables.TYPE, Payloads.Craftables.CODEC,
			(p, ctx) -> ctx.enqueueWork(() -> dev.travelboy.tomscreativecrafting.client.ClientHandlers.craftables(p)));
		r.playToClient(Payloads.PlanView.TYPE, Payloads.PlanView.CODEC,
			(p, ctx) -> ctx.enqueueWork(() -> dev.travelboy.tomscreativecrafting.client.ClientHandlers.plan(p)));
		r.playToClient(Payloads.OrderResult.TYPE, Payloads.OrderResult.CODEC,
			(p, ctx) -> ctx.enqueueWork(() -> dev.travelboy.tomscreativecrafting.client.ClientHandlers.orderResult(p)));
		r.playToClient(Payloads.Orders.TYPE, Payloads.Orders.CODEC,
			(p, ctx) -> ctx.enqueueWork(() -> dev.travelboy.tomscreativecrafting.client.ClientHandlers.orders(p)));
		r.playToServer(Payloads.PlanRequest.TYPE, Payloads.PlanRequest.CODEC, ServerHandlers::plan);
		r.playToServer(Payloads.PlaceOrder.TYPE, Payloads.PlaceOrder.CODEC, ServerHandlers::place);
		r.playToServer(Payloads.OrdersRequest.TYPE, Payloads.OrdersRequest.CODEC, ServerHandlers::orders);
		r.playToServer(Payloads.CancelOrder.TYPE, Payloads.CancelOrder.CODEC, ServerHandlers::cancel);
	}

	private static void serverTick(ServerTickEvent.Post event) {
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
