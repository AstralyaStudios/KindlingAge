package net.astralya.kindlingage.forge;

import net.astralya.kindlingage.KindlingAge;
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
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(
    modid = KindlingAge.MOD_ID,
    bus = Mod.EventBusSubscriber.Bus.MOD,
    value = Dist.CLIENT)
public final class KindlingAgeForgeClient {
  private KindlingAgeForgeClient() {}

  @SubscribeEvent
  public static void onClientSetup(FMLClientSetupEvent event) {
    GameplayConfigSync.initClient();
    event.enqueueWork(
        () -> {
          ItemBlockRenderTypes.setRenderLayer(ModBlocks.WICKER_BASKET.get(), RenderType.cutout());
          ItemBlockRenderTypes.setRenderLayer(ModBlocks.HEARTH_PIT.get(), RenderType.cutout());
          ItemBlockRenderTypes.setRenderLayer(ModBlocks.REED_MAT.get(), RenderType.cutout());
          EntityRenderers.register(ModEntityTypes.THROWN_SPEAR.get(), ThrownSpearRenderer::new);
        });
  }

  @SubscribeEvent
  public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
    event.registerBlockEntityRenderer(
        ModBlockEntityTypes.CLAY_POT.get(),
        context ->
            new ClayPotBlockEntityRenderer(
                context,
                () ->
                    Minecraft.getInstance()
                        .getModelManager()
                        .getModel(ClayPotBlockEntityRenderer.POT_SUPPORTS_MODEL)));
    event.registerBlockEntityRenderer(
        ModBlockEntityTypes.DRYING_RACK.get(), DryingRackBlockEntityRenderer::new);
    event.registerBlockEntityRenderer(
        ModBlockEntityTypes.FISH_TRAP.get(), FishTrapBlockEntityRenderer::new);
    event.registerBlockEntityRenderer(
        ModBlockEntityTypes.WICKER_BASKET.get(), WickerBasketBlockEntityRenderer::new);
    event.registerBlockEntityRenderer(
        ModBlockEntityTypes.HEARTH_PIT.get(),
        context ->
            new HearthPitBlockEntityRenderer(
                context, model -> Minecraft.getInstance().getModelManager().getModel(model)));
  }

  @SubscribeEvent
  public static void registerAdditionalModels(ModelEvent.RegisterAdditional event) {
    event.register(HearthPitBlockEntityRenderer.STICK_MODEL);
    event.register(HearthPitBlockEntityRenderer.SEED_TRAY_MODEL);
    event.register(ClayPotBlockEntityRenderer.POT_SUPPORTS_MODEL);
  }
}
