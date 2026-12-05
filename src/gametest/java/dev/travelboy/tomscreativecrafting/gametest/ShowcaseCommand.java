package dev.travelboy.tomscreativecrafting.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.crafter.ConnectedInputHandler;
import com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlock;
import com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.simpleRelays.CogWheelBlock;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock.PanelSlot;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelConnection;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelPosition;
import com.simibubi.create.content.logistics.packager.PackagerBlock;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlock;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import com.tom.storagemod.Content;
import com.tom.storagemod.block.AbstractStorageTerminalBlock;

import dev.travelboy.tomscreativecrafting.TomsCreativeCrafting;

import net.createmod.catnip.math.Pointing;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.RegisterCommandsEvent;

/**
 * Dev-only {@code /tccshowcase}: clears the area around the world origin (or a given origin) and builds a labelled
 * factory. Tom's storage and its terminals on one Inventory Cable; a Connector Link (a Stock Link straight on an
 * Inventory Cable Connector) putting the storage on a Create network; three machines (furnace, 3x3 mechanical crafters,
 * basin and mixer) fed straight from storage through a packager with a sign naming their address; and a blast furnace
 * reached the Frogport way (a sender packager under a Frogport, a chain conveyor, a Frogport with the address).
 * Factory gauges in front hold the recipes, including chains across stations. {@code all} builds the combined world
 * with Tom's Applicable Energies, {@code together} the shared area.
 */
@Mod.EventBusSubscriber(modid = TomsCreativeCrafting.MOD_ID)
public final class ShowcaseCommand {
	private ShowcaseCommand() {}

	static final String TAG = "tcc_showcase";
	/** Ground level of a default superflat world. */
	static BlockPos ORIGIN = new BlockPos(0, -60, 0);

	@SubscribeEvent
	public static void register(RegisterCommandsEvent event) {
		event.getDispatcher().register(Commands.literal("tccshowcase").requires(s -> s.hasPermission(2))
			.executes(ctx -> {
				build(ctx.getSource(), new BlockPos(0, -60, 0), true);
				return 1;
			})
			.then(Commands.argument("origin", net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos()).executes(ctx -> {
				build(ctx.getSource(), net.minecraft.commands.arguments.coordinates.BlockPosArgument.getBlockPos(ctx, "origin"), true);
				return 1;
			}))
			// with Tom's Applicable Energies: both mods sharing one storage
			.then(Commands.literal("together").executes(ctx -> {
				if (!TogetherShowcase.available())
					return fail(ctx.getSource());
				TogetherShowcase.build(ctx.getSource(), new BlockPos(0, -60, 0), true);
				return 1;
			}))
			// the whole world: this mod on the west, both together in the middle, Pattern Providers on the east
			.then(Commands.literal("all").executes(ctx -> {
				if (!TogetherShowcase.available())
					return fail(ctx.getSource());
				buildAll(ctx.getSource());
				return 1;
			})));
	}

	private static int fail(CommandSourceStack source) {
		source.sendFailure(Component.literal("Tom's Applicable Energies is not installed."));
		return 0;
	}

	/** Origins of the three areas of the combined showcase world. */
	static final BlockPos ALL_CREATE = new BlockPos(-44, -60, 0), ALL_TOGETHER = new BlockPos(0, -60, 0),
		ALL_PROVIDERS = new BlockPos(32, -60, 0);

	static void buildAll(CommandSourceStack source) {
		ServerLevel level = source.getServer().overworld();
		CommandSourceStack quiet = source.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput()
			.withPermission(4);
		run(quiet, "kill @e[type=text_display,tag=tcc_title]");
		// clear the whole strip first: older builds may have left blocks between the areas
		BlockPos from = new BlockPos(ALL_CREATE.getX() - 6, ALL_CREATE.getY(), -12), to = new BlockPos(ALL_PROVIDERS.getX() + 32,
			ALL_CREATE.getY() + 12, 12);
		for (BlockPos pos : BlockPos.betweenClosed(from.below(2), to))
			if (level.getBlockEntity(pos) instanceof Container c)
				c.clearContent();
		for (BlockPos pos : BlockPos.betweenClosed(from, to))
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
		run(quiet, String.format("kill @e[type=item,x=%d,y=%d,z=-12,dx=%d,dy=14,dz=24]", from.getX(), from.getY() - 2,
			to.getX() - from.getX()));
		build(source, ALL_CREATE, false);
		// Tom's Applicable Energies builds its own showcase (it lives in that mod's dev build). Called directly: a command
		// run from inside this one would only run after it, and would hand out its own kit last.
		try {
			Class.forName("dev.travelboy.tomsapplicableenergies.gametest.ShowcaseCommand")
				.getMethod("build", CommandSourceStack.class, BlockPos.class, boolean.class).invoke(null, source, ALL_PROVIDERS, false);
		} catch (ReflectiveOperationException e) {
			source.sendFailure(Component.literal("Tom's Applicable Energies showcase not found (its dev jar is needed): " + e));
		}
		TogetherShowcase.build(source, ALL_TOGETHER, true);
		// a path joining the three areas
		for (int x = ALL_CREATE.getX() - 6; x <= ALL_PROVIDERS.getX() + 30; x++)
			for (int z = 13; z <= 15; z++)
				level.setBlock(new BlockPos(x, -61, z), Blocks.STONE_BRICKS.defaultBlockState(), 2);
		title(quiet, ALL_CREATE.offset(13, 10, -2), "Tom's Creative Crafting", "Create factory gauges on Tom's storage");
		title(quiet, ALL_TOGETHER.offset(8, 10, -2), "Both Together", "One storage, one terminal, chains across both mods");
		title(quiet, ALL_PROVIDERS.offset(9, 10, -2), "Tom's Applicable Energies", "Pattern Providers on Tom's cables");
		run(quiet, String.format("setworldspawn %d %d %d", ALL_TOGETHER.getX() + 6, ALL_TOGETHER.getY(), 14));
	}

	private static void title(CommandSourceStack quiet, BlockPos at, String title, String subtitle) {
		MutableComponent c = Component.literal(title).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
			.append(Component.literal("\n" + subtitle).withStyle(st -> st.withBold(false).withColor(ChatFormatting.WHITE)));
		String json = Component.Serializer.toJson(c);
		run(quiet, String.format(java.util.Locale.ROOT,
			"summon text_display %.1f %.1f %.1f {Tags:[\"tcc_title\"],billboard:\"center\",line_width:600,"
				+ "background:1342177280,transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],"
				+ "translation:[0f,0f,0f],scale:[2.2f,2.2f,2.2f]},text:%s}", at.getX() + 0.5, (double) at.getY(), at.getZ() + 0.5,
			StringTag.quoteAndEscape(json)));
	}

	/** A Connector Link: an Inventory Cable Connector on the cable with a Stock Link straight on top. */
	static void interfaceLink(ServerLevel level, int x, int y, int z, UUID net) {
		set(level, p(x, y, z), Content.invCableConnector.get().defaultBlockState().setValue(com.tom.storagemod.block.InventoryCableConnectorBlock.FACING, Direction.SOUTH));
		set(level, p(x, y + 1, z), AllBlocks.STOCK_LINK.getDefaultState().setValue(PackagerLinkBlock.FACE, AttachFace.FLOOR)
			.setValue(PackagerLinkBlock.FACING, Direction.SOUTH));
		((PackagerLinkBlockEntity) level.getBlockEntity(p(x, y + 1, z))).behaviour.freqId = net;
	}

	/** A Packager feeding a machine, with a sign on one side naming its address (Create's way of naming a packager). */
	static void addressedPackager(ServerLevel level, BlockPos packager, Direction facing, Direction signSide, String address) {
		set(level, packager, AllBlocks.PACKAGER.getDefaultState().setValue(PackagerBlock.FACING, facing));
		BlockPos signPos = packager.relative(signSide);
		set(level, signPos, Blocks.OAK_WALL_SIGN.defaultBlockState().setValue(net.minecraft.world.level.block.WallSignBlock.FACING, signSide));
		if (level.getBlockEntity(signPos) instanceof SignBlockEntity sign) {
			sign.setText(new SignText().setHasGlowingText(true).setMessage(1, Component.literal(address)), true);
			sign.setWaxed(true);
		}
		if (level.getBlockEntity(packager) instanceof com.simibubi.create.content.logistics.packager.PackagerBlockEntity pk)
			pk.updateSignAddress();
	}

	/** A Frogport on top of a packager, hooked onto the loop of a chain conveyor, with its address. */
	static void frogport(ServerLevel level, BlockPos pos, BlockPos conveyor, float angle, String address) {
		set(level, pos, AllBlocks.PACKAGE_FROGPORT.getDefaultState());
		if (!(level.getBlockEntity(pos) instanceof com.simibubi.create.content.logistics.packagePort.PackagePortBlockEntity port))
			return;
		port.target = new com.simibubi.create.content.logistics.packagePort.PackagePortTarget.ChainConveyorFrogportTarget(
			conveyor.subtract(pos), angle, null);
		port.target.setup(port, level, pos);
		port.target.register(port, level, pos);
		port.addressFilter = address;
		port.filterChanged();
		port.notifyUpdate();
	}

	/** Two chain conveyors joined by a chain. */
	static void chain(ServerLevel level, BlockPos a, BlockPos b) {
		set(level, a, AllBlocks.CHAIN_CONVEYOR.getDefaultState());
		set(level, b, AllBlocks.CHAIN_CONVEYOR.getDefaultState());
		var ca = (com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity) level.getBlockEntity(a);
		var cb = (com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity) level.getBlockEntity(b);
		// placed in code the conveyors have not set themselves up yet
		ca.prepareStats();
		cb.prepareStats();
		ca.addConnectionTo(b);
		cb.addConnectionTo(a);
	}

	static BlockPos p(int x, int y, int z) {
		return ORIGIN.offset(x, y, z);
	}

	/** Builds the showcase with its origin (ground level, superflat) at {@code origin}; {@code standalone} also sets the spawn and hands out the kit. */
	public static void build(CommandSourceStack source, BlockPos origin, boolean standalone) {
		ORIGIN = origin;
		clearTo = 30;
		ServerLevel level = source.getServer().overworld();
		UUID net = UUID.randomUUID();
		clear(level, source);

		// --- Tom's storage --------------------------------------------------------------------------------
		set(level, p(2, 0, -1), Content.connector.get().defaultBlockState());
		barrel(level, p(1, 0, -1), new ItemStack(Items.RAW_IRON, 32), new ItemStack(Items.COBBLESTONE, 32),
			new ItemStack(Items.IRON_INGOT, 2));
		barrel(level, p(2, 1, -1), new ItemStack(Items.SAND, 16), new ItemStack(Items.OAK_LOG, 16));
		barrel(level, p(2, 0, -2), new ItemStack(Items.ANDESITE, 32), new ItemStack(Items.RAW_GOLD, 16),
			new ItemStack(Items.RAW_COPPER, 16));
		set(level, p(2, 0, 0), Content.terminal.get().defaultBlockState().setValue(AbstractStorageTerminalBlock.FACING, Direction.NORTH));
		cable(level, p(3, 0, -1));
		set(level, p(3, 0, 0), Content.craftingTerminal.get().defaultBlockState().setValue(AbstractStorageTerminalBlock.FACING, Direction.NORTH));

		// --- One cable behind everything (z = -3), from the connector past every station -----------------------
		cable(level, p(3, 0, -1));
		cable(level, p(3, 0, -2));
		cable(level, p(3, 0, -3));
		for (int x = 3; x <= 27; x++)
			cable(level, p(x, 0, -3));

		// --- The link: a Stock Link straight on an Inventory Cable Connector puts the whole storage on the network -----
		interfaceLink(level, 5, 1, -3, net);

		// --- Furnace: a packager with a sign on top of it. Orders for "furnace" go straight into it -------------
		addressedPackager(level, p(8, 2, -2), Direction.UP, Direction.SOUTH, "furnace");
		set(level, p(8, 1, -2), Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.SOUTH));
		((AbstractFurnaceBlockEntity) level.getBlockEntity(p(8, 1, -2))).setItem(1, new ItemStack(Items.COAL, 64));
		// results: a chute under the furnace drops them into an Inventory Cable Connector in the floor
		set(level, p(8, 0, -2), AllBlocks.CHUTE.getDefaultState());
		set(level, p(8, -1, -2), Content.invCableConnector.get().defaultBlockState().setValue(com.tom.storagemod.block.InventoryCableConnectorBlock.FACING, Direction.SOUTH));
		cable(level, p(8, -1, -3));

		// --- Crafting: 3x3 mechanical crafters, the packager behind them puts each ingredient in its slot ------
		addressedPackager(level, p(12, 2, -2), Direction.NORTH, Direction.EAST, "crafter");
		List<BlockPos> crafters = new ArrayList<>();
		for (int y = 3; y >= 1; y--)
			for (int x = 11; x <= 13; x++) {
				BlockPos c = p(x, y, -1);
				set(level, c, crafter(x == 11 ? Direction.DOWN : Direction.WEST));
				crafters.add(c);
			}
		MechanicalCrafterBlockEntity controller = (MechanicalCrafterBlockEntity) level.getBlockEntity(crafters.get(0));
		ConnectedInputHandler.initAndAddAll(level, controller, crafters.subList(1, crafters.size()));
		controller.setChanged();
		controller.connectivityChanged();
		set(level, p(14, 2, -1), AllBlocks.COGWHEEL.getDefaultState().setValue(CogWheelBlock.AXIS, Direction.Axis.Z));
		motor(level, p(14, 2, -2), Direction.SOUTH, 64);
		// the last crafter points down into an Inventory Cable Connector, joined to the cable behind
		set(level, p(11, 0, -1), Content.invCableConnector.get().defaultBlockState().setValue(com.tom.storagemod.block.InventoryCableConnectorBlock.FACING, Direction.SOUTH));
		cable(level, p(11, 0, -2));

		// --- Mixing: the packager behind the basin -----------------------------------------------------------
		addressedPackager(level, p(17, 1, -2), Direction.NORTH, Direction.EAST, "mixer");
		set(level, p(17, 0, -1), AllBlocks.ANDESITE_CASING.getDefaultState());
		set(level, p(17, 1, -1), AllBlocks.BASIN.getDefaultState());
		set(level, p(17, 3, -1), AllBlocks.MECHANICAL_MIXER.getDefaultState());
		set(level, p(16, 3, -1), AllBlocks.COGWHEEL.getDefaultState().setValue(CogWheelBlock.AXIS, Direction.Axis.Y));
		motor(level, p(16, 4, -1), Direction.DOWN, 64);
		// the basin pours into a chute beside it, down into an Inventory Cable Connector
		set(level, p(18, 0, -1), AllBlocks.CHUTE.getDefaultState());
		set(level, p(18, -1, -1), Content.invCableConnector.get().defaultBlockState().setValue(com.tom.storagemod.block.InventoryCableConnectorBlock.FACING, Direction.SOUTH));
		cable(level, p(18, -1, -2));
		cable(level, p(18, -1, -3));

		// --- The Frogport way: a sender packager under a Frogport, a chain conveyor, a Frogport on the machine ---
		// sender: an Inventory Cable Connector on the cable, a packager facing up out of it, a Frogport on top
		set(level, p(22, 1, -3), Content.invCableConnector.get().defaultBlockState().setValue(com.tom.storagemod.block.InventoryCableConnectorBlock.FACING, Direction.SOUTH));
		set(level, p(22, 2, -3), AllBlocks.PACKAGER.getDefaultState().setValue(PackagerBlock.FACING, Direction.UP));
		chain(level, p(22, 3, -6), p(27, 3, -6));
		motor(level, p(22, 2, -6), Direction.UP, 32);
		frogport(level, p(22, 3, -3), p(22, 3, -6), 0f, "storage");
		// the machine: a blast furnace with a packager on it and a Frogport (address "blast") on the packager
		set(level, p(27, 1, -2), Blocks.BLAST_FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.SOUTH));
		((AbstractFurnaceBlockEntity) level.getBlockEntity(p(27, 1, -2))).setItem(1, new ItemStack(Items.COAL, 64));
		set(level, p(27, 2, -2), AllBlocks.PACKAGER.getDefaultState().setValue(PackagerBlock.FACING, Direction.UP));
		frogport(level, p(27, 3, -2), p(27, 3, -6), 0f, "blast");
		set(level, p(27, 0, -2), AllBlocks.CHUTE.getDefaultState());
		set(level, p(27, -1, -2), Content.invCableConnector.get().defaultBlockState().setValue(com.tom.storagemod.block.InventoryCableConnectorBlock.FACING, Direction.SOUTH));
		cable(level, p(27, -1, -3));

		// --- Factory gauges: the recipes, in front of their stations --------------------------------------
		FactoryPanelBehaviour rawIron = panel(level, p(8, 0, 2), PanelSlot.BOTTOM_LEFT, Items.RAW_IRON, net);
		FactoryPanelBehaviour ingot = panel(level, p(8, 0, 2), PanelSlot.TOP_LEFT, Items.IRON_INGOT, net);
		FactoryPanelBehaviour cobble = panel(level, p(8, 0, 2), PanelSlot.BOTTOM_RIGHT, Items.COBBLESTONE, net);
		FactoryPanelBehaviour stone = panel(level, p(8, 0, 2), PanelSlot.TOP_RIGHT, Items.STONE, net);
		recipe(ingot, "furnace", 1, null, rawIron, 1);
		recipe(stone, "furnace", 1, null, cobble, 1);
		FactoryPanelBehaviour sand = panel(level, p(9, 0, 2), PanelSlot.BOTTOM_LEFT, Items.SAND, net);
		FactoryPanelBehaviour glass = panel(level, p(9, 0, 2), PanelSlot.TOP_LEFT, Items.GLASS, net);
		FactoryPanelBehaviour smooth = panel(level, p(9, 0, 2), PanelSlot.TOP_RIGHT, Items.SMOOTH_STONE, net);
		recipe(glass, "furnace", 1, null, sand, 1);
		recipe(smooth, "furnace", 1, null, stone, 1);

		ItemStack i = new ItemStack(Items.IRON_INGOT), e = ItemStack.EMPTY;
		FactoryPanelBehaviour bucket = panel(level, p(12, 0, 2), PanelSlot.TOP_LEFT, Items.BUCKET, net);
		FactoryPanelBehaviour nugget = panel(level, p(12, 0, 2), PanelSlot.TOP_RIGHT, Items.IRON_NUGGET, net);
		FactoryPanelBehaviour log = panel(level, p(12, 0, 2), PanelSlot.BOTTOM_LEFT, Items.OAK_LOG, net);
		FactoryPanelBehaviour planks = panel(level, p(12, 0, 2), PanelSlot.BOTTOM_RIGHT, Items.OAK_PLANKS, net);
		recipe(bucket, "crafter", 1, List.of(i, e, i, e, i, e, e, e, e), ingot, 3);
		recipe(nugget, "crafter", 9, List.of(i, e, e, e, e, e, e, e, e), ingot, 1);
		ItemStack l = new ItemStack(Items.OAK_LOG), w = new ItemStack(Items.OAK_PLANKS);
		recipe(planks, "crafter", 4, List.of(l, e, e, e, e, e, e, e, e), log, 1);
		FactoryPanelBehaviour chest = panel(level, p(13, 0, 2), PanelSlot.TOP_LEFT, Items.CHEST, net);
		FactoryPanelBehaviour table = panel(level, p(13, 0, 2), PanelSlot.TOP_RIGHT, Items.CRAFTING_TABLE, net);
		recipe(chest, "crafter", 1, List.of(w, w, w, w, e, w, w, w, w), planks, 8);
		recipe(table, "crafter", 1, List.of(w, w, e, w, w, e, e, e, e), planks, 4);

		FactoryPanelBehaviour andesite = panel(level, p(17, 0, 2), PanelSlot.BOTTOM_LEFT, Items.ANDESITE, net);
		FactoryPanelBehaviour alloy = panel(level, p(17, 0, 2), PanelSlot.TOP_LEFT, AllItems.ANDESITE_ALLOY.get(), net);
		recipe(alloy, "mixer", 1, null, andesite, 1, nugget, 1);

		FactoryPanelBehaviour rawGold = panel(level, p(27, 0, 2), PanelSlot.BOTTOM_LEFT, Items.RAW_GOLD, net);
		FactoryPanelBehaviour gold = panel(level, p(27, 0, 2), PanelSlot.TOP_LEFT, Items.GOLD_INGOT, net);
		FactoryPanelBehaviour rawCopper = panel(level, p(27, 0, 2), PanelSlot.BOTTOM_RIGHT, Items.RAW_COPPER, net);
		FactoryPanelBehaviour copper = panel(level, p(27, 0, 2), PanelSlot.TOP_RIGHT, Items.COPPER_INGOT, net);
		recipe(gold, "blast", 1, null, rawGold, 1);
		recipe(copper, "blast", 1, null, rawCopper, 1);

		labels(level, source);
		if (!standalone)
			return;
		CommandSourceStack quiet = source.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput();
		for (String c : new String[] { "gamerule doDaylightCycle false", "gamerule doWeatherCycle false", "time set noon",
			"weather clear", String.format("setworldspawn %d %d %d", ORIGIN.getX() + 3, ORIGIN.getY(), ORIGIN.getZ() + 12) })
			run(quiet, c);
		ServerPlayer player = source.getPlayer();
		if (player != null)
			kit(source, player);
	}

	// =====================================================================================================
	// Labels: floating text over each part, signs at the gauges, the guide on a lectern
	// =====================================================================================================

	static void labels(ServerLevel level, CommandSourceStack source) {
		CommandSourceStack quiet = source.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput();

		text(quiet, 2.0, 2.4, 0.9, "1. Tom's Storage",
			"The barrels hold your items. The Inventory",
			"Connector joins every inventory touching it",
			"into one storage. The Storage Terminal and",
			"Crafting Terminal show all of it. Open the",
			"Storage Terminal to order crafts.");
		text(quiet, 5.5, 3.6, -2.5, "2. The Link to Create",
			"A Stock Link placed straight on an",
			"Inventory Cable Connector puts the whole storage",
			"on a Create logistics network. No packager",
			"is needed for the link itself.");
		text(quiet, 12.0, 6.8, -2.0, "3. Way one: signs on the machines",
			"Each machine has a Packager with a sign",
			"naming its address. An order for that",
			"address goes straight from the storage into",
			"that packager, which fills the machine.",
			"No sender, chute or hopper. Results come",
			"back through an Inventory Cable Connector.");
		text(quiet, 8.5, 4.4, -1.0, "Furnace  [furnace]",
			"Packager with a sign on the",
			"furnace. A chute under it drops",
			"the results into storage.");
		text(quiet, 12.5, 5.0, 0.2, "Crafters  [crafter]",
			"A 3x3 grid joined by wrench.",
			"The packager behind puts each",
			"ingredient in its recipe slot.",
			"The result goes down into the",
			"Inventory Cable Connector below.");
		text(quiet, 17.5, 5.8, 0.2, "Mixer  [mixer]",
			"The packager fills the basin.",
			"The mixer turns andesite and",
			"an iron nugget into alloy.",
			"The basin pours it into the",
			"chute beside it, down into storage.");
		text(quiet, 24.5, 6.4, -2.5, "4. Way two: Frogports",
			"No sign has the address \"blast\", so a",
			"Packager on an Inventory Cable Connector packs",
			"the order. The Frogport on it throws the",
			"package onto the chain conveyor; the",
			"Frogport named \"blast\" catches it and",
			"drops it into the blast furnace's packager.");
		text(quiet, 14.0, 1.6, 3.6, "5. Factory Gauges: the recipes",
			"Each panel watches one item and shows how",
			"many the network has. Arrows into a panel",
			"make it a recipe: each arrow is an",
			"ingredient, its address names the station.",
			"Arrows can come from other recipes, so one",
			"order can run several stations in a row.");
		text(quiet, 6.0, 0.8, -4.2, "The Cable",
			"One Inventory Cable behind the stations",
			"joins every interface to the connector.");
		text(quiet, -1.5, 3.4, 5.0, "Tom's Creative Crafting Showcase",
			"Open the Logistics Ledger on the lectern",
			"(a copy is in your inventory): it explains",
			"every block from the start.",
			"Then open the Storage Terminal, click a",
			"dimmed item marked Craft and press Order.",
			String.format("Rebuild: /tccshowcase %d %d %d", ORIGIN.getX(), ORIGIN.getY(), ORIGIN.getZ()),
			"(the whole combined world: /tccshowcase all)");

		sign(level, p(8, 0, 3), "Furnace", "raw iron > ingot", "cobble > stone", "(right panels)");
		sign(level, p(9, 0, 3), "Furnace", "sand > glass", "stone > smooth", "stone");
		sign(level, p(12, 0, 3), "Crafters", "ingot x3 > bucket", "ingot > 9 nuggets", "log > 4 planks");
		sign(level, p(13, 0, 3), "Crafters", "8 planks > chest", "4 planks >", "crafting table");
		sign(level, p(17, 0, 3), "Mixer", "andesite +", "iron nugget >", "andesite alloy");
		sign(level, p(27, 0, 3), "Blast Furnace", "raw gold > gold", "raw copper >", "copper (Frogport)");

		set(level, p(-2, 0, 5), Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.SOUTH));
		LecternBlock.tryPlaceBook(null, level, p(-2, 0, 5), level.getBlockState(p(-2, 0, 5)), ledger());
	}

	static void text(CommandSourceStack quiet, double x, double y, double z, String title, String... lines) {
		MutableComponent c = Component.literal(title).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
		for (String line : lines)
			c.append(Component.literal("\n" + line).withStyle(s -> s.withBold(false).withColor(ChatFormatting.WHITE)));
		String json = Component.Serializer.toJson(c);
		Vec3 at = Vec3.atLowerCornerOf(ORIGIN).add(x, y, z);
		run(quiet, String.format(java.util.Locale.ROOT,
			"summon text_display %.2f %.2f %.2f {Tags:[\"%s\"],billboard:\"center\",line_width:400,see_through:0b,"
				+ "background:1342177280,transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],"
				+ "translation:[0f,0f,0f],scale:[0.75f,0.75f,0.75f]},text:%s}", at.x, at.y, at.z, TAG, StringTag.quoteAndEscape(json)));
	}

	static void sign(ServerLevel level, BlockPos pos, String... lines) {
		set(level, pos, Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, 0));
		if (level.getBlockEntity(pos) instanceof SignBlockEntity sign) {
			SignText text = new SignText().setHasGlowingText(true);
			for (int n = 0; n < Math.min(4, lines.length); n++)
				text = text.setMessage(n, Component.literal(lines[n]));
			sign.setText(text, true);
			sign.setWaxed(true);
		}
	}

	/** The Logistics Ledger (Patchouli is only a runtime dependency, so it is looked up by id). */
	@SuppressWarnings("unchecked")
	static ItemStack ledger() {
		ItemStack book = new ItemStack(BuiltInRegistries.ITEM.get(new ResourceLocation("patchouli", "guide_book")));
		book.getOrCreateTag().putString("patchouli:book", TomsCreativeCrafting.MOD_ID + ":logistics_ledger");
		return book;
	}

	static void kit(CommandSourceStack source, ServerPlayer player) {
		player.getInventory().clearContent();
		player.getInventory().add(ledger());
		give(player, AllItems.GOGGLES.get(), 1);
		give(player, AllItems.WRENCH.get(), 1);
		give(player, AllBlocks.FACTORY_GAUGE.asItem(), 8);
		give(player, AllBlocks.STOCK_LINK.asItem(), 2);
		give(player, AllBlocks.PACKAGER.asItem(), 4);
		give(player, AllItems.PACKAGE_FILTER.get(), 4);
		give(player, AllBlocks.SMART_CHUTE.asItem(), 4);
		give(player, Content.invCableConnector.get().asItem(), 4);
		give(player, Content.invCable.get().asItem(), 32);
		give(player, AllBlocks.PACKAGE_FROGPORT.asItem(), 2);
		give(player, AllBlocks.CHAIN_CONVEYOR.asItem(), 2);
		give(player, Items.CHAIN, 16);
		give(player, Items.OAK_SIGN, 8);
		player.teleportTo(source.getServer().overworld(), ORIGIN.getX() + 3.5, ORIGIN.getY(), ORIGIN.getZ() + 12.5,
			180f, 15f);
	}

	static void give(ServerPlayer player, Item item, int count) {
		player.getInventory().add(new ItemStack(item, count));
	}

	// =====================================================================================================
	// Building helpers
	// =====================================================================================================

	/** How far east (relative x) {@link #clear} reaches: the factory area is wider than the shared one. */
	static int clearTo = 22;

	static void clear(ServerLevel level, CommandSourceStack source) {
		CommandSourceStack quiet = source.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput();
		run(quiet, "kill @e[type=text_display,tag=" + TAG + "," + String.format("x=%d,y=%d,z=%d,dx=%d,dy=12,dz=15", ORIGIN.getX() + (-6), ORIGIN.getY() - 2, ORIGIN.getZ() + (-6), clearTo + 6) + "]");
		run(quiet, String.format("kill @e[type=item,x=%d,y=%d,z=%d,dx=%d,dy=12,dz=16]", ORIGIN.getX() - 6, ORIGIN.getY() - 2,
			ORIGIN.getZ() - 6, clearTo + 8));
		// remove block entities' contents first so nothing drops
		for (BlockPos pos : BlockPos.betweenClosed(p(-6, -1, -6), p(clearTo, 9, 9)))
			if (level.getBlockEntity(pos) instanceof Container c)
				c.clearContent();
		for (BlockPos pos : BlockPos.betweenClosed(p(-6, 0, -6), p(clearTo, 9, 9)))
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
		for (BlockPos pos : BlockPos.betweenClosed(p(-6, -1, -6), p(clearTo, -1, 9)))
			level.setBlock(pos, Blocks.POLISHED_ANDESITE.defaultBlockState(), 2 | 16);
		run(quiet, String.format("kill @e[type=item,x=%d,y=%d,z=%d,dx=%d,dy=12,dz=16]", ORIGIN.getX() - 6, ORIGIN.getY() - 2,
			ORIGIN.getZ() - 6, clearTo + 8));
		run(quiet, "kill @e[type=create:package," + String.format("x=%d,y=%d,z=%d,dx=%d,dy=12,dz=15", ORIGIN.getX() + (-6), ORIGIN.getY() - 2, ORIGIN.getZ() + (-6), clearTo + 6) + "]");
	}

	static void run(CommandSourceStack source, String command) {
		source.getServer().getCommands().performPrefixedCommand(source, command);
	}

	static void set(ServerLevel level, BlockPos pos, BlockState state) {
		// Tom's 1.20.1 cables keep their connections in the block state: work them out as placing by hand would
		if (state.getBlock() instanceof com.tom.storagemod.block.IInventoryCable)
			state = net.minecraft.world.level.block.Block.updateFromNeighbourShapes(state, level, pos);
		level.setBlock(pos, state, 3);
	}

	static void cable(ServerLevel level, BlockPos pos) {
		set(level, pos, Content.invCable.get().defaultBlockState());
	}

	static void barrel(ServerLevel level, BlockPos pos, ItemStack... items) {
		set(level, pos, Blocks.BARREL.defaultBlockState());
		Container c = (Container) level.getBlockEntity(pos);
		for (int n = 0; n < items.length; n++)
			c.setItem(n, items[n]);
		c.setChanged();
	}

	static void smartChute(ServerLevel level, BlockPos pos, String address) {
		set(level, pos, AllBlocks.SMART_CHUTE.getDefaultState());
		ItemStack filter = new ItemStack(AllItems.PACKAGE_FILTER.get());
		PackageItem.addAddress(filter, address);
		filter.setHoverName(Component.literal("Address: " + address));
		FilteringBehaviour f = BlockEntityBehaviour.get(level, pos, FilteringBehaviour.TYPE);
		f.setFilter(filter);
		level.getBlockEntity(pos).setChanged();
	}

	static void motor(ServerLevel level, BlockPos pos, Direction facing, int rpm) {
		set(level, pos, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, facing));
		ScrollValueBehaviour speed = BlockEntityBehaviour.get(level, pos, ScrollValueBehaviour.TYPE);
		if (speed != null)
			speed.setValue(rpm);
	}

	/** A crafter facing south (front towards the viewer) that passes items towards {@code target}. */
	private static BlockState crafter(Direction target) {
		BlockState base = AllBlocks.MECHANICAL_CRAFTER.getDefaultState()
			.setValue(MechanicalCrafterBlock.HORIZONTAL_FACING, Direction.SOUTH);
		for (Pointing pointing : Pointing.values()) {
			BlockState s = base.setValue(MechanicalCrafterBlock.POINTING, pointing);
			if (MechanicalCrafterBlock.getTargetDirection(s) == target)
				return s;
		}
		throw new IllegalStateException("no crafter pointing towards " + target);
	}

	static FactoryPanelBehaviour panel(ServerLevel level, BlockPos pos, PanelSlot slot, Item filter, UUID net) {
		if (!AllBlocks.FACTORY_GAUGE.has(level.getBlockState(pos)))
			set(level, pos, AllBlocks.FACTORY_GAUGE.getDefaultState().setValue(FactoryPanelBlock.FACE, AttachFace.FLOOR)
				.setValue(FactoryPanelBlock.FACING, Direction.NORTH));
		FactoryPanelBlockEntity be = (FactoryPanelBlockEntity) level.getBlockEntity(pos);
		be.addPanel(slot, net);
		FactoryPanelBehaviour b = be.panels.get(slot);
		b.setFilter(new ItemStack(filter));
		return b;
	}

	/** Makes {@code target} a recipe: sources come in pairs of (panel, amount per batch). */
	static void recipe(FactoryPanelBehaviour target, String address, int output, List<ItemStack> arrangement,
		Object... sources) {
		for (int n = 0; n < sources.length; n += 2) {
			FactoryPanelBehaviour source = (FactoryPanelBehaviour) sources[n];
			int amount = (Integer) sources[n + 1];
			FactoryPanelPosition from = source.getPanelPosition();
			target.targetedBy.put(from, new FactoryPanelConnection(from, amount));
			source.targeting.add(target.getPanelPosition());
			source.blockEntity.notifyUpdate();
		}
		target.recipeAddress = address;
		target.recipeOutput = output;
		if (arrangement != null)
			target.activeCraftingArrangement = new ArrayList<>(arrangement.stream().map(ItemStack::copy).toList());
		target.blockEntity.notifyUpdate();
	}
}
