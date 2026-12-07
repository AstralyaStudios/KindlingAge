package net.astralya.kindlingage.util;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

public final class SunlightCheck {
  private final Level level;
  private final boolean needsRainCheck;
  private final float peakMultiplier;

  public SunlightCheck(Level level, BlockPos pos) {
    this.level = level;

    Biome biome = level.getBiome(pos).value();
    needsRainCheck = biome.hasPrecipitation();
    float tempEffect = 0.3F * (0.8F - biome.getBaseTemperature());
    float humidityEffect = needsRainCheck ? -0.15F : 0.0F;
    peakMultiplier = 1.0F + tempEffect + humidityEffect;
  }

  public float getGenerationMultiplier(BlockPos pos) {
    if (!level.dimensionType().hasSkyLight() || level.getSkyDarken() >= 4 || !level.canSeeSky(pos)) {
      return 0.0F;
    }

    if (needsRainCheck && (level.isRaining() || level.isThundering())) {
      return peakMultiplier * 0.2F;
    }

    return peakMultiplier;
  }
}
