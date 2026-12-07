package net.astralya.mixin;

import java.util.List;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(
    targets =
        "net.minecraft.client.renderer.chunk.ChunkRenderDispatcher$RenderChunk$RebuildTask$CompileResults")
interface ChunkCompileResultsAccessor {
  @Accessor("globalBlockEntities")
  List<BlockEntity> kindlingage$getGlobalBlockEntities();

  @Accessor("blockEntities")
  List<BlockEntity> kindlingage$getBlockEntities();
}
