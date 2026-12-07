package net.astralya.kindlingage.client.renderer.blockentity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.function.Function;
import net.astralya.kindlingage.KindlingAge;
import net.astralya.kindlingage.block.custom.HearthPitBlock;
import net.astralya.kindlingage.block.entity.custom.HearthPitBlockEntity;
import net.astralya.kindlingage.util.ModTags;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class HearthPitBlockEntityRenderer
    implements BlockEntityRenderer<HearthPitBlockEntity> {
  public static final ResourceLocation STICK_MODEL =
      new ResourceLocation(KindlingAge.MOD_ID, "block/hearth_pit_cooking_stick");

  public static final ResourceLocation SEED_TRAY_MODEL =
      new ResourceLocation(KindlingAge.MOD_ID, "block/hearth_pit_seed_tray");

  private static final float STICK_Y = 5.5F / 16.0F;
  private static final float SEED_Y = 6.75F / 16.0F;
  private static final float STICK_Z = 0.5F;
  private static final float[] SLOT_X = {5.0F / 16.0F, 11.0F / 16.0F};
  private static final float[] SLOT_YAW = {65.0F, 115.0F};
  private static final float[] SLOT_TILT = {-17.5F, 10.0F};
  private static final float ITEM_SCALE = 0.4F;

  private final ItemRenderer itemRenderer;
  private final ModelBlockRenderer blockRenderer;
  private final Function<ResourceLocation, BakedModel> models;

  public HearthPitBlockEntityRenderer(
      BlockEntityRendererProvider.Context context, Function<ResourceLocation, BakedModel> models) {
    this.itemRenderer = context.getItemRenderer();
    this.blockRenderer = context.getBlockRenderDispatcher().getModelRenderer();
    this.models = models;
  }

  @Override
  public void render(
      HearthPitBlockEntity blockEntity,
      float partialTick,
      PoseStack poseStack,
      MultiBufferSource buffer,
      int packedLight,
      int packedOverlay) {
    Level level = blockEntity.getLevel();
    if (blockEntity.getItems().stream().allMatch(ItemStack::isEmpty)) {
      return;
    }

    BlockState state = blockEntity.getBlockState();
    Direction facing = state.getValue(HearthPitBlock.FACING);
    poseStack.pushPose();
    poseStack.translate(0.5F, 0.0F, 0.5F);
    poseStack.mulPose(Axis.YP.rotationDegrees(rotationForNorthBasis(facing)));
    poseStack.translate(-0.5F, 0.0F, -0.5F);

    renderModel(poseStack, buffer, state, models.apply(STICK_MODEL), packedLight, packedOverlay);

    int seed = (int) blockEntity.getBlockPos().asLong();
    for (int slot = 0; slot < HearthPitBlockEntity.SLOT_COUNT; slot++) {
      ItemStack stack = blockEntity.getItems().get(slot);
      if (stack.isEmpty()) {
        continue;
      }

      boolean seeds = stack.is(ModTags.Items.HEARTH_SEEDS);
      boolean fish = stack.is(ModTags.Items.HEARTH_FISH);
      if (seeds) {
        poseStack.pushPose();
        poseStack.translate(SLOT_X[slot] - 0.5F, 0.0F, 0.0F);
        renderModel(
            poseStack, buffer, state, models.apply(SEED_TRAY_MODEL), packedLight, packedOverlay);
        poseStack.popPose();
      }

      poseStack.pushPose();
      poseStack.translate(SLOT_X[slot], seeds ? SEED_Y : STICK_Y, STICK_Z);
      float scale = ITEM_SCALE;
      if (seeds || fish) {
        poseStack.mulPose(Axis.YP.rotationDegrees(seeds ? 12.0F : -45.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
        scale = seeds ? 0.22F : 0.34F;
      } else {
        poseStack.mulPose(Axis.YP.rotationDegrees(SLOT_YAW[slot]));
        poseStack.mulPose(Axis.ZP.rotationDegrees(SLOT_TILT[slot]));
        if (stack.is(ModTags.Items.HEARTH_MUSHROOMS)) {
          scale = 0.25F;
        } else if (stack.is(ModTags.Items.HEARTH_MEAT)) {
          scale = 0.38F;
        }
      }
      poseStack.scale(scale, scale, scale);
      itemRenderer.renderStatic(
          stack,
          ItemDisplayContext.NONE,
          packedLight,
          packedOverlay,
          poseStack,
          buffer,
          level,
          seed + slot);
      poseStack.popPose();
    }

    poseStack.popPose();
  }

  private void renderModel(
      PoseStack poseStack,
      MultiBufferSource buffer,
      BlockState state,
      BakedModel model,
      int packedLight,
      int packedOverlay) {
    blockRenderer.renderModel(
        poseStack.last(),
        buffer.getBuffer(Sheets.solidBlockSheet()),
        state,
        model,
        1.0F,
        1.0F,
        1.0F,
        packedLight,
        packedOverlay);
  }

  static float rotationForNorthBasis(Direction facing) {
    return switch (facing) {
      case NORTH -> 0.0F;
      case SOUTH -> 180.0F;
      case EAST -> 90.0F;
      case WEST -> -90.0F;
      default -> 0.0F;
    };
  }
}
