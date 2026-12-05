package dev.travelboy.tomscreativecrafting.compat.kubejs;

import javax.annotation.Nullable;

import dev.travelboy.tomscreativecrafting.order.CraftOrder;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

/**
 * The only door from the mod into its KubeJS integration. It has no KubeJS imports, so it is safe to call without
 * KubeJS: every method returns at once when KubeJS is not installed, and only then touches {@link TccKubeEvents}.
 */
public final class KubeCompat {
	private KubeCompat() {}

	public static final boolean ACTIVE = ModList.get() != null && ModList.get().isLoaded("kubejs");

	/** Lets scripts refuse an order. Returns null to allow it, or the reason shown to the player. */
	@Nullable
	public static Component orderPlaced(java.util.UUID owner, String ownerName, ItemStack item, int amount) {
		return ACTIVE ? TccKubeEvents.placed(owner, ownerName, item, amount) : null;
	}

	public static void orderFinished(CraftOrder order) {
		if (ACTIVE)
			TccKubeEvents.finished(order);
	}

	public static void orderCancelled(CraftOrder order) {
		if (ACTIVE)
			TccKubeEvents.cancelled(order);
	}
}
