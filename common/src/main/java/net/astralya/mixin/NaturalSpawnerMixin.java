package net.astralya.mixin;

import net.astralya.kindlingage.config.KindlingAgeConfig;
import net.astralya.kindlingage.util.ActiveCamp;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(NaturalSpawner.class)
abstract class NaturalSpawnerMixin {
  @Inject(method = "isValidSpawnPostitionForType", at = @At("RETURN"), cancellable = true)
  private static void kindlingage$protectActiveCamp(
      ServerLevel level,
      MobCategory category,
      StructureManager structures,
      ChunkGenerator generator,
      MobSpawnSettings.SpawnerData spawn,
      BlockPos.MutableBlockPos pos,
      double distanceToPlayer,
      CallbackInfoReturnable<Boolean> result) {
    if (result.getReturnValueZ()
        && spawn.type.getCategory() == MobCategory.MONSTER
        && KindlingAgeConfig.snapshot().activeCampSpawnProtection()
        && ActiveCamp.contains(level, pos)) {
      result.setReturnValue(false);
    }
  }
}
