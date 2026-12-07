package net.astralya.kindlingage.client.compat;

import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiInfoRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.astralya.kindlingage.block.ModBlocks;
import net.astralya.kindlingage.recipe.ModRecipeTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class KindlingAgeEmiPlugin implements EmiPlugin {
  @Override
  public void register(EmiRegistry registry) {
    Map<RecipeDisplay.Kind, EmiRecipeCategory> categories = new EnumMap<>(RecipeDisplay.Kind.class);
    for (RecipeDisplay.Kind kind : RecipeDisplay.Kind.values()) {
      EmiStack icon = EmiStack.of(kind.workstation.get());
      EmiRecipeCategory category =
          new EmiRecipeCategory(kind.id, icon) {
            @Override
            public Component getName() {
              return kind.title();
            }
          };
      categories.put(kind, category);
      registry.addCategory(category);
      if (kind != RecipeDisplay.Kind.KNAPPING) {
        registry.addWorkstation(category, icon);
      }
    }

    EmiStack hearth = EmiStack.of(ModBlocks.HEARTH_PIT.get());
    registry.addWorkstation(VanillaEmiRecipeCategories.CAMPFIRE_COOKING, hearth);
    registry.addRecipe(
        new EmiInfoRecipe(
            List.of(hearth),
            List.of(RecipeDisplay.hearthInfo()),
            RecipeDisplay.id("/hearth_pit_cooking")));

    var recipes = registry.getRecipeManager();
    recipes.getAllRecipesFor(ModRecipeTypes.DRYING.get()).stream()
        .map(RecipeDisplay::drying)
        .forEach(recipe -> registry.addRecipe(new Display(categories.get(recipe.kind()), recipe)));
    recipes.getAllRecipesFor(ModRecipeTypes.CLAY_POT_COOKING.get()).stream()
        .map(RecipeDisplay::cooking)
        .forEach(recipe -> registry.addRecipe(new Display(categories.get(recipe.kind()), recipe)));
    for (RecipeDisplay recipe : RecipeDisplay.washing()) {
      registry.addRecipe(new Display(categories.get(recipe.kind()), recipe));
    }
    RecipeDisplay airDrying = RecipeDisplay.airDrying();
    registry.addRecipe(new Display(categories.get(airDrying.kind()), airDrying));
    RecipeDisplay knapping = RecipeDisplay.knapping();
    registry.addRecipe(new Display(categories.get(knapping.kind()), knapping));
    RecipeDisplay.gathering()
        .forEach(recipe -> registry.addRecipe(new Display(categories.get(recipe.kind()), recipe)));
  }

  private static final class Display extends BasicEmiRecipe {
    private final RecipeDisplay recipe;

    Display(EmiRecipeCategory category, RecipeDisplay recipe) {
      super(category, recipe.id(), RecipeDisplay.WIDTH, recipe.height());
      this.recipe = recipe;
      inputs =
          recipe.inputs().stream()
              .map(
                  stacks ->
                      EmiIngredient.of(
                          stacks.stream().map(EmiStack::of).toList(),
                          stacks.isEmpty() ? 1 : stacks.getFirst().getCount()))
              .toList();
      if (!recipe.surfaces().isEmpty()) {
        catalysts =
            List.of(EmiIngredient.of(recipe.surfaces().stream().map(EmiStack::of).toList()));
      }
      outputs = List.of(EmiStack.of(recipe.result().copy()).setChance(recipe.chance()));
    }

    @Override
    public boolean supportsRecipeTree() {
      return !recipe.configuredChance();
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
      for (int i = 0; i < inputs.size(); i++) {
        widgets.addSlot(inputs.get(i), recipe.inputX(i), RecipeDisplay.inputY(i));
      }
      if (!catalysts.isEmpty()) {
        int i = inputs.size();
        var catalyst =
            widgets
                .addSlot(catalysts.getFirst(), recipe.inputX(i), RecipeDisplay.inputY(i))
                .catalyst(true);
        if (recipe.kind() == RecipeDisplay.Kind.GATHERING) {
          catalyst.appendTooltip(RecipeDisplay.requiredTool());
        }
      }
      widgets.addTexture(EmiTexture.EMPTY_ARROW, recipe.arrowX(), recipe.resultY());
      widgets.addSlot(outputs.getFirst(), recipe.resultX(), recipe.resultY()).recipeContext(this);
      widgets.addDrawable(
          0,
          0,
          RecipeDisplay.WIDTH,
          recipe.height(),
          (gui, mouseX, mouseY, delta) -> {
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
          });
      List<Component> tooltip = recipe.detailTooltip();
      if (!tooltip.isEmpty()) {
        widgets.addTooltipText(
            tooltip,
            0,
            recipe.detailsY(),
            RecipeDisplay.WIDTH,
            recipe.height() - recipe.detailsY());
      }
    }
  }
}
