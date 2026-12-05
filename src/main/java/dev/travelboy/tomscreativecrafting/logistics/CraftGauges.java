package dev.travelboy.tomscreativecrafting.logistics;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.simibubi.create.Create;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelConnection;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packager.PackagingRequest;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour.RequestType;
import com.simibubi.create.content.logistics.packagerLink.LogisticsManager;
import com.simibubi.create.content.logistics.packagerLink.RequestPromise;
import com.simibubi.create.content.logistics.packagerLink.RequestPromiseQueue;
import com.simibubi.create.content.logistics.stockTicker.PackageOrder;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;

import com.google.common.collect.Multimap;

import net.minecraft.world.item.ItemStack;

/** Reads a factory gauge's recipe and sends its ingredient requests, the same way the gauge does. */
public final class CraftGauges {
	private CraftGauges() {}

	/** One ingredient of a gauge recipe: an item from a network, this many per batch. */
	public record Ingredient(UUID network, ItemStack item, int perBatch, FactoryPanelBehaviour source) {}

	public sealed interface FireResult {
		record Sent(int batches) implements FireResult {}
		record Missing(List<BigItemStack> missing) implements FireResult {}
		record Busy() implements FireResult {}
		record Broken(String reason) implements FireResult {}
	}

	public static boolean isCraftGauge(FactoryPanelBehaviour g) {
		return g.active && !g.getFilter().isEmpty() && !g.recipeAddress.isBlank() && !g.targetedBy.isEmpty()
			&& !g.panelBE().restocker && g.recipeOutput > 0;
	}

	/** Ingredients per batch, merged per network and item. Null if a source gauge is not loaded. */
	public static List<Ingredient> ingredients(FactoryPanelBehaviour g) {
		Map<String, Ingredient> merged = new LinkedHashMap<>();
		for (FactoryPanelConnection c : g.targetedBy.values()) {
			FactoryPanelBehaviour source = FactoryPanelBehaviour.at(g.getWorld(), c);
			if (source == null)
				return null;
			ItemStack item = source.getFilter();
			if (item.isEmpty() || c.amount <= 0)
				return null;
			String key = source.network + "|" + ItemKey.of(item);
			Ingredient prev = merged.get(key);
			merged.put(key, new Ingredient(source.network, item.copyWithCount(1),
				(prev == null ? 0 : prev.perBatch) + c.amount, prev == null ? source : prev.source));
		}
		return new ArrayList<>(merged.values());
	}

	/**
	 * Sends ingredients for up to {@code batches} batches to the gauge's recipe address and records the
	 * promised output on the gauge's network, like FactoryPanelBehaviour#tickRequests.
	 */
	public static FireResult fire(FactoryPanelBehaviour g, int batches) {
		if (!isCraftGauge(g))
			return new FireResult.Broken("gauge");
		List<Ingredient> ingredients = ingredients(g);
		if (ingredients == null)
			return new FireResult.Broken("source");
		if (!g.activeCraftingArrangement.isEmpty())
			batches = 1;

		Map<UUID, List<BigItemStack>> perNetwork = new LinkedHashMap<>();
		List<BigItemStack> missing = new ArrayList<>();
		for (Ingredient in : ingredients) {
			InventorySummary summary = LogisticsManager.getSummaryOfNetwork(in.network(), true);
			int need = in.perBatch() * batches;
			int have = summary.getCountOf(in.item());
			if (have < need) {
				// fewer batches may still be possible
				int possible = have / in.perBatch();
				if (possible < batches && possible > 0) {
					return fire(g, possible);
				}
				missing.add(new BigItemStack(in.item(), need - have));
				continue;
			}
			perNetwork.computeIfAbsent(in.network(), $ -> new ArrayList<>()).add(new BigItemStack(in.item(), need));
		}
		if (!missing.isEmpty())
			return new FireResult.Missing(missing);

		PackageOrderWithCrafts context = PackageOrderWithCrafts.empty();
		if (!g.activeCraftingArrangement.isEmpty())
			context = PackageOrderWithCrafts.singleRecipe(g.activeCraftingArrangement.stream()
				.map(stack -> new BigItemStack(stack.copyWithCount(1)))
				.toList());

		boolean generic = FactoryLogisticsCompat.active();
		List<Multimap<?, ?>> requests = new ArrayList<>();
		for (Map.Entry<UUID, List<BigItemStack>> e : perNetwork.entrySet()) {
			PackageOrderWithCrafts order = new PackageOrderWithCrafts(new PackageOrder(new ArrayList<>(e.getValue())),
				context.orderedCrafts());
			requests.add(generic ? FactoryLogisticsCompat.find(e.getKey(), order, g.recipeAddress)
				: StationPackagers.redirect(g.getWorld(),
					LogisticsManager.findPackagersForRequest(e.getKey(), order, null, g.recipeAddress), g.recipeAddress));
		}
		for (Multimap<?, ?> r : requests) {
			if (r.isEmpty())
				return new FireResult.Broken("route");
			if (generic ? FactoryLogisticsCompat.tooBusy(r) : tooBusy(r))
				return new FireResult.Busy();
		}
		for (Multimap<?, ?> r : requests)
			if (generic)
				FactoryLogisticsCompat.perform(r);
			else
				LogisticsManager.performPackageRequests(cast(r));

		RequestPromiseQueue promises = Create.LOGISTICS.getQueuedPromises(g.network);
		if (promises != null)
			promises.add(new RequestPromise(new BigItemStack(g.getFilter().copyWithCount(1), g.recipeOutput * batches)));
		return new FireResult.Sent(batches);
	}

	private static boolean tooBusy(Multimap<?, ?> r) {
		for (Object packager : r.keySet())
			if (((PackagerBlockEntity) packager).isTooBusyFor(RequestType.RESTOCK))
				return true;
		return false;
	}

	@SuppressWarnings("unchecked")
	private static Multimap<PackagerBlockEntity, PackagingRequest> cast(Multimap<?, ?> r) {
		return (Multimap<PackagerBlockEntity, PackagingRequest>) r;
	}
}
