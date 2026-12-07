package net.astralya.kindlingage.config;

import net.astralya.kindlingage.block.entity.custom.ClayPotBlockEntity;
import net.astralya.kindlingage.block.entity.custom.FishTrapBlockEntity;
import net.astralya.kindlingage.item.custom.HuntingSpearItem;

public final class KindlingAgeCommonConfig {
  public static final String HEARTH_FUEL_DURATION_KEY = "hearthFuelDuration";
  public static final String HEARTH_FUEL_DURATION_DESCRIPTION =
      "Burn time in ticks provided by one Kindling.";
  public static final int DEFAULT_HEARTH_FUEL_DURATION = 6000;
  public static final int MIN_HEARTH_FUEL_DURATION = 1;
  public static final int MAX_HEARTH_FUEL_DURATION = 1_728_000;
  public static final String HEARTH_COOKING_MULTIPLIER_KEY = "hearthCookingMultiplier";
  public static final String HEARTH_COOKING_MULTIPLIER_DESCRIPTION =
      "Hearth cooking time relative to a vanilla Campfire recipe.";
  public static final double DEFAULT_HEARTH_COOKING_MULTIPLIER = 1.5;
  public static final double MIN_HEARTH_COOKING_MULTIPLIER = 0.1;
  public static final double MAX_HEARTH_COOKING_MULTIPLIER = 10.0;
  public static final String ACTIVE_CAMP_RADIUS_KEY = "activeCampRadius";
  public static final String ACTIVE_CAMP_RADIUS_DESCRIPTION =
      "Active camp radius in blocks around a lit Hearth Pit.";
  public static final int DEFAULT_ACTIVE_CAMP_RADIUS = 16;
  public static final int MIN_ACTIVE_CAMP_RADIUS = 1;
  public static final int MAX_ACTIVE_CAMP_RADIUS = 64;
  public static final String ACTIVE_CAMP_SPAWN_PROTECTION_KEY = "activeCampSpawnProtection";
  public static final String ACTIVE_CAMP_SPAWN_PROTECTION_DESCRIPTION =
      "Prevent natural hostile mob spawns within active camps.";
  public static final boolean DEFAULT_ACTIVE_CAMP_SPAWN_PROTECTION = true;
  public static final String WILD_SEED_DROP_CHANCE_KEY = "wildSeedDropChance";
  public static final String WILD_SEED_DROP_CHANCE_DESCRIPTION =
      "Wild Seeds drop probability per eligible plant.";
  public static final double DEFAULT_WILD_SEED_DROP_CHANCE = 0.5;
  public static final double MIN_WILD_SEED_DROP_CHANCE = 0.0;
  public static final double MAX_WILD_SEED_DROP_CHANCE = 1.0;
  public static final String GRAVEL_WASHING_SUCCESS_CHANCE_KEY = "gravelWashingSuccessChance";
  public static final String GRAVEL_WASHING_SUCCESS_CHANCE_DESCRIPTION =
      "Flint drop probability per Gravel wash.";
  public static final double DEFAULT_GRAVEL_WASHING_SUCCESS_CHANCE = 0.5;
  public static final double MIN_GRAVEL_WASHING_SUCCESS_CHANCE = 0.0;
  public static final double MAX_GRAVEL_WASHING_SUCCESS_CHANCE = 1.0;

  private KindlingAgeCommonConfig() {}

  public static Values defaults() {
    return new Values(
        HuntingSpearItem.DEFAULT_SMALL_GAME_DAMAGE_MULTIPLIER,
        HuntingSpearItem.DEFAULT_SMALL_GAME_DAMAGE_BONUS,
        ClayPotBlockEntity.DEFAULT_WET_DURATION,
        FishTrapBlockEntity.DEFAULT_CATCH_INTERVAL,
        false,
        DEFAULT_HEARTH_FUEL_DURATION,
        DEFAULT_HEARTH_COOKING_MULTIPLIER,
        DEFAULT_ACTIVE_CAMP_RADIUS,
        DEFAULT_ACTIVE_CAMP_SPAWN_PROTECTION,
        DEFAULT_WILD_SEED_DROP_CHANCE,
        DEFAULT_GRAVEL_WASHING_SUCCESS_CHANCE);
  }

  public static Values sanitize(Values values) {
    return new Values(
        clamp(
            values.huntingSpearSmallGameDamageMultiplier(),
            HuntingSpearItem.MIN_SMALL_GAME_DAMAGE_MULTIPLIER,
            HuntingSpearItem.MAX_SMALL_GAME_DAMAGE_MULTIPLIER),
        clamp(
            values.huntingSpearSmallGameDamageBonus(),
            HuntingSpearItem.MIN_SMALL_GAME_DAMAGE_BONUS,
            HuntingSpearItem.MAX_SMALL_GAME_DAMAGE_BONUS),
        clamp(
            values.wetClayPotDuration(),
            ClayPotBlockEntity.MIN_WET_DURATION,
            ClayPotBlockEntity.MAX_WET_DURATION),
        clamp(
            values.fishTrapCatchInterval(),
            FishTrapBlockEntity.MIN_CATCH_INTERVAL,
            FishTrapBlockEntity.MAX_CATCH_INTERVAL),
        values.preventHandBreakingLogs(),
        clamp(values.hearthFuelDuration(), MIN_HEARTH_FUEL_DURATION, MAX_HEARTH_FUEL_DURATION),
        finiteClamp(
            values.hearthCookingMultiplier(),
            MIN_HEARTH_COOKING_MULTIPLIER,
            MAX_HEARTH_COOKING_MULTIPLIER,
            DEFAULT_HEARTH_COOKING_MULTIPLIER),
        clamp(values.activeCampRadius(), MIN_ACTIVE_CAMP_RADIUS, MAX_ACTIVE_CAMP_RADIUS),
        values.activeCampSpawnProtection(),
        finiteClamp(
            values.wildSeedDropChance(),
            MIN_WILD_SEED_DROP_CHANCE,
            MAX_WILD_SEED_DROP_CHANCE,
            DEFAULT_WILD_SEED_DROP_CHANCE),
        finiteClamp(
            values.gravelWashingSuccessChance(),
            MIN_GRAVEL_WASHING_SUCCESS_CHANCE,
            MAX_GRAVEL_WASHING_SUCCESS_CHANCE,
            DEFAULT_GRAVEL_WASHING_SUCCESS_CHANCE));
  }

  private static double finiteClamp(double value, double min, double max, double fallback) {
    return Double.isFinite(value) ? clamp(value, min, max) : fallback;
  }

  private static double clamp(double value, double min, double max) {
    if (Double.isNaN(value)) {
      return min;
    }
    return Math.max(min, Math.min(value, max));
  }

  private static int clamp(int value, int min, int max) {
    return Math.max(min, Math.min(value, max));
  }

  public record Values(
      double huntingSpearSmallGameDamageMultiplier,
      double huntingSpearSmallGameDamageBonus,
      int wetClayPotDuration,
      int fishTrapCatchInterval,
      boolean preventHandBreakingLogs,
      int hearthFuelDuration,
      double hearthCookingMultiplier,
      int activeCampRadius,
      boolean activeCampSpawnProtection,
      double wildSeedDropChance,
      double gravelWashingSuccessChance) {}
}
