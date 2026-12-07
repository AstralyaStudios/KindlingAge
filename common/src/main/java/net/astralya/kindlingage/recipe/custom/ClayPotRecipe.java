package net.astralya.kindlingage.recipe.custom;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.astralya.kindlingage.block.ModBlocks;
import net.astralya.kindlingage.block.entity.custom.ClayPotBlockEntity;
import net.astralya.kindlingage.recipe.ModRecipeTypes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

public record ClayPotRecipe(
    List<Portion> ingredients,
    ItemStack result,
    int waterMb,
    int duration,
    int servings,
    Optional<Integer> liquidColor)
    implements Recipe<ClayPotRecipe.Input> {
  public static final int MAX_INGREDIENTS = 64;

  public record Input(List<ItemStack> items) implements RecipeInput {
    @Override
    public ItemStack getItem(int slot) {
      return items.get(slot);
    }

    @Override
    public int size() {
      return items.size();
    }
  }

  public record Portion(Ingredient ingredient, int count) {
    private static final Codec<Portion> CODEC =
        RecordCodecBuilder.create(
            instance ->
                instance
                    .group(
                        Ingredient.CODEC_NONEMPTY
                            .fieldOf("ingredient")
                            .forGetter(Portion::ingredient),
                        Codec.intRange(1, MAX_INGREDIENTS)
                            .fieldOf("count")
                            .forGetter(Portion::count))
                    .apply(instance, Portion::new));

    private static final StreamCodec<RegistryFriendlyByteBuf, Portion> STREAM_CODEC =
        StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC,
            Portion::ingredient,
            ByteBufCodecs.VAR_INT,
            Portion::count,
            Portion::new);
  }

  public int ingredientCount() {
    return ingredients.stream().mapToInt(Portion::count).sum();
  }

  public boolean accepts(Input input) {
    if (input.size() > ingredientCount()) {
      return false;
    }

    List<Ingredient> slots = getIngredients();
    int[] assigned = new int[slots.size()];
    Arrays.fill(assigned, -1);
    for (int item = 0; item < input.size(); item++) {
      if (!assign(input, item, slots, assigned, new boolean[slots.size()])) {
        return false;
      }
    }
    return true;
  }

  private static boolean assign(
      Input input, int item, List<Ingredient> slots, int[] assigned, boolean[] visited) {
    for (int slot = 0; slot < slots.size(); slot++) {
      if (visited[slot] || !slots.get(slot).test(input.getItem(item))) {
        continue;
      }
      visited[slot] = true;
      if (assigned[slot] == -1 || assign(input, assigned[slot], slots, assigned, visited)) {
        assigned[slot] = item;
        return true;
      }
    }
    return false;
  }

  @Override
  public boolean matches(Input input, Level level) {
    return input.size() == ingredientCount() && accepts(input);
  }

  @Override
  public ItemStack assemble(Input input, HolderLookup.Provider registries) {
    return result.copy();
  }

  @Override
  public boolean canCraftInDimensions(int width, int height) {
    return true;
  }

  @Override
  public NonNullList<Ingredient> getIngredients() {
    NonNullList<Ingredient> slots = NonNullList.createWithCapacity(ingredientCount());
    for (Portion portion : ingredients) {
      slots.addAll(Collections.nCopies(portion.count(), portion.ingredient()));
    }
    return slots;
  }

  @Override
  public ItemStack getResultItem(HolderLookup.Provider registries) {
    return result.copy();
  }

  @Override
  public ItemStack getToastSymbol() {
    return new ItemStack(ModBlocks.CLAY_POT.get());
  }

  @Override
  public boolean isSpecial() {
    return true;
  }

  @Override
  public RecipeSerializer<?> getSerializer() {
    return ModRecipeTypes.CLAY_POT_COOKING_SERIALIZER.get();
  }

  @Override
  public RecipeType<?> getType() {
    return ModRecipeTypes.CLAY_POT_COOKING.get();
  }

  public static final class Serializer implements RecipeSerializer<ClayPotRecipe> {
    private static final Codec<List<Portion>> INGREDIENTS_CODEC =
        Portion.CODEC
            .listOf()
            .validate(
                portions -> {
                  long count = portions.stream().mapToLong(Portion::count).sum();
                  return count >= 1 && count <= MAX_INGREDIENTS
                      ? DataResult.success(portions)
                      : DataResult.error(
                          () -> "Clay Pot recipes need between 1 and 64 ingredient units");
                });

    private static final Codec<Integer> LIQUID_COLOR_CODEC =
        Codec.STRING.comapFlatMap(
            color ->
                color.matches("#[0-9a-fA-F]{6}")
                    ? DataResult.success(Integer.parseInt(color.substring(1), 16))
                    : DataResult.error(() -> "Expected a liquid color in #RRGGBB format"),
            color -> String.format(Locale.ROOT, "#%06X", color));

    private static final MapCodec<ClayPotRecipe> CODEC =
        RecordCodecBuilder.mapCodec(
            instance ->
                instance
                    .group(
                        INGREDIENTS_CODEC
                            .fieldOf("ingredients")
                            .forGetter(ClayPotRecipe::ingredients),
                        ItemStack.STRICT_CODEC.fieldOf("result").forGetter(ClayPotRecipe::result),
                        Codec.intRange(1, ClayPotBlockEntity.CAPACITY_MB)
                            .fieldOf("water_mb")
                            .forGetter(ClayPotRecipe::waterMb),
                        Codec.intRange(1, Integer.MAX_VALUE)
                            .fieldOf("duration")
                            .forGetter(ClayPotRecipe::duration),
                        Codec.intRange(1, Integer.MAX_VALUE)
                            .fieldOf("servings")
                            .forGetter(ClayPotRecipe::servings),
                        LIQUID_COLOR_CODEC
                            .optionalFieldOf("liquid_color")
                            .forGetter(ClayPotRecipe::liquidColor))
                    .apply(instance, ClayPotRecipe::new));

    private static final StreamCodec<RegistryFriendlyByteBuf, ClayPotRecipe> STREAM_CODEC =
        StreamCodec.composite(
            Portion.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_INGREDIENTS)),
            ClayPotRecipe::ingredients,
            ItemStack.STREAM_CODEC,
            ClayPotRecipe::result,
            ByteBufCodecs.VAR_INT,
            ClayPotRecipe::waterMb,
            ByteBufCodecs.VAR_INT,
            ClayPotRecipe::duration,
            ByteBufCodecs.VAR_INT,
            ClayPotRecipe::servings,
            ByteBufCodecs.optional(ByteBufCodecs.INT),
            ClayPotRecipe::liquidColor,
            ClayPotRecipe::new);

    @Override
    public MapCodec<ClayPotRecipe> codec() {
      return CODEC;
    }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf, ClayPotRecipe> streamCodec() {
      return STREAM_CODEC;
    }
  }
}
