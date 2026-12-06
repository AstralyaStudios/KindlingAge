package net.astralya.kindlingage.item.custom;

import net.astralya.kindlingage.block.custom.ClayPotBlock;
import net.astralya.kindlingage.block.entity.custom.ClayPotBlockEntity;
import net.astralya.kindlingage.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public final class ReedScoopItem extends Item {
  private static final int SCOOP_MB = 1000;

  private final boolean filled;

  public ReedScoopItem(Properties properties, boolean filled) {
    super(properties);
    this.filled = filled;
  }

  @Override
  public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
    ItemStack stack = player.getItemInHand(hand);

    if (filled) {
      return InteractionResultHolder.pass(stack);
    }

    BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
    if (hit.getType() != HitResult.Type.BLOCK) {
      return InteractionResultHolder.pass(stack);
    }

    BlockPos pos = hit.getBlockPos();
    if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos, hit.getDirection(), stack)) {
      return InteractionResultHolder.fail(stack);
    }

    BlockState state = level.getBlockState(pos);
    if (!state.getFluidState().is(Fluids.WATER)
        || !state.getFluidState().isSource()
        || !(state.getBlock() instanceof BucketPickup pickup)) {
      return InteractionResultHolder.pass(stack);
    }
    if (!state.is(Blocks.WATER) && !canDrainWaterloggedBlock(level, pos, state)) {
      return InteractionResultHolder.pass(stack);
    }

    if (level.isClientSide) {
      return InteractionResultHolder.success(stack);
    }

    if (pickup.pickupBlock(level, pos, state).isEmpty()) {
      return InteractionResultHolder.fail(stack);
    }

    playWoodFillSound(level, pos);
    return InteractionResultHolder.consume(fillScoop(player, stack));
  }

  private static boolean canDrainWaterloggedBlock(Level level, BlockPos pos, BlockState state) {
    return state.hasProperty(BlockStateProperties.WATERLOGGED)
        && state.getValue(BlockStateProperties.WATERLOGGED)
        && state.setValue(BlockStateProperties.WATERLOGGED, false).canSurvive(level, pos);
  }

  @Override
  public InteractionResult useOn(UseOnContext context) {
    Level level = context.getLevel();
    Player player = context.getPlayer();
    InteractionHand hand = context.getHand();
    ItemStack stack = context.getItemInHand();
    BlockPos clickedPos = context.getClickedPos();
    Direction face = context.getClickedFace();
    BlockEntity blockEntity = level.getBlockEntity(clickedPos);
    boolean curedPot = level.getBlockState(clickedPos).getBlock() instanceof ClayPotBlock;
    boolean potTarget = curedPot || blockEntity instanceof ClayPotBlockEntity;

    if (!filled && !potTarget) {
      return InteractionResult.PASS;
    }

    if (player != null
        && (!level.mayInteract(player, clickedPos)
            || !player.mayUseItemAt(clickedPos, face, stack))) {
      return InteractionResult.FAIL;
    }

    if (potTarget) {
      if (player == null || !curedPot) {
        return InteractionResult.FAIL;
      }
      if (level.isClientSide) {
        return InteractionResult.SUCCESS;
      }
      if (!(blockEntity instanceof ClayPotBlockEntity pot)
          || !(filled ? pot.fillWater(SCOOP_MB) : pot.drainWater(SCOOP_MB))) {
        return InteractionResult.FAIL;
      }

      if (filled) {
        consumeFilledScoop(stack, player);
        playWoodEmptySound(level, clickedPos);
      } else {
        player.setItemInHand(hand, fillScoop(player, stack));
        playWoodFillSound(level, clickedPos);
      }
      return InteractionResult.CONSUME;
    }

    BlockPos placePos = clickedPos.relative(face);
    if (player != null
        && (!level.mayInteract(player, placePos) || !player.mayUseItemAt(placePos, face, stack))) {
      return InteractionResult.FAIL;
    }

    BlockState placeState = level.getBlockState(placePos);
    boolean canReplace = placeState.canBeReplaced(Fluids.WATER);
    LiquidBlockContainer container =
        placeState.getBlock() instanceof LiquidBlockContainer liquidContainer
            ? liquidContainer
            : null;
    boolean canWaterlog =
        container != null
            && container.canPlaceLiquid(level, placePos, placeState, Fluids.WATER);

    if (!canReplace && !canWaterlog) {
      return InteractionResult.FAIL;
    }
    if (level.isClientSide) {
      return InteractionResult.SUCCESS;
    }

    boolean placed =
        canReplace
            ? level.setBlock(placePos, Fluids.WATER.defaultFluidState().createLegacyBlock(), 3)
            : container.placeLiquid(level, placePos, placeState, Fluids.WATER.defaultFluidState());
    if (!placed) {
      return InteractionResult.FAIL;
    }

    if (player != null) {
      consumeFilledScoop(stack, player);
    }
    playWoodEmptySound(level, placePos);
    return InteractionResult.CONSUME;
  }

  private static void consumeFilledScoop(ItemStack stack, Player player) {
    if (!player.getAbilities().instabuild) {
      stack.shrink(1);
    }
  }

  private static ItemStack fillScoop(Player player, ItemStack current) {
    if (player.getAbilities().instabuild) {
      return current;
    }

    ItemStack filledStack = new ItemStack(ModItems.WATER_REED_SCOOP.get());
    filledStack.setDamageValue(current.getDamageValue());
    return ItemUtils.createFilledResult(current, player, filledStack);
  }

  private static void playWoodFillSound(Level level, BlockPos pos) {
    level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 0.9F, 1.05F);
    level.playSound(null, pos, SoundEvents.BAMBOO_HIT, SoundSource.PLAYERS, 0.6F, 1.2F);
  }

  private static void playWoodEmptySound(Level level, BlockPos pos) {
    level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.PLAYERS, 0.9F, 1.05F);
    level.playSound(null, pos, SoundEvents.BAMBOO_HIT, SoundSource.PLAYERS, 0.6F, 0.95F);
  }
}
