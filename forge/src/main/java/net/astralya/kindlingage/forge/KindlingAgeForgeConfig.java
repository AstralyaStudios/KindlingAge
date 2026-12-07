package net.astralya.kindlingage.forge;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.toml.TomlParser;
import com.electronwill.nightconfig.toml.TomlWriter;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.astralya.kindlingage.KindlingAge;
import net.astralya.kindlingage.block.entity.custom.ClayPotBlockEntity;
import net.astralya.kindlingage.block.entity.custom.FishTrapBlockEntity;
import net.astralya.kindlingage.config.KindlingAgeCommonConfig;
import net.astralya.kindlingage.config.KindlingAgeConfig;
import net.astralya.kindlingage.config.LegacyConfigKeys;
import net.astralya.kindlingage.item.custom.HuntingSpearItem;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.loading.FMLPaths;

final class KindlingAgeForgeConfig {
  private static final String FILE_NAME = KindlingAge.MOD_ID + "-common.toml";
  private static final ForgeConfigSpec SPEC;

  private static final ForgeConfigSpec.DoubleValue HUNTING_SPEAR_SMALL_GAME_DAMAGE_MULTIPLIER;
  private static final ForgeConfigSpec.DoubleValue HUNTING_SPEAR_SMALL_GAME_DAMAGE_BONUS;
  private static final ForgeConfigSpec.IntValue WET_CLAY_POT_DURATION;
  private static final ForgeConfigSpec.IntValue FISH_TRAP_CATCH_INTERVAL;
  private static final ForgeConfigSpec.BooleanValue PREVENT_HAND_BREAKING_LOGS;

  private static final ForgeConfigSpec.IntValue HEARTH_FUEL_DURATION;
  private static final ForgeConfigSpec.DoubleValue HEARTH_COOKING_MULTIPLIER;
  private static final ForgeConfigSpec.IntValue ACTIVE_CAMP_RADIUS;
  private static final ForgeConfigSpec.BooleanValue ACTIVE_CAMP_SPAWN_PROTECTION;
  private static final ForgeConfigSpec.DoubleValue WILD_SEED_DROP_CHANCE;
  private static final ForgeConfigSpec.DoubleValue GRAVEL_WASHING_SUCCESS_CHANCE;

  static {
    ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

    builder.push(HuntingSpearItem.CONFIG_CATEGORY);
    HUNTING_SPEAR_SMALL_GAME_DAMAGE_MULTIPLIER =
        builder
            .comment(
                "Multiplier applied to Hunting Spear projectile damage when hitting small game.")
            .defineInRange(
                HuntingSpearItem.CONFIG_SMALL_GAME_DAMAGE_MULTIPLIER_KEY,
                HuntingSpearItem.DEFAULT_SMALL_GAME_DAMAGE_MULTIPLIER,
                HuntingSpearItem.MIN_SMALL_GAME_DAMAGE_MULTIPLIER,
                HuntingSpearItem.MAX_SMALL_GAME_DAMAGE_MULTIPLIER);
    HUNTING_SPEAR_SMALL_GAME_DAMAGE_BONUS =
        builder
            .comment("Flat bonus added to Hunting Spear projectile damage when hitting small game.")
            .defineInRange(
                HuntingSpearItem.CONFIG_SMALL_GAME_DAMAGE_BONUS_KEY,
                HuntingSpearItem.DEFAULT_SMALL_GAME_DAMAGE_BONUS,
                HuntingSpearItem.MIN_SMALL_GAME_DAMAGE_BONUS,
                HuntingSpearItem.MAX_SMALL_GAME_DAMAGE_BONUS);
    builder.pop();

    builder.push(ClayPotBlockEntity.CONFIG_CATEGORY);
    WET_CLAY_POT_DURATION =
        builder
            .comment("Time in ticks required to sun-dry a Wet Clay Pot.")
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

  private KindlingAgeForgeConfig() {}

  static void init(IEventBus modEventBus) {
    // Forge corrects unknown keys before posting its config-loading event.
    Path path = FMLPaths.CONFIGDIR.get().resolve(FILE_NAME);
    try {
      migrateFile(path);
    } catch (IOException | RuntimeException exception) {
      throw new IllegalStateException(
          "Could not migrate Kindling Age configuration at " + path, exception);
    }
    ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, SPEC, FILE_NAME);
    modEventBus.addListener(KindlingAgeForgeConfig::onConfigLoading);
    modEventBus.addListener(KindlingAgeForgeConfig::onConfigReloading);
  }

  static void migrateFile(Path path) throws IOException {
    if (!Files.exists(path)) {
      return;
    }

    CommentedConfig config;
    try (Reader reader = Files.newBufferedReader(path)) {
      config = new TomlParser().parse(reader);
    }

    boolean changed = false;
    for (LegacyConfigKeys keys : LegacyConfigKeys.RENAMED) {
      for (String alias : keys.aliases()) {
        if (!config.contains(alias)) {
          continue;
        }
        if (!config.contains(keys.canonical())) {
          config.set(keys.canonical(), config.get(alias));
          config.setComment(keys.canonical(), config.getComment(alias));
        }
        config.remove(alias);
        config.removeComment(alias);
        changed = true;
      }
    }

    if (changed) {
      Path temporary = Files.createTempFile(path.getParent(), FILE_NAME, ".tmp");
      try {
        try (Writer writer = Files.newBufferedWriter(temporary)) {
          new TomlWriter().write(config, writer);
        }
        Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE);
      } finally {
        Files.deleteIfExists(temporary);
      }
    }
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
