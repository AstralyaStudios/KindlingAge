package net.astralya.kindlingage.client.compat;

import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.astralya.kindlingage.block.ModBlocks;
import net.astralya.kindlingage.recipe.ModRecipeTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public class KindlingAgeJeiPlugin implements IModPlugin {
  private static RecipeType<RecipeDisplay> type(RecipeDisplay.Kind kind) {
    return new RecipeType<>(kind.id, RecipeDisplay.class);
  }

  @Override
  public ResourceLocation getPluginUid() {
    return RecipeDisplay.id("recipes");
  }

  @Override
  public void registerCategories(IRecipeCategoryRegistration registration) {
    for (RecipeDisplay.Kind kind : RecipeDisplay.Kind.values()) {
      registration.addRecipeCategories(
          new Category(kind, registration.getJeiHelpers().getGuiHelper()));
    }
  }

  @Override
  public void registerRecipes(IRecipeRegistration registration) {
    var connection = Minecraft.getInstance().getConnection();
    if (connection != null) {
      var recipes = connection.getRecipeManager();
      registration.addRecipes(
          type(RecipeDisplay.Kind.DRYING),
          recipes.getAllRecipesFor(ModRecipeTypes.DRYING.get()).stream()
              .map(RecipeDisplay::drying)
              .toList());
      registration.addRecipes(
          type(RecipeDisplay.Kind.COOKING),
          recipes.getAllRecipesFor(ModRecipeTypes.CLAY_POT_COOKING.get()).stream()
              .map(RecipeDisplay::cooking)
              .toList());
    }
    registration.addRecipes(type(RecipeDisplay.Kind.WASHING), RecipeDisplay.washing());
    registration.addRecipes(
        type(RecipeDisplay.Kind.AIR_DRYING), List.of(RecipeDisplay.airDrying()));
    registration.addRecipes(type(RecipeDisplay.Kind.KNAPPING), List.of(RecipeDisplay.knapping()));
    registration.addRecipes(type(RecipeDisplay.Kind.GATHERING), RecipeDisplay.gathering());
    registration.addItemStackInfo(
        new ItemStack(ModBlocks.HEARTH_PIT.get()), RecipeDisplay.hearthInfo());
  }

  @Override
  public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
    for (RecipeDisplay.Kind kind : RecipeDisplay.Kind.values()) {
      if (kind != RecipeDisplay.Kind.KNAPPING) {
        registration.addRecipeCatalyst(new ItemStack(kind.workstation.get()), type(kind));
      }
    }
    registration.addRecipeCatalyst(
        new ItemStack(ModBlocks.HEARTH_PIT.get()), RecipeTypes.CAMPFIRE_COOKING);
  }

  private record Category(RecipeDisplay.Kind kind, IGuiHelper graphics)
      implements IRecipeCategory<RecipeDisplay> {
    @Override
    public RecipeType<RecipeDisplay> getRecipeType() {
      return type(kind);
    }

    @Override
    public Component getTitle() {
      return kind.title();
    }

    @Override
    public IDrawable getIcon() {
      return graphics.createDrawableItemStack(new ItemStack(kind.workstation.get()));
    }

    @Override
    public int getWidth() {
      return RecipeDisplay.WIDTH;
    }

    @Override
    public int getHeight() {
      return kind.height();
    }

    @Override
    public ResourceLocation getRegistryName(RecipeDisplay recipe) {
      return recipe.id();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeDisplay recipe, IFocusGroup focuses) {
      for (int i = 0; i < recipe.inputs().size(); i++) {
        builder
            .addInputSlot(recipe.inputX(i), RecipeDisplay.inputY(i))
            .setBackground(graphics.getSlotDrawable(), -1, -1)
            .addItemStacks(recipe.inputs().get(i));
      }
      if (!recipe.surfaces().isEmpty()) {
        int i = recipe.inputs().size();
        var catalyst =
            builder
                .addSlot(RecipeIngredientRole.CATALYST, recipe.inputX(i), RecipeDisplay.inputY(i))
                .setBackground(graphics.getSlotDrawable(), -1, -1)
                .addItemStacks(recipe.surfaces());
        if (recipe.kind() == RecipeDisplay.Kind.GATHERING) {
          catalyst.addRichTooltipCallback(
              (slot, tooltip) -> tooltip.add(RecipeDisplay.requiredTool()));
        }
      }
      builder
          .addOutputSlot(recipe.resultX(), recipe.resultY())
          .setBackground(graphics.getSlotDrawable(), -1, -1)
          .addItemStack(recipe.result().copy());
    }

    @Override
    public void getTooltip(
        ITooltipBuilder tooltip,
        RecipeDisplay recipe,
        IRecipeSlotsView slots,
        double mouseX,
        double mouseY) {
      if (mouseX >= 0
          && mouseX < RecipeDisplay.WIDTH
          && mouseY >= recipe.detailsY()
          && mouseY < recipe.height()) {
        recipe.detailTooltip().forEach(tooltip::add);
      }
    }

    @Override
    public void draw(
        RecipeDisplay recipe,
        IRecipeSlotsView slots,
        GuiGraphics gui,
        double mouseX,
        double mouseY) {
      graphics.getRecipeArrow().draw(gui, recipe.arrowX(), recipe.resultY());
      var lines = recipe.visibleLines();
      for (int i = 0; i < lines.size(); i++) {
        var line = lines.get(i);
        gui.drawString(
            Minecraft.getInstance().font,
            line,
            RecipeDisplay.textX(line),
            recipe.detailsY() + i * RecipeDisplay.LINE_HEIGHT,
            0x404040,
            false);
      }
    }
  }
}
