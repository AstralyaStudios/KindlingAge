package net.astralya.mixin;

import net.astralya.kindlingage.block.entity.custom.ClayPotBlockEntity;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SectionCompiler.class)
abstract class SectionCompilerMixin {
  @Inject(method = "handleBlockEntity", at = @At("RETURN"))
  private void kindlingage$deduplicateMountedPot(
      SectionCompiler.Results results, BlockEntity blockEntity, CallbackInfo callback) {
    if (blockEntity instanceof ClayPotBlockEntity
        && results.globalBlockEntities.contains(blockEntity)) {
      results.blockEntities.remove(blockEntity);
    }
  }
}
