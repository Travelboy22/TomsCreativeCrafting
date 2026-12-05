package dev.travelboy.tomscreativecrafting.logistics;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;

import dev.travelboy.tomscreativecrafting.logistics.CraftGauges.FireResult;
import dev.travelboy.tomscreativecrafting.order.RecipeSource;
import dev.travelboy.tomscreativecrafting.order.StepKey;

import net.minecraft.world.item.ItemStack;

/** A factory gauge recipe as an order source. */
public record GaugeSource(FactoryPanelBehaviour gauge) implements RecipeSource {
	@Override
	public StepKey key() {
		return GaugeKey.of(gauge);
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
				? new GaugeSource(src) : null;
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
		return CraftGauges.fire(gauge, batches);
	}
}
