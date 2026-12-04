package dev.travelboy.tomscreativecrafting.client.ponder;

import dev.travelboy.tomscreativecrafting.TomsCreativeCrafting;

import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

/**
 * Ponder scenes (hold W over an item). This mod adds no blocks, so the scenes sit on the Tom's Simple Storage
 * blocks it works through and on Create's factory gauge.
 */
public class TccPonderPlugin implements PonderPlugin {
	public static final ResourceLocation TAG = ResourceLocation.fromNamespaceAndPath(TomsCreativeCrafting.MOD_ID, "toms_creative_crafting");

	static final ResourceLocation INVENTORY_INTERFACE = toms("inventory_interface");
	static final ResourceLocation INVENTORY_CONNECTOR = toms("inventory_connector");
	static final ResourceLocation STORAGE_TERMINAL = toms("storage_terminal");
	static final ResourceLocation CRAFTING_TERMINAL = toms("crafting_terminal");
	static final ResourceLocation PACKAGER = create("packager");
	static final ResourceLocation STOCK_LINK = create("stock_link");
	static final ResourceLocation FACTORY_GAUGE = create("factory_gauge");

	@Override
	public String getModId() {
		return TomsCreativeCrafting.MOD_ID;
	}

	@Override
	public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
		helper.forComponents(INVENTORY_INTERFACE, INVENTORY_CONNECTOR)
			.addStoryBoard("storage_link", TccPonderScenes::storageLink, TAG);
		helper.forComponents(STORAGE_TERMINAL, CRAFTING_TERMINAL, FACTORY_GAUGE)
			.addStoryBoard("ordering", TccPonderScenes::ordering, TAG);
	}

	@Override
	public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
		helper.registerTag(TAG)
			.addToIndex()
			.item(BuiltInRegistries.ITEM.get(STORAGE_TERMINAL), true, false)
			.title("Tom's Creative Crafting")
			.description("Linking Tom's Simple Storage to Create's factory gauges and ordering crafts from a terminal")
			.register();
		helper.addToTag(TAG)
			.add(INVENTORY_INTERFACE)
			.add(INVENTORY_CONNECTOR)
			.add(STORAGE_TERMINAL)
			.add(CRAFTING_TERMINAL)
			.add(PACKAGER)
			.add(STOCK_LINK)
			.add(FACTORY_GAUGE);
	}

	private static ResourceLocation toms(String path) {
		return ResourceLocation.fromNamespaceAndPath("toms_storage", path);
	}

	private static ResourceLocation create(String path) {
		return ResourceLocation.fromNamespaceAndPath("create", path);
	}
}
