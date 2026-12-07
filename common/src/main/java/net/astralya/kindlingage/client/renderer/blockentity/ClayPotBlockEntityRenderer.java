package net.astralya.kindlingage.client.renderer.blockentity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.function.Supplier;
import net.astralya.kindlingage.KindlingAge;
import net.astralya.kindlingage.block.custom.ClayPotBlock;
import net.astralya.kindlingage.block.custom.HearthPitBlock;
import net.astralya.kindlingage.block.entity.custom.ClayPotBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class ClayPotBlockEntityRenderer implements BlockEntityRenderer<ClayPotBlockEntity> {
  public static final ResourceLocation POT_SUPPORTS_MODEL =
      ResourceLocation.fromNamespaceAndPath(KindlingAge.MOD_ID, "block/hearth_pit_pot_supports");

  private static final ResourceLocation WATER_SPRITE_ID =
      ResourceLocation.fromNamespaceAndPath("minecraft", "block/water_still");

  private static final float[] INGREDIENT_X = {0.375F, 0.625F, 0.625F, 0.375F};
  private static final float[] INGREDIENT_Z = {0.375F, 0.625F, 0.375F, 0.625F};
  private static final float[] INGREDIENT_YAW = {18.0F, 117.0F, 213.0F, 298.0F};
  private static final float[] INGREDIENT_TILT = {75.0F, 82.0F, 72.0F, 80.0F};
  private static final float INGREDIENT_SCALE = 0.17F;

  private final ItemRenderer itemRenderer;
  private final BlockRenderDispatcher blockRenderer;
  private final Supplier<BakedModel> potSupportsModel;

  public ClayPotBlockEntityRenderer(
      BlockEntityRendererProvider.Context context, Supplier<BakedModel> potSupportsModel) {
    this.itemRenderer = context.getItemRenderer();
    this.blockRenderer = context.getBlockRenderDispatcher();
    this.potSupportsModel = potSupportsModel;
  }

  @Override
  public boolean shouldRenderOffScreen(ClayPotBlockEntity blockEntity) {
    return ClayPotBlock.isMounted(blockEntity.getBlockState());
  }

  public AABB getRenderBoundingBox(BlockEntity blockEntity) {
    AABB bounds = new AABB(blockEntity.getBlockPos());
    return ClayPotBlock.isMounted(blockEntity.getBlockState())
        ? bounds.expandTowards(0.0D, -1.0D, 0.0D)
        : bounds;
  }

  @Override
  public void render(
      ClayPotBlockEntity blockEntity,
      float partialTicks,
      PoseStack poseStack,
      MultiBufferSource buffer,
      int packedLight,
      int packedOverlay) {
    Level level = blockEntity.getLevel();
    if (level == null) {
      return;
    }

    boolean mounted = ClayPotBlock.isMounted(blockEntity.getBlockState());
    poseStack.pushPose();
    if (mounted) {
      renderMountedPot(blockEntity, level, poseStack, buffer, packedLight, packedOverlay);
    }

    boolean hasWater = blockEntity.hasVisibleLiquid();
    float waterSurface = blockEntity.getWaterSurfaceHeight();
    float ingredientY = hasWater ? waterSurface + 0.022F : 0.11F + blockEntity.getMountOffset();
    int seed = (int) blockEntity.getBlockPos().asLong();
    for (int slot = 0; slot < ClayPotBlockEntity.MAX_DISPLAY_INGREDIENTS; slot++) {
      ItemStack stack = blockEntity.getDisplayIngredient(slot);
      if (stack.isEmpty()) {
        continue;
      }

      poseStack.pushPose();
      poseStack.translate(INGREDIENT_X[slot], ingredientY, INGREDIENT_Z[slot]);
      poseStack.mulPose(Axis.YP.rotationDegrees(INGREDIENT_YAW[slot]));
      poseStack.mulPose(Axis.XP.rotationDegrees(INGREDIENT_TILT[slot]));
      poseStack.scale(INGREDIENT_SCALE, INGREDIENT_SCALE, INGREDIENT_SCALE);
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

    if (!hasWater) {
      poseStack.popPose();
      return;
    }

    int waterColor = BiomeColors.getAverageWaterColor(level, blockEntity.getBlockPos());
    int mealColor = blockEntity.getMealColor();
    float tint = blockEntity.getMealColorProgress();
    float r = Mth.lerp(tint, (waterColor >> 16) & 255, (mealColor >> 16) & 255) / 255.0F;
    float g = Mth.lerp(tint, (waterColor >> 8) & 255, (mealColor >> 8) & 255) / 255.0F;
    float b = Mth.lerp(tint, waterColor & 255, mealColor & 255) / 255.0F;

    TextureAtlasSprite sprite =
        Minecraft.getInstance()
            .getModelManager()
            .getAtlas(InventoryMenu.BLOCK_ATLAS)
            .getSprite(WATER_SPRITE_ID);

    float u0 = sprite.getU0();
    float u1 = sprite.getU1();
    float v0 = sprite.getV0();
    float v1 = sprite.getV1();

    float inset = 4.01F / 16.0F;
    float maxX = 1.0F - inset;
    float maxZ = 1.0F - inset;

    VertexConsumer consumer = buffer.getBuffer(RenderType.translucent());
    PoseStack.Pose pose = poseStack.last();

    float alpha = 0.85F;

    putVertex(
        consumer,
        pose,
        inset,
        waterSurface,
        inset,
        r,
        g,
        b,
        alpha,
        u0,
        v0,
        packedLight,
        packedOverlay,
        0.0F,
        1.0F,
        0.0F);
    putVertex(
        consumer,
        pose,
        inset,
        waterSurface,
        maxZ,
        r,
        g,
        b,
        alpha,
        u0,
        v1,
        packedLight,
        packedOverlay,
        0.0F,
        1.0F,
        0.0F);
    putVertex(
        consumer,
        pose,
        maxX,
        waterSurface,
        maxZ,
        r,
        g,
        b,
        alpha,
        u1,
        v1,
        packedLight,
        packedOverlay,
        0.0F,
        1.0F,
        0.0F);
    putVertex(
        consumer,
        pose,
        maxX,
        waterSurface,
        inset,
        r,
        g,
        b,
        alpha,
        u1,
        v0,
        packedLight,
        packedOverlay,
        0.0F,
        1.0F,
        0.0F);
    poseStack.popPose();
  }

  private void renderMountedPot(
      ClayPotBlockEntity pot,
      Level level,
      PoseStack poseStack,
      MultiBufferSource buffer,
      int packedLight,
      int packedOverlay) {
    BlockPos hearthPos = pot.getBlockPos().below();
    BlockState hearth = level.getBlockState(hearthPos);
    VertexConsumer consumer = buffer.getBuffer(Sheets.solidBlockSheet());
    if (hearth.getBlock() instanceof HearthPitBlock) {
      float yaw =
          HearthPitBlockEntityRenderer.rotationForNorthBasis(hearth.getValue(CampfireBlock.FACING));
      poseStack.rotateAround(Axis.YP.rotationDegrees(yaw), 0.5F, 0.0F, 0.5F);
      poseStack.pushPose();
      poseStack.translate(0.0D, -1.0D, 0.0D);
      blockRenderer
          .getModelRenderer()
          .renderModel(
              poseStack.last(),
              consumer,
              hearth,
              potSupportsModel.get(),
              1.0F,
              1.0F,
              1.0F,
              LevelRenderer.getLightColor(level, hearthPos),
              packedOverlay);
      poseStack.popPose();
    }

    BlockState state = pot.getBlockState();
    poseStack.pushPose();
    poseStack.translate(0.0D, pot.getMountOffset(), 0.0D);
    blockRenderer
        .getModelRenderer()
        .renderModel(
            poseStack.last(),
            consumer,
            state,
            blockRenderer.getBlockModel(state),
            1.0F,
            1.0F,
            1.0F,
            packedLight,
            packedOverlay);
    poseStack.popPose();
  }

  private static void putVertex(
      VertexConsumer consumer,
      PoseStack.Pose pose,
      float x,
      float y,
      float z,
      float r,
      float g,
      float b,
      float a,
      float u,
      float v,
      int packedLight,
      int packedOverlay,
      float nx,
      float ny,
      float nz) {
    consumer.addVertex(pose.pose(), x, y, z);
    consumer.setColor(r, g, b, a);
    consumer.setUv(u, v);
    consumer.setOverlay(packedOverlay);
    consumer.setLight(packedLight);
    consumer.setNormal(pose, nx, ny, nz);
  }
}
