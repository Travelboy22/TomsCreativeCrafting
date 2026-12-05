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
import dev.travelboy.tomscreativecrafting.logistics.GaugeRegistry;
import dev.travelboy.tomscreativecrafting.logistics.GaugeSource;
import dev.travelboy.tomscreativecrafting.logistics.ItemKey;
import dev.travelboy.tomscreativecrafting.order.RecipeSource.Ingredient;
import dev.travelboy.tomscreativecrafting.provider.ProviderRegistry;
import dev.travelboy.tomscreativecrafting.toms.StorageNetworks;

import net.minecraft.world.item.ItemStack;

/**
 * Works out which recipes (Pattern Provider patterns and factory gauges) must run how many batches to make an
 * amount of an item, using stock that is already there first and crafting missing ingredients through their own
 * recipes.
 */
public final class Planner {
	private Planner() {}

	public record Plan(ItemStack item, int amount, List<OrderStep> steps, Map<ItemStack, Integer> uses,
		Map<ItemStack, Integer> missing, @Nullable String error) {
		public boolean craftable() {
			return error == null;
		}
	}

	/** Every recipe on these networks: patterns first, then gauges. */
	public static List<RecipeSource> sources(Collection<UUID> networks) {
		List<RecipeSource> out = new ArrayList<>();
		for (UUID net : networks)
			if (StorageNetworks.isStorage(net))
				out.addAll(ProviderRegistry.sources(net));
		for (UUID net : networks)
			if (!StorageNetworks.isStorage(net))
				for (FactoryPanelBehaviour g : GaugeRegistry.craftGauges(net))
					out.add(new GaugeSource(g));
		return out;
	}

	/** Items any recipe on these networks can make, one entry per item. */
	public static List<ItemStack> craftables(Collection<UUID> networks) {
		Map<ItemStack, Boolean> seen = ItemKey.newMap();
		for (RecipeSource s : sources(networks))
			seen.putIfAbsent(s.output(), true);
		return new ArrayList<>(seen.keySet());
	}

	@Nullable
	public static RecipeSource sourceFor(Collection<UUID> networks, ItemStack item) {
		for (RecipeSource s : sources(networks))
			if (ItemStack.isSameItemSameComponents(s.output(), item))
				return s;
		return null;
	}

	public static Plan plan(Collection<UUID> networks, ItemStack item, int amount) {
		item = item.copyWithCount(1);
		RecipeSource top = sourceFor(networks, item);
		if (top == null)
			return new Plan(item, amount, List.of(), Map.of(), Map.of(), "not_craftable");
		Context ctx = new Context(networks);
		ctx.expand(top, amount, 0);
		return new Plan(item, amount, new ArrayList<>(ctx.steps.values()), ctx.uses, ctx.missing, null);
	}

	private static final class Context {
		final Collection<UUID> networks;
		final Map<UUID, InventorySummary> available = new HashMap<>();
		final LinkedHashMap<StepKey, OrderStep> steps = new LinkedHashMap<>();
		final Map<ItemStack, Integer> uses = ItemKey.newMap();
		final Map<ItemStack, Integer> missing = ItemKey.newMap();
		final Set<StepKey> visiting = new HashSet<>();

		Context(Collection<UUID> networks) {
			this.networks = networks;
		}

		InventorySummary stock(UUID network) {
			return available.computeIfAbsent(network, n -> StorageNetworks.isStorage(n) ? StorageNetworks.summary(n)
				: LogisticsManager.getSummaryOfNetwork(n, true).copy());
		}

		void expand(RecipeSource src, int amount, int depth) {
			StepKey key = src.key();
			ItemStack output = src.output();
			List<Ingredient> ingredients = src.ingredients();
			if (visiting.contains(key) || ingredients == null) {
				missing.merge(output, amount, Integer::sum);
				return;
			}
			int perBatch = Math.max(1, src.perBatch());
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
				RecipeSource sub = depth + 1 < Config.MAX_CRAFTING_DEPTH.get() ? subSource(in) : null;
				if (sub != null)
					expand(sub, shortBy, depth + 1);
				else
					missing.merge(in.item(), shortBy, Integer::sum);
			}
			visiting.remove(key);
			OrderStep step = steps.computeIfAbsent(key, k -> new OrderStep(k, src.network(), output, perBatch));
			step.batchesTotal += batches;
			int surplus = batches * perBatch - amount;
			if (surplus > 0)
				stock(src.network()).add(output, surplus);
		}

		@Nullable
		RecipeSource subSource(Ingredient in) {
			if (in.madeBy() != null && in.madeBy().valid())
				return in.madeBy();
			// the ingredient's own network first, then every network the terminal reaches
			RecipeSource own = sourceFor(List.of(in.network()), in.item());
			return own != null ? own : sourceFor(networks, in.item());
		}
	}
}
