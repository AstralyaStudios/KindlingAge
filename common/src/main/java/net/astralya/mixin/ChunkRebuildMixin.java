package net.astralya.mixin;

import net.astralya.kindlingage.block.entity.custom.ClayPotBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
    targets = "net.minecraft.client.renderer.chunk.ChunkRenderDispatcher$RenderChunk$RebuildTask")
abstract class ChunkRebuildMixin {
  @Inject(method = "handleBlockEntity", at = @At("RETURN"))
  private void kindlingage$deduplicateMountedPot(
      @Coerce Object results, BlockEntity blockEntity, CallbackInfo callback) {
    if (blockEntity instanceof ClayPotBlockEntity) {
      ChunkCompileResultsAccessor compiled = (ChunkCompileResultsAccessor) results;
      if (compiled.kindlingage$getGlobalBlockEntities().contains(blockEntity)) {
        compiled.kindlingage$getBlockEntities().remove(blockEntity);
      }
    }
  }
}
