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
    registry.addWorkstations(CategoryIdentifier.of("minecraft:plugins/campfire"),
        EntryStacks.of(ModBlocks.HEARTH_PIT.get()).tooltip(RecipeDisplay.hearthInfo()));
  }

  @Override
  public void registerDisplays(DisplayRegistry registry) {
    registry.registerRecipeFiller(DryingRackRecipe.class, ModRecipeTypes.DRYING.get(),
        holder -> new Display(RecipeDisplay.drying(holder)));
    registry.registerRecipeFiller(ClayPotRecipe.class, ModRecipeTypes.CLAY_POT_COOKING.get(),
        holder -> new Display(RecipeDisplay.cooking(holder)));
    for (RecipeDisplay recipe : RecipeDisplay.washing()) {
      registry.add(new Display(recipe));
    }
    registry.add(new Display(RecipeDisplay.knapping()));
  }

  private static final class Display extends BasicDisplay {
    private final RecipeDisplay recipe;

    Display(RecipeDisplay recipe) {
      super(inputs(recipe), List.of(EntryIngredients.of(recipe.result().copy())), Optional.of(recipe.id()));
      this.recipe = recipe;
    }

    private static List<EntryIngredient> inputs(RecipeDisplay recipe) {
      List<EntryIngredient> inputs = new ArrayList<>();
      recipe.inputs().stream().map(EntryIngredients::ofItemStacks).forEach(inputs::add);
      if (!recipe.surfaces().isEmpty()) {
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
      for (int i = 0; i < display.getInputEntries().size(); i++) {
        widgets.add(Widgets.createSlot(new Point(x + RecipeDisplay.inputX(i), y + RecipeDisplay.inputY(i)))
            .entries(display.getInputEntries().get(i)).markInput());
      }
      widgets.add(Widgets.createArrow(new Point(x + RecipeDisplay.WIDTH - 43, y + recipe.resultY())));
      widgets.add(Widgets.createSlot(new Point(x + RecipeDisplay.WIDTH - 19, y + recipe.resultY()))
          .entries(display.getOutputEntries().getFirst()).markOutput());
      widgets.add(Widgets.createDrawableWidget((gui, mouseX, mouseY, delta) -> {
        List<Component> details = recipe.details();
        for (int i = 0; i < details.size(); i++) {
          gui.drawString(Minecraft.getInstance().font, details.get(i), x + 2,
              y + recipe.detailsY() + i * 11, 0x404040, false);
        }
      }));
      if (!recipe.surfaceNames().isEmpty()) {
        widgets.add(Widgets.createTooltip(
            new Rectangle(x + 2, y + recipe.surfaceTooltipY(), RecipeDisplay.WIDTH - 2, 11),
            recipe.surfaceNames()));
      }
      return widgets;
    }
  }
}
