package dev.travelboy.tomscreativecrafting;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Client config ({@code tomscreativecrafting-client.toml}): what the storage terminal shows. */
public final class ClientConfig {
	public static final ModConfigSpec SPEC;
	public static final ModConfigSpec.BooleanValue SHOW_CRAFTABLES;
	public static final ModConfigSpec.BooleanValue SHOW_ORDERS_BUTTON;

	static {
		ModConfigSpec.Builder b = new ModConfigSpec.Builder();
		b.push("terminal");
		SHOW_CRAFTABLES = b.comment("List items the factory can make in Tom's terminals (dimmed and marked Craft). Default true.")
			.define("showCraftables", true);
		SHOW_ORDERS_BUTTON = b.comment("Show the Orders button left of Tom's terminals when they reach a factory. Default true.")
			.define("showOrdersButton", true);
		b.pop();
		SPEC = b.build();
	}

	private ClientConfig() {}
}
