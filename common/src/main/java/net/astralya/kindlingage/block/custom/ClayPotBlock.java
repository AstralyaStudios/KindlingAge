package net.astralya.kindlingage.block.custom;

import com.mojang.serialization.MapCodec;
import net.astralya.kindlingage.advancement.ModAdvancement;
import net.astralya.kindlingage.block.entity.ModBlockEntityTypes;
import net.astralya.kindlingage.block.entity.custom.ClayPotBlockEntity;
import net.astralya.kindlingage.config.KindlingAgeConfig;
import net.astralya.kindlingage.item.ModItems;
import net.astralya.kindlingage.item.custom.ReedScoopItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class ClayPotBlock extends BaseEntityBlock {
  public static final MapCodec<ClayPotBlock> CODEC = simpleCodec(ClayPotBlock::new);

  public static final BooleanProperty MOUNTED = BooleanProperty.create("mounted");
  public static final float MOUNTED_OFFSET = -4.0F / 16.0F;

  private static final int BUCKET_MB = 1000;
  public static final int WASHING_WATER_MB = 250;
  private static final int BOTTLE_MB = 250;

  private static final VoxelShape SHAPE =
      Shapes.or(
          Shapes.box(0.1875, 0, 0.1875, 0.8125, 0.0625, 0.8125),
          Shapes.box(0.75, 0.0625, 0.1875, 0.8125, 0.4375, 0.8125),
          Shapes.box(0.25, 0.0625, 0.1875, 0.75, 0.4375, 0.25),
          Shapes.box(0.25, 0.0625, 0.75, 0.75, 0.4375, 0.8125),
          Shapes.box(0.1875, 0.0625, 0.1875, 0.25, 0.4375, 0.8125),
          Shapes.box(0.25, 0.4375, 0.75, 0.75, 0.5625, 0.875),
          Shapes.box(0.25, 0.4375, 0.125, 0.75, 0.5625, 0.25),
          Shapes.box(0.125, 0.4375, 0.125, 0.25, 0.5625, 0.875),
          Shapes.box(0.75, 0.4375, 0.125, 0.875, 0.5625, 0.875));

  private static final VoxelShape MOUNTED_SHAPE = SHAPE.move(0.0D, MOUNTED_OFFSET, 0.0D);

  public ClayPotBlock(Properties properties) {
    super(properties);
    registerDefaultState(stateDefinition.any().setValue(MOUNTED, false));
  }

  public static boolean isMounted(BlockState state) {
    return state.getBlock() instanceof ClayPotBlock && state.getValue(MOUNTED);
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(MOUNTED);
  }

  @Override
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockState support = context.getLevel().getBlockState(context.getClickedPos().below());
    return defaultBlockState().setValue(MOUNTED, support.getBlock() instanceof HearthPitBlock);
  }

  @Override
  protected BlockState updateShape(
      BlockState state,
      Direction direction,
      BlockState neighborState,
      LevelAccessor level,
      BlockPos pos,
      BlockPos neighborPos) {
    if (direction == Direction.DOWN) {
      return state.setValue(MOUNTED, neighborState.getBlock() instanceof HearthPitBlock);
    }
    return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
  }

  @Override
  protected MapCodec<? extends BaseEntityBlock> codec() {
    return CODEC;
  }

  @Override
  protected RenderShape getRenderShape(BlockState state) {
    return isMounted(state) ? RenderShape.ENTITYBLOCK_ANIMATED : RenderShape.MODEL;
  }

  @Override
  public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new ClayPotBlockEntity(pos, state);
  }

  @Override
  protected VoxelShape getShape(
      BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return isMounted(state) ? MOUNTED_SHAPE : SHAPE;
  }

  @Override
  protected VoxelShape getCollisionShape(
      BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return isMounted(state) ? MOUNTED_SHAPE : SHAPE;
  }

  @Override
  protected ItemInteractionResult useItemOn(
      ItemStack stack,
      BlockState state,
      Level level,
      BlockPos pos,
      Player player,
      InteractionHand hand,
      BlockHitResult hit) {
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (!(blockEntity instanceof ClayPotBlockEntity pot)
        || stack.isEmpty()
        || stack.getItem() instanceof ReedScoopItem) {
      return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    boolean waterBucket = stack.is(Items.WATER_BUCKET);
    boolean emptyBucket = stack.is(Items.BUCKET);
    boolean glassBottle = stack.is(Items.GLASS_BOTTLE);
    boolean rottenFlesh = stack.is(Items.ROTTEN_FLESH);
    boolean gravel = stack.is(Items.GRAVEL);
    boolean bowl = stack.is(Items.BOWL);

    if (!(waterBucket || emptyBucket || glassBottle || rottenFlesh || gravel || bowl)
        && !pot.hasMealContents()
        && !HearthPitBlock.isLitHearth(level.getBlockState(pos.below()))) {
      return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    if (!(level instanceof ServerLevel serverLevel)) {
      return ItemInteractionResult.SUCCESS;
    }

    if (rottenFlesh || gravel) {
      if (pot.drainWater(WASHING_WATER_MB)) {
        stack.shrink(1);
        ItemStack result =
            rottenFlesh
                ? new ItemStack(ModItems.SOAKED_HIDE.get())
                : (level.random.nextFloat()
                        < KindlingAgeConfig.snapshot().gravelWashingSuccessChance()
                    ? new ItemStack(Items.FLINT)
                    : ItemStack.EMPTY);
        if (!result.isEmpty() && !player.getInventory().add(result)) {
          player.drop(result, false);
        }
        level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.25F, 1.2F);
        serverLevel.sendParticles(
            ParticleTypes.SPLASH,
            pos.getX() + 0.5D,
            pos.getY() + pot.getWaterSurfaceHeight() + 0.08D,
            pos.getZ() + 0.5D,
            5,
            0.12D,
            0.04D,
            0.12D,
            0.02D);
      }
      return ItemInteractionResult.CONSUME;
    }

    if (bowl) {
      ItemStack serving = pot.takeServing();
      if (!serving.isEmpty()) {
        player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, serving, false));
        ModAdvancement.POT_LUCK.awardInteraction(player);
        level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.4F, 0.9F);
        return ItemInteractionResult.CONSUME;
      }
    }

    if (waterBucket) {
      if (pot.fillWater(BUCKET_MB)) {
        if (!player.getAbilities().instabuild) {
          player.setItemInHand(
              hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
        }

        level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
      }

      return ItemInteractionResult.CONSUME;
    }

    if (emptyBucket) {
      if (pot.drainWater(BUCKET_MB)) {
        if (!player.getAbilities().instabuild) {
          player.setItemInHand(
              hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.WATER_BUCKET)));
        }

        level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
      }

      return ItemInteractionResult.CONSUME;
    }

    if (glassBottle && pot.drainWater(BOTTLE_MB)) {
      if (!player.getAbilities().instabuild) {
        player.setItemInHand(
            hand, ItemUtils.createFilledResult(stack, player, createWaterBottle()));
      }

      level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    if (!glassBottle && pot.insertIngredient(player, stack)) {
      level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 0.25F, 1.12F);
    }
    return ItemInteractionResult.CONSUME;
  }

  @Override
  protected InteractionResult useWithoutItem(
      BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
    if (!player.isShiftKeyDown()
        || !player.getMainHandItem().isEmpty()
        || !(level.getBlockEntity(pos) instanceof ClayPotBlockEntity pot)) {
      return InteractionResult.PASS;
    }
    if (level.isClientSide) {
      return InteractionResult.SUCCESS;
    }
    return pot.retrieveIngredient(player) ? InteractionResult.CONSUME : InteractionResult.PASS;
  }

  @Override
  protected void onRemove(
      BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
    if (!level.isClientSide
        && !state.is(newState.getBlock())
        && level.getBlockEntity(pos) instanceof ClayPotBlockEntity pot) {
      pot.dropUncommittedIngredients(level, pos);
    }
    super.onRemove(state, level, pos, newState, movedByPiston);
  }

  @Override
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
      Level level, BlockState state, BlockEntityType<T> type) {
    return level.isClientSide
        ? createTickerHelper(
            type, ModBlockEntityTypes.CLAY_POT.get(), ClayPotBlockEntity::clientTick)
        : createTickerHelper(
            type, ModBlockEntityTypes.CLAY_POT.get(), ClayPotBlockEntity::serverTick);
  }

  private static ItemStack createWaterBottle() {
    ItemStack bottle = new ItemStack(Items.POTION);
    bottle.set(DataComponents.POTION_CONTENTS, PotionContents.EMPTY.withPotion(Potions.WATER));
    return bottle;
  }
}
