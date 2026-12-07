package net.astralya.kindlingage.client.compat;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.astralya.kindlingage.block.ModBlocks;
import net.astralya.kindlingage.recipe.ModRecipeTypes;
import net.astralya.kindlingage.recipe.custom.ClayPotRecipe;
import net.astralya.kindlingage.recipe.custom.DryingRackRecipe;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class KindlingAgeReiPlugin implements REIClientPlugin {
  private static CategoryIdentifier<Display> id(RecipeDisplay.Kind kind) {
    return CategoryIdentifier.of(kind.id);
  }

  @Override
  public void registerCategories(CategoryRegistry registry) {
    for (RecipeDisplay.Kind kind : RecipeDisplay.Kind.values()) {
      registry.add(new Category(kind));
      if (kind != RecipeDisplay.Kind.KNAPPING) {
        registry.addWorkstations(id(kind), EntryStacks.of(kind.workstation.get()));
      }
    }
    registry.addWorkstations(
        CategoryIdentifier.of("minecraft:plugins/campfire"),
        EntryStacks.of(ModBlocks.HEARTH_PIT.get()).tooltip(RecipeDisplay.hearthInfo()));
  }

  @Override
  public void registerDisplays(DisplayRegistry registry) {
    registry.registerRecipeFiller(
        DryingRackRecipe.class,
        ModRecipeTypes.DRYING.get(),
        holder -> new Display(RecipeDisplay.drying(holder)));
    registry.registerRecipeFiller(
        ClayPotRecipe.class,
        ModRecipeTypes.CLAY_POT_COOKING.get(),
        holder -> new Display(RecipeDisplay.cooking(holder)));
    for (RecipeDisplay recipe : RecipeDisplay.washing()) {
      registry.add(new Display(recipe));
    }
    registry.add(new Display(RecipeDisplay.airDrying()));
    registry.add(new Display(RecipeDisplay.knapping()));
    RecipeDisplay.gathering().forEach(recipe -> registry.add(new Display(recipe)));
  }

  private static final class Display extends BasicDisplay {
    private final RecipeDisplay recipe;

    Display(RecipeDisplay recipe) {
      super(
          inputs(recipe),
          List.of(EntryIngredients.of(recipe.result().copy())),
          Optional.of(recipe.id()));
      this.recipe = recipe;
    }

    private static List<EntryIngredient> inputs(RecipeDisplay recipe) {
      List<EntryIngredient> inputs = new ArrayList<>();
      recipe.inputs().stream().map(EntryIngredients::ofItemStacks).forEach(inputs::add);
      if (!recipe.surfaces().isEmpty() && recipe.kind() != RecipeDisplay.Kind.GATHERING) {
        inputs.add(EntryIngredients.ofItemStacks(recipe.surfaces()));
      }
      return inputs;
    }

    @Override
    public CategoryIdentifier<?> getCategoryIdentifier() {
      return id(recipe.kind());
    }
  }

  private record Category(RecipeDisplay.Kind kind) implements DisplayCategory<Display> {
    @Override
    public CategoryIdentifier<Display> getCategoryIdentifier() {
      return id(kind);
    }

    @Override
    public Component getTitle() {
      return kind.title();
    }

    @Override
    public Renderer getIcon() {
      return EntryStacks.of(kind.workstation.get());
    }

    @Override
    public int getDisplayWidth(Display display) {
      return RecipeDisplay.WIDTH + 8;
    }

    @Override
    public int getDisplayHeight() {
      return kind.height() + 8;
    }

    @Override
    public List<Widget> setupDisplay(Display display, Rectangle bounds) {
      RecipeDisplay recipe = display.recipe;
      int x = bounds.getX() + 4;
      int y = bounds.getY() + 4;
      List<Widget> widgets = new ArrayList<>();
      widgets.add(Widgets.createRecipeBase(bounds));
      for (int i = 0; i < recipe.inputs().size(); i++) {
        widgets.add(
            Widgets.createSlot(new Point(x + recipe.inputX(i), y + RecipeDisplay.inputY(i)))
                .entries(display.getInputEntries().get(i))
                .markInput());
      }
      if (!recipe.surfaces().isEmpty()) {
        int i = recipe.inputs().size();
        EntryIngredient catalyst =
            recipe.kind() == RecipeDisplay.Kind.GATHERING
                ? EntryIngredient.of(
                    recipe.surfaces().stream()
                        .map(stack -> EntryStacks.of(stack).tooltip(RecipeDisplay.requiredTool()))
                        .toList())
                : EntryIngredients.ofItemStacks(recipe.surfaces());
        widgets.add(
            Widgets.createSlot(new Point(x + recipe.inputX(i), y + RecipeDisplay.inputY(i)))
                .entries(catalyst)
                .unmarkInputOrOutput());
      }
      widgets.add(Widgets.createArrow(new Point(x + recipe.arrowX(), y + recipe.resultY())));
      widgets.add(
          Widgets.createSlot(new Point(x + recipe.resultX(), y + recipe.resultY()))
              .entries(display.getOutputEntries().getFirst())
              .markOutput());
      widgets.add(
          Widgets.createDrawableWidget(
              (gui, mouseX, mouseY, delta) -> {
                var lines = recipe.visibleLines();
                for (int i = 0; i < lines.size(); i++) {
                  var line = lines.get(i);
                  gui.drawString(
                      Minecraft.getInstance().font,
                      line,
                      x + RecipeDisplay.textX(line),
                      y + recipe.detailsY() + i * RecipeDisplay.LINE_HEIGHT,
                      0x404040,
                      false);
                }
              }));
      List<Component> tooltip = recipe.detailTooltip();
      if (!tooltip.isEmpty()) {
        widgets.add(
            Widgets.createTooltip(
                new Rectangle(
                    x,
                    y + recipe.detailsY(),
                    RecipeDisplay.WIDTH,
                    recipe.height() - recipe.detailsY()),
                tooltip));
      }
      return widgets;
    }
  }
}
