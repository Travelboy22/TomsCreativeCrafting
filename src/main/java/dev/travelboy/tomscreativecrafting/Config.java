package dev.travelboy.tomscreativecrafting;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Server config ({@code tomscreativecrafting-server.toml}): how orders run, and how Stock Links placed straight on a
 * storage block (Interface Links) behave. Client options are in {@link ClientConfig}.
 */
public final class Config {
	public static final ForgeConfigSpec SPEC;
	public static final ForgeConfigSpec.IntValue REQUEST_INTERVAL;
	public static final ForgeConfigSpec.IntValue MAX_BATCHES_PER_REQUEST;
	public static final ForgeConfigSpec.IntValue MAX_BATCHES_IN_FLIGHT;
	public static final ForgeConfigSpec.IntValue MAX_CRAFTING_DEPTH;
	public static final ForgeConfigSpec.IntValue MAX_ORDER_AMOUNT;
	public static final ForgeConfigSpec.IntValue MAX_ORDERS_PER_NETWORK;
	public static final ForgeConfigSpec.IntValue KEEP_FINISHED_TICKS;
	public static final ForgeConfigSpec.BooleanValue LINKS_ENABLED;
	public static final ForgeConfigSpec.BooleanValue DIRECT_DELIVERY;
	public static final ForgeConfigSpec.IntValue DIRECT_RANGE;
	public static final ForgeConfigSpec.IntValue DELIVERY_TIMEOUT;
	public static final ForgeConfigSpec.IntValue ARRIVAL_CHECK_INTERVAL;

	static {
		ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
		b.push("orders");
		REQUEST_INTERVAL = b.comment("Ticks between ingredient requests for one crafting step of an order.")
			.defineInRange("requestInterval", 20, 5, 1200);
		MAX_BATCHES_PER_REQUEST = b.comment("Most recipe batches sent in one request (gauges with a crafting arrangement always send one).")
			.defineInRange("maxBatchesPerRequest", 8, 1, 64);
		MAX_BATCHES_IN_FLIGHT = b.comment("Most batches of one step that may be on their way before their output has arrived.")
			.defineInRange("maxBatchesInFlight", 16, 1, 256);
		MAX_CRAFTING_DEPTH = b.comment("How many levels of sub-components an order may craft.")
			.defineInRange("maxCraftingDepth", 16, 1, 64);
		MAX_ORDER_AMOUNT = b.comment("Largest amount a player can order at once.")
			.defineInRange("maxOrderAmount", 10000, 1, 1000000);
		MAX_ORDERS_PER_NETWORK = b.comment("Most running orders per Create logistics network.")
			.defineInRange("maxOrdersPerNetwork", 32, 1, 1000);
		KEEP_FINISHED_TICKS = b.comment("Ticks a finished or cancelled order stays in the Orders list.")
			.defineInRange("keepFinishedTicks", 6000, 0, 720000);
		b.pop();
		b.push("links");
		LINKS_ENABLED = b.comment("A Stock Link placed straight on a storage block (see the block tag tomscreativecrafting:link_hosts,",
			"by default Tom's Inventory Cable Connector) puts that whole storage on the link's network. Default true.")
			.define("interfaceLinks", true);
		DIRECT_DELIVERY = b.comment("Orders from an Interface Link go straight into the packager whose sign has the order's address.",
			"Off: they are always packed by a packager on the storage and travel the normal Create way. Default true.")
			.define("directDelivery", true);
		DIRECT_RANGE = b.comment("How far (blocks) a signed packager may be from the Interface Link for direct delivery. Default 64.")
			.defineInRange("directRange", 64, 1, 4096);
		DELIVERY_TIMEOUT = b.comment("Ticks a direct delivery keeps waiting for its machine to have room before it gives up",
			"(the items stay in storage). Default 6000 (5 minutes).")
			.defineInRange("deliveryTimeoutTicks", 6000, 20, 720000);
		ARRIVAL_CHECK_INTERVAL = b.comment("Ticks between checks of a linked storage for arrived items (results of running orders). Default 20.")
			.defineInRange("arrivalCheckInterval", 20, 1, 1200);
		b.pop();
		SPEC = b.build();
	}

	private Config() {}
}
