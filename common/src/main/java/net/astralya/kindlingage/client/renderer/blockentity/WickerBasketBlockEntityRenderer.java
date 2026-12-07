package net.astralya.kindlingage.client.renderer.blockentity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.astralya.kindlingage.block.custom.WickerBasketBlock;
import net.astralya.kindlingage.block.entity.custom.WickerBasketBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class WickerBasketBlockEntityRenderer
    implements BlockEntityRenderer<WickerBasketBlockEntity> {
  private static final float FLAT_SCALE = 0.20F;
  private static final float VOLUME_SCALE = 0.195F;

  private final ItemRenderer itemRenderer;

  public WickerBasketBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    itemRenderer = context.getItemRenderer();
  }

  @Override
  public void render(
      WickerBasketBlockEntity basket,
      float partialTick,
      PoseStack poseStack,
      MultiBufferSource buffer,
      int packedLight,
      int packedOverlay) {
    if (!basket.getBlockState().getValue(WickerBasketBlock.OPEN)) {
      return;
    }

    float rotation =
        WickerBasketBlock.modelRotation(basket.getBlockState().getValue(WickerBasketBlock.FACING));
    int seed = (int) basket.getBlockPos().asLong();
    poseStack.pushPose();
    poseStack.translate(0.5D, 0.0D, 0.5D);
    poseStack.mulPose(Axis.YP.rotationDegrees(rotation));
    poseStack.translate(-0.5D, 0.0D, -0.5D);

    for (int slot = 0; slot < WickerBasketBlockEntity.SIZE; slot++) {
      ItemStack stack = basket.getItem(slot);
      if (stack.isEmpty()) {
        continue;
      }

      int columns = WickerBasketBlockEntity.COLUMNS;
      double x = WickerBasketBlock.storageCenter(slot % columns, columns);
      double z =
          WickerBasketBlock.storageCenter(slot / columns, WickerBasketBlockEntity.SIZE / columns);
      BakedModel model = itemRenderer.getModel(stack, basket.getLevel(), null, seed + slot);
      boolean hasVolume = model.isGui3d() || model.isCustomRenderer();
      float scale = hasVolume ? VOLUME_SCALE : FLAT_SCALE;
      double baseOffset = hasVolume ? scale / 2.0F : scale / 32.0F;

      poseStack.pushPose();
      poseStack.translate(x, WickerBasketBlock.INTERIOR_BASE_Y + baseOffset + 0.001D, z);
      poseStack.mulPose(Axis.YP.rotationDegrees(slot % 2 == 0 ? -4.0F : 4.0F));
      if (!hasVolume) {
        poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
      }
      poseStack.scale(scale, scale, scale);
      itemRenderer.render(
          stack,
          ItemDisplayContext.NONE,
          false,
          poseStack,
          buffer,
          packedLight,
          packedOverlay,
          model);
      poseStack.popPose();
    }

    poseStack.popPose();
  }
}
