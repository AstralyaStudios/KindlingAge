package net.astralya.kindlingage.fabric;

import net.astralya.kindlingage.block.ModBlocks;
import net.astralya.kindlingage.block.entity.ModBlockEntityTypes;
import net.astralya.kindlingage.client.renderer.blockentity.ClayPotBlockEntityRenderer;
import net.astralya.kindlingage.client.renderer.blockentity.DryingRackBlockEntityRenderer;
import net.astralya.kindlingage.client.renderer.blockentity.FishTrapBlockEntityRenderer;
import net.astralya.kindlingage.client.renderer.blockentity.HearthPitBlockEntityRenderer;
import net.astralya.kindlingage.client.renderer.blockentity.WickerBasketBlockEntityRenderer;
import net.astralya.kindlingage.client.renderer.entity.ThrownSpearRenderer;
import net.astralya.kindlingage.config.GameplayConfigSync;
import net.astralya.kindlingage.entity.ModEntityTypes;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.model.loading.v1.FabricBakedModelManager;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public final class KindlingAgeFabricClient implements ClientModInitializer {
  @Override
  public void onInitializeClient() {
    GameplayConfigSync.initClient();
    ModelLoadingPlugin.register(
        context ->
            context.addModels(
                HearthPitBlockEntityRenderer.STICK_MODEL,
                HearthPitBlockEntityRenderer.SEED_TRAY_MODEL,
                ClayPotBlockEntityRenderer.POT_SUPPORTS_MODEL));

    BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.WICKER_BASKET.get(), RenderType.cutout());
    BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.HEARTH_PIT.get(), RenderType.cutout());
    BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.REED_MAT.get(), RenderType.cutout());

    EntityRendererRegistry.register(ModEntityTypes.THROWN_SPEAR.get(), ThrownSpearRenderer::new);

    BlockEntityRenderers.register(
        ModBlockEntityTypes.CLAY_POT.get(),
        context ->
            new ClayPotBlockEntityRenderer(
                context,
                () ->
                    ((FabricBakedModelManager) Minecraft.getInstance().getModelManager())
                        .getModel(ClayPotBlockEntityRenderer.POT_SUPPORTS_MODEL)));
    BlockEntityRenderers.register(
        ModBlockEntityTypes.DRYING_RACK.get(), DryingRackBlockEntityRenderer::new);
    BlockEntityRenderers.register(
        ModBlockEntityTypes.FISH_TRAP.get(), FishTrapBlockEntityRenderer::new);
    BlockEntityRenderers.register(
        ModBlockEntityTypes.WICKER_BASKET.get(), WickerBasketBlockEntityRenderer::new);
    BlockEntityRenderers.register(
        ModBlockEntityTypes.HEARTH_PIT.get(),
        context ->
            new HearthPitBlockEntityRenderer(
                context,
                model ->
                    ((FabricBakedModelManager) Minecraft.getInstance().getModelManager())
                        .getModel(model)));
  }
}
