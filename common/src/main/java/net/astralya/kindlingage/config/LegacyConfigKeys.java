package net.astralya.kindlingage.config;

import java.util.List;

public record LegacyConfigKeys(String canonical, List<String> aliases) {
  public static final List<LegacyConfigKeys> RENAMED =
      List.of(
          new LegacyConfigKeys(
              "tools.huntingSpearSmallGameDamageMultiplier",
              List.of("hunting_spear.smallGameDamageMultiplier", "tools.smallGameDamageMultiplier")),
          new LegacyConfigKeys(
              "tools.huntingSpearSmallGameDamageBonus",
              List.of("hunting_spear.smallGameDamageBonus", "tools.smallGameDamageBonus")),
          new LegacyConfigKeys(
              "blocks.wetClayPotDuration", List.of("clay_pot.wetClayPotDuration")),
          new LegacyConfigKeys(
              "blocks.fishTrapCatchInterval",
              List.of("fish_trap.catchInterval", "blocks.catchInterval")));
}
