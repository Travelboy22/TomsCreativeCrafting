package dev.travelboy.tomscreativecrafting.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import com.tom.storagemod.tile.AbstractInventoryCableConnectorBlockEntity;
import com.tom.storagemod.tile.InventoryConnectorBlockEntity;

@Mixin(value = AbstractInventoryCableConnectorBlockEntity.class, remap = false)
public interface CableConnectorAccessor {
	@Accessor("master")
	InventoryConnectorBlockEntity tcc$getMaster();
}
