package dev.travelboy.tomscreativecrafting.compat.kubejs;

import dev.latvian.mods.kubejs.KubeJSPlugin;
import dev.latvian.mods.kubejs.item.InputItem;
import dev.latvian.mods.kubejs.item.OutputItem;
import dev.latvian.mods.kubejs.recipe.RecipeKey;
import dev.latvian.mods.kubejs.recipe.component.ItemComponents;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchema;
import dev.latvian.mods.kubejs.recipe.schema.RegisterRecipeSchemasEvent;
import dev.latvian.mods.kubejs.script.BindingsEvent;
import dev.travelboy.tomscreativecrafting.TomsCreativeCrafting;

/**
 * KubeJS plugin (listed in {@code kubejs.plugins.txt}, so KubeJS only loads it when it is installed): the
 * {@code TCCEvents} events, the {@code TCC} binding and a recipe schema for the guide book recipe type:
 * <pre>
 * ServerEvents.recipes(event => {
 *   event.recipes.tomscreativecrafting.crafting_shapeless_keep_catalyst(
 *     Item.of('patchouli:guide_book', '{"patchouli:book":"tomscreativecrafting:logistics_ledger"}'),
 *     ['minecraft:book', 'create:stock_link'], 'create:stock_link')
 * })
 * </pre>
 */
public class TccKubePlugin extends KubeJSPlugin {
	static final RecipeKey<OutputItem> RESULT = ItemComponents.OUTPUT.key("result");
	static final RecipeKey<InputItem[]> INGREDIENTS = ItemComponents.UNWRAPPED_INPUT_ARRAY.key("ingredients");
	static final RecipeKey<InputItem> CATALYST = ItemComponents.INPUT.key("catalyst");

	@Override
	public void registerEvents() {
		TccKubeEvents.GROUP.register();
	}

	@Override
	public void registerBindings(BindingsEvent event) {
		event.add("TCC", TccKubeBinding.class);
	}

	@Override
	public void registerRecipeSchemas(RegisterRecipeSchemasEvent event) {
		event.namespace(TomsCreativeCrafting.MOD_ID).register("crafting_shapeless_keep_catalyst", new RecipeSchema(RESULT, INGREDIENTS, CATALYST));
	}
}
