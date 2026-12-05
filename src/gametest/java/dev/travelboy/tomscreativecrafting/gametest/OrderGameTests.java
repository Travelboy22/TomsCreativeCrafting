package dev.travelboy.tomscreativecrafting.gametest;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock.PanelSlot;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelConnection;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelPosition;
import com.simibubi.create.content.logistics.packager.PackagerBlock;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlock;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import com.tom.storagemod.Content;
import com.tom.storagemod.block.AbstractStorageTerminalBlock;
import com.tom.storagemod.block.InventoryCableConnectorBlock;
import com.tom.storagemod.tile.StorageTerminalBlockEntity;

import dev.travelboy.tomscreativecrafting.net.ServerHandlers;
import dev.travelboy.tomscreativecrafting.order.CraftOrder;
import dev.travelboy.tomscreativecrafting.order.OrderManager;
import dev.travelboy.tomscreativecrafting.order.OrderStep;
import dev.travelboy.tomscreativecrafting.order.Planner;
import dev.travelboy.tomscreativecrafting.toms.TerminalLinks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Dev-only tests (not in the mod jar). Each test builds: chest ← Tom's Inventory Connector → Storage Terminal,
 * cable → Tom's Inventory Cable Connector ← Create Packager with a Stock Link, and factory gauges on the same Create network.
 * Recipe used: 2 copper ingots → 1 lightning rod (address "factory"); for the chain test: 1 copper → 1 iron
 * nugget, 3 iron nuggets → 1 lightning rod.
 */
@GameTestHolder("tomscreativecrafting")
@PrefixGameTestTemplate(false)
public class OrderGameTests {
	private static final String T = "empty";
	private static final BlockPos CHEST = new BlockPos(1, 1, 2);
	private static final BlockPos CONNECTOR = new BlockPos(2, 1, 2);
	private static final BlockPos TERMINAL = new BlockPos(2, 1, 3);
	private static final BlockPos CABLE = new BlockPos(3, 1, 2);
	private static final BlockPos INTERFACE = new BlockPos(4, 1, 2);
	private static final BlockPos PACKAGER = new BlockPos(5, 1, 2);
	private static final BlockPos LINK = new BlockPos(5, 2, 2);
	private static final BlockPos GAUGES = new BlockPos(8, 1, 2);
	private static final BlockPos GAUGES2 = new BlockPos(9, 1, 2);

	/** GameTestHelper#assertValueEqual does not exist on 1.20.1. */
	private static void eq(GameTestHelper h, Object actual, Object expected, String what) {
		if (!java.util.Objects.equals(actual, expected))
			throw new net.minecraft.gametest.framework.GameTestAssertException(what + ": expected " + expected + ", got " + actual);
	}

	private record Rig(GameTestHelper h, UUID net) {
		static Rig build(GameTestHelper h, boolean withLink) {
			for (int x = 0; x < 12; x++)
				for (int z = 0; z < 8; z++)
					h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
			h.setBlock(CHEST, Blocks.CHEST);
			h.setBlock(CONNECTOR, Content.connector.get());
			h.setBlock(TERMINAL, Content.terminal.get().defaultBlockState().setValue(AbstractStorageTerminalBlock.FACING, Direction.NORTH));
			h.setBlock(CABLE, Content.invCable.get());
			// the cable connector faces up into air, so it links nothing and exposes the whole network to the packager
			h.setBlock(INTERFACE, Content.invCableConnector.get().defaultBlockState().setValue(InventoryCableConnectorBlock.FACING, Direction.UP));
			for (BlockPos p : new BlockPos[] { CONNECTOR, TERMINAL, CABLE, INTERFACE })
				h.setBlock(p, Block.updateFromNeighbourShapes(h.getBlockState(p), h.getLevel(), h.absolutePos(p)));
			UUID net = UUID.randomUUID();
			if (withLink) {
				h.setBlock(PACKAGER, AllBlocks.PACKAGER.getDefaultState().setValue(PackagerBlock.FACING, Direction.EAST));
				h.setBlock(LINK, AllBlocks.STOCK_LINK.getDefaultState().setValue(PackagerLinkBlock.FACE, AttachFace.FLOOR)
					.setValue(PackagerLinkBlock.FACING, Direction.NORTH));
				((PackagerLinkBlockEntity) h.getBlockEntity(LINK)).behaviour.freqId = net;
			}
			return new Rig(h, net);
		}

		FactoryPanelBehaviour panel(BlockPos rel, PanelSlot slot, Item filter) {
			if (!AllBlocks.FACTORY_GAUGE.has(h.getBlockState(rel)))
				h.setBlock(rel, AllBlocks.FACTORY_GAUGE.getDefaultState().setValue(FactoryPanelBlock.FACE, AttachFace.FLOOR)
					.setValue(FactoryPanelBlock.FACING, Direction.NORTH));
			FactoryPanelBlockEntity be = (FactoryPanelBlockEntity) h.getBlockEntity(rel);
			be.addPanel(slot, net);
			FactoryPanelBehaviour b = be.panels.get(slot);
			b.setFilter(new ItemStack(filter));
			return b;
		}

		/** Makes {@code target} a recipe: {@code amount} of each source per batch, {@code output} per batch. */
		void recipe(FactoryPanelBehaviour target, int output, Object... sourcesAndAmounts) {
			for (int i = 0; i < sourcesAndAmounts.length; i += 2) {
				FactoryPanelBehaviour src = (FactoryPanelBehaviour) sourcesAndAmounts[i];
				int amount = (Integer) sourcesAndAmounts[i + 1];
				FactoryPanelPosition from = src.getPanelPosition();
				target.targetedBy.put(from, new FactoryPanelConnection(from, amount));
				src.targeting.add(target.getPanelPosition());
			}
			target.recipeAddress = "factory";
			target.recipeOutput = output;
		}

		/** Simple rig: 2 copper → 1 lightning rod. */
		FactoryPanelBehaviour simpleRecipe() {
			FactoryPanelBehaviour copper = panel(GAUGES, PanelSlot.BOTTOM_LEFT, Items.COPPER_INGOT);
			FactoryPanelBehaviour rod = panel(GAUGES, PanelSlot.TOP_LEFT, Items.LIGHTNING_ROD);
			recipe(rod, 1, copper, 2);
			return rod;
		}

		Container chest() {
			return (Container) h.getBlockEntity(CHEST);
		}

		void put(Item item, int count) {
			Container c = chest();
			for (int i = 0; i < c.getContainerSize() && count > 0; i++) {
				if (c.getItem(i).isEmpty()) {
					int n = Math.min(count, item.getMaxStackSize());
					c.setItem(i, new ItemStack(item, n));
					count -= n;
				}
			}
			c.setChanged();
		}

		int count(Item item) {
			Container c = chest();
			int n = 0;
			for (int i = 0; i < c.getContainerSize(); i++)
				if (c.getItem(i).is(item))
					n += c.getItem(i).getCount();
			return n;
		}

		StorageTerminalBlockEntity terminal() {
			return (StorageTerminalBlockEntity) h.getBlockEntity(TERMINAL);
		}

		Set<UUID> terminalNetworks() {
			return TerminalLinks.networksFor(h.getLevel(), h.absolutePos(TERMINAL));
		}

		boolean seesCraftable(Item item) {
			return ServerHandlers.craftablesFor(terminal()).stream().anyMatch(s -> s.is(item));
		}

		OrderManager orders() {
			return OrderManager.get(h.getLevel().getServer());
		}

		CraftOrder order(Item item, int amount) {
			OrderManager.PlaceResult r = orders().place(UUID.randomUUID(), "tester", terminalNetworks(), new ItemStack(item), amount,
				h.getLevel().getGameTime());
			if (r instanceof OrderManager.PlaceResult.Placed p)
				return p.order();
			throw new IllegalStateException("order not placed: " + ((OrderManager.PlaceResult.Failed) r).reason().getString());
		}
	}

	/** The terminal finds the Create network through cable connector → packager → stock link and lists the gauge's item. */
	@GameTest(template = T, timeoutTicks = 200)
	public static void terminalListsGaugeRecipes(GameTestHelper h) {
		Rig rig = Rig.build(h, true);
		rig.simpleRecipe();
		h.succeedWhen(() -> {
			h.assertTrue(rig.terminalNetworks().contains(rig.net), "terminal does not reach the Create network");
			h.assertTrue(rig.seesCraftable(Items.LIGHTNING_ROD), "lightning rod not listed as craftable");
			h.assertFalse(rig.seesCraftable(Items.COPPER_INGOT), "a gauge without a recipe must not be craftable");
		});
	}

	/** Without a packager and stock link on the cable connector the terminal lists nothing. */
	@GameTest(template = T, timeoutTicks = 200)
	public static void noLinkNoCraftables(GameTestHelper h) {
		Rig rig = Rig.build(h, false);
		rig.simpleRecipe();
		h.runAfterDelay(80, () -> {
			h.assertTrue(rig.terminalNetworks().isEmpty(), "terminal should reach no Create network");
			h.assertFalse(rig.seesCraftable(Items.LIGHTNING_ROD), "nothing should be craftable");
			h.succeed();
		});
	}

	/**
	 * Full request path: an order for 2 rods sends 4 copper out of Tom's storage through the packager, and the
	 * order completes when 2 rods come back into storage.
	 */
	@GameTest(template = T, timeoutTicks = 600)
	public static void orderPullsIngredientsAndCompletes(GameTestHelper h) {
		Rig rig = Rig.build(h, true);
		rig.simpleRecipe();
		rig.put(Items.COPPER_INGOT, 6);
		CraftOrder[] order = new CraftOrder[1];
		boolean[] returned = new boolean[1];
		h.onEachTick(() -> {
			if (order[0] == null && rig.seesCraftable(Items.LIGHTNING_ROD)) {
				order[0] = rig.order(Items.LIGHTNING_ROD, 2);
				eq(h, order[0].steps.size(), 1, "steps");
				eq(h, order[0].top().batchesTotal, 2, "batches");
			}
			if (order[0] != null && !returned[0] && rig.count(Items.COPPER_INGOT) == 2) {
				// the "factory" delivers the products back into Tom's storage
				eq(h, order[0].top().batchesSent, 2, "batches sent");
				h.assertTrue(order[0].state == CraftOrder.State.RUNNING, "order finished before delivery");
				returned[0] = true;
				rig.put(Items.LIGHTNING_ROD, 2);
			}
		});
		h.succeedWhen(() -> {
			h.assertTrue(returned[0], "ingredients never left storage");
			h.assertTrue(order[0].state == CraftOrder.State.DONE, "order not done: " + order[0].status.getString());
			eq(h, order[0].delivered(), 2, "delivered");
			eq(h, rig.count(Items.COPPER_INGOT), 2, "copper left");
		});
	}

	/**
	 * Connector Link: a Stock Link straight on the Inventory Cable Connector (no packager there). An order's ingredients go
	 * straight out of storage into the packager whose sign names the recipe's address, which unpacks them into the
	 * chest under it.
	 */
	@GameTest(template = T, timeoutTicks = 600)
	public static void interfaceLinkDeliversToSignedPackager(GameTestHelper h) {
		if (dev.travelboy.tomscreativecrafting.logistics.FactoryLogisticsCompat.active()) {
			h.succeed(); // Create: Factory Logistics sends through its own path; Connector Links are not supported there
			return;
		}
		Rig rig = Rig.build(h, false);
		BlockPos link = INTERFACE.above();
		h.setBlock(link, AllBlocks.STOCK_LINK.getDefaultState().setValue(PackagerLinkBlock.FACE, AttachFace.FLOOR)
			.setValue(PackagerLinkBlock.FACING, Direction.NORTH));
		((PackagerLinkBlockEntity) h.getBlockEntity(link)).behaviour.freqId = rig.net;
		BlockPos machine = new BlockPos(6, 1, 5), packager = machine.above(), sign = packager.south();
		h.setBlock(machine, Blocks.CHEST);
		h.setBlock(packager, AllBlocks.PACKAGER.getDefaultState().setValue(PackagerBlock.FACING, Direction.UP));
		h.setBlock(sign, Blocks.OAK_WALL_SIGN.defaultBlockState().setValue(net.minecraft.world.level.block.WallSignBlock.FACING, Direction.SOUTH));
		((net.minecraft.world.level.block.entity.SignBlockEntity) h.getBlockEntity(sign)).setText(
			new net.minecraft.world.level.block.entity.SignText().setMessage(0, net.minecraft.network.chat.Component.literal("factory")), true);
		((com.simibubi.create.content.logistics.packager.PackagerBlockEntity) h.getBlockEntity(packager)).updateSignAddress();
		rig.simpleRecipe();
		rig.put(Items.COPPER_INGOT, 6);
		CraftOrder[] order = new CraftOrder[1];
		h.onEachTick(() -> {
			if (order[0] == null && rig.seesCraftable(Items.LIGHTNING_ROD))
				order[0] = rig.order(Items.LIGHTNING_ROD, 2);
		});
		h.succeedWhen(() -> {
			h.assertTrue(order[0] != null, "the terminal does not see the gauge through the Connector Link");
			Container target = (Container) h.getBlockEntity(machine);
			int arrived = 0;
			for (int i = 0; i < target.getContainerSize(); i++)
				if (target.getItem(i).is(Items.COPPER_INGOT))
					arrived += target.getItem(i).getCount();
			h.assertTrue(arrived == 4, "copper in the machine: " + arrived);
			h.assertTrue(rig.count(Items.COPPER_INGOT) == 2, "copper left in storage: " + rig.count(Items.COPPER_INGOT));
		});
	}

	/**
	 * The showcase builds without errors: the Connector Link reaches the network, the signed packagers have their
	 * addresses, the chain conveyors are joined and both Frogports hang on the chain with their addresses.
	 */
	@GameTest(template = T, timeoutTicks = 2400)
	public static void showcaseBuilds(GameTestHelper h) {
		BlockPos origin = h.absolutePos(BlockPos.ZERO).offset(0, 0, 400);
		// no player is near: keep the area's chunks ticking, as they would be around a player
		for (int cx = (origin.getX() - 8) >> 4; cx <= (origin.getX() + 32) >> 4; cx++)
			for (int cz = (origin.getZ() - 8) >> 4; cz <= (origin.getZ() + 10) >> 4; cz++)
				h.getLevel().setChunkForced(cx, cz, true);
		ShowcaseCommand.build(h.getLevel().getServer().createCommandSourceStack().withLevel(h.getLevel()).withSuppressedOutput(), origin,
			false);
		var level = h.getLevel();
		boolean[] placed = new boolean[1];
		h.onEachTick(() -> {
			if (placed[0] || h.getTick() < 40)
				return;
			// the parts are in place
			h.assertTrue(level.getBlockEntity(origin.offset(5, 2, -3)) instanceof PackagerLinkBlockEntity link
				&& dev.travelboy.tomscreativecrafting.logistics.InterfaceLinks.attached(link) != null, "Connector Link");
			for (int[] pk : new int[][] { { 8, 2, -2 }, { 12, 2, -2 }, { 17, 1, -2 } })
				h.assertTrue(level.getBlockEntity(origin.offset(pk[0], pk[1], pk[2])) instanceof com.simibubi.create.content.logistics.packager.PackagerBlockEntity p
					&& p.signBasedAddress != null && !p.signBasedAddress.isBlank(), "signed packager at " + java.util.Arrays.toString(pk));
			var a = (com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity) level.getBlockEntity(origin.offset(22, 3, -6));
			h.assertTrue(a.connections.contains(new BlockPos(5, 0, 0)), "chain joined: " + a.connections);
			h.assertTrue(Math.abs(a.getSpeed()) > 0, "chain turning");
			for (String[] fp : new String[][] { { "22", "storage" }, { "27", "blast" } }) {
				BlockPos pos = origin.offset(Integer.parseInt(fp[0]), 3, fp[0].equals("22") ? -3 : -2);
				var port = (com.simibubi.create.content.logistics.packagePort.PackagePortBlockEntity) level.getBlockEntity(pos);
				h.assertTrue(port != null && port.target != null && fp[1].equals(port.addressFilter), "frogport " + fp[1] + ": " + port);
			}
			// real orders: iron straight into the furnace, gold the Frogport way into the blast furnace
			// (not with Create: Factory Logistics, which sends through its own path)
			if (dev.travelboy.tomscreativecrafting.logistics.FactoryLogisticsCompat.active()) {
				placed[0] = true;
				h.succeed();
				return;
			}
			Set<UUID> nets = TerminalLinks.networksFor(level, origin.offset(2, 0, 0));
			// wait until the gauges have registered and the terminal can list both items
			var craftable = dev.travelboy.tomscreativecrafting.order.Planner.craftables(nets);
			if (nets.isEmpty() || craftable.stream().noneMatch(st -> st.is(Items.IRON_INGOT))
				|| craftable.stream().noneMatch(st -> st.is(Items.GOLD_INGOT)))
				return;
			placed[0] = true;
			OrderManager om = OrderManager.get(level.getServer());
			for (Item item : new Item[] { Items.IRON_INGOT, Items.GOLD_INGOT })
				if (!(om.place(UUID.randomUUID(), "tester", nets, new ItemStack(item), 1, level.getGameTime()) instanceof OrderManager.PlaceResult.Placed p)) {
					var r = om.place(UUID.randomUUID(), "tester", nets, new ItemStack(item), 1, level.getGameTime());
					throw new net.minecraft.gametest.framework.GameTestAssertException("order not placed: " + item + " "
						+ (r instanceof OrderManager.PlaceResult.Failed fl ? fl.reason().getString() : r));
				}
		});
		h.succeedWhen(() -> {
			h.assertTrue(placed[0], "terminal does not reach the network");
			h.assertTrue(stored(level, origin, Items.IRON_INGOT) >= 3, "the ingot never came back into storage");
			h.assertTrue(stored(level, origin, Items.GOLD_INGOT) >= 1, "the gold never came back into storage");
		});
	}

	/** How many of an item the showcase's three storage barrels hold. */
	private static int stored(net.minecraft.server.level.ServerLevel level, BlockPos origin, Item item) {
		int n = 0;
		for (BlockPos b : new BlockPos[] { origin.offset(1, 0, -1), origin.offset(2, 1, -1), origin.offset(2, 0, -2) })
			if (level.getBlockEntity(b) instanceof Container c)
				for (int i = 0; i < c.getContainerSize(); i++)
					if (c.getItem(i).is(item))
						n += c.getItem(i).getCount();
		return n;
	}

	/**
	 * KubeJS (only when installed, with the test script {@code kubejs/server_scripts/tcc_kubejs_test.js} in the run
	 * folder): the script refuses orders of 13, counts finished orders on a scoreboard, reads the TCC binding and
	 * adds a recipe through the schema.
	 */
	@GameTest(template = T, timeoutTicks = 600)
	public static void kubeJsEventsAndSchema(GameTestHelper h) {
		if (!dev.travelboy.tomscreativecrafting.compat.kubejs.KubeCompat.ACTIVE) {
			h.succeed();
			return;
		}
		var recipes = h.getLevel().getRecipeManager();
		h.assertTrue(recipes.byKey(new net.minecraft.resources.ResourceLocation("kjs_test", "paper_ledger")).isPresent(),
			"the recipe added through the KubeJS schema is missing");
		Rig rig = Rig.build(h, true);
		rig.simpleRecipe();
		rig.put(Items.COPPER_INGOT, 4);
		CraftOrder[] order = new CraftOrder[1];
		boolean[] returned = new boolean[1];
		h.onEachTick(() -> {
			if (order[0] == null && rig.seesCraftable(Items.LIGHTNING_ROD)) {
				OrderManager.PlaceResult r = rig.orders().place(UUID.randomUUID(), "tester", rig.terminalNetworks(), new ItemStack(Items.LIGHTNING_ROD),
					13, h.getLevel().getGameTime());
				h.assertTrue(r instanceof OrderManager.PlaceResult.Failed f && f.reason().getString().contains("13"),
					"the script should refuse 13: " + r);
				order[0] = rig.order(Items.LIGHTNING_ROD, 1);
			}
			if (order[0] != null && !returned[0] && rig.count(Items.COPPER_INGOT) == 2) {
				returned[0] = true;
				rig.put(Items.LIGHTNING_ROD, 1);
			}
		});
		h.succeedWhen(() -> {
			h.assertTrue(order[0] != null && order[0].state == CraftOrder.State.DONE, "order not done");
			var board = h.getLevel().getScoreboard();
			var obj = board.getObjective("tcc_kjs");
			h.assertTrue(obj != null && board.getOrCreatePlayerScore("finished", obj).getScore() >= 1,
				"orderFinished did not run");
		});
	}

	/** An order waits while ingredients are missing and continues when they appear. */
	@GameTest(template = T, timeoutTicks = 600)
	public static void orderWaitsForMissingIngredients(GameTestHelper h) {
		Rig rig = Rig.build(h, true);
		rig.simpleRecipe();
		rig.put(Items.COPPER_INGOT, 1);
		CraftOrder[] order = new CraftOrder[1];
		long[] placedAt = new long[1];
		boolean[] refilled = new boolean[1];
		h.onEachTick(() -> {
			if (order[0] == null && rig.seesCraftable(Items.LIGHTNING_ROD)) {
				order[0] = rig.order(Items.LIGHTNING_ROD, 1);
				placedAt[0] = h.getTick();
			}
			if (order[0] != null && !refilled[0] && h.getTick() - placedAt[0] > 60) {
				eq(h, order[0].top().batchesSent, 0, "sent without ingredients");
				eq(h, rig.count(Items.COPPER_INGOT), 1, "copper taken early");
				h.assertTrue(order[0].status.getString().contains("Copper"), "status should name copper: " + order[0].status.getString());
				refilled[0] = true;
				rig.put(Items.COPPER_INGOT, 3);
			}
		});
		h.succeedWhen(() -> {
			h.assertTrue(refilled[0], "not refilled yet");
			eq(h, order[0].top().batchesSent, 1, "batches sent after refill");
			eq(h, rig.count(Items.COPPER_INGOT), 2, "copper left");
		});
	}

	/** Sub-components: a rod needs 3 nuggets, nuggets come from their own gauge (1 copper each). */
	@GameTest(template = T, timeoutTicks = 200)
	public static void planCraftsSubComponentsFirst(GameTestHelper h) {
		Rig rig = Rig.build(h, true);
		FactoryPanelBehaviour copper = rig.panel(GAUGES, PanelSlot.BOTTOM_LEFT, Items.COPPER_INGOT);
		FactoryPanelBehaviour nugget = rig.panel(GAUGES, PanelSlot.BOTTOM_RIGHT, Items.IRON_NUGGET);
		FactoryPanelBehaviour rod = rig.panel(GAUGES2, PanelSlot.TOP_LEFT, Items.LIGHTNING_ROD);
		rig.recipe(nugget, 1, copper, 1);
		rig.recipe(rod, 1, nugget, 3);
		rig.put(Items.COPPER_INGOT, 4);
		rig.put(Items.IRON_NUGGET, 1);
		h.succeedWhen(() -> {
			h.assertTrue(rig.seesCraftable(Items.IRON_NUGGET), "nugget not craftable");
			Planner.Plan plan = Planner.plan(rig.terminalNetworks(), new ItemStack(Items.LIGHTNING_ROD), 2);
			h.assertTrue(plan.craftable(), "not craftable");
			List<OrderStep> steps = plan.steps();
			eq(h, steps.size(), 2, "steps");
			h.assertTrue(steps.get(0).output.is(Items.IRON_NUGGET), "nuggets must come first");
			// 6 nuggets needed, 1 in stock → 5 crafted from 5 copper, but only 4 copper → 1 missing
			eq(h, steps.get(0).batchesTotal, 5, "nugget batches");
			eq(h, steps.get(1).batchesTotal, 2, "rod batches");
			eq(h, plan.missing().getOrDefault(new ItemStack(Items.COPPER_INGOT), 0), 1, "missing copper");
		});
	}

	/** Orders survive a save and load of the world data. */
	@GameTest(template = T, timeoutTicks = 200)
	public static void ordersSaveAndLoad(GameTestHelper h) {
		Rig rig = Rig.build(h, true);
		rig.simpleRecipe();
		h.succeedWhen(() -> {
			h.assertTrue(rig.seesCraftable(Items.LIGHTNING_ROD), "not craftable yet");
			CraftOrder o = rig.order(Items.LIGHTNING_ROD, 5);
			o.top().batchesSent = 3;
			o.top().arrived = 2;
			CompoundTag tag = rig.orders().save(new CompoundTag());
			OrderManager loaded = OrderManager.load(tag);
			CraftOrder back = loaded.all().stream().filter(x -> x.id == o.id).findFirst().orElseThrow();
			eq(h, back.amount, 5, "amount");
			h.assertTrue(back.item.is(Items.LIGHTNING_ROD), "item");
			eq(h, back.top().batchesSent, 3, "sent");
			eq(h, back.top().arrived, 2, "arrived");
			eq(h, back.top().gauge, o.top().gauge, "gauge");
			h.assertTrue(back.networks.contains(rig.net), "networks");
			rig.orders().cancel(o.id, Set.of(rig.net), h.getLevel().getGameTime());
		});
	}

	/** Book + factory gauge makes the Logistics Ledger, and the gauge stays in the grid. */
	@GameTest(template = T)
	public static void ledgerRecipeKeepsCatalyst(GameTestHelper h) {
		var menu = new net.minecraft.world.inventory.AbstractContainerMenu(null, -1) {
			@Override
			public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player p, int i) {
				return ItemStack.EMPTY;
			}

			@Override
			public boolean stillValid(net.minecraft.world.entity.player.Player p) {
				return true;
			}
		};
		var input = new net.minecraft.world.inventory.TransientCraftingContainer(menu, 2, 1);
		input.setItem(0, new ItemStack(Items.BOOK));
		input.setItem(1, AllBlocks.FACTORY_GAUGE.asStack());
		var recipe = h.getLevel().getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, h.getLevel())
			.orElseThrow(() -> new net.minecraft.gametest.framework.GameTestAssertException("no recipe for book + gauge"));
		ItemStack result = recipe.assemble(input, h.getLevel().registryAccess());
		h.assertTrue(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(result.getItem()).toString().equals("patchouli:guide_book"),
			"result is " + result);
		h.assertTrue(String.valueOf(result.getTag()).contains("tomscreativecrafting:logistics_ledger"), "book id: " + result.getTag());
		var remaining = recipe.getRemainingItems(input);
		h.assertTrue(remaining.get(0).isEmpty(), "book must be used up");
		h.assertTrue(AllBlocks.FACTORY_GAUGE.isIn(remaining.get(1)), "gauge must stay, got " + remaining.get(1));
		h.succeed();
	}
}
