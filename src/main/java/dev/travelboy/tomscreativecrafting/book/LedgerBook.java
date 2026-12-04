package dev.travelboy.tomscreativecrafting.book;

import dev.travelboy.tomscreativecrafting.TomsCreativeCrafting;

import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registrations for the Logistics Ledger, the mod's Patchouli guide book: its recipe type and advancement criterion. */
public final class LedgerBook {
	private LedgerBook() {}

	public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER,
		TomsCreativeCrafting.MOD_ID);
	public static final DeferredRegister<CriterionTrigger<?>> TRIGGERS = DeferredRegister.create(Registries.TRIGGER_TYPE,
		TomsCreativeCrafting.MOD_ID);

	/** The Patchouli book id (data/tomscreativecrafting/patchouli_books/logistics_ledger). */
	public static final String BOOK_ID = TomsCreativeCrafting.MOD_ID + ":logistics_ledger";
	public static final DeferredHolder<RecipeSerializer<?>, KeepCatalystRecipe.Serializer> KEEP_CATALYST_SERIALIZER =
		SERIALIZERS.register("crafting_shapeless_keep_catalyst", KeepCatalystRecipe.Serializer::new);
	public static final DeferredHolder<CriterionTrigger<?>, LogisticsTrigger> TRIGGER = TRIGGERS.register("logistics",
		LogisticsTrigger::new);

	public static void register(IEventBus modBus) {
		SERIALIZERS.register(modBus);
		TRIGGERS.register(modBus);
	}
}
