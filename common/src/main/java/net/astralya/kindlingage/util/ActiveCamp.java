package net.astralya.kindlingage.util;

import net.astralya.kindlingage.block.entity.custom.HearthPitBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

public final class ActiveCamp {
  private static final int RADIUS = 16;

  private ActiveCamp() {}

  public static boolean contains(ServerLevel level, BlockPos pos) {
    ServerChunkCache chunks = level.getChunkSource();
    int minX = SectionPos.blockToSectionCoord(pos.getX() - RADIUS);
    int maxX = SectionPos.blockToSectionCoord(pos.getX() + RADIUS);
    int minZ = SectionPos.blockToSectionCoord(pos.getZ() - RADIUS);
    int maxZ = SectionPos.blockToSectionCoord(pos.getZ() + RADIUS);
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
              && hearth.getBlockPos().distSqr(pos) <= RADIUS * RADIUS) {
            return true;
          }
        }
      }
    }
    return false;
  }
}
