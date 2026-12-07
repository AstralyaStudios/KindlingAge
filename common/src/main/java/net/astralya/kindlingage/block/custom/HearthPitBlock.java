package net.astralya.kindlingage.block.custom;

import net.astralya.kindlingage.advancement.ModAdvancement;
import net.astralya.kindlingage.block.entity.ModBlockEntityTypes;
import net.astralya.kindlingage.block.entity.custom.HearthPitBlockEntity;
import net.astralya.kindlingage.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class HearthPitBlock extends BaseEntityBlock {
  public static final BooleanProperty LIT = BlockStateProperties.LIT;
  public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

  public static final BooleanProperty DYING_FIRE = BooleanProperty.create("dying_fire");

  private static final VoxelShape SHAPE =
      Shapes.or(
          Shapes.box(0.1875D, 0.0D, 0.1875D, 0.8125D, 0.0625D, 0.8125D),
          Shapes.box(0.1875D, 0.0D, 0.0D, 0.8125D, 0.3125D, 0.1875D),
          Shapes.box(0.1875D, 0.0D, 0.8125D, 0.8125D, 0.3125D, 1.0D),
          Shapes.box(0.0D, 0.0D, 0.1875D, 0.1875D, 0.3125D, 0.8125D),
          Shapes.box(0.8125D, 0.0D, 0.1875D, 1.0D, 0.3125D, 0.8125D),
          Shapes.box(0.0D, 0.0D, 0.0D, 0.1875D, 0.1875D, 0.1875D),
          Shapes.box(0.8125D, 0.0D, 0.0D, 1.0D, 0.4375D, 0.1875D),
          Shapes.box(0.0D, 0.0D, 0.8125D, 0.1875D, 0.25D, 1.0D),
          Shapes.box(0.8125D, 0.0D, 0.8125D, 1.0D, 0.1875D, 1.0D));

  public static boolean isLitHearth(BlockState state) {
    return state.getBlock() instanceof HearthPitBlock && state.getValue(LIT);
  }

  public HearthPitBlock(Properties properties) {
    super(properties);
    registerDefaultState(
        stateDefinition
            .any()
            .setValue(LIT, false)
            .setValue(FACING, Direction.NORTH)
            .setValue(DYING_FIRE, false));
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(LIT, FACING, DYING_FIRE);
  }

  @Override
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
  }

  @Override
  public BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
  }

  @Override
  public BlockState mirror(BlockState state, Mirror mirror) {
    return state.rotate(mirror.getRotation(state.getValue(FACING)));
  }

  @Override
  public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new HearthPitBlockEntity(pos, state);
  }

  @Override
  public RenderShape getRenderShape(BlockState state) {
    return RenderShape.MODEL;
  }

  @Override
  public VoxelShape getShape(
      BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE;
  }

  @Override
  public VoxelShape getCollisionShape(
      BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE;
  }

  @Override
  public InteractionResult use(
      BlockState state,
      Level level,
      BlockPos pos,
      Player player,
      InteractionHand hand,
      BlockHitResult hit) {
    ItemStack held = player.getItemInHand(hand);

    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (!(blockEntity instanceof HearthPitBlockEntity hearthPit)) {
      return InteractionResult.PASS;
    }

    if (held.is(ModItems.KINDLING.get())) {
      if (level.isClientSide) {
        return InteractionResult.SUCCESS;
      }

      if (hearthPit.addKindling(player, held)) {
        boolean wasLit = state.getValue(LIT);
        if (!wasLit && hearthPit.isBurning()) {
          ModAdvancement.WHERE_THERES_SMOKE.awardInteraction(player);
        }
        if (wasLit && level instanceof ServerLevel serverLevel) {
          serverLevel.sendParticles(
              ParticleTypes.SMALL_FLAME,
              pos.getX() + 0.5D,
              pos.getY() + 0.23D,
              pos.getZ() + 0.5D,
              5,
              0.14D,
              0.04D,
              0.14D,
              0.025D);
        }
        level.playSound(
            null,
            pos,
            wasLit ? SoundEvents.CAMPFIRE_CRACKLE : SoundEvents.FLINTANDSTEEL_USE,
            SoundSource.BLOCKS,
            wasLit ? 0.32F : 0.8F,
            1.0F);
        player.awardStat(Stats.INTERACT_WITH_CAMPFIRE);
      }
      return InteractionResult.CONSUME;
    }

    if (held.is(Items.WATER_BUCKET) && state.getValue(LIT)) {
      if (level.isClientSide) {
        return InteractionResult.SUCCESS;
      }

      hearthPit.extinguish();
      if (!player.getAbilities().instabuild) {
        player.setItemInHand(hand, new ItemStack(Items.BUCKET));
      }
      level.playSound(
          null, pos, SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.BLOCKS, 0.8F, 1.0F);
      return InteractionResult.CONSUME;
    }

    CampfireCookingRecipe recipe = hearthPit.getCookableRecipe(held);
    if (!held.isEmpty() && recipe != null) {
      if (level.isClientSide) {
        return InteractionResult.SUCCESS;
      }

      int cookTime = HearthPitBlockEntity.adjustedCookTime(recipe.getCookingTime());
      if (hearthPit.insertItem(player, held, cookTime)) {
        player.awardStat(Stats.INTERACT_WITH_CAMPFIRE);
        return InteractionResult.CONSUME;
      }
    }

    if (level.isClientSide) {
      return hearthPit.canExtract() ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    if (hearthPit.extractItem(player)) {
      level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.3F, 1.0F);
      return InteractionResult.CONSUME;
    }

    return InteractionResult.PASS;
  }

  @Override
  public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
    if (!level.isClientSide
        && isLitHearth(state)
        && !ClayPotBlock.isMounted(level.getBlockState(pos.above()))) {
      super.entityInside(state, level, pos, entity);
    }
  }

  @Override
  public void onRemove(
      BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
    if (!level.isClientSide && !state.is(newState.getBlock())) {
      BlockEntity blockEntity = level.getBlockEntity(pos);
      if (blockEntity instanceof HearthPitBlockEntity hearthPit) {
        hearthPit.dropContents(level, pos);
      }
    }

    super.onRemove(state, level, pos, newState, movedByPiston);
  }

  @Override
  public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    if (state.getValue(LIT) && random.nextInt(10) == 0) {
      level.playLocalSound(
          pos.getX() + 0.5D,
          pos.getY() + 0.5D,
          pos.getZ() + 0.5D,
          SoundEvents.CAMPFIRE_CRACKLE,
          SoundSource.BLOCKS,
          0.5F + random.nextFloat(),
          0.6F + random.nextFloat() * 0.7F,
          false);
    }
  }

  @Override
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
      Level level, BlockState state, BlockEntityType<T> type) {
    if (level.isClientSide) {
      return createTickerHelper(
          type, ModBlockEntityTypes.HEARTH_PIT.get(), HearthPitBlockEntity::clientTick);
    }

    return createTickerHelper(
        type, ModBlockEntityTypes.HEARTH_PIT.get(), HearthPitBlockEntity::serverTick);
  }
}
