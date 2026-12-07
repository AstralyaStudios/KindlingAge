package net.astralya.kindlingage.item.custom;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class FlintInteractions {
  private FlintInteractions() {}

  static boolean spawnResource(ServerLevel level, Vec3 position, ItemStack stack) {
    ItemEntity drop = new ItemEntity(level, position.x, position.y, position.z, stack);
    drop.setDefaultPickUpDelay();
    return level.addFreshEntity(drop);
  }

  static void play(
      ServerLevel level,
      Vec3 position,
      BlockState state,
      SoundEvent sound,
      float volume,
      float pitch) {
    level.playSound(
        null, position.x, position.y, position.z, sound, SoundSource.BLOCKS, volume, pitch);
    level.sendParticles(
        new BlockParticleOption(ParticleTypes.BLOCK, state),
        position.x,
        position.y,
        position.z,
        6,
        0.10D,
        0.10D,
        0.10D,
        0.04D);
  }
}
