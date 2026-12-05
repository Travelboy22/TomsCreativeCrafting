package dev.travelboy.tomscreativecrafting.compat.kubejs;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.travelboy.tomscreativecrafting.order.CraftOrder;
import dev.travelboy.tomscreativecrafting.order.OrderManager;

import net.minecraft.server.MinecraftServer;

/**
 * The {@code TCC} binding for KubeJS scripts: read the running orders and cancel one.
 * <pre>
 * TCC.orders(server).forEach(o => console.log(`${o.id}: ${o.amount} x ${o.item} (${o.delivered} back) by ${o.player}`))
 * TCC.cancel(server, 3)
 * </pre>
 */
public final class TccKubeBinding {
	private TccKubeBinding() {}

	/** Every order of the world as a plain map: id, item, amount, delivered, player, state (running, done, cancelled). */
	public static List<Map<String, Object>> orders(MinecraftServer server) {
		List<Map<String, Object>> out = new ArrayList<>();
		for (CraftOrder o : OrderManager.get(server).all()) {
			Map<String, Object> m = new LinkedHashMap<>();
			m.put("id", o.id);
			m.put("item", o.item.copy());
			m.put("amount", o.amount);
			m.put("delivered", o.delivered());
			m.put("player", o.ownerName);
			m.put("state", o.state.name().toLowerCase(java.util.Locale.ROOT));
			out.add(m);
		}
		return out;
	}

	/** Cancels a running order by id, as its cancel button would. Returns whether it was running. */
	public static boolean cancel(MinecraftServer server, int id) {
		OrderManager m = OrderManager.get(server);
		for (CraftOrder o : m.all())
			if (o.id == id)
				return m.cancel(id, Set.copyOf(o.networks), server.overworld().getGameTime());
		return false;
	}
}
