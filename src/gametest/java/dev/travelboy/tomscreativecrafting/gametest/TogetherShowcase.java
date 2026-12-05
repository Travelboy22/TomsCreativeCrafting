package dev.travelboy.tomscreativecrafting.gametest;

import static dev.travelboy.tomscreativecrafting.gametest.ShowcaseCommand.barrel;
import static dev.travelboy.tomscreativecrafting.gametest.ShowcaseCommand.cable;
import static dev.travelboy.tomscreativecrafting.gametest.ShowcaseCommand.clear;
import static dev.travelboy.tomscreativecrafting.gametest.ShowcaseCommand.p;
import static dev.travelboy.tomscreativecrafting.gametest.ShowcaseCommand.panel;
import static dev.travelboy.tomscreativecrafting.gametest.ShowcaseCommand.recipe;
import static dev.travelboy.tomscreativecrafting.gametest.ShowcaseCommand.run;
import static dev.travelboy.tomscreativecrafting.gametest.ShowcaseCommand.set;
import static dev.travelboy.tomscreativecrafting.gametest.ShowcaseCommand.sign;
import static dev.travelboy.tomscreativecrafting.gametest.ShowcaseCommand.smartChute;
import static dev.travelboy.tomscreativecrafting.gametest.ShowcaseCommand.text;

import java.util.UUID;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock.PanelSlot;
import com.simibubi.create.content.logistics.packager.PackagerBlock;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlock;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import com.tom.storagemod.Content;
import com.tom.storagemod.block.AbstractStorageTerminalBlock;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Dev-only {@code /tccshowcase together}: one Tom's storage shared by a Create factory gauge station (a furnace fed
 * by packages) and Tom's Applicable Energies Pattern Providers (a furnace and a crafting table). Needs that mod.
 * Chains run both ways: a bucket (provider crafting table) needs iron ingots made by the gauge, and smooth stone
 * (gauge) needs stone made by the provider furnace.
 */
public final class TogetherShowcase {
	private TogetherShowcase() {}

	private static final ResourceLocation PROVIDER = ResourceLocation.fromNamespaceAndPath("tomsapplicableenergies", "pattern_provider");

	public static boolean available() {
		return BuiltInRegistries.BLOCK.containsKey(PROVIDER);
	}

	public static void build(CommandSourceStack source, BlockPos origin, boolean standalone) {
		ServerLevel level = source.getServer().overworld();
		ShowcaseCommand.ORIGIN = origin;
		clear(level, source);
		UUID net = UUID.randomUUID();

		// --- shared Tom's storage -------------------------------------------------------------------------
		set(level, p(2, 0, -1), Content.connector.get().defaultBlockState());
		barrel(level, p(1, 0, -1), new ItemStack(Items.RAW_IRON, 16), new ItemStack(Items.COBBLESTONE, 16));
		barrel(level, p(2, 1, -1), new ItemStack(Items.COAL, 8));
		set(level, p(2, 0, 0), Content.terminal.get().defaultBlockState().setValue(AbstractStorageTerminalBlock.FACING, Direction.NORTH));

		// --- Create side: interface, packager, stock link, package line to a furnace -------------------------
		cable(level, p(3, 0, -1));
		cable(level, p(4, 0, -1));
		for (int y = 1; y <= 5; y++)
			cable(level, p(4, y, -1));
		set(level, p(5, 5, -1), Content.invInterface.get().defaultBlockState());
		set(level, p(6, 5, -1), AllBlocks.PACKAGER.getDefaultState().setValue(PackagerBlock.FACING, Direction.EAST));
		set(level, p(6, 6, -1), AllBlocks.STOCK_LINK.getDefaultState().setValue(PackagerLinkBlock.FACE, AttachFace.FLOOR)
			.setValue(PackagerLinkBlock.FACING, Direction.SOUTH));
		((PackagerLinkBlockEntity) level.getBlockEntity(p(6, 6, -1))).behaviour.freqId = net;
		for (int x = 6; x <= 7; x++)
			set(level, p(x, 4, -1), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
		set(level, p(8, 4, -1), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
		set(level, p(9, 4, -1), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		set(level, p(9, 3, -1), Blocks.BARREL.defaultBlockState());
		smartChute(level, p(8, 3, -1), "furnace");
		set(level, p(8, 2, -1), AllBlocks.PACKAGER.getDefaultState().setValue(PackagerBlock.FACING, Direction.UP));
		set(level, p(8, 1, -1), Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.SOUTH));
		((AbstractFurnaceBlockEntity) level.getBlockEntity(p(8, 1, -1))).setItem(1, new ItemStack(Items.COAL, 64));
		set(level, p(8, 0, -1), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		set(level, p(8, -1, -1), Content.invInterface.get().defaultBlockState());
		// the floor cable: return line for the furnace, and the way to the Pattern Providers
		cable(level, p(2, -1, -1));
		for (int x = 2; x <= 16; x++)
			cable(level, p(x, -1, -2));

		// gauges: raw iron -> iron ingot at the furnace; stone -> smooth stone (stone comes from a provider)
		FactoryPanelBehaviour rawIron = panel(level, p(8, 0, 2), PanelSlot.BOTTOM_LEFT, Items.RAW_IRON, net);
		FactoryPanelBehaviour ingot = panel(level, p(8, 0, 2), PanelSlot.TOP_LEFT, Items.IRON_INGOT, net);
		FactoryPanelBehaviour stone = panel(level, p(8, 0, 2), PanelSlot.BOTTOM_RIGHT, Items.STONE, net);
		FactoryPanelBehaviour smooth = panel(level, p(8, 0, 2), PanelSlot.TOP_RIGHT, Items.SMOOTH_STONE, net);
		recipe(ingot, "furnace", 1, null, rawIron, 1);
		recipe(smooth, "furnace", 1, null, stone, 1);

		// --- Pattern Provider side: a furnace and a crafting table on the floor cable -------------------------
		set(level, p(12, 0, -2), Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.SOUTH));
		((AbstractFurnaceBlockEntity) level.getBlockEntity(p(12, 0, -2))).setItem(1, new ItemStack(Items.COAL, 64));
		cable(level, p(13, 0, -2));
		cable(level, p(13, 1, -2));
		provider(level, p(12, 1, -2), Direction.DOWN, patterns(level.registryAccess(),
			processing(0, Items.COBBLESTONE, Items.STONE)));
		set(level, p(15, 0, -2), Blocks.CRAFTING_TABLE.defaultBlockState());
		cable(level, p(16, 0, -2));
		cable(level, p(16, 1, -2));
		Item I = Items.IRON_INGOT;
		provider(level, p(15, 1, -2), Direction.DOWN, patterns(level.registryAccess(),
			crafting(0, new Item[] { I, null, I, null, I, null, null, null, null }, Items.BUCKET, 1),
			crafting(1, new Item[] { I, null, null, null, null, null, null, null, null }, Items.IRON_NUGGET, 9)));

		// --- labels -------------------------------------------------------------------------------------------
		CommandSourceStack quiet = source.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput();
		text(quiet, 2.0, 2.4, 0.9, "One Storage, Both Mods",
			"This terminal lists everything both mods can",
			"make: Create factory gauges (left) and",
			"Pattern Providers (right). One order screen,",
			"one orders list.");
		text(quiet, 7.0, 7.6, -0.5, "Create Factory Gauge",
			"Raw iron to iron ingot, and stone to smooth",
			"stone: packages ride the hoppers to the furnace,",
			"results come back through the floor interface.");
		text(quiet, 14.0, 3.6, -1.5, "Pattern Providers",
			"Left: furnace, cobblestone to stone.",
			"Right: crafting table, buckets and nuggets.",
			"Both sit on the floor cable from the storage.");
		text(quiet, 8.5, 1.8, 3.6, "Chains Across Both Mods",
			"Order a Bucket: the gauge smelts iron ingots,",
			"then the provider crafts the bucket.",
			"Order Smooth Stone: the provider makes stone,",
			"then the gauge's furnace smooths it.");
		sign(level, p(8, 0, 3), "Gauges", "raw iron > ingot", "stone > smooth", "stone");

		if (!standalone)
			return;
		for (String c : new String[] { "gamerule doDaylightCycle false", "gamerule doWeatherCycle false", "time set noon",
			"weather clear", String.format("setworldspawn %d %d %d", origin.getX() + 6, origin.getY(), origin.getZ() + 10) })
			run(quiet, c);
		ServerPlayer player = source.getPlayer();
		if (player != null) {
			ShowcaseCommand.kit(source, player);
			player.getInventory().add(handbook());
			player.getInventory().add(new ItemStack(BuiltInRegistries.ITEM.get(PROVIDER), 4));
			player.teleportTo(level, origin.getX() + 6.5, origin.getY(), origin.getZ() + 10.5, 180f, 10f);
		}
	}

	// ----------------------------------------------------------------------------------------------- providers

	private static void provider(ServerLevel level, BlockPos pos, Direction facing, CompoundTag patterns) {
		Block block = BuiltInRegistries.BLOCK.get(PROVIDER);
		set(level, pos, block.defaultBlockState().setValue(BlockStateProperties.FACING, facing));
		BlockEntity be = level.getBlockEntity(pos);
		CompoundTag tag = be.saveWithoutMetadata(level.registryAccess());
		tag.put("TccPatterns", patterns);
		be.loadWithComponents(tag, level.registryAccess());
		be.setChanged();
		BlockState state = level.getBlockState(pos);
		level.sendBlockUpdated(pos, state, state, 3);
	}

	/** The provider's saved pattern data (its format: see Tom's Applicable Energies' Pattern). */
	private static CompoundTag patterns(HolderLookup.Provider reg, CompoundTag... list) {
		CompoundTag t = new CompoundTag();
		ListTag l = new ListTag();
		for (CompoundTag p : list)
			l.add(p);
		t.put("Patterns", l);
		t.putBoolean("Pull", true);
		t.putBoolean("Blocking", false);
		return t;
	}

	private static CompoundTag cell(int slot, Item item, int amount) {
		CompoundTag e = new CompoundTag();
		e.putInt("Slot", slot);
		e.putInt("Amount", amount);
		CompoundTag it = new CompoundTag();
		it.putString("id", BuiltInRegistries.ITEM.getKey(item).toString());
		it.putInt("count", 1);
		e.put("Item", it);
		return e;
	}

	private static CompoundTag processing(int index, Item in, Item out) {
		CompoundTag p = new CompoundTag();
		p.putInt("Index", index);
		p.putString("Mode", "PROCESSING");
		ListTag i = new ListTag();
		i.add(cell(0, in, 1));
		ListTag o = new ListTag();
		o.add(cell(0, out, 1));
		p.put("In", i);
		p.put("Out", o);
		return p;
	}

	private static CompoundTag crafting(int index, Item[] grid, Item out, int count) {
		CompoundTag p = new CompoundTag();
		p.putInt("Index", index);
		p.putString("Mode", "CRAFTING");
		ListTag i = new ListTag();
		for (int n = 0; n < 9; n++)
			if (grid[n] != null)
				i.add(cell(n, grid[n], 1));
		ListTag o = new ListTag();
		o.add(cell(0, out, count));
		p.put("In", i);
		p.put("Out", o);
		return p;
	}

	@SuppressWarnings("unchecked")
	private static ItemStack handbook() {
		ItemStack book = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("patchouli", "guide_book")));
		var type = (net.minecraft.core.component.DataComponentType<ResourceLocation>) BuiltInRegistries.DATA_COMPONENT_TYPE
			.get(ResourceLocation.fromNamespaceAndPath("patchouli", "book"));
		if (type != null)
			book.set(type, ResourceLocation.fromNamespaceAndPath("tomsapplicableenergies", "pattern_handbook"));
		return book;
	}
}
