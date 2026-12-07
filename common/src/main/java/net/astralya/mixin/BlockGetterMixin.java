package net.astralya.mixin;

import net.astralya.kindlingage.block.custom.ClayPotBlock;
import net.astralya.kindlingage.block.custom.HearthPitBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockGetter.class)
interface BlockGetterMixin {
  @Inject(method = "method_17743", at = @At("RETURN"), cancellable = true)
  private void kindlingage$clipMountedPot(
      ClipContext context, BlockPos pos, CallbackInfoReturnable<BlockHitResult> result) {
    BlockGetter level = (BlockGetter) this;
    if (!(level.getBlockState(pos).getBlock() instanceof HearthPitBlock)) {
      return;
    }

    BlockPos potPos = pos.above();
    BlockState pot = level.getBlockState(potPos);
    if (!ClayPotBlock.isMounted(pot)) {
      return;
    }

    Vec3 from = context.getFrom();
    BlockHitResult potHit =
        context.getBlockShape(pot, level, potPos).clip(from, context.getTo(), potPos);
    BlockHitResult original = result.getReturnValue();
    if (potHit != null
        && potHit.getLocation().y < potPos.getY()
        && (original == null
            || from.distanceToSqr(potHit.getLocation())
                < from.distanceToSqr(original.getLocation()))) {
      result.setReturnValue(potHit);
    }
  }
}
