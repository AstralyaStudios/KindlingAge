package net.astralya.kindlingage.util;

import net.astralya.kindlingage.block.custom.ClayPotBlock;
import net.astralya.kindlingage.block.custom.HearthPitBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class MountedPotClipContext extends ClipContext {
  private final ClipContext original;

  public MountedPotClipContext(ClipContext original, Entity entity) {
    super(original.getFrom(), original.getTo(), Block.OUTLINE, Fluid.NONE, entity);
    this.original = original;
  }

  @Override
  public VoxelShape getBlockShape(BlockState state, BlockGetter level, BlockPos pos) {
    VoxelShape shape = original.getBlockShape(state, level, pos);
    if (state.getBlock() instanceof HearthPitBlock) {
      BlockPos above = pos.above();
      BlockState pot = level.getBlockState(above);
      if (ClayPotBlock.isMounted(pot)) {
        VoxelShape lowerPot =
            Shapes.join(
                original.getBlockShape(pot, level, above).move(0.0D, 1.0D, 0.0D),
                Shapes.block(),
                BooleanOp.AND);
        return Shapes.or(shape, lowerPot);
      }
    }
    return shape;
  }

  @Override
  public VoxelShape getFluidShape(FluidState state, BlockGetter level, BlockPos pos) {
    return original.getFluidShape(state, level, pos);
  }

  public BlockHitResult resolvePotHit(BlockGetter level, BlockHitResult hit) {
    BlockPos pos = hit.getBlockPos();
    if (hit.getType() == HitResult.Type.BLOCK
        && level.getBlockState(pos).getBlock() instanceof HearthPitBlock) {
      BlockPos above = pos.above();
      BlockState pot = level.getBlockState(above);
      if (ClayPotBlock.isMounted(pot)) {
        BlockHitResult potHit =
            original.getBlockShape(pot, level, above).clip(getFrom(), getTo(), above);
        if (potHit != null
            && potHit.getLocation().y < above.getY()
            && potHit.getLocation().distanceToSqr(hit.getLocation()) < 1.0E-12D) {
          return potHit;
        }
      }
    }
    return hit;
  }
}
