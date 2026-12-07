package net.astralya.kindlingage.client.compat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.StreamSupport;
import net.astralya.kindlingage.KindlingAge;
import net.astralya.kindlingage.block.ModBlocks;
import net.astralya.kindlingage.block.custom.ClayPotBlock;
import net.astralya.kindlingage.config.GameplayConfigSync;
import net.astralya.kindlingage.item.ModItems;
import net.astralya.kindlingage.item.custom.FlintKnapping;
import net.astralya.kindlingage.item.custom.FlintKnifeItem;
import net.astralya.kindlingage.recipe.custom.ClayPotRecipe;
import net.astralya.kindlingage.recipe.custom.DryingRackRecipe;
import net.astralya.kindlingage.util.ModTags;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;

record RecipeDisplay(
    ResourceLocation id,
    Kind kind,
    List<List<ItemStack>> inputs,
    List<ItemStack> surfaces,
    ItemStack result,
    float chance,
    List<Component> details,
    List<Component> surfaceNames) {
  static final int WIDTH = 194;
  private static final int COLUMNS = 8;
  private static final int SPACING = 19;
  private static final int RESULT_WIDTH = 42;
  static final int LINE_HEIGHT = 10;
  private static final int MAX_TEXT_LINES = 4;

  enum Kind {
    DRYING("drying", ModBlocks.DRYING_RACK),
    AIR_DRYING("air_drying", ModItems.WET_CLAY_POT),
    COOKING("clay_pot_cooking", ModBlocks.CLAY_POT),
    WASHING("clay_pot_washing", ModBlocks.CLAY_POT),
    KNAPPING("flint_knapping", () -> Items.FLINT),
    GATHERING("primitive_gathering", ModItems.FLINT_KNIFE);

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
      int lastSlot = this == COOKING ? ClayPotRecipe.MAX_INGREDIENTS - 1 : 0;
      return inputY(lastSlot) + 20 + MAX_TEXT_LINES * LINE_HEIGHT;
    }
  }

  static RecipeDisplay drying(RecipeHolder<DryingRackRecipe> holder) {
    DryingRackRecipe recipe = holder.value();
    return new RecipeDisplay(
        holder.id(),
        Kind.DRYING,
        List.of(stacks(recipe.ingredient(), 1)),
        List.of(),
        recipe.result().copy(),
        1.0F,
        List.of(duration(recipe.duration())),
        List.of());
  }

  static RecipeDisplay cooking(RecipeHolder<ClayPotRecipe> holder) {
    ClayPotRecipe recipe = holder.value();
    return new RecipeDisplay(
        holder.id(),
        Kind.COOKING,
        recipe.ingredients().stream()
            .map(portion -> stacks(portion.ingredient(), portion.count()))
            .toList(),
        List.of(),
        recipe.result().copy(),
        1.0F,
        List.of(
            water(recipe.waterMb()),
            duration(recipe.duration()),
            Component.translatable("recipe.kindlingage.servings", recipe.servings())),
        List.of());
  }

  static RecipeDisplay airDrying() {
    return new RecipeDisplay(
        id("/air_dry_clay_pot"),
        Kind.AIR_DRYING,
        List.of(List.of(new ItemStack(ModItems.WET_CLAY_POT.get()))),
        List.of(),
        new ItemStack(ModItems.CLAY_POT.get()),
        1.0F,
        List.of(
            Component.translatable("recipe.kindlingage.air_drying_sun"),
            Component.translatable("recipe.kindlingage.air_drying_heat")),
        List.of());
  }

  static List<RecipeDisplay> washing() {
    return List.of(
        washing("/wash_hide", Items.ROTTEN_FLESH, ModItems.SOAKED_HIDE.get(), 1.0F),
        washing("/wash_gravel", Items.GRAVEL, Items.FLINT, 1.0F));
  }

  private static RecipeDisplay washing(String path, ItemLike input, ItemLike output, float chance) {
    Component water = water(ClayPotBlock.WASHING_WATER_MB);
    List<Component> details = List.of(water);
    return new RecipeDisplay(
        id(path),
        Kind.WASHING,
        List.of(List.of(new ItemStack(input))),
        List.of(),
        new ItemStack(output),
        chance,
        details,
        List.of());
  }

  static RecipeDisplay knapping() {
    List<Block> blocks = taggedBlocks(ModTags.Blocks.FLINT_KNAPPING_SURFACES);
    List<Component> surfaceNames = blockNamesWithoutItems(blocks);
    return new RecipeDisplay(
        id("/knap_flint"),
        Kind.KNAPPING,
        List.of(List.of(new ItemStack(Items.FLINT))),
        blockStacks(blocks),
        new ItemStack(ModItems.FLINT_FLAKE.get(), FlintKnapping.FLAKE_COUNT),
        1.0F,
        List.of(
            Component.translatable("recipe.kindlingage.knapping_use"),
            Component.translatable(
                surfaceNames.isEmpty()
                    ? "recipe.kindlingage.knapping_surface"
                    : "recipe.kindlingage.knapping_other_surfaces")),
        surfaceNames);
  }

  static List<RecipeDisplay> gathering() {
    List<Block> fiber = taggedBlocks(ModTags.Blocks.FLINT_KNIFE_FIBER_SOURCES);
    List<Block> seeds =
        taggedBlocks(ModTags.Blocks.FLINT_KNIFE_WILD_SEED_SOURCES).stream()
            .filter(
                block -> !block.defaultBlockState().is(ModTags.Blocks.FLINT_KNIFE_FIBER_SOURCES))
            .toList();
    return List.of(
        gathering(
            "/gather_plant_fiber",
            fiber,
            new ItemStack(ModItems.PLANT_FIBER.get(), FlintKnifeItem.FIBER_COUNT),
            1.0F),
        gathering(
            "/gather_wild_seeds",
            seeds,
            new ItemStack(ModItems.WILD_SEEDS.get(), FlintKnifeItem.WILD_SEED_COUNT),
            1.0F));
  }

  private static RecipeDisplay gathering(
      String path, List<Block> vegetation, ItemStack output, float chance) {
    List<Component> names = blockNamesWithoutItems(vegetation);
    List<Component> details = new ArrayList<>();
    details.add(Component.translatable("recipe.kindlingage.gathering_use"));
    details.add(Component.translatable("recipe.kindlingage.gathering_consumed"));
    if (output.is(ModItems.PLANT_FIBER.get())) {
      details.add(Component.translatable("recipe.kindlingage.gathering_chance", "100%"));
    }
    if (!names.isEmpty()) {
      details.add(Component.translatable("recipe.kindlingage.gathering_other_targets"));
    }

    return new RecipeDisplay(
        id(path),
        Kind.GATHERING,
        List.of(blockStacks(vegetation)),
        List.of(new ItemStack(ModItems.FLINT_KNIFE.get())),
        output,
        chance,
        List.copyOf(details),
        names);
  }

  private static List<Block> taggedBlocks(TagKey<Block> tag) {
    return StreamSupport.stream(BuiltInRegistries.BLOCK.getTagOrEmpty(tag).spliterator(), false)
        .map(Holder::value)
        .toList();
  }

  private static List<ItemStack> blockStacks(List<Block> blocks) {
    return blocks.stream()
        .filter(block -> block.asItem() != Items.AIR)
        .map(ItemStack::new)
        .toList();
  }

  private static List<Component> blockNamesWithoutItems(List<Block> blocks) {
    return blocks.stream()
        .filter(block -> block.asItem() == Items.AIR)
        .<Component>map(Block::getName)
        .toList();
  }

  static Component requiredTool() {
    return Component.translatable("recipe.kindlingage.gathering_required_tool");
  }

  private boolean gravelWash() {
    return id.getPath().equals("/wash_gravel");
  }

  boolean configuredChance() {
    return gravelWash() || id.getPath().equals("/gather_wild_seeds");
  }

  @Override
  public List<Component> details() {
    if (kind == Kind.AIR_DRYING) {
      GameplayConfigSync.Settings settings = GameplayConfigSync.clientSettings();
      List<Component> lines = new ArrayList<>(details);
      if (settings == null || settings.wetClayPotDuration() <= 0) {
        lines.add(0, GameplayConfigSync.unavailable());
      } else {
        int ticks = settings.wetClayPotDuration();
        lines.add(
            0,
            Component.translatable(
                "recipe.kindlingage.air_drying_time", ticks / 20.0, ((ticks + 1) / 2) / 20.0));
      }
      return lines;
    }
    if (!configuredChance()) {
      return details;
    }
    GameplayConfigSync.Settings settings = GameplayConfigSync.clientSettings();
    List<Component> lines = new ArrayList<>(details);
    int index = surfaceNames.isEmpty() ? lines.size() : lines.size() - 1;
    lines.add(
        index,
        settings == null
            ? GameplayConfigSync.unavailable()
            : Component.translatable(
                gravelWash() ? "recipe.kindlingage.chance" : "recipe.kindlingage.gathering_chance",
                GameplayConfigSync.percent(
                    gravelWash() ? settings.gravelChance() : settings.seedChance())));
    return lines;
  }

  static Component hearthInfo() {
    return Component.translatable("recipe.kindlingage.hearth_config_info");
  }

  static ResourceLocation id(String path) {
    return ResourceLocation.fromNamespaceAndPath(KindlingAge.MOD_ID, path);
  }

  int inputX(int index) {
    int rowStart = index / COLUMNS * COLUMNS;
    int slots = Math.min(COLUMNS, inputSlots() - rowStart);
    boolean resultRow = rowStart + slots == inputSlots();
    int rowWidth = slots * SPACING + (resultRow ? RESULT_WIDTH : 0);
    return (WIDTH - rowWidth) / 2 + 1 + index % COLUMNS * SPACING;
  }

  static int inputY(int index) {
    return 2 + index / COLUMNS * SPACING;
  }

  int arrowX() {
    return inputX(inputSlots() - 1) + SPACING;
  }

  int resultX() {
    return arrowX() + 24;
  }

  int resultY() {
    return inputY(inputSlots() - 1);
  }

  int detailsY() {
    return resultY() + 18;
  }

  int height() {
    int lineCount =
        configuredChance() || kind == Kind.AIR_DRYING ? MAX_TEXT_LINES : visibleLines().size();
    return detailsY() + lineCount * LINE_HEIGHT + 2;
  }

  List<FormattedCharSequence> visibleLines() {
    List<FormattedCharSequence> lines = wrappedLines();
    if (lines.size() <= MAX_TEXT_LINES) {
      return lines;
    }

    List<FormattedCharSequence> visible = new ArrayList<>(lines.subList(0, MAX_TEXT_LINES - 1));
    visible.add(Component.literal("…").getVisualOrderText());
    return visible;
  }

  List<Component> detailTooltip() {
    List<Component> tooltip = new ArrayList<>();
    if (wrappedLines().size() > MAX_TEXT_LINES) {
      tooltip.addAll(details());
    }
    tooltip.addAll(surfaceNames);
    Font font = Minecraft.getInstance().font;
    return tooltip.stream()
        .flatMap(text -> font.getSplitter().splitLines(text, WIDTH - 8, Style.EMPTY).stream())
        .map(FormattedText::getString)
        .<Component>map(Component::literal)
        .toList();
  }

  static int textX(FormattedCharSequence line) {
    return (WIDTH - Minecraft.getInstance().font.width(line)) / 2;
  }

  private List<FormattedCharSequence> wrappedLines() {
    Font font = Minecraft.getInstance().font;
    return details().stream().flatMap(detail -> font.split(detail, WIDTH - 8).stream()).toList();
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
