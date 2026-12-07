package net.astralya.kindlingage.util;

import net.astralya.kindlingage.block.entity.custom.HearthPitBlockEntity;
import net.astralya.kindlingage.config.KindlingAgeConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

public final class ActiveCamp {
  private ActiveCamp() {}

  public static boolean contains(ServerLevel level, BlockPos pos) {
    int radius = KindlingAgeConfig.snapshot().activeCampRadius();
    ServerChunkCache chunks = level.getChunkSource();
    int minX = SectionPos.blockToSectionCoord(pos.getX() - radius);
    int maxX = SectionPos.blockToSectionCoord(pos.getX() + radius);
    int minZ = SectionPos.blockToSectionCoord(pos.getZ() - radius);
    int maxZ = SectionPos.blockToSectionCoord(pos.getZ() + radius);
    for (int x = minX; x <= maxX; x++) {
      for (int z = minZ; z <= maxZ; z++) {
        LevelChunk chunk = chunks.getChunkNow(x, z);
        if (chunk == null) {
          continue;
        }
        for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
          if (blockEntity instanceof HearthPitBlockEntity hearth
              && !hearth.isRemoved()
              && hearth.isBurning()
              && hearth.getBlockPos().distSqr(pos) <= radius * radius) {
            return true;
          }
        }
      }
    }
    return false;
  }
}
