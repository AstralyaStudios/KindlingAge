package net.astralya.kindlingage.neoforge;

import net.astralya.kindlingage.block.entity.custom.ClayPotBlockEntity;
import net.astralya.kindlingage.block.entity.custom.FishTrapBlockEntity;
import net.astralya.kindlingage.config.KindlingAgeCommonConfig;
import net.astralya.kindlingage.config.KindlingAgeConfig;
import net.astralya.kindlingage.item.custom.HuntingSpearItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

final class KindlingAgeNeoForgeConfig {
  private static final ModConfigSpec SPEC;

  private static final ModConfigSpec.DoubleValue HUNTING_SPEAR_SMALL_GAME_DAMAGE_MULTIPLIER;
  private static final ModConfigSpec.DoubleValue HUNTING_SPEAR_SMALL_GAME_DAMAGE_BONUS;
  private static final ModConfigSpec.IntValue WET_CLAY_POT_DURATION;
  private static final ModConfigSpec.IntValue FISH_TRAP_CATCH_INTERVAL;
  private static final ModConfigSpec.BooleanValue PREVENT_HAND_BREAKING_LOGS;

  private static final ModConfigSpec.IntValue HEARTH_FUEL_DURATION;
  private static final ModConfigSpec.DoubleValue HEARTH_COOKING_MULTIPLIER;
  private static final ModConfigSpec.IntValue ACTIVE_CAMP_RADIUS;
  private static final ModConfigSpec.BooleanValue ACTIVE_CAMP_SPAWN_PROTECTION;
  private static final ModConfigSpec.DoubleValue WILD_SEED_DROP_CHANCE;
  private static final ModConfigSpec.DoubleValue GRAVEL_WASHING_SUCCESS_CHANCE;

  static {
    ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

    builder.push(HuntingSpearItem.CONFIG_CATEGORY);

    HUNTING_SPEAR_SMALL_GAME_DAMAGE_MULTIPLIER =
        builder
            .comment(
                "Multiplier applied to Hunting Spear projectile damage when hitting entities in kindlingage:small_game. Set to 1.0 to disable.")
            .defineInRange(
                HuntingSpearItem.CONFIG_SMALL_GAME_DAMAGE_MULTIPLIER_KEY,
                HuntingSpearItem.DEFAULT_SMALL_GAME_DAMAGE_MULTIPLIER,
                HuntingSpearItem.MIN_SMALL_GAME_DAMAGE_MULTIPLIER,
                HuntingSpearItem.MAX_SMALL_GAME_DAMAGE_MULTIPLIER);

    HUNTING_SPEAR_SMALL_GAME_DAMAGE_BONUS =
        builder
            .comment(
                "Flat bonus added to Hunting Spear projectile damage when hitting entities in kindlingage:small_game. Set to 0.0 to disable.")
            .defineInRange(
                HuntingSpearItem.CONFIG_SMALL_GAME_DAMAGE_BONUS_KEY,
                HuntingSpearItem.DEFAULT_SMALL_GAME_DAMAGE_BONUS,
                HuntingSpearItem.MIN_SMALL_GAME_DAMAGE_BONUS,
                HuntingSpearItem.MAX_SMALL_GAME_DAMAGE_BONUS);

    builder.pop();
    builder.push(ClayPotBlockEntity.CONFIG_CATEGORY);

    WET_CLAY_POT_DURATION =
        builder
            .comment(
                "Time in ticks required to sun-dry a Wet Clay Pot. Fire or campfire halves this duration.")
            .defineInRange(
                ClayPotBlockEntity.CONFIG_WET_DURATION_KEY,
                ClayPotBlockEntity.DEFAULT_WET_DURATION,
                ClayPotBlockEntity.MIN_WET_DURATION,
                ClayPotBlockEntity.MAX_WET_DURATION);

    FISH_TRAP_CATCH_INTERVAL =
        builder
            .comment("Time in ticks between fish trap catches while baited and underwater.")
            .defineInRange(
                FishTrapBlockEntity.CONFIG_CATCH_INTERVAL_KEY,
                FishTrapBlockEntity.DEFAULT_CATCH_INTERVAL,
                FishTrapBlockEntity.MIN_CATCH_INTERVAL,
                FishTrapBlockEntity.MAX_CATCH_INTERVAL);

    builder.pop();
    builder.push(KindlingAgeConfig.PROGRESSION_CONFIG_CATEGORY);

    PREVENT_HAND_BREAKING_LOGS =
        builder
            .comment(KindlingAgeConfig.WOODCUTTING_CONFIG_DESCRIPTION)
            .define(KindlingAgeConfig.PREVENT_HAND_BREAKING_LOGS_KEY, false);

    builder.pop();
    builder.push("hearth");
    HEARTH_FUEL_DURATION =
        builder
            .comment(KindlingAgeCommonConfig.HEARTH_FUEL_DURATION_DESCRIPTION)
            .defineInRange(
                KindlingAgeCommonConfig.HEARTH_FUEL_DURATION_KEY,
                KindlingAgeCommonConfig.DEFAULT_HEARTH_FUEL_DURATION,
                KindlingAgeCommonConfig.MIN_HEARTH_FUEL_DURATION,
                KindlingAgeCommonConfig.MAX_HEARTH_FUEL_DURATION);
    HEARTH_COOKING_MULTIPLIER =
        builder
            .comment(KindlingAgeCommonConfig.HEARTH_COOKING_MULTIPLIER_DESCRIPTION)
            .defineInRange(
                KindlingAgeCommonConfig.HEARTH_COOKING_MULTIPLIER_KEY,
                KindlingAgeCommonConfig.DEFAULT_HEARTH_COOKING_MULTIPLIER,
                KindlingAgeCommonConfig.MIN_HEARTH_COOKING_MULTIPLIER,
                KindlingAgeCommonConfig.MAX_HEARTH_COOKING_MULTIPLIER);
    builder.pop();

    builder.push("camp");
    ACTIVE_CAMP_RADIUS =
        builder
            .comment(KindlingAgeCommonConfig.ACTIVE_CAMP_RADIUS_DESCRIPTION)
            .defineInRange(
                KindlingAgeCommonConfig.ACTIVE_CAMP_RADIUS_KEY,
                KindlingAgeCommonConfig.DEFAULT_ACTIVE_CAMP_RADIUS,
                KindlingAgeCommonConfig.MIN_ACTIVE_CAMP_RADIUS,
                KindlingAgeCommonConfig.MAX_ACTIVE_CAMP_RADIUS);
    ACTIVE_CAMP_SPAWN_PROTECTION =
        builder
            .comment(KindlingAgeCommonConfig.ACTIVE_CAMP_SPAWN_PROTECTION_DESCRIPTION)
            .define(
                KindlingAgeCommonConfig.ACTIVE_CAMP_SPAWN_PROTECTION_KEY,
                KindlingAgeCommonConfig.DEFAULT_ACTIVE_CAMP_SPAWN_PROTECTION);
    builder.pop();

    builder.push("gathering");
    WILD_SEED_DROP_CHANCE =
        builder
            .comment(KindlingAgeCommonConfig.WILD_SEED_DROP_CHANCE_DESCRIPTION)
            .defineInRange(
                KindlingAgeCommonConfig.WILD_SEED_DROP_CHANCE_KEY,
                KindlingAgeCommonConfig.DEFAULT_WILD_SEED_DROP_CHANCE,
                KindlingAgeCommonConfig.MIN_WILD_SEED_DROP_CHANCE,
                KindlingAgeCommonConfig.MAX_WILD_SEED_DROP_CHANCE);
    GRAVEL_WASHING_SUCCESS_CHANCE =
        builder
            .comment(KindlingAgeCommonConfig.GRAVEL_WASHING_SUCCESS_CHANCE_DESCRIPTION)
            .defineInRange(
                KindlingAgeCommonConfig.GRAVEL_WASHING_SUCCESS_CHANCE_KEY,
                KindlingAgeCommonConfig.DEFAULT_GRAVEL_WASHING_SUCCESS_CHANCE,
                KindlingAgeCommonConfig.MIN_GRAVEL_WASHING_SUCCESS_CHANCE,
                KindlingAgeCommonConfig.MAX_GRAVEL_WASHING_SUCCESS_CHANCE);
    builder.pop();

    SPEC = builder.build();
  }

  private KindlingAgeNeoForgeConfig() {}

  static void init(ModContainer modContainer, IEventBus modEventBus) {
    modContainer.registerConfig(ModConfig.Type.COMMON, SPEC);
    modEventBus.addListener(KindlingAgeNeoForgeConfig::onConfigLoading);
    modEventBus.addListener(KindlingAgeNeoForgeConfig::onConfigReloading);
  }

  private static void onConfigLoading(ModConfigEvent.Loading event) {
    if (event.getConfig().getSpec() == SPEC) {
      apply();
    }
  }

  private static void onConfigReloading(ModConfigEvent.Reloading event) {
    if (event.getConfig().getSpec() == SPEC) {
      apply();
    }
  }

  private static void apply() {
    KindlingAgeConfig.apply(
        new KindlingAgeCommonConfig.Values(
            HUNTING_SPEAR_SMALL_GAME_DAMAGE_MULTIPLIER.get(),
            HUNTING_SPEAR_SMALL_GAME_DAMAGE_BONUS.get(),
            WET_CLAY_POT_DURATION.get(),
            FISH_TRAP_CATCH_INTERVAL.get(),
            PREVENT_HAND_BREAKING_LOGS.get(),
            HEARTH_FUEL_DURATION.get(),
            HEARTH_COOKING_MULTIPLIER.get(),
            ACTIVE_CAMP_RADIUS.get(),
            ACTIVE_CAMP_SPAWN_PROTECTION.get(),
            WILD_SEED_DROP_CHANCE.get(),
            GRAVEL_WASHING_SUCCESS_CHANCE.get()));
  }
}
