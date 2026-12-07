package net.astralya.kindlingage.recipe.custom;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.astralya.kindlingage.block.ModBlocks;
import net.astralya.kindlingage.block.entity.custom.ClayPotBlockEntity;
import net.astralya.kindlingage.recipe.ModRecipeTypes;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

public record ClayPotRecipe(
    ResourceLocation id,
    List<Portion> ingredients,
    ItemStack result,
    int waterMb,
    int duration,
    int servings,
    Optional<Integer> liquidColor)
    implements Recipe<Container> {
  public static final int MAX_INGREDIENTS = 64;

  public record Portion(Ingredient ingredient, int count) {}

  @Override
  public NonNullList<Ingredient> getIngredients() {
    NonNullList<Ingredient> slots = NonNullList.createWithCapacity(ingredientCount());
    for (Portion portion : ingredients) {
      slots.addAll(Collections.nCopies(portion.count(), portion.ingredient()));
    }
    return slots;
  }

  public int ingredientCount() {
    return ingredients.stream().mapToInt(Portion::count).sum();
  }

  public boolean accepts(Container input) {
    if (input.getContainerSize() > ingredientCount()) {
      return false;
    }

    List<Ingredient> slots = getIngredients();

    int[] assigned = new int[slots.size()];
    Arrays.fill(assigned, -1);
    for (int item = 0; item < input.getContainerSize(); item++) {
      if (!assign(input, item, slots, assigned, new boolean[slots.size()])) {
        return false;
      }
    }
    return true;
  }

  private static boolean assign(
      Container input, int item, List<Ingredient> slots, int[] assigned, boolean[] visited) {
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
  public boolean matches(Container input, Level level) {
    return input.getContainerSize() == ingredientCount() && accepts(input);
  }

  @Override
  public ItemStack assemble(Container input, RegistryAccess registries) {
    return result.copy();
  }

  @Override
  public boolean canCraftInDimensions(int width, int height) {
    return true;
  }

  @Override
  public ItemStack getResultItem(RegistryAccess registries) {
    return result.copy();
  }

  @Override
  public ResourceLocation getId() {
    return id;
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
    @Override
    public ClayPotRecipe fromJson(ResourceLocation id, JsonObject json) {
      List<Portion> portions = new ArrayList<>();
      int total = 0;
      for (JsonElement entry : GsonHelper.getAsJsonArray(json, "ingredients")) {
        JsonObject portion = GsonHelper.convertToJsonObject(entry, "ingredient portion");
        Ingredient ingredient = Ingredient.fromJson(GsonHelper.getNonNull(portion, "ingredient"));
        int count = GsonHelper.getAsInt(portion, "count");
        if (ingredient.isEmpty() || count < 1 || count > MAX_INGREDIENTS - total) {
          throw new JsonSyntaxException("Clay Pot recipes need between 1 and 64 ingredient units");
        }
        total += count;
        portions.add(new Portion(ingredient, count));
      }
      if (portions.isEmpty()) {
        throw new JsonSyntaxException("Clay Pot recipes require at least one ingredient");
      }
      int waterMb = GsonHelper.getAsInt(json, "water_mb");
      int duration = GsonHelper.getAsInt(json, "duration");
      int servings = GsonHelper.getAsInt(json, "servings");
      if (waterMb < 1 || waterMb > ClayPotBlockEntity.CAPACITY_MB || duration < 1 || servings < 1) {
        throw new JsonSyntaxException("Invalid Clay Pot water amount, duration, or serving count");
      }

      Optional<Integer> liquidColor = Optional.empty();
      if (json.has("liquid_color")) {
        String color = GsonHelper.getAsString(json, "liquid_color");
        if (!color.matches("#[0-9a-fA-F]{6}")) {
          throw new JsonSyntaxException("Expected a liquid color in #RRGGBB format");
        }
        liquidColor = Optional.of(Integer.parseInt(color.substring(1), 16));
      }

      ItemStack result = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result"));
      return new ClayPotRecipe(
          id, List.copyOf(portions), result, waterMb, duration, servings, liquidColor);
    }

    @Override
    public ClayPotRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
      List<Portion> portions =
          buffer.readList(input -> new Portion(Ingredient.fromNetwork(input), input.readVarInt()));
      ItemStack result = buffer.readItem();
      int waterMb = buffer.readVarInt();
      int duration = buffer.readVarInt();
      int servings = buffer.readVarInt();
      Optional<Integer> color = buffer.readOptional(FriendlyByteBuf::readInt);
      return new ClayPotRecipe(id, portions, result, waterMb, duration, servings, color);
    }

    @Override
    public void toNetwork(FriendlyByteBuf buffer, ClayPotRecipe recipe) {
      buffer.writeCollection(
          recipe.ingredients(),
          (output, portion) -> {
            portion.ingredient().toNetwork(output);
            output.writeVarInt(portion.count());
          });
      buffer.writeItem(recipe.result());
      buffer.writeVarInt(recipe.waterMb());
      buffer.writeVarInt(recipe.duration());
      buffer.writeVarInt(recipe.servings());
      buffer.writeOptional(recipe.liquidColor(), FriendlyByteBuf::writeInt);
    }

    public static void writeJson(JsonObject json, ClayPotRecipe recipe) {
      JsonArray portions = new JsonArray();
      for (Portion portion : recipe.ingredients()) {
        JsonObject entry = new JsonObject();
        entry.add("ingredient", portion.ingredient().toJson());
        entry.addProperty("count", portion.count());
        portions.add(entry);
      }
      json.add("ingredients", portions);
      JsonObject result = new JsonObject();
      result.addProperty(
          "item", BuiltInRegistries.ITEM.getKey(recipe.result().getItem()).toString());
      if (recipe.result().getCount() != 1) {
        result.addProperty("count", recipe.result().getCount());
      }
      json.add("result", result);
      json.addProperty("water_mb", recipe.waterMb());
      json.addProperty("duration", recipe.duration());
      json.addProperty("servings", recipe.servings());
      recipe
          .liquidColor()
          .ifPresent(
              color ->
                  json.addProperty("liquid_color", String.format(Locale.ROOT, "#%06X", color)));
    }
  }
}
