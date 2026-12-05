package dev.travelboy.tomscreativecrafting.order;

import javax.annotation.Nullable;

import dev.travelboy.tomscreativecrafting.logistics.GaugeKey;
import dev.travelboy.tomscreativecrafting.provider.PatternKey;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;

/** Where an order step's recipe lives: a gauge panel or a provider pattern. */
public interface StepKey {
	/** The recipe if it is loaded, else null. */
	@Nullable
	RecipeSource source(MinecraftServer server);

	/** Writes the key into an order step's tag. */
	static void save(StepKey key, CompoundTag t) {
		if (key instanceof GaugeKey g)
			t.put("Gauge", GaugeKey.CODEC.encodeStart(NbtOps.INSTANCE, g).getOrThrow());
		else if (key instanceof PatternKey p)
			t.put("Pattern", PatternKey.CODEC.encodeStart(NbtOps.INSTANCE, p).getOrThrow());
	}

	@Nullable
	static StepKey load(CompoundTag t) {
		if (t.contains("Pattern"))
			return PatternKey.CODEC.parse(NbtOps.INSTANCE, t.get("Pattern")).result().orElse(null);
		if (t.contains("Gauge"))
			return GaugeKey.CODEC.parse(NbtOps.INSTANCE, t.get("Gauge")).result().orElse(null);
		return null;
	}
}
