package net.astralya.kindlingage.block.custom;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.astralya.kindlingage.advancement.ModAdvancement;
import net.astralya.kindlingage.block.entity.ModBlockEntityTypes;
import net.astralya.kindlingage.block.entity.custom.HearthPitBlockEntity;
import net.astralya.kindlingage.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class HearthPitBlock extends CampfireBlock {
  @SuppressWarnings("unchecked")
  public static final MapCodec<HearthPitBlock> CODEC = simpleCodec(HearthPitBlock::new);

  public static final BooleanProperty DYING_FIRE = BooleanProperty.create("dying_fire");
  private static final VoxelShape SHAPE = makeShape();

  public static VoxelShape makeShape() {
    return Shapes.or(
        Shapes.box(0.1875D, 0.0D, 0.1875D, 0.8125D, 0.0625D, 0.8125D),
        Shapes.box(0.1875D, 0.0D, 0.0D, 0.8125D, 0.3125D, 0.1875D),
        Shapes.box(0.1875D, 0.0D, 0.8125D, 0.8125D, 0.3125D, 1.0D),
        Shapes.box(0.0D, 0.0D, 0.1875D, 0.1875D, 0.3125D, 0.8125D),
        Shapes.box(0.8125D, 0.0D, 0.1875D, 1.0D, 0.3125D, 0.8125D),
        Shapes.box(0.0D, 0.0D, 0.0D, 0.1875D, 0.1875D, 0.1875D),
        Shapes.box(0.8125D, 0.0D, 0.0D, 1.0D, 0.4375D, 0.1875D),
        Shapes.box(0.0D, 0.0D, 0.8125D, 0.1875D, 0.25D, 1.0D),
        Shapes.box(0.8125D, 0.0D, 0.8125D, 1.0D, 0.1875D, 1.0D));
  }

  public static boolean isLitHearth(BlockState state) {
    return state.getBlock() instanceof HearthPitBlock
        && state.getValue(LIT)
        && !state.getValue(WATERLOGGED);
  }

  public HearthPitBlock(Properties properties) {
    super(true, 1, properties);
    registerDefaultState(defaultBlockState().setValue(DYING_FIRE, false));
  }

  @Override
  @SuppressWarnings("unchecked")
  public MapCodec<CampfireBlock> codec() {
    return (MapCodec<CampfireBlock>) (MapCodec<?>) CODEC;
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    super.createBlockStateDefinition(builder);
    builder.add(DYING_FIRE);
  }

  @Override
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    return super.getStateForPlacement(context).setValue(LIT, false);
  }

  @Override
  public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new HearthPitBlockEntity(pos, state);
  }

  @Override
  protected VoxelShape getShape(
      BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE;
  }

  @Override
  protected VoxelShape getCollisionShape(
      BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE;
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
    if (!(blockEntity instanceof HearthPitBlockEntity hearthPit)) {
      return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    if (stack.is(ModItems.KINDLING.get())) {
      if (level.isClientSide) {
        return ItemInteractionResult.sidedSuccess(true);
      }

      if (hearthPit.addKindling(player, stack)) {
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

      return ItemInteractionResult.CONSUME;
    }

    Optional<RecipeHolder<CampfireCookingRecipe>> recipe = hearthPit.getCookableRecipe(stack);
    if (recipe.isEmpty()) {
      return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    if (level.isClientSide) {
      return ItemInteractionResult.CONSUME;
    }

    int cookTime = HearthPitBlockEntity.adjustedCookTime(recipe.get().value().getCookingTime());
    if (hearthPit.placeFood(player, stack, cookTime)) {
      player.awardStat(Stats.INTERACT_WITH_CAMPFIRE);
      return ItemInteractionResult.SUCCESS;
    }

    return ItemInteractionResult.CONSUME;
  }

  @Override
  public boolean placeLiquid(
      LevelAccessor level, BlockPos pos, BlockState state, FluidState fluidState) {
    boolean placed = super.placeLiquid(level, pos, state, fluidState);
    if (placed && !level.isClientSide()) {
      BlockEntity blockEntity = level.getBlockEntity(pos);
      if (blockEntity instanceof HearthPitBlockEntity hearthPit) {
        hearthPit.extinguish();
      }
    }
    return placed;
  }

  @Override
  protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
    if (!level.isClientSide
        && isLitHearth(state)
        && !ClayPotBlock.isMounted(level.getBlockState(pos.above()))) {
      super.entityInside(state, level, pos, entity);
    }
  }

  @Override
  protected void onProjectileHit(
      Level level, BlockState state, BlockHitResult hit, Projectile projectile) {}

  @Override
  protected void onRemove(
      BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
    if (!state.is(newState.getBlock())) {
      BlockEntity blockEntity = level.getBlockEntity(pos);
      if (blockEntity instanceof HearthPitBlockEntity hearthPit) {
        Containers.dropContents(level, pos, hearthPit.getItems());
      }
    }

    super.onRemove(state, level, pos, newState, movedByPiston);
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
