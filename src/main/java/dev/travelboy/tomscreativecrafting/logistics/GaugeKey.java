package dev.travelboy.tomscreativecrafting.logistics;

import dev.travelboy.tomscreativecrafting.order.RecipeSource;
import dev.travelboy.tomscreativecrafting.order.StepKey;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock.PanelSlot;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelPosition;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Where a factory gauge panel is: dimension, block and which of the four panel slots. */
public record GaugeKey(ResourceKey<Level> dimension, BlockPos pos, PanelSlot slot) implements StepKey {
	public static final Codec<GaugeKey> CODEC = RecordCodecBuilder.create(i -> i.group(
		ResourceKey.codec(Registries.DIMENSION).fieldOf("dim").forGetter(GaugeKey::dimension),
		BlockPos.CODEC.fieldOf("pos").forGetter(GaugeKey::pos),
		PanelSlot.CODEC.fieldOf("slot").forGetter(GaugeKey::slot)
	).apply(i, GaugeKey::new));

	public static GaugeKey of(FactoryPanelBehaviour gauge) {
		FactoryPanelPosition p = gauge.getPanelPosition();
		return new GaugeKey(gauge.getWorld().dimension(), p.pos(), p.slot());
	}

	public FactoryPanelPosition panelPosition() {
		return new FactoryPanelPosition(pos, slot);
	}

	@Override
	public RecipeSource source(MinecraftServer server) {
		FactoryPanelBehaviour g = resolve(server);
		return g == null ? null : new GaugeSource(g);
	}

	/** The gauge if its chunk is loaded and the panel still exists, else null. */
	public FactoryPanelBehaviour resolve(MinecraftServer server) {
		ServerLevel level = server.getLevel(dimension);
		if (level == null || !level.isLoaded(pos))
			return null;
		return FactoryPanelBehaviour.at(level, panelPosition());
	}
}
