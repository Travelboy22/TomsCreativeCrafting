package dev.travelboy.tomscreativecrafting.book;

import dev.travelboy.tomscreativecrafting.TomsCreativeCrafting;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Registrations for the Logistics Ledger, the mod's Patchouli guide book: its recipe type and advancement criterion. */
public final class LedgerBook {
	private LedgerBook() {}

	public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS,
		TomsCreativeCrafting.MOD_ID);

	/** The Patchouli book id (data/tomscreativecrafting/patchouli_books/logistics_ledger). */
	public static final String BOOK_ID = TomsCreativeCrafting.MOD_ID + ":logistics_ledger";
	public static final RegistryObject<KeepCatalystRecipe.Serializer> KEEP_CATALYST_SERIALIZER =
		SERIALIZERS.register("crafting_shapeless_keep_catalyst", KeepCatalystRecipe.Serializer::new);
	public static final LogisticsTrigger TRIGGER = CriteriaTriggers.register(new LogisticsTrigger());

	public static void register(IEventBus modBus) {
		SERIALIZERS.register(modBus);
	}
}
