package dev.travelboy.tomscreativecrafting.compat;

import net.minecraftforge.fml.ModList;

/**
 * Tom's Applicable Energies runs the terminal's orders when it is installed: this mod then turns its own ordering
 * off and adds its Create factory gauges to that mod's order system instead (see {@code TaeBridge}).
 */
public final class TaeCompat {
	private TaeCompat() {}

	public static final String MOD_ID = "tomsapplicableenergies";
	public static final boolean ACTIVE = ModList.get() != null && ModList.get().isLoaded(MOD_ID);
}
