package net.astralya.kindlingage.fabric;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import net.astralya.kindlingage.KindlingAge;
import net.astralya.kindlingage.block.entity.custom.ClayPotBlockEntity;
import net.astralya.kindlingage.block.entity.custom.FishTrapBlockEntity;
import net.astralya.kindlingage.config.KindlingAgeCommonConfig;
import net.astralya.kindlingage.config.KindlingAgeConfig;
import net.astralya.kindlingage.config.LegacyConfigKeys;
import net.astralya.kindlingage.item.custom.HuntingSpearItem;
import net.fabricmc.loader.api.FabricLoader;

final class KindlingAgeFabricConfig {
  private static final String FILE_NAME = KindlingAge.MOD_ID + "-common.properties";

  private KindlingAgeFabricConfig() {}

  static void init() {
    Path configPath = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    KindlingAgeCommonConfig.Values values;
    try {
      values = read(configPath);
    } catch (IOException | IllegalArgumentException exception) {
      KindlingAge.LOGGER.error(
          "Failed to read Fabric config from {}. Using defaults.", configPath, exception);
      KindlingAgeConfig.reset();
      return;
    }
    KindlingAgeConfig.apply(values);
    write(configPath, KindlingAgeConfig.snapshot());
  }

  private static KindlingAgeCommonConfig.Values read(Path configPath) throws IOException {
    Properties properties = new Properties();
    if (Files.exists(configPath)) {
      try (InputStream inputStream = Files.newInputStream(configPath)) {
        properties.load(inputStream);
      }
    }

    migrateKeys(properties);
    KindlingAgeCommonConfig.Values defaults = KindlingAgeCommonConfig.defaults();
    return new KindlingAgeCommonConfig.Values(
        getDouble(
            properties,
            HuntingSpearItem.CONFIG_CATEGORY
                + "."
                + HuntingSpearItem.CONFIG_SMALL_GAME_DAMAGE_MULTIPLIER_KEY,
            defaults.huntingSpearSmallGameDamageMultiplier()),
        getDouble(
            properties,
            HuntingSpearItem.CONFIG_CATEGORY
                + "."
                + HuntingSpearItem.CONFIG_SMALL_GAME_DAMAGE_BONUS_KEY,
            defaults.huntingSpearSmallGameDamageBonus()),
        getInt(
            properties,
            ClayPotBlockEntity.CONFIG_CATEGORY + "." + ClayPotBlockEntity.CONFIG_WET_DURATION_KEY,
            defaults.wetClayPotDuration()),
        getInt(
            properties,
            FishTrapBlockEntity.CONFIG_CATEGORY
                + "."
                + FishTrapBlockEntity.CONFIG_CATCH_INTERVAL_KEY,
            defaults.fishTrapCatchInterval()),
        getBoolean(
            properties,
            KindlingAgeConfig.PROGRESSION_CONFIG_CATEGORY
                + "."
                + KindlingAgeConfig.PREVENT_HAND_BREAKING_LOGS_KEY,
            defaults.preventHandBreakingLogs()),
        getInt(
            properties,
            "hearth." + KindlingAgeCommonConfig.HEARTH_FUEL_DURATION_KEY,
            defaults.hearthFuelDuration()),
        getDouble(
            properties,
            "hearth." + KindlingAgeCommonConfig.HEARTH_COOKING_MULTIPLIER_KEY,
            defaults.hearthCookingMultiplier()),
        getInt(
            properties,
            "camp." + KindlingAgeCommonConfig.ACTIVE_CAMP_RADIUS_KEY,
            defaults.activeCampRadius()),
        getBoolean(
            properties,
            "camp." + KindlingAgeCommonConfig.ACTIVE_CAMP_SPAWN_PROTECTION_KEY,
            defaults.activeCampSpawnProtection()),
        getDouble(
            properties,
            "gathering." + KindlingAgeCommonConfig.WILD_SEED_DROP_CHANCE_KEY,
            defaults.wildSeedDropChance()),
        getDouble(
            properties,
            "gathering." + KindlingAgeCommonConfig.GRAVEL_WASHING_SUCCESS_CHANCE_KEY,
            defaults.gravelWashingSuccessChance()));
  }

  static void migrateKeys(Properties properties) {
    for (LegacyConfigKeys keys : LegacyConfigKeys.RENAMED) {
      for (String alias : keys.aliases()) {
        if (properties.containsKey(alias)) {
          properties.putIfAbsent(keys.canonical(), properties.remove(alias));
        }
      }
    }
  }

  private static void write(Path configPath, KindlingAgeCommonConfig.Values values) {
    Map<String, String> properties = new LinkedHashMap<>();
    properties.put(
        HuntingSpearItem.CONFIG_CATEGORY
            + "."
            + HuntingSpearItem.CONFIG_SMALL_GAME_DAMAGE_MULTIPLIER_KEY,
        Double.toString(values.huntingSpearSmallGameDamageMultiplier()));
    properties.put(
        HuntingSpearItem.CONFIG_CATEGORY
            + "."
            + HuntingSpearItem.CONFIG_SMALL_GAME_DAMAGE_BONUS_KEY,
        Double.toString(values.huntingSpearSmallGameDamageBonus()));
    properties.put(
        ClayPotBlockEntity.CONFIG_CATEGORY + "." + ClayPotBlockEntity.CONFIG_WET_DURATION_KEY,
        Integer.toString(values.wetClayPotDuration()));
    properties.put(
        FishTrapBlockEntity.CONFIG_CATEGORY + "." + FishTrapBlockEntity.CONFIG_CATCH_INTERVAL_KEY,
        Integer.toString(values.fishTrapCatchInterval()));
    properties.put(
        KindlingAgeConfig.PROGRESSION_CONFIG_CATEGORY
            + "."
            + KindlingAgeConfig.PREVENT_HAND_BREAKING_LOGS_KEY,
        Boolean.toString(values.preventHandBreakingLogs()));

    properties.put(
        "hearth." + KindlingAgeCommonConfig.HEARTH_FUEL_DURATION_KEY,
        Integer.toString(values.hearthFuelDuration()));
    properties.put(
        "hearth." + KindlingAgeCommonConfig.HEARTH_COOKING_MULTIPLIER_KEY,
        Double.toString(values.hearthCookingMultiplier()));
    properties.put(
        "camp." + KindlingAgeCommonConfig.ACTIVE_CAMP_RADIUS_KEY,
        Integer.toString(values.activeCampRadius()));
    properties.put(
        "camp." + KindlingAgeCommonConfig.ACTIVE_CAMP_SPAWN_PROTECTION_KEY,
        Boolean.toString(values.activeCampSpawnProtection()));
    properties.put(
        "gathering." + KindlingAgeCommonConfig.WILD_SEED_DROP_CHANCE_KEY,
        Double.toString(values.wildSeedDropChance()));
    properties.put(
        "gathering." + KindlingAgeCommonConfig.GRAVEL_WASHING_SUCCESS_CHANCE_KEY,
        Double.toString(values.gravelWashingSuccessChance()));

    Map<String, String> descriptions =
        Map.of(
            KindlingAgeConfig.PROGRESSION_CONFIG_CATEGORY
                + "."
                + KindlingAgeConfig.PREVENT_HAND_BREAKING_LOGS_KEY,
            KindlingAgeConfig.WOODCUTTING_CONFIG_DESCRIPTION,
            "hearth." + KindlingAgeCommonConfig.HEARTH_FUEL_DURATION_KEY,
            KindlingAgeCommonConfig.HEARTH_FUEL_DURATION_DESCRIPTION,
            "hearth." + KindlingAgeCommonConfig.HEARTH_COOKING_MULTIPLIER_KEY,
            KindlingAgeCommonConfig.HEARTH_COOKING_MULTIPLIER_DESCRIPTION,
            "camp." + KindlingAgeCommonConfig.ACTIVE_CAMP_RADIUS_KEY,
            KindlingAgeCommonConfig.ACTIVE_CAMP_RADIUS_DESCRIPTION,
            "camp." + KindlingAgeCommonConfig.ACTIVE_CAMP_SPAWN_PROTECTION_KEY,
            KindlingAgeCommonConfig.ACTIVE_CAMP_SPAWN_PROTECTION_DESCRIPTION,
            "gathering." + KindlingAgeCommonConfig.WILD_SEED_DROP_CHANCE_KEY,
            KindlingAgeCommonConfig.WILD_SEED_DROP_CHANCE_DESCRIPTION,
            "gathering." + KindlingAgeCommonConfig.GRAVEL_WASHING_SUCCESS_CHANCE_KEY,
            KindlingAgeCommonConfig.GRAVEL_WASHING_SUCCESS_CHANCE_DESCRIPTION);

    StringBuilder content = new StringBuilder("# Kindling Age common configuration\n");
    String previousCategory = "";
    for (Map.Entry<String, String> entry : properties.entrySet()) {
      String key = entry.getKey();
      String category = key.substring(0, key.indexOf('.'));
      if (!category.equals(previousCategory)) {
        content.append('\n');
        previousCategory = category;
      }
      String description = descriptions.get(key);
      if (description != null) {
        content.append("# ").append(description).append('\n');
      }
      content.append(key).append('=').append(entry.getValue()).append('\n');
    }

    try {
      Files.createDirectories(configPath.getParent());
      Path temporary =
          Files.createTempFile(configPath.getParent(), FILE_NAME, ".tmp");
      try {
        Files.writeString(temporary, content, StandardCharsets.ISO_8859_1);
        Files.move(temporary, configPath, StandardCopyOption.ATOMIC_MOVE);
      } finally {
        Files.deleteIfExists(temporary);
      }
    } catch (IOException exception) {
      KindlingAge.LOGGER.error("Failed to write Fabric config to {}", configPath, exception);
    }
  }

  private static double getDouble(Properties properties, String key, double fallback) {
    String raw = properties.getProperty(key);
    if (raw == null) {
      return fallback;
    }

    try {
      return Double.parseDouble(raw);
    } catch (NumberFormatException exception) {
      KindlingAge.LOGGER.warn("Invalid double config value for {}: {}", key, raw);
      return fallback;
    }
  }

  private static int getInt(Properties properties, String key, int fallback) {
    String raw = properties.getProperty(key);
    if (raw == null) {
      return fallback;
    }

    try {
      return Integer.parseInt(raw);
    } catch (NumberFormatException exception) {
      KindlingAge.LOGGER.warn("Invalid integer config value for {}: {}", key, raw);
      return fallback;
    }
  }

  private static boolean getBoolean(Properties properties, String key, boolean fallback) {
    String raw = properties.getProperty(key);
    if (raw == null) {
      return fallback;
    }

    if ("true".equalsIgnoreCase(raw) || "false".equalsIgnoreCase(raw)) {
      return Boolean.parseBoolean(raw);
    }

    KindlingAge.LOGGER.warn("Invalid boolean config value for {}: {}", key, raw);
    return fallback;
  }
}
