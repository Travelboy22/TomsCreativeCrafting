package dev.travelboy.tomscreativecrafting.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import com.tom.storagemod.tile.AbstractInventoryCableConnectorBlockEntity;
import com.tom.storagemod.tile.InventoryConnectorBlockEntity;

/**
 * Accessor mixin: reads the Inventory Connector (master) a Tom's 1.20.1 Inventory Cable Connector belongs to, which
 * identifies the storage it exposes.
 */
@Mixin(value = AbstractInventoryCableConnectorBlockEntity.class, remap = false)
public interface CableConnectorAccessor {
	@Accessor("master")
	InventoryConnectorBlockEntity tcc$getMaster();
}
