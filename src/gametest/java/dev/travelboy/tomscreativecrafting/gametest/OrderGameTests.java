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
import com.tom.storagemod.block.entity.StorageTerminalBlockEntity;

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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Dev-only tests (not in the mod jar). Each test builds: chest ← Tom's Inventory Connector → Storage Terminal,
 * Tom's Inventory Interface ← Create Packager with a Stock Link, and factory gauges on the same Create network.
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
	private static final BlockPos INTERFACE = new BlockPos(3, 1, 2);
	private static final BlockPos PACKAGER = new BlockPos(4, 1, 2);
	private static final BlockPos LINK = new BlockPos(4, 2, 2);
	private static final BlockPos GAUGES = new BlockPos(8, 1, 2);
	private static final BlockPos GAUGES2 = new BlockPos(9, 1, 2);

	private record Rig(GameTestHelper h, UUID net) {
		static Rig build(GameTestHelper h, boolean withLink) {
			for (int x = 0; x < 12; x++)
				for (int z = 0; z < 8; z++)
					h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
			h.setBlock(CHEST, Blocks.CHEST);
			h.setBlock(CONNECTOR, Content.connector.get());
			h.setBlock(TERMINAL, Content.terminal.get().defaultBlockState().setValue(AbstractStorageTerminalBlock.FACING, Direction.NORTH));
			h.setBlock(INTERFACE, Content.invInterface.get());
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
					int n = Math.min(count, item.getDefaultMaxStackSize());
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

	/** The terminal finds the Create network through interface → packager → stock link and lists the gauge's item. */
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

	/** Without a packager and stock link on the interface the terminal lists nothing. */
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
				h.assertValueEqual(order[0].steps.size(), 1, "steps");
				h.assertValueEqual(order[0].top().batchesTotal, 2, "batches");
			}
			if (order[0] != null && !returned[0] && rig.count(Items.COPPER_INGOT) == 2) {
				// the "factory" delivers the products back into Tom's storage
				h.assertValueEqual(order[0].top().batchesSent, 2, "batches sent");
				h.assertTrue(order[0].state == CraftOrder.State.RUNNING, "order finished before delivery");
				returned[0] = true;
				rig.put(Items.LIGHTNING_ROD, 2);
			}
		});
		h.succeedWhen(() -> {
			h.assertTrue(returned[0], "ingredients never left storage");
			h.assertTrue(order[0].state == CraftOrder.State.DONE, "order not done: " + order[0].status.getString());
			h.assertValueEqual(order[0].delivered(), 2, "delivered");
			h.assertValueEqual(rig.count(Items.COPPER_INGOT), 2, "copper left");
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
				h.assertValueEqual(order[0].top().batchesSent, 0, "sent without ingredients");
				h.assertValueEqual(rig.count(Items.COPPER_INGOT), 1, "copper taken early");
				h.assertTrue(order[0].status.getString().contains("Copper"), "status should name copper: " + order[0].status.getString());
				refilled[0] = true;
				rig.put(Items.COPPER_INGOT, 3);
			}
		});
		h.succeedWhen(() -> {
			h.assertTrue(refilled[0], "not refilled yet");
			h.assertValueEqual(order[0].top().batchesSent, 1, "batches sent after refill");
			h.assertValueEqual(rig.count(Items.COPPER_INGOT), 2, "copper left");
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
			h.assertValueEqual(steps.size(), 2, "steps");
			h.assertTrue(steps.get(0).output.is(Items.IRON_NUGGET), "nuggets must come first");
			// 6 nuggets needed, 1 in stock → 5 crafted from 5 copper, but only 4 copper → 1 missing
			h.assertValueEqual(steps.get(0).batchesTotal, 5, "nugget batches");
			h.assertValueEqual(steps.get(1).batchesTotal, 2, "rod batches");
			h.assertValueEqual(plan.missing().getOrDefault(new ItemStack(Items.COPPER_INGOT), 0), 1, "missing copper");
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
			CompoundTag tag = rig.orders().save(new CompoundTag(), h.getLevel().registryAccess());
			OrderManager loaded = OrderManager.load(tag, h.getLevel().registryAccess());
			CraftOrder back = loaded.all().stream().filter(x -> x.id == o.id).findFirst().orElseThrow();
			h.assertValueEqual(back.amount, 5, "amount");
			h.assertTrue(back.item.is(Items.LIGHTNING_ROD), "item");
			h.assertValueEqual(back.top().batchesSent, 3, "sent");
			h.assertValueEqual(back.top().arrived, 2, "arrived");
			h.assertValueEqual(back.top().source, o.top().source, "source");
			h.assertTrue(back.networks.contains(rig.net), "networks");
			rig.orders().cancel(o.id, Set.of(rig.net), h.getLevel().getGameTime());
		});
	}

	/** Book + factory gauge makes the Logistics Ledger, and the gauge stays in the grid. */
	@GameTest(template = T)
	public static void ledgerRecipeKeepsCatalyst(GameTestHelper h) {
		var input = net.minecraft.world.item.crafting.CraftingInput.of(2, 1,
			List.of(new ItemStack(Items.BOOK), AllBlocks.FACTORY_GAUGE.asStack()));
		var recipe = h.getLevel().getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, h.getLevel())
			.orElseThrow(() -> new net.minecraft.gametest.framework.GameTestAssertException("no recipe for book + gauge"));
		ItemStack result = recipe.value().assemble(input, h.getLevel().registryAccess());
		h.assertTrue(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(result.getItem()).toString().equals("patchouli:guide_book"),
			"result is " + result);
		h.assertTrue(result.getComponentsPatch().toString().contains("tomscreativecrafting:logistics_ledger"), "book id: " + result.getComponentsPatch());
		var remaining = recipe.value().getRemainingItems(input);
		h.assertTrue(remaining.get(0).isEmpty(), "book must be used up");
		h.assertTrue(AllBlocks.FACTORY_GAUGE.isIn(remaining.get(1)), "gauge must stay, got " + remaining.get(1));
		h.succeed();
	}

	// ------------------------------------------------------------------------------------- Pattern Provider

	/** Cable from the connector up and along to a provider; the provider faces {@code facing}. */
	private static dev.travelboy.tomscreativecrafting.provider.PatternProviderBlockEntity provider(GameTestHelper h, BlockPos pos,
		Direction facing) {
		for (BlockPos c : new BlockPos[] { new BlockPos(2, 2, 2), new BlockPos(3, 2, 2), new BlockPos(4, 2, 2), new BlockPos(5, 2, 2),
			new BlockPos(5, 2, 3) })
			h.setBlock(c, Content.invCable.get());
		h.setBlock(pos, dev.travelboy.tomscreativecrafting.provider.ProviderContent.PROVIDER.get().defaultBlockState()
			.setValue(dev.travelboy.tomscreativecrafting.provider.PatternProviderBlock.FACING, facing));
		return (dev.travelboy.tomscreativecrafting.provider.PatternProviderBlockEntity) h.getBlockEntity(pos);
	}

	/** A furnace pattern: 2 ingots ordered take exactly 2 raw iron out of storage and bring exactly 2 ingots back. */
	@GameTest(template = T, timeoutTicks = 2400)
	public static void providerFurnaceKeepsCounts(GameTestHelper h) {
		Rig rig = Rig.build(h, false);
		h.setBlock(new BlockPos(5, 1, 4), Blocks.FURNACE);
		((net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity) h.getBlockEntity(new BlockPos(5, 1, 4)))
			.setItem(1, new ItemStack(Items.COAL, 8));
		var be = provider(h, new BlockPos(5, 2, 4), Direction.DOWN);
		var p = be.patterns[0];
		p.inputs[0] = new ItemStack(Items.RAW_IRON);
		p.inputAmounts[0] = 1;
		p.outputs[0] = new ItemStack(Items.IRON_INGOT);
		p.outputAmounts[0] = 1;
		be.patternsChanged();
		rig.put(Items.RAW_IRON, 4);
		CraftOrder[] order = new CraftOrder[1];
		h.onEachTick(() -> {
			if (order[0] == null && rig.seesCraftable(Items.IRON_INGOT))
				order[0] = rig.order(Items.IRON_INGOT, 2);
		});
		h.succeedWhen(() -> {
			h.assertTrue(order[0] != null, "ingot never listed as craftable");
			h.assertTrue(order[0].state == CraftOrder.State.DONE, "order not done: " + order[0].status.getString() + " ingots="
				+ rig.count(Items.IRON_INGOT) + " raw=" + rig.count(Items.RAW_IRON) + " sent=" + order[0].top().batchesSent + " arrived="
				+ order[0].top().arrived);
			h.assertValueEqual(rig.count(Items.IRON_INGOT), 2, "ingots");
			h.assertValueEqual(rig.count(Items.RAW_IRON), 2, "raw iron left");
		});
	}

	/** Crafting patterns on a crafting table, chained: a chest from logs, with nothing duplicated or lost. */
	@GameTest(template = T, timeoutTicks = 1200)
	public static void providerCraftingTableChain(GameTestHelper h) {
		Rig rig = Rig.build(h, false);
		h.setBlock(new BlockPos(5, 1, 4), Blocks.CRAFTING_TABLE);
		var be = provider(h, new BlockPos(5, 2, 4), Direction.DOWN);
		var planks = be.patterns[0];
		planks.mode = dev.travelboy.tomscreativecrafting.provider.Pattern.Mode.CRAFTING;
		planks.inputs[0] = new ItemStack(Items.OAK_LOG);
		planks.inputAmounts[0] = 1;
		var chest = be.patterns[1];
		chest.mode = dev.travelboy.tomscreativecrafting.provider.Pattern.Mode.CRAFTING;
		for (int i = 0; i < 9; i++) {
			chest.inputs[i] = i == 4 ? ItemStack.EMPTY : new ItemStack(Items.OAK_PLANKS);
			chest.inputAmounts[i] = i == 4 ? 0 : 1;
		}
		be.patternsChanged();
		rig.put(Items.OAK_LOG, 3);
		CraftOrder[] order = new CraftOrder[1];
		h.onEachTick(() -> {
			if (order[0] == null && rig.seesCraftable(Items.CHEST))
				order[0] = rig.order(Items.CHEST, 1);
		});
		h.succeedWhen(() -> {
			h.assertTrue(order[0] != null, "chest never listed as craftable");
			h.assertTrue(order[0].state == CraftOrder.State.DONE, "order not done: " + order[0].status.getString() + " logs="
				+ rig.count(Items.OAK_LOG) + " planks=" + rig.count(Items.OAK_PLANKS) + " steps=" + order[0].steps.stream()
				.map(st -> st.output.getItem() + ":" + st.batchesSent + "/" + st.batchesTotal + ",arr=" + st.arrived).toList());
			// the chest itself lands in storage: count it among the chest slots, not as the storage block
			h.assertValueEqual(rig.count(Items.CHEST), 1, "chests");
			h.assertValueEqual(rig.count(Items.OAK_LOG), 1, "logs left");
			h.assertValueEqual(rig.count(Items.OAK_PLANKS), 0, "planks left");
		});
	}
}
