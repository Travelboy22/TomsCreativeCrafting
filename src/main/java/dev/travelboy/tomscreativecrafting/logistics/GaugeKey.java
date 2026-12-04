package dev.travelboy.tomscreativecrafting.logistics;

import javax.annotation.Nullable;

import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock.PanelSlot;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelPosition;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Where a factory gauge panel is: dimension, block and which of the four panel slots. */
public record GaugeKey(ResourceKey<Level> dimension, BlockPos pos, PanelSlot slot) {
	public static GaugeKey of(FactoryPanelBehaviour gauge) {
		FactoryPanelPosition p = gauge.getPanelPosition();
		return new GaugeKey(gauge.getWorld().dimension(), p.pos(), p.slot());
	}

	public FactoryPanelPosition panelPosition() {
		return new FactoryPanelPosition(pos, slot);
	}

	/** The gauge if its chunk is loaded and the panel still exists, else null. */
	public FactoryPanelBehaviour resolve(MinecraftServer server) {
		ServerLevel level = server.getLevel(dimension);
		if (level == null || !level.isLoaded(pos))
			return null;
		return FactoryPanelBehaviour.at(level, panelPosition());
	}

	public CompoundTag save() {
		CompoundTag t = new CompoundTag();
		t.putString("Dim", dimension.location().toString());
		t.putLong("Pos", pos.asLong());
		t.putString("Slot", slot.name());
		return t;
	}

	@Nullable
	public static GaugeKey load(CompoundTag t) {
		ResourceLocation dim = ResourceLocation.tryParse(t.getString("Dim"));
		if (dim == null)
			return null;
		try {
			return new GaugeKey(ResourceKey.create(Registries.DIMENSION, dim), BlockPos.of(t.getLong("Pos")), PanelSlot.valueOf(t.getString("Slot")));
		} catch (IllegalArgumentException e) {
			return null;
		}
	}
}
