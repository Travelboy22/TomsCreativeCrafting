package dev.travelboy.tomscreativecrafting.compat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import com.simibubi.create.Create;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packagerLink.LogisticsManager;
import com.simibubi.create.content.logistics.packagerLink.RequestPromiseQueue;

import dev.travelboy.tomsapplicableenergies.api.FireResult;
import dev.travelboy.tomsapplicableenergies.api.RecipeSource;
import dev.travelboy.tomsapplicableenergies.api.SourceProvider;
import dev.travelboy.tomsapplicableenergies.api.StepKey;
import dev.travelboy.tomsapplicableenergies.api.Stock;
import dev.travelboy.tomsapplicableenergies.api.TaeApi;
import dev.travelboy.tomscreativecrafting.logistics.CraftGauges;
import dev.travelboy.tomscreativecrafting.logistics.GaugeKey;
import dev.travelboy.tomscreativecrafting.logistics.GaugeRegistry;
import dev.travelboy.tomscreativecrafting.toms.TerminalLinks;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Adds this mod's Create factory gauges to Tom's Applicable Energies' order system. Only loaded when that mod is
 * installed ({@link TaeCompat#ACTIVE}).
 */
public final class TaeBridge implements SourceProvider {
	public static final String KEY_TYPE = "tomscreativecrafting:gauge";

	/** Create networks a terminal has reached, to tell them apart from other providers' networks. */
	private static final Set<UUID> KNOWN = Collections.newSetFromMap(new ConcurrentHashMap<>());

	private TaeBridge() {}

	public static void register() {
		TaeApi.register(new TaeBridge());
	}

	// ------------------------------------------------------------------------------------------------ provider

	@Override
	public Set<UUID> networksFor(Level level, BlockPos terminalPos) {
		Set<UUID> nets = TerminalLinks.networksFor(level, terminalPos);
		KNOWN.addAll(nets);
		return nets;
	}

	@Override
	public List<RecipeSource> sources(UUID network) {
		List<RecipeSource> out = new ArrayList<>();
		for (FactoryPanelBehaviour g : GaugeRegistry.craftGauges(network))
			out.add(new Gauge(g));
		return out;
	}

	@Override
	@Nullable
	public Stock stock(UUID network) {
		if (!KNOWN.contains(network))
			return null;
		Stock out = new Stock();
		InventorySummary summary = LogisticsManager.getSummaryOfNetwork(network, true);
		for (BigItemStack s : summary.getStacks())
			out.add(s.stack, s.count);
		return out;
	}

	@Override
	@Nullable
	public StepKey loadKey(String type, CompoundTag data) {
		if (!KEY_TYPE.equals(type))
			return null;
		GaugeKey key = GaugeKey.CODEC.parse(NbtOps.INSTANCE, data).result().orElse(null);
		return key == null ? null : new Key(key);
	}

	// ------------------------------------------------------------------------------------------------ arrivals

	/** Items entered a Create network's storage while promises were open (from RequestPromiseQueueMixin). */
	public static void itemEntered(RequestPromiseQueue queue, ItemStack stack, int amount) {
		for (UUID net : KNOWN)
			if (Create.LOGISTICS.getQueuedPromises(net) == queue) {
				TaeApi.itemArrived(net, stack, amount);
				return;
			}
	}

	/** With Create: Factory Logistics, a packager on this network found more of an awaited item. */
	public static void packagerArrivals(UUID network, ItemStack stack, int amount) {
		TaeApi.itemArrived(network, stack, amount);
	}

	public static List<ItemStack> awaited(UUID network) {
		return TaeApi.awaited(network);
	}

	// ------------------------------------------------------------------------------------------------ recipes

	/** A gauge panel as a step key in the other mod's saved orders. */
	private record Key(GaugeKey gauge) implements StepKey {
		@Override
		@Nullable
		public RecipeSource source(MinecraftServer server) {
			FactoryPanelBehaviour g = gauge.resolve(server);
			return g == null ? null : new Gauge(g);
		}

		@Override
		public String type() {
			return KEY_TYPE;
		}

		@Override
		public CompoundTag save() {
			return (CompoundTag) GaugeKey.CODEC.encodeStart(NbtOps.INSTANCE, gauge).getOrThrow();
		}
	}

	/** A factory gauge recipe as a recipe source. */
	private record Gauge(FactoryPanelBehaviour gauge) implements RecipeSource {
		@Override
		public StepKey key() {
			return new Key(GaugeKey.of(gauge));
		}

		@Override
		public UUID network() {
			return gauge.network;
		}

		@Override
		public ItemStack output() {
			return gauge.getFilter().copyWithCount(1);
		}

		@Override
		public int perBatch() {
			return Math.max(1, gauge.recipeOutput);
		}

		@Override
		@Nullable
		public List<Ingredient> ingredients() {
			List<CraftGauges.Ingredient> raw = CraftGauges.ingredients(gauge);
			if (raw == null)
				return null;
			List<Ingredient> out = new ArrayList<>();
			for (CraftGauges.Ingredient in : raw) {
				FactoryPanelBehaviour src = in.source();
				RecipeSource madeBy = CraftGauges.isCraftGauge(src) && ItemStack.isSameItemSameComponents(src.getFilter(), in.item())
					? new Gauge(src) : null;
				out.add(new Ingredient(in.network(), in.item(), in.perBatch(), madeBy));
			}
			return out;
		}

		@Override
		public boolean valid() {
			return CraftGauges.isCraftGauge(gauge);
		}

		@Override
		public FireResult fire(int batches) {
			CraftGauges.FireResult r = CraftGauges.fire(gauge, batches);
			if (r instanceof CraftGauges.FireResult.Sent s)
				return new FireResult.Sent(s.batches());
			if (r instanceof CraftGauges.FireResult.Missing m) {
				List<ItemStack> missing = new ArrayList<>();
				for (BigItemStack b : m.missing())
					missing.add(b.stack.copyWithCount(Math.max(1, b.count)));
				return new FireResult.Missing(missing);
			}
			if (r instanceof CraftGauges.FireResult.Busy)
				return new FireResult.Busy();
			return new FireResult.Broken(((CraftGauges.FireResult.Broken) r).reason());
		}

		@Override
		public String kind() {
			return "gauge";
		}
	}
}
