package dev.travelboy.tomscreativecrafting.client.ponder;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock.PanelSlot;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelPosition;
import com.simibubi.create.content.logistics.packager.PackagerBlock;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import com.simibubi.create.infrastructure.ponder.scenes.highLogistics.PonderHilo;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** The scenes; their text is in the lang file under tomscreativecrafting.ponder.*. */
public final class TccPonderScenes {
	private static final UUID NETWORK = UUID.fromString("7cc0f0de-7cc0-4f0d-9a6e-7cc0f0de0001");

	private TccPonderScenes() {}

	/** Tom's storage, Inventory Cable Connector, Packager and Stock Link: the storage joins a Create network. */
	public static void storageLink(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("storage_link", "Linking Tom's Storage to a Create Network");
		scene.configureBasePlate(0, 0, 7);
		scene.showBasePlate();

		BlockPos chest = util.grid().at(1, 1, 3);
		BlockPos terminal = util.grid().at(2, 1, 2);
		BlockPos connector = util.grid().at(5, 1, 3);
		BlockPos packager = util.grid().at(5, 1, 2);
		BlockPos link = util.grid().at(5, 2, 2);
		BlockPos gauge = util.grid().at(2, 1, 1);
		Selection storage = util.select().fromTo(1, 1, 3, 4, 1, 3).add(util.select().position(terminal));

		setupGauge(builder, gauge, PanelSlot.BOTTOM_LEFT, new ItemStack(Items.COBBLESTONE));
		setupGauge(builder, gauge, PanelSlot.TOP_LEFT, new ItemStack(Items.STONE));
		connect(builder, gauge, PanelSlot.BOTTOM_LEFT, gauge, PanelSlot.TOP_LEFT);

		scene.idle(10);
		scene.world().showSection(storage, Direction.DOWN);
		scene.idle(20);
		scene.overlay().showText(70)
			.text("Start with a Tom's Simple Storage network: storage, an Inventory Connector and a terminal")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().topOf(chest));
		scene.idle(80);

		scene.world().showSection(util.select().position(connector), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(80)
			.text("An Inventory Cable Connector on the cables, facing up, gives other blocks access to everything in the storage")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().blockSurface(connector, Direction.WEST));
		scene.idle(90);

		scene.world().showSection(util.select().position(packager), Direction.SOUTH);
		scene.idle(15);
		scene.overlay().showText(70)
			.text("Place a Create Packager against the side of the connector, facing away from it")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().blockSurface(packager, Direction.WEST));
		scene.idle(80);

		scene.world().showSection(util.select().position(link), Direction.DOWN);
		scene.idle(10);
		scene.world().cycleBlockProperty(packager, PackagerBlock.LINKED);
		scene.effects().indicateSuccess(packager);
		scene.overlay().showText(70)
			.text("Then put a Stock Link on the packager")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().topOf(link));
		scene.idle(80);
		scene.overlay().showOutline(PonderPalette.BLUE, link, util.select().fromTo(1, 1, 3, 5, 1, 3).add(util.select().position(terminal)), 90);
		scene.overlay().showText(90)
			.text("The whole Tom's storage is now part of that Create logistics network")
			.colored(PonderPalette.BLUE)
			.placeNearTarget()
			.pointAt(util.vector().topOf(terminal));
		scene.idle(100);

		scene.world().showSection(util.select().position(gauge), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(90)
			.text("Factory gauges on the same network can now take their ingredients straight from it")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().topOf(gauge));
		scene.idle(30);
		PonderHilo.linkEffect(scene, link);
		PonderHilo.packagerCreate(scene, packager, box(Items.COBBLESTONE));
		scene.idle(70);
		PonderHilo.packagerClear(scene, packager);
		scene.idle(10);

		PonderHilo.packagerUnpack(scene, packager, box(Items.STONE));
		scene.overlay().showText(100)
			.text("Send finished products back to this packager, so they are unpacked into Tom's storage")
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.placeNearTarget()
			.pointAt(util.vector().blockSurface(packager, Direction.NORTH));
		scene.idle(110);
	}

	/** Ordering from the terminal: the gauge crafts the item from Tom's storage and the result comes back. */
	public static void ordering(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("ordering", "Ordering Crafts from a Tom's Terminal");
		scene.configureBasePlate(0, 0, 9);
		scene.scaleSceneView(0.9f);
		scene.showBasePlate();

		BlockPos terminal = util.grid().at(2, 1, 4);
		BlockPos packager = util.grid().at(5, 1, 4);
		BlockPos link = util.grid().at(5, 2, 4);
		BlockPos gauge = util.grid().at(2, 1, 2);
		BlockPos furnace = util.grid().at(7, 1, 2);
		BlockPos machinePackager = util.grid().at(7, 2, 2);

		setupGauge(builder, gauge, PanelSlot.BOTTOM_LEFT, new ItemStack(Items.COBBLESTONE));
		setupGauge(builder, gauge, PanelSlot.TOP_LEFT, new ItemStack(Items.STONE));
		setupGauge(builder, gauge, PanelSlot.TOP_RIGHT, new ItemStack(Items.SMOOTH_STONE));
		connect(builder, gauge, PanelSlot.BOTTOM_LEFT, gauge, PanelSlot.TOP_LEFT);
		connect(builder, gauge, PanelSlot.TOP_LEFT, gauge, PanelSlot.TOP_RIGHT);
		scene.world().cycleBlockProperty(packager, PackagerBlock.LINKED);

		scene.idle(10);
		scene.world().showSection(util.select().fromTo(1, 1, 5, 5, 1, 5).add(util.select().position(terminal)), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().fromTo(5, 1, 4, 5, 2, 4), Direction.SOUTH);
		scene.idle(20);
		scene.overlay().showText(90)
			.text("This Tom's storage is linked to a Create network through a packager with a Stock Link")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().topOf(link));
		scene.idle(100);

		scene.world().showSection(util.select().position(gauge), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().fromTo(7, 1, 2, 7, 2, 2), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(90)
			.text("A factory gauge on that network smelts cobblestone into stone, and stone into smooth stone")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().topOf(gauge));
		scene.idle(100);

		Vec3 screen = util.vector().blockSurface(terminal, Direction.NORTH).add(0, 0, 0.6);
		scene.overlay().showControls(screen, Pointing.DOWN, 60).rightClick();
		scene.idle(10);
		scene.overlay().showText(100)
			.text("Open the terminal: everything the network's gauges can make is listed, marked Craft when you have none")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(screen);
		scene.idle(110);
		scene.overlay().showControls(screen, Pointing.DOWN, 60).withItem(new ItemStack(Items.SMOOTH_STONE));
		scene.idle(10);
		scene.overlay().showText(100)
			.text("Click an item, choose an amount and confirm. The order screen first lists what is crafted and what is taken from storage")
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.placeNearTarget()
			.pointAt(screen);
		scene.idle(110);

		withPanel(builder, gauge, PanelSlot.TOP_LEFT, pb -> pb.bulb.setValue(1));
		PonderHilo.linkEffect(scene, link);
		PonderHilo.packagerCreate(scene, packager, box(Items.COBBLESTONE));
		scene.idle(10);
		scene.overlay().showText(90)
			.text("The gauge requests its ingredients, and they leave Tom's storage in a package")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().blockSurface(packager, Direction.NORTH));
		scene.idle(60);
		PonderHilo.packagerClear(scene, packager);
		scene.idle(40);

		scene.overlay().showLine(PonderPalette.BLUE, util.vector().topOf(packager), util.vector().topOf(machinePackager), 30);
		scene.idle(30);
		PonderHilo.packagerUnpack(scene, machinePackager, box(Items.COBBLESTONE));
		scene.idle(10);
		scene.world().cycleBlockProperty(furnace, BlockStateProperties.LIT);
		scene.overlay().showText(90)
			.text("The package travels to the gauge's address, where the machine processes it")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().blockSurface(furnace, Direction.WEST));
		scene.idle(100);
		scene.world().cycleBlockProperty(furnace, BlockStateProperties.LIT);

		PonderHilo.packagerCreate(scene, machinePackager, box(Items.STONE));
		scene.idle(40);
		PonderHilo.packagerClear(scene, machinePackager);
		scene.overlay().showLine(PonderPalette.GREEN, util.vector().topOf(machinePackager), util.vector().topOf(packager), 30);
		scene.idle(30);
		PonderHilo.packagerUnpack(scene, packager, box(Items.STONE));
		scene.overlay().showText(90)
			.text("The products come back to the packager on Tom's storage and are unpacked into it")
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.placeNearTarget()
			.pointAt(util.vector().blockSurface(packager, Direction.NORTH));
		scene.idle(100);

		withPanel(builder, gauge, PanelSlot.TOP_RIGHT, pb -> pb.bulb.setValue(1));
		scene.overlay().showText(100)
			.text("If an ingredient runs short and another gauge can make it, that gauge crafts it first")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().topOf(gauge));
		scene.idle(110);

		scene.overlay().showControls(screen, Pointing.DOWN, 80).withItem(AllBlocks.FACTORY_GAUGE.asStack());
		scene.idle(10);
		scene.overlay().showText(100)
			.text("The factory gauge button beside the terminal opens the Orders list, with the progress and status of every order")
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.placeNearTarget()
			.pointAt(screen);
		scene.idle(110);
	}

	private static ItemStack box(net.minecraft.world.item.Item item) {
		return PackageItem.containing(List.of(new ItemStack(item)));
	}

	private static void setupGauge(SceneBuilder builder, BlockPos gauge, PanelSlot slot, ItemStack filter) {
		builder.world().modifyBlockEntity(gauge, FactoryPanelBlockEntity.class, be -> {
			be.addPanel(slot, NETWORK);
			FactoryPanelBehaviour pb = be.panels.get(slot);
			if (pb != null)
				pb.setFilter(filter);
		});
	}

	private static void connect(SceneBuilder builder, BlockPos from, PanelSlot fromSlot, BlockPos to, PanelSlot toSlot) {
		withPanel(builder, to, toSlot, pb -> pb.addConnection(new FactoryPanelPosition(from, fromSlot)));
	}

	private static void withPanel(SceneBuilder builder, BlockPos gauge, PanelSlot slot, Consumer<FactoryPanelBehaviour> call) {
		builder.world().modifyBlockEntity(gauge, FactoryPanelBlockEntity.class, be -> {
			FactoryPanelBehaviour pb = be.panels.get(slot);
			if (pb != null)
				call.accept(pb);
		});
	}
}
