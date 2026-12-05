package dev.travelboy.tomscreativecrafting.order;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packagerLink.LogisticsManager;

import dev.travelboy.tomscreativecrafting.Config;
import dev.travelboy.tomscreativecrafting.logistics.CraftGauges;
import dev.travelboy.tomscreativecrafting.logistics.CraftGauges.Ingredient;
import dev.travelboy.tomscreativecrafting.logistics.GaugeKey;
import dev.travelboy.tomscreativecrafting.logistics.GaugeRegistry;
import dev.travelboy.tomscreativecrafting.logistics.ItemKey;

import net.minecraft.world.item.ItemStack;

/**
 * Works out which gauges must run how many batches to make an amount of an item, using stock that is
 * already on the networks first and crafting missing ingredients through their own gauges.
 */
public final class Planner {
	private Planner() {}

	public record Plan(ItemStack item, int amount, List<OrderStep> steps, Map<ItemStack, Integer> uses,
		Map<ItemStack, Integer> missing, @Nullable String error) {
		public boolean craftable() {
			return error == null;
		}
	}

	/** Items any gauge on these networks can craft, one entry per item. */
	public static List<ItemStack> craftables(Collection<UUID> networks) {
		Map<ItemStack, Boolean> seen = ItemKey.newMap();
		for (UUID net : networks)
			for (FactoryPanelBehaviour g : GaugeRegistry.craftGauges(net))
				seen.putIfAbsent(g.getFilter().copyWithCount(1), true);
		return new ArrayList<>(seen.keySet());
	}

	@Nullable
	public static FactoryPanelBehaviour gaugeFor(Collection<UUID> networks, ItemStack item) {
		for (UUID net : networks)
			for (FactoryPanelBehaviour g : GaugeRegistry.craftGauges(net))
				if (ItemStack.isSameItemSameComponents(g.getFilter(), item))
					return g;
		return null;
	}

	public static Plan plan(Collection<UUID> networks, ItemStack item, int amount) {
		item = item.copyWithCount(1);
		FactoryPanelBehaviour top = gaugeFor(networks, item);
		if (top == null)
			return new Plan(item, amount, List.of(), Map.of(), Map.of(), "not_craftable");
		Context ctx = new Context();
		ctx.expand(top, amount, 0);
		return new Plan(item, amount, new ArrayList<>(ctx.steps.values()), ctx.uses, ctx.missing, null);
	}

	private static final class Context {
		final Map<UUID, InventorySummary> available = new HashMap<>();
		final LinkedHashMap<GaugeKey, OrderStep> steps = new LinkedHashMap<>();
		final Map<ItemStack, Integer> uses = ItemKey.newMap();
		final Map<ItemStack, Integer> missing = ItemKey.newMap();
		final Set<GaugeKey> visiting = new HashSet<>();

		InventorySummary stock(UUID network) {
			return available.computeIfAbsent(network, n -> LogisticsManager.getSummaryOfNetwork(n, true).copy());
		}

		void expand(FactoryPanelBehaviour g, int amount, int depth) {
			GaugeKey key = GaugeKey.of(g);
			ItemStack output = g.getFilter().copyWithCount(1);
			List<Ingredient> ingredients = CraftGauges.ingredients(g);
			if (visiting.contains(key) || ingredients == null) {
				missing.merge(output, amount, Integer::sum);
				return;
			}
			int perBatch = Math.max(1, g.recipeOutput);
			int batches = (amount + perBatch - 1) / perBatch;
			visiting.add(key);
			for (Ingredient in : ingredients) {
				int need = in.perBatch() * batches;
				InventorySummary stock = stock(in.network());
				int use = Math.min(need, Math.max(0, stock.getCountOf(in.item())));
				if (use > 0) {
					stock.add(in.item(), -use);
					uses.merge(in.item(), use, Integer::sum);
				}
				int shortBy = need - use;
				if (shortBy <= 0)
					continue;
				FactoryPanelBehaviour sub = depth + 1 < Config.MAX_CRAFTING_DEPTH.get() ? subGauge(in) : null;
				if (sub != null)
					expand(sub, shortBy, depth + 1);
				else
					missing.merge(in.item(), shortBy, Integer::sum);
			}
			visiting.remove(key);
			OrderStep step = steps.computeIfAbsent(key, k -> new OrderStep(k, g.network, output, perBatch));
			step.batchesTotal += batches;
			int surplus = batches * perBatch - amount;
			if (surplus > 0)
				stock(g.network).add(output, surplus);
		}

		@Nullable
		static FactoryPanelBehaviour subGauge(Ingredient in) {
			if (CraftGauges.isCraftGauge(in.source()) && ItemStack.isSameItemSameComponents(in.source().getFilter(), in.item()))
				return in.source();
			for (FactoryPanelBehaviour g : GaugeRegistry.craftGauges(in.network()))
				if (ItemStack.isSameItemSameComponents(g.getFilter(), in.item()))
					return g;
			return null;
		}
	}
}
