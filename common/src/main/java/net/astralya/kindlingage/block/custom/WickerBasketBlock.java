package net.astralya.kindlingage.block.custom;

import com.mojang.serialization.MapCodec;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.InteractionEvent;
import net.astralya.kindlingage.block.entity.custom.WickerBasketBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class WickerBasketBlock extends BaseEntityBlock {
  public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
  public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
  public static final MapCodec<WickerBasketBlock> CODEC = simpleCodec(WickerBasketBlock::new);
  public static final double INTERIOR_BASE_Y = 2.0D / 16.0D;

  private static final double INNER_EDGE = 1.0D / 16.0D;
  private static final double INNER_WIDTH = 1.0D - 2.0D * INNER_EDGE;
  private static final double RIM_HEIGHT = 8.0D / 16.0D;
  private static final VoxelShape CLOSED_SHAPE =
      Shapes.box(0.0D, 0.0D, 0.0D, 1.0D, RIM_HEIGHT, 1.0D);
  private static final VoxelShape OPEN_SHAPE =
      Shapes.or(
          Shapes.box(0.0D, 0.0D, 0.0D, 1.0D, INTERIOR_BASE_Y, 1.0D),
          Shapes.box(0.0D, INTERIOR_BASE_Y, 0.0D, 1.0D, RIM_HEIGHT, INNER_EDGE),
          Shapes.box(0.0D, INTERIOR_BASE_Y, 1.0D - INNER_EDGE, 1.0D, RIM_HEIGHT, 1.0D),
          Shapes.box(0.0D, INTERIOR_BASE_Y, INNER_EDGE, INNER_EDGE, RIM_HEIGHT, 1.0D - INNER_EDGE),
          Shapes.box(
              1.0D - INNER_EDGE, INTERIOR_BASE_Y, INNER_EDGE, 1.0D, RIM_HEIGHT, 1.0D - INNER_EDGE));

  public WickerBasketBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(
        stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false));
  }

  @Override
  protected MapCodec<? extends BaseEntityBlock> codec() {
    return CODEC;
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, OPEN);
  }

  @Override
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    return this.defaultBlockState()
        .setValue(FACING, context.getHorizontalDirection().getOpposite());
  }

  @Override
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
  }

  @Override
  protected RenderShape getRenderShape(BlockState state) {
    return RenderShape.MODEL;
  }

  @Override
  protected VoxelShape getShape(
      BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return state.getValue(OPEN) ? OPEN_SHAPE : CLOSED_SHAPE;
  }

  @Override
  protected VoxelShape getCollisionShape(
      BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return state.getValue(OPEN) ? OPEN_SHAPE : CLOSED_SHAPE;
  }

  @Override
  public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new WickerBasketBlockEntity(pos, state);
  }

  public static float modelRotation(Direction facing) {
    return switch (facing) {
      case NORTH -> 180.0F;
      case EAST -> 90.0F;
      case WEST -> -90.0F;
      default -> 0.0F;
    };
  }

  public static double storageCenter(int index, int divisions) {
    return INNER_EDGE + INNER_WIDTH * (index + 0.5D) / divisions;
  }

  private static int storageIndex(double coordinate, int divisions) {
    return Math.clamp(
        Mth.floor((coordinate - INNER_EDGE) * divisions / INNER_WIDTH), 0, divisions - 1);
  }

  private static int storagePosition(BlockState state, BlockPos pos, BlockHitResult hit) {
    Vec3 local =
        hit.getLocation()
            .subtract(pos.getCenter())
            .yRot(-modelRotation(state.getValue(FACING)) * Mth.DEG_TO_RAD);
    int columns = WickerBasketBlockEntity.COLUMNS;
    int column = storageIndex(local.x + 0.5D, columns);
    int row = storageIndex(local.z + 0.5D, WickerBasketBlockEntity.SIZE / columns);
    return row * columns + column;
  }

  public static void registerLidInteraction() {
    InteractionEvent.RIGHT_CLICK_BLOCK.register(WickerBasketBlock::toggleLid);
  }

  private static EventResult toggleLid(
      Player player, InteractionHand hand, BlockPos pos, Direction face) {
    if (hand != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || player.isSpectator()) {
      return EventResult.pass();
    }

    Level level = player.level();
    BlockState state = level.getBlockState(pos);
    if (!(state.getBlock() instanceof WickerBasketBlock)) {
      return EventResult.pass();
    }

    if (level instanceof ServerLevel) {
      if (!level.mayInteract(player, pos)) {
        return EventResult.interruptFalse();
      }
      if (level.setBlock(pos, state.cycle(OPEN), Block.UPDATE_ALL)) {
        level.playSound(
            null,
            pos,
            SoundEvents.BAMBOO_WOOD_TRAPDOOR_CLOSE,
            SoundSource.BLOCKS,
            0.35F,
            state.getValue(OPEN) ? 0.95F : 1.1F);
      }
    }
    return EventResult.interruptTrue();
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
    if (stack.isEmpty() || !state.getValue(OPEN) || player.isShiftKeyDown()) {
      return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    if (level.isClientSide) {
      return ItemInteractionResult.SUCCESS;
    }
    if (level.getBlockEntity(pos) instanceof WickerBasketBlockEntity basket) {
      if (basket.insert(storagePosition(state, pos, hit), stack)) {
        level.playSound(null, pos, SoundEvents.BAMBOO_HIT, SoundSource.BLOCKS, 0.45F, 1.0F);
      } else {
        level.playSound(
            null, pos, SoundEvents.BAMBOO_WOOD_BUTTON_CLICK_OFF, SoundSource.BLOCKS, 0.25F, 0.85F);
      }
    }
    return ItemInteractionResult.CONSUME;
  }

  @Override
  protected InteractionResult useWithoutItem(
      BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
    if (!state.getValue(OPEN) || player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()) {
      return InteractionResult.PASS;
    }
    if (level.isClientSide) {
      return InteractionResult.SUCCESS;
    }
    if (level.getBlockEntity(pos) instanceof WickerBasketBlockEntity basket) {
      ItemStack stack = basket.take(storagePosition(state, pos, hit));
      if (!stack.isEmpty()) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        level.playSound(null, pos, SoundEvents.GRASS_STEP, SoundSource.BLOCKS, 0.4F, 1.1F);
      }
    }
    return InteractionResult.CONSUME;
  }

  @Override
  public void onRemove(
      BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
    if (!level.isClientSide && !state.is(newState.getBlock())) {
      BlockEntity blockEntity = level.getBlockEntity(pos);
      if (blockEntity instanceof WickerBasketBlockEntity basket) {
        basket.dropContents(level, pos);
        level.updateNeighbourForOutputSignal(pos, this);
      }
    }

    super.onRemove(state, level, pos, newState, movedByPiston);
  }

  @Override
  protected boolean hasAnalogOutputSignal(BlockState state) {
    return true;
  }

  @Override
  protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof WickerBasketBlockEntity basket) {
      return basket.getComparatorSignal();
    }

    return 0;
  }
}
