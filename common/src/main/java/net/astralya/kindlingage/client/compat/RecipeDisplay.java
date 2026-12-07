package net.astralya.kindlingage.client.compat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.StreamSupport;
import net.astralya.kindlingage.GameplayConfigSync;
import net.astralya.kindlingage.KindlingAge;
import net.astralya.kindlingage.block.ModBlocks;
import net.astralya.kindlingage.block.custom.ClayPotBlock;
import net.astralya.kindlingage.item.ModItems;
import net.astralya.kindlingage.item.custom.FlintKnapping;
import net.astralya.kindlingage.recipe.custom.ClayPotRecipe;
import net.astralya.kindlingage.recipe.custom.DryingRackRecipe;
import net.astralya.kindlingage.util.ModTags;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;

record RecipeDisplay(
    ResourceLocation id, Kind kind, List<List<ItemStack>> inputs, List<ItemStack> surfaces,
    ItemStack result, float chance, List<Component> details, List<Component> surfaceNames) {
  static final int WIDTH = 194;
  private static final int COLUMNS = 8;
  private static final int SPACING = 19;

  enum Kind {
    DRYING("drying", ModBlocks.DRYING_RACK),
    COOKING("clay_pot_cooking", ModBlocks.CLAY_POT),
    WASHING("clay_pot_washing", ModBlocks.CLAY_POT),
    KNAPPING("flint_knapping", () -> Items.FLINT);

    final ResourceLocation id;
    final Supplier<? extends ItemLike> workstation;

    Kind(String path, Supplier<? extends ItemLike> workstation) {
      this.id = RecipeDisplay.id(path);
      this.workstation = workstation;
    }

    Component title() {
      return Component.translatable("recipe.kindlingage." + id.getPath());
    }

    int height() {
      return this == COOKING ? inputY(ClayPotRecipe.MAX_INGREDIENTS - 1) + 56 : 54;
    }
  }

  static RecipeDisplay drying(RecipeHolder<DryingRackRecipe> holder) {
    DryingRackRecipe recipe = holder.value();
    return new RecipeDisplay(
        holder.id(), Kind.DRYING, List.of(stacks(recipe.ingredient(), 1)), List.of(),
        recipe.result().copy(), 1.0F, List.of(duration(recipe.duration())), List.of());
  }

  static RecipeDisplay cooking(RecipeHolder<ClayPotRecipe> holder) {
    ClayPotRecipe recipe = holder.value();
    return new RecipeDisplay(holder.id(), Kind.COOKING,
        recipe.ingredients().stream().map(portion -> stacks(portion.ingredient(), portion.count())).toList(),
        List.of(), recipe.result().copy(), 1.0F,
        List.of(water(recipe.waterMb()), duration(recipe.duration()),
            Component.translatable("recipe.kindlingage.servings", recipe.servings())), List.of());
  }

  static List<RecipeDisplay> washing() {
    return List.of(
        washing("/wash_hide", Items.ROTTEN_FLESH, ModItems.SOAKED_HIDE.get(), 1.0F),
        washing("/wash_gravel", Items.GRAVEL, Items.FLINT, 1.0F));
  }

  private static RecipeDisplay washing(String path, ItemLike input, ItemLike output, float chance) {
    Component water = water(ClayPotBlock.WASHING_WATER_MB);
    List<Component> details = List.of(water);
    return new RecipeDisplay(id(path), Kind.WASHING, List.of(List.of(new ItemStack(input))), List.of(),
        new ItemStack(output), chance, details, List.of());
  }

  static RecipeDisplay knapping() {
    List<Block> blocks = StreamSupport.stream(
        BuiltInRegistries.BLOCK.getTagOrEmpty(ModTags.Blocks.FLINT_KNAPPING_SURFACES).spliterator(), false)
        .map(Holder::value).toList();
    List<ItemStack> surfaces = blocks.stream().filter(block -> block.asItem() != Items.AIR)
        .map(ItemStack::new).toList();
    List<Component> surfaceNames = blocks.stream().filter(block -> block.asItem() == Items.AIR)
        .<Component>map(Block::getName).toList();
    return new RecipeDisplay(id("/knap_flint"), Kind.KNAPPING, List.of(List.of(new ItemStack(Items.FLINT))),
        surfaces, new ItemStack(ModItems.FLINT_FLAKE.get(), FlintKnapping.FLAKE_COUNT), 1.0F,
        List.of(Component.translatable("recipe.kindlingage.knapping_use"),
            Component.translatable(surfaceNames.isEmpty() ? "recipe.kindlingage.knapping_surface"
                : "recipe.kindlingage.knapping_other_surfaces")), surfaceNames);
  }

  int surfaceTooltipY() {
    return detailsY() + 11;
  }

  boolean configuredChance() {
    return id.getPath().equals("/wash_gravel");
  }

  @Override
  public List<Component> details() {
    if (!configuredChance()) {
      return details;
    }
    GameplayConfigSync.Settings settings = GameplayConfigSync.clientSettings();
    List<Component> lines = new ArrayList<>(details);
    lines.add(settings == null ? GameplayConfigSync.unavailable()
        : Component.translatable("recipe.kindlingage.chance", GameplayConfigSync.percent(settings.gravelChance())));
    return lines;
  }

  static Component hearthInfo() {
    return Component.translatable("recipe.kindlingage.hearth_config_info");
  }

  static ResourceLocation id(String path) {
    return ResourceLocation.fromNamespaceAndPath(KindlingAge.MOD_ID, path);
  }

  static int inputX(int index) {
    return 2 + index % COLUMNS * SPACING;
  }

  static int inputY(int index) {
    return 2 + index / COLUMNS * SPACING;
  }

  int resultY() {
    return inputY(Math.max(0, inputSlots() - 1));
  }

  int detailsY() {
    return resultY() + 20;
  }

  int height() {
    return detailsY() + 11 * details.size() + 3;
  }

  int inputSlots() {
    return inputs.size() + (surfaces.isEmpty() ? 0 : 1);
  }

  private static List<ItemStack> stacks(Ingredient ingredient, int count) {
    return Arrays.stream(ingredient.getItems()).map(stack -> stack.copyWithCount(count)).toList();
  }

  private static Component water(int amount) {
    return Component.translatable("recipe.kindlingage.water", amount);
  }

  private static Component duration(int ticks) {
    return Component.translatable("recipe.kindlingage.duration", ticks / 20.0);
  }
}
