package dev.travelboy.tomscreativecrafting.compat.kubejs;

import java.util.List;

import dev.latvian.mods.kubejs.event.EventGroupRegistry;
import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.recipe.RecipeKey;
import dev.latvian.mods.kubejs.recipe.component.IngredientComponent;
import dev.latvian.mods.kubejs.recipe.component.ItemStackComponent;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchema;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchemaRegistry;
import dev.latvian.mods.kubejs.script.BindingRegistry;
import dev.travelboy.tomscreativecrafting.TomsCreativeCrafting;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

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
public class TccKubePlugin implements KubeJSPlugin {
	static final RecipeKey<ItemStack> RESULT = ItemStackComponent.ITEM_STACK.outputKey("result");
	static final RecipeKey<List<Ingredient>> INGREDIENTS = IngredientComponent.INGREDIENT.instance().asList().inputKey("ingredients");
	static final RecipeKey<Ingredient> CATALYST = IngredientComponent.INGREDIENT.inputKey("catalyst");

	@Override
	public void registerEvents(EventGroupRegistry registry) {
		registry.register(TccKubeEvents.GROUP);
	}

	@Override
	public void registerBindings(BindingRegistry bindings) {
		bindings.add("TCC", TccKubeBinding.class);
	}

	@Override
	public void registerRecipeSchemas(RecipeSchemaRegistry registry) {
		registry.register(ResourceLocation.fromNamespaceAndPath(TomsCreativeCrafting.MOD_ID, "crafting_shapeless_keep_catalyst"),
			new RecipeSchema(RESULT, INGREDIENTS, CATALYST));
	}
}
