package dev.travelboy.tomscreativecrafting.gametest;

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

import dev.travelboy.tomscreativecrafting.TomsCreativeCrafting;

import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Dev-only {@code /tccdemo}: builds a small working factory at the player's feet. Tom's storage (chest, connector,
 * terminal) → cables → Inventory Cable Connector ← Packager + Stock Link. The packager's packages drop through a hopper
 * into a second packager that unpacks into a furnace; the furnace output goes by hopper into a second Inventory
 * Cable Connector, back into Tom's storage. Gauges: raw iron → iron ingot, cobblestone → stone, stone → smooth stone.
 * The gauge setup stands in for configuring them by hand in Create's gauge screen.
 */
@Mod.EventBusSubscriber(modid = TomsCreativeCrafting.MOD_ID)
public final class DemoCommand {
	private DemoCommand() {}

	@SubscribeEvent
	public static void register(RegisterCommandsEvent event) {
		event.getDispatcher().register(Commands.literal("tccdemo").requires(s -> s.hasPermission(2)).executes(ctx -> {
			ServerLevel level = ctx.getSource().getLevel();
			BlockPos o = BlockPos.containing(ctx.getSource().getPosition()).offset(2, 0, 0);
			build(level, o);
			return 1;
		}));
	}

	public static void build(ServerLevel level, BlockPos o) {
		UUID net = UUID.randomUUID();
		BlockPos chest = o, connector = o.offset(1, 0, 0), terminal = o.offset(1, 0, 1);
		set(level, chest, Blocks.CHEST.defaultBlockState());
		set(level, connector, Content.connector.get().defaultBlockState());
		set(level, terminal, Content.terminal.get().defaultBlockState().setValue(AbstractStorageTerminalBlock.FACING, Direction.NORTH));
		for (BlockPos c : new BlockPos[] { o.offset(2, 0, 0), o.offset(3, 0, 0), o.offset(4, 0, 0), o.offset(4, 1, 0), o.offset(4, -1, 0) })
			set(level, c, Content.invCable.get().defaultBlockState());
		// cable connectors facing away (into air) expose the whole storage network, like 1.21's Inventory Interface
		set(level, o.offset(4, 2, 0), Content.invCableConnector.get().defaultBlockState().setValue(InventoryCableConnectorBlock.FACING, Direction.NORTH));
		set(level, o.offset(5, 2, 0), AllBlocks.PACKAGER.getDefaultState().setValue(PackagerBlock.FACING, Direction.EAST));
		set(level, o.offset(5, 3, 0), AllBlocks.STOCK_LINK.getDefaultState().setValue(PackagerLinkBlock.FACE, AttachFace.FLOOR)
			.setValue(PackagerLinkBlock.FACING, Direction.NORTH));
		((PackagerLinkBlockEntity) level.getBlockEntity(o.offset(5, 3, 0))).behaviour.freqId = net;
		set(level, o.offset(5, 1, 0), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
		set(level, o.offset(6, 1, 0), AllBlocks.PACKAGER.getDefaultState().setValue(PackagerBlock.FACING, Direction.UP));
		set(level, o.offset(6, 0, 0), Blocks.FURNACE.defaultBlockState());
		((AbstractFurnaceBlockEntity) level.getBlockEntity(o.offset(6, 0, 0))).setItem(1, new ItemStack(Items.COAL, 64));
		set(level, o.offset(6, -1, 0), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.WEST));
		set(level, o.offset(5, -1, 0), Content.invCableConnector.get().defaultBlockState().setValue(InventoryCableConnectorBlock.FACING, Direction.NORTH));
		for (BlockPos p : new BlockPos[] { connector, terminal, o.offset(2, 0, 0), o.offset(3, 0, 0), o.offset(4, 0, 0), o.offset(4, 1, 0),
			o.offset(4, -1, 0), o.offset(4, 2, 0), o.offset(5, -1, 0) })
			set(level, p, Block.updateFromNeighbourShapes(level.getBlockState(p), level, p));

		Container c = (Container) level.getBlockEntity(chest);
		c.setItem(0, new ItemStack(Items.RAW_IRON, 32));
		c.setItem(1, new ItemStack(Items.COBBLESTONE, 32));
		c.setItem(2, new ItemStack(Items.IRON_INGOT, 3));
		c.setChanged();

		BlockPos g1 = o.offset(9, 0, 0), g2 = o.offset(9, 0, 2);
		FactoryPanelBehaviour raw = panel(level, g1, PanelSlot.BOTTOM_LEFT, Items.RAW_IRON, net);
		FactoryPanelBehaviour ingot = panel(level, g1, PanelSlot.TOP_LEFT, Items.IRON_INGOT, net);
		recipe(ingot, raw, 1);
		FactoryPanelBehaviour cobble = panel(level, g2, PanelSlot.BOTTOM_LEFT, Items.COBBLESTONE, net);
		FactoryPanelBehaviour stone = panel(level, g2, PanelSlot.TOP_LEFT, Items.STONE, net);
		FactoryPanelBehaviour smooth = panel(level, g2, PanelSlot.TOP_RIGHT, Items.SMOOTH_STONE, net);
		recipe(stone, cobble, 1);
		recipe(smooth, stone, 1);
	}

	private static void set(ServerLevel level, BlockPos pos, BlockState state) {
		level.setBlock(pos, state, 3);
	}

	private static FactoryPanelBehaviour panel(ServerLevel level, BlockPos pos, PanelSlot slot, Item filter, UUID net) {
		if (!AllBlocks.FACTORY_GAUGE.has(level.getBlockState(pos)))
			set(level, pos, AllBlocks.FACTORY_GAUGE.getDefaultState().setValue(FactoryPanelBlock.FACE, AttachFace.FLOOR)
				.setValue(FactoryPanelBlock.FACING, Direction.NORTH));
		FactoryPanelBlockEntity be = (FactoryPanelBlockEntity) level.getBlockEntity(pos);
		be.addPanel(slot, net);
		FactoryPanelBehaviour b = be.panels.get(slot);
		b.setFilter(new ItemStack(filter));
		return b;
	}

	private static void recipe(FactoryPanelBehaviour target, FactoryPanelBehaviour source, int amount) {
		FactoryPanelPosition from = source.getPanelPosition();
		target.targetedBy.put(from, new FactoryPanelConnection(from, amount));
		source.targeting.add(target.getPanelPosition());
		target.recipeAddress = "furnace";
		target.recipeOutput = 1;
		target.blockEntity.notifyUpdate();
		source.blockEntity.notifyUpdate();
	}
}
