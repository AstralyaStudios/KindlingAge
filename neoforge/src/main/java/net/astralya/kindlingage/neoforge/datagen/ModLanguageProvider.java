package net.astralya.kindlingage.neoforge.datagen;

import net.astralya.kindlingage.KindlingAge;
import net.astralya.kindlingage.block.ModBlocks;
import net.astralya.kindlingage.entity.ModEntityTypes;
import net.astralya.kindlingage.item.ModItems;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

public final class ModLanguageProvider extends LanguageProvider {
  public ModLanguageProvider(PackOutput output) {
    super(output, KindlingAge.MOD_ID, "en_us");
  }

  @Override
  protected void addTranslations() {
    add(ModItems.FLINT_FLAKE.get(), "Flint Flake");
    add(ModItems.PLANT_FIBER.get(), "Plant Fiber");
    add(ModItems.FIBER_CORD.get(), "Fiber Cord");
    add(ModItems.WILD_SEEDS.get(), "Wild Seeds");
    add(ModItems.ROASTED_MUSHROOM.get(), "Roasted Mushroom");
    add(ModItems.ROASTED_SEEDS.get(), "Roasted Seeds");
    add(ModItems.DRIED_FISH.get(), "Dried Fish");
    add(ModItems.JERKY.get(), "Jerky");
    add(ModItems.SOAKED_HIDE.get(), "Soaked Hide");
    add(ModItems.KINDLING.get(), "Kindling");
    add(ModItems.FLINT_KNIFE.get(), "Flint Knife");
    add(ModItems.FLINT_HATCHET.get(), "Flint Hatchet");
    add(ModItems.FLINT_PICK.get(), "Flint Pick");
    add(ModItems.HUNTING_SPEAR.get(), "Hunting Spear");
    add(ModItems.REED_SCOOP.get(), "Reed Scoop");
    add(ModItems.CRUDE_BAG.get(), "Crude Bag");
    add(ModItems.WATER_REED_SCOOP.get(), "Water Reed Scoop");
    add(ModItems.REED_MAT.get(), "Reed Mat");
    add(ModItems.CLAY_POT.get(), "Clay Pot");
    add(ModItems.WET_CLAY_POT.get(), "Wet Clay Pot");
    add(ModItems.WICKER_BASKET.get(), "Wicker Basket");
    add(ModBlocks.HEARTH_PIT.get(), "Hearth Pit");
    add(ModBlocks.FISH_TRAP.get(), "Fish Trap");
    add(ModBlocks.DRYING_RACK.get(), "Drying Rack");
    add("block.kindlingage.reed_mat.no_active_camp", "You need a lit Hearth Pit nearby to sleep.");
    add(ModEntityTypes.THROWN_SPEAR.get(), "Thrown Spear");
    add("itemGroup.kindlingage", "Kindling Age");

    add("advancements.kindlingage.root.title", "A Chip Off the Stone");
    add(
        "advancements.kindlingage.root.description",
        "Use Flint on a stone surface to knap Flint Flakes.");
    add("advancements.kindlingage.tools_of_the_trade.title", "Tools of the Trade");
    add(
        "advancements.kindlingage.tools_of_the_trade.description",
        "Obtain a Flint Knife, Flint Hatchet, and Flint Pick.");
    add("advancements.kindlingage.where_theres_smoke.title", "Where There's Smoke");
    add(
        "advancements.kindlingage.where_theres_smoke.description",
        "Use Kindling to light a Hearth Pit.");
    add("advancements.kindlingage.make_camp.title", "Make Camp");
    add(
        "advancements.kindlingage.make_camp.description",
        "Sleep on a Reed Mat near a lit Hearth Pit.");
    add("advancements.kindlingage.new_age.title", "New Age");
    add(
        "advancements.kindlingage.new_age.description",
        "Obtain an Iron Ingot to move beyond the primitive log restriction.");
    add("advancements.kindlingage.gone_fishing.title", "Gone Fishing");
    add(
        "advancements.kindlingage.gone_fishing.description",
        "Collect a catch from a Fish Trap baited with Wild Seeds.");
    add("advancements.kindlingage.something_in_the_air.title", "Preserved Provisions");
    add(
        "advancements.kindlingage.something_in_the_air.description",
        "Obtain Jerky or Dried Fish. Use a Drying Rack to make either.");
    add("advancements.kindlingage.pot_luck.title", "Pot Luck");
    add(
        "advancements.kindlingage.pot_luck.description",
        "Use a Bowl to collect a cooked meal from a Clay Pot.");
    add(
        "message.kindlingage.woodcutting_tool_required",
        "You need a woodcutting tool to harvest logs. Reach the Iron Age to move beyond primitive tools.");

    add("recipe.kindlingage.air_drying", "Air Drying");
    add(
        "recipe.kindlingage.air_drying_sun",
        "Daylight under open sky. Speed varies by biome and weather.");
    add(
        "recipe.kindlingage.air_drying_heat",
        "Or right above a lit Hearth, lit campfire, or fire (normal or soul).");
    add("recipe.kindlingage.air_drying_time", "Base: %s s · With heat: %s s");
    add("recipe.kindlingage.chance", "Flint chance: %s per wash");
    add("recipe.kindlingage.clay_pot_cooking", "Clay Pot Cooking");
    add("recipe.kindlingage.clay_pot_washing", "Clay Pot Washing");
    add("recipe.kindlingage.drying", "Drying Rack");
    add("recipe.kindlingage.duration", "Time: %s s");
    add("recipe.kindlingage.flint_knapping", "Flint Knapping");
    add("recipe.kindlingage.hearth_time", "Hearth Pit cooking takes %s× the listed Campfire time.");
    add("recipe.kindlingage.knapping_other_surfaces", "Hover for surfaces without an item form.");
    add("recipe.kindlingage.knapping_surface", "The surface is not consumed.");
    add("recipe.kindlingage.knapping_use", "Right-click a stone surface with Flint.");
    add("recipe.kindlingage.servings", "Servings: %s (collect with bowls)");
    add("recipe.kindlingage.water", "Water consumed: %s mB");
    add("recipe.kindlingage.primitive_gathering", "Primitive Gathering");
    add("recipe.kindlingage.gathering_required_tool", "Required tool");
    add("recipe.kindlingage.gathering_use", "Right-click vegetation");
    add("recipe.kindlingage.gathering_consumed", "Consumes vegetation");
    add("recipe.kindlingage.gathering_chance", "Drop chance: %s");
    add("recipe.kindlingage.gathering_other_targets", "More vegetation (hover)");
    add("recipe.kindlingage.config_seed_chance", "Wild Seeds drop chance: %s");
    add(
        "recipe.kindlingage.hearth_config_info",
        "The server sets Hearth cooking speed. Hover over the Hearth Pit for the current multiplier.");
    add("recipe.kindlingage.server_config_unavailable", "Server recipe settings unavailable.");
  }
}
