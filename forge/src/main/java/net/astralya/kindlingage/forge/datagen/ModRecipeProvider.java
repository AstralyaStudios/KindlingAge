package net.astralya.kindlingage.forge.datagen;

import com.google.gson.JsonObject;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.astralya.kindlingage.KindlingAge;
import net.astralya.kindlingage.forge.datagen.custom.DryingRackRecipeBuilder;
import net.astralya.kindlingage.item.ModItems;
import net.astralya.kindlingage.recipe.custom.ClayPotRecipe;
import net.astralya.kindlingage.util.ModTags;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

public final class ModRecipeProvider extends RecipeProvider {
  public ModRecipeProvider(PackOutput output) {
    super(output);
  }

  @Override
  protected void buildRecipes(Consumer<FinishedRecipe> writer) {
    buildCraftingRecipes(writer);
    buildCookingRecipes(writer);
    buildClayPotRecipes(writer);
    buildDryingRecipes(writer);
  }

  private void buildCraftingRecipes(Consumer<FinishedRecipe> writer) {
    ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.FIBER_CORD.get())
        .requires(ModItems.PLANT_FIBER.get())
        .requires(ModItems.PLANT_FIBER.get())
        .requires(ModItems.PLANT_FIBER.get())
        .unlockedBy("has_plant_fiber", has(ModItems.PLANT_FIBER.get()))
        .save(writer);

    ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.FLINT_KNIFE.get())
        .pattern(" F")
        .pattern("S ")
        .define('F', ModItems.FLINT_FLAKE.get())
        .define('S', Items.STICK)
        .unlockedBy("has_flint_flake", has(ModItems.FLINT_FLAKE.get()))
        .save(writer);

    ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.FLINT_HATCHET.get())
        .pattern("FF")
        .pattern("SC")
        .define('F', ModItems.FLINT_FLAKE.get())
        .define('S', Items.STICK)
        .define('C', ModItems.FIBER_CORD.get())
        .unlockedBy("has_flint_flake", has(ModItems.FLINT_FLAKE.get()))
        .save(writer);

    ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.FLINT_PICK.get())
        .pattern("FFF")
        .pattern(" C ")
        .pattern(" S ")
        .define('F', ModItems.FLINT_FLAKE.get())
        .define('S', Items.STICK)
        .define('C', ModItems.FIBER_CORD.get())
        .unlockedBy("has_flint_flake", has(ModItems.FLINT_FLAKE.get()))
        .save(writer);

    ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.HUNTING_SPEAR.get())
        .pattern("  F")
        .pattern(" SC")
        .pattern("S  ")
        .define('F', ModItems.FLINT_FLAKE.get())
        .define('S', Items.STICK)
        .define('C', ModItems.FIBER_CORD.get())
        .unlockedBy("has_flint_flake", has(ModItems.FLINT_FLAKE.get()))
        .save(writer);

    ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, ModItems.WET_CLAY_POT.get())
        .pattern("C C")
        .pattern(" C ")
        .define('C', Items.CLAY_BALL)
        .unlockedBy("has_clay_ball", has(Items.CLAY_BALL))
        .save(writer);

    ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, ModItems.REED_MAT.get())
        .pattern("PPP")
        .pattern("CCC")
        .define('P', ModItems.PLANT_FIBER.get())
        .define('C', ModItems.FIBER_CORD.get())
        .unlockedBy("has_fiber_cord", has(ModItems.FIBER_CORD.get()))
        .save(writer);

    ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.WICKER_BASKET.get())
        .pattern("C C")
        .pattern("CCC")
        .define('C', ModItems.FIBER_CORD.get())
        .unlockedBy("has_fiber_cord", has(ModItems.FIBER_CORD.get()))
        .save(writer);

    ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.REED_SCOOP.get())
        .pattern("R R")
        .pattern(" C ")
        .define('R', Items.SUGAR_CANE)
        .define('C', ModItems.FIBER_CORD.get())
        .unlockedBy("has_fiber_cord", has(ModItems.FIBER_CORD.get()))
        .save(writer);

    ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.CRUDE_BAG.get())
        .pattern("LCL")
        .pattern(" L ")
        .define('L', Items.LEATHER)
        .define('C', ModItems.FIBER_CORD.get())
        .unlockedBy("has_fiber_cord", has(ModItems.FIBER_CORD.get()))
        .save(writer);

    ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.DRYING_RACK.get())
        .pattern("XXX")
        .pattern("A A")
        .pattern("X X")
        .define('X', Items.STICK)
        .define('A', Items.SUGAR_CANE)
        .unlockedBy("has_stick", has(Items.STICK))
        .save(writer);

    ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.FISH_TRAP.get())
        .pattern("SCS")
        .pattern("C C")
        .pattern("SSS")
        .define('S', Items.STICK)
        .define('C', Items.SUGAR_CANE)
        .unlockedBy("has_stick", has(Items.STICK))
        .save(writer);

    ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.HEARTH_PIT.get())
        .pattern("CKC")
        .pattern("CCC")
        .define('K', ModItems.KINDLING.get())
        .define('C', Items.COBBLESTONE)
        .unlockedBy("has_kindling", has(ModItems.KINDLING.get()))
        .save(writer);

    ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.KINDLING.get())
        .requires(Items.STICK)
        .requires(ModItems.PLANT_FIBER.get())
        .unlockedBy("has_plant_fiber", has(ModItems.PLANT_FIBER.get()))
        .save(writer);
  }

  private void buildCookingRecipes(Consumer<FinishedRecipe> writer) {
    SimpleCookingRecipeBuilder.smelting(
            Ingredient.of(ModItems.WILD_SEEDS.get()),
            RecipeCategory.FOOD,
            ModItems.ROASTED_SEEDS.get(),
            0.1F,
            200)
        .unlockedBy("has_wild_seeds", has(ModItems.WILD_SEEDS.get()))
        .save(writer, id("roasted_seeds_from_smelting"));

    SimpleCookingRecipeBuilder.campfireCooking(
            Ingredient.of(ModItems.WILD_SEEDS.get()),
            RecipeCategory.FOOD,
            ModItems.ROASTED_SEEDS.get(),
            0.1F,
            600)
        .unlockedBy("has_wild_seeds", has(ModItems.WILD_SEEDS.get()))
        .save(writer, id("roasted_seeds_from_campfire"));

    SimpleCookingRecipeBuilder.campfireCooking(
            Ingredient.of(ModTags.Items.MUSHROOMS),
            RecipeCategory.FOOD,
            ModItems.ROASTED_MUSHROOM.get(),
            0.1f,
            600)
        .unlockedBy("has_mushroom", has(ModTags.Items.MUSHROOMS))
        .save(writer, id("roasted_mushroom_from_campfire"));

    SimpleCookingRecipeBuilder.smelting(
            Ingredient.of(ModItems.WET_CLAY_POT.get()),
            RecipeCategory.MISC,
            ModItems.CLAY_POT.get(),
            0.1F,
            200)
        .unlockedBy("has_wet_clay_pot", has(ModItems.WET_CLAY_POT.get()))
        .save(writer, id("clay_pot_from_smelting"));

    SimpleCookingRecipeBuilder.campfireCooking(
            Ingredient.of(ModItems.WET_CLAY_POT.get()),
            RecipeCategory.MISC,
            ModItems.CLAY_POT.get(),
            0.1F,
            600)
        .unlockedBy("has_wet_clay_pot", has(ModItems.WET_CLAY_POT.get()))
        .save(writer, id("clay_pot_from_campfire"));
  }

  private void buildClayPotRecipes(Consumer<FinishedRecipe> writer) {
    saveClayPotRecipe(
        writer,
        "mushroom_stew",
        Items.MUSHROOM_STEW,
        1800,
        0x926744,
        new ClayPotRecipe.Portion(Ingredient.of(Items.RED_MUSHROOM), 1),
        new ClayPotRecipe.Portion(Ingredient.of(Items.BROWN_MUSHROOM), 1));
    saveClayPotRecipe(
        writer,
        "beetroot_soup",
        Items.BEETROOT_SOUP,
        1800,
        0xA13E45,
        new ClayPotRecipe.Portion(Ingredient.of(Items.BEETROOT), 4));
    saveClayPotRecipe(
        writer,
        "rabbit_stew",
        Items.RABBIT_STEW,
        1800,
        0xC49A55,
        new ClayPotRecipe.Portion(Ingredient.of(Items.RABBIT, Items.COOKED_RABBIT), 1),
        new ClayPotRecipe.Portion(Ingredient.of(Items.POTATO, Items.BAKED_POTATO), 1),
        new ClayPotRecipe.Portion(Ingredient.of(Items.CARROT), 1),
        new ClayPotRecipe.Portion(Ingredient.of(Items.RED_MUSHROOM, Items.BROWN_MUSHROOM), 1));
  }

  private static void saveClayPotRecipe(
      Consumer<FinishedRecipe> writer,
      String name,
      Item result,
      int duration,
      int liquidColor,
      ClayPotRecipe.Portion... ingredients) {
    ClayPotRecipe recipe =
        new ClayPotRecipe(
            id(name + "_from_clay_pot"),
            List.of(ingredients),
            new ItemStack(result),
            1000,
            duration,
            2,
            Optional.of(liquidColor));
    writer.accept(new ClayPotCookingData(recipe));
  }

  private record ClayPotCookingData(ClayPotRecipe recipe) implements FinishedRecipe {
    @Override
    public void serializeRecipeData(JsonObject json) {
      ClayPotRecipe.Serializer.writeJson(json, recipe);
    }

    @Override
    public ResourceLocation getId() {
      return recipe.getId();
    }

    @Override
    public RecipeSerializer<?> getType() {
      return recipe.getSerializer();
    }

    @Override
    public JsonObject serializeAdvancement() {
      return null;
    }

    @Override
    public ResourceLocation getAdvancementId() {
      return null;
    }
  }

  private void buildDryingRecipes(Consumer<FinishedRecipe> writer) {
    DryingRackRecipeBuilder.drying(
            RecipeCategory.FOOD,
            Ingredient.of(Items.COD, Items.SALMON, Items.TROPICAL_FISH, Items.PUFFERFISH),
            ModItems.DRIED_FISH.get(),
            4800)
        .unlockedBy("has_raw_fish", has(Items.COD))
        .save(writer, id("raw_fish_to_dried_fish_drying"));

    DryingRackRecipeBuilder.drying(
            RecipeCategory.FOOD,
            Ingredient.of(Items.BEEF, Items.PORKCHOP, Items.MUTTON, Items.CHICKEN, Items.RABBIT),
            ModItems.JERKY.get(),
            4800)
        .unlockedBy("has_raw_meat", has(Items.BEEF))
        .save(writer, id("raw_meat_to_jerky_drying"));

    DryingRackRecipeBuilder.drying(
            RecipeCategory.FOOD, Ingredient.of(Items.KELP), Items.DRIED_KELP, 2400)
        .unlockedBy("has_kelp", has(Items.KELP))
        .save(writer, id("kelp_to_dried_kelp_drying"));

    DryingRackRecipeBuilder.drying(
            RecipeCategory.MISC, Ingredient.of(ModItems.SOAKED_HIDE.get()), Items.LEATHER, 4800)
        .unlockedBy("has_soaked_hide", has(ModItems.SOAKED_HIDE.get()))
        .save(writer, id("soaked_hide_to_leather_drying"));
  }

  private static ResourceLocation id(String path) {
    return new ResourceLocation(KindlingAge.MOD_ID, path);
  }
}
