package net.astralya.kindlingage.block.entity.custom;

import net.astralya.kindlingage.KindlingAgeConfig;
import net.astralya.kindlingage.KindlingAgeCommonConfig;
import java.util.Optional;
import net.astralya.kindlingage.block.entity.ModBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Clearable;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

public final class HearthPitBlockEntity extends BlockEntity implements Clearable {
  public static final int SLOT_COUNT = 2;
  private static final int MAX_SAVED_BURN_TICKS = KindlingAgeCommonConfig.MAX_HEARTH_FUEL_DURATION * 8;
  private static final int LEGACY_TICKS_PER_CHARGE = KindlingAgeCommonConfig.DEFAULT_HEARTH_FUEL_DURATION / 6;

  private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
  private final int[] cookingProgress = new int[SLOT_COUNT];
  private final int[] cookingTime = new int[SLOT_COUNT];
  private final RecipeManager.CachedCheck<SingleRecipeInput, CampfireCookingRecipe> quickCheck =
      RecipeManager.createCheck(RecipeType.CAMPFIRE_COOKING);

  private int remainingBurnTicks;

  public HearthPitBlockEntity(BlockPos pos, BlockState state) {
    super(ModBlockEntityTypes.HEARTH_PIT.get(), pos, state);
  }

  public static int adjustedCookTime(int originalCookTime) {
    return Math.clamp(Math.round(originalCookTime * KindlingAgeConfig.snapshot().hearthCookingMultiplier()), 1, Integer.MAX_VALUE);
  }

  public NonNullList<ItemStack> getItems() {
    return items;
  }

  public Optional<RecipeHolder<CampfireCookingRecipe>> getCookableRecipe(ItemStack stack) {
    boolean hasEmptySlot = items.stream().anyMatch(ItemStack::isEmpty);
    if (!hasEmptySlot || level == null) {
      return Optional.empty();
    }

    return quickCheck.getRecipeFor(new SingleRecipeInput(stack), level);
  }

  public boolean isBurning() {
    BlockState state = getBlockState();
    return remainingBurnTicks > 0
        && state.getValue(CampfireBlock.LIT)
        && !state.getValue(CampfireBlock.WATERLOGGED);
  }

  public boolean addKindling(Player user, ItemStack stack) {
    int fuelDuration = KindlingAgeConfig.snapshot().hearthFuelDuration();
    if (level == null
        || level.isClientSide
        || getBlockState().getValue(CampfireBlock.WATERLOGGED)
        || remainingBurnTicks > fuelDuration * 7) {
      return false;
    }

    remainingBurnTicks += fuelDuration;
    stack.consume(1, user);
    setLit(true);
    setChanged();
    return true;
  }

  public boolean placeFood(LivingEntity user, ItemStack stack, int totalCookTime) {
    for (int slot = 0; slot < items.size(); slot++) {
      if (!items.get(slot).isEmpty()) {
        continue;
      }

      cookingTime[slot] = totalCookTime;
      cookingProgress[slot] = 0;
      items.set(slot, stack.consumeAndReturn(1, user));

      if (level != null) {
        level.gameEvent(
            GameEvent.BLOCK_CHANGE, worldPosition, GameEvent.Context.of(user, getBlockState()));
      }
      markUpdated();
      return true;
    }

    return false;
  }

  public void extinguish() {
    remainingBurnTicks = 0;
    setLit(false);
    setChanged();
  }

  public static void serverTick(
      Level level, BlockPos pos, BlockState state, HearthPitBlockEntity blockEntity) {
    if (!blockEntity.isBurning()) {
      if (state.getValue(CampfireBlock.LIT)) {
        blockEntity.extinguish();
      }
      return;
    }

    boolean visualChanged = false;
    for (int slot = 0; slot < SLOT_COUNT; slot++) {
      ItemStack stack = blockEntity.items.get(slot);
      if (stack.isEmpty()) {
        continue;
      }

      blockEntity.cookingProgress[slot]++;
      if (blockEntity.cookingProgress[slot] < blockEntity.cookingTime[slot]) {
        continue;
      }

      SingleRecipeInput input = new SingleRecipeInput(stack);
      ItemStack result =
          blockEntity
              .quickCheck
              .getRecipeFor(input, level)
              .map(recipe -> recipe.value().assemble(input, level.registryAccess()))
              .orElse(stack.copy());

      if (result.isItemEnabled(level.enabledFeatures())) {
        Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), result);
      }

      blockEntity.items.set(slot, ItemStack.EMPTY);
      blockEntity.cookingProgress[slot] = 0;
      blockEntity.cookingTime[slot] = 0;
      level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(state));
      visualChanged = true;
    }

    if (--blockEntity.remainingBurnTicks == 0) {
      blockEntity.setLit(false);
    }
    if (visualChanged) {
      blockEntity.markUpdated();
    } else {
      level.blockEntityChanged(pos);
    }
  }

  public static void clientTick(
      Level level, BlockPos pos, BlockState state, HearthPitBlockEntity blockEntity) {
    if (!state.getValue(CampfireBlock.LIT)) {
      return;
    }

    RandomSource random = level.random;
    if (random.nextFloat() < 0.12F) {
      level.addAlwaysVisibleParticle(
          ParticleTypes.CAMPFIRE_SIGNAL_SMOKE,
          true,
          pos.getX() + 0.5D + (random.nextDouble() - 0.5D) * 0.18D,
          pos.getY() + 0.32D,
          pos.getZ() + 0.5D + (random.nextDouble() - 0.5D) * 0.18D,
          0.0D,
          0.07D,
          0.0D);
    }
    int facing = state.getValue(CampfireBlock.FACING).get2DDataValue();

    for (int slot = 0; slot < SLOT_COUNT; slot++) {
      if (blockEntity.items.get(slot).isEmpty() || random.nextFloat() >= 0.2F) {
        continue;
      }

      Direction direction = Direction.from2DDataValue(Math.floorMod(facing + slot * 2, 4));
      double x =
          pos.getX()
              + 0.5D
              - direction.getStepX() * 0.3125D
              + direction.getClockWise().getStepX() * 0.3125D;
      double y = pos.getY() + 0.5D;
      double z =
          pos.getZ()
              + 0.5D
              - direction.getStepZ() * 0.3125D
              + direction.getClockWise().getStepZ() * 0.3125D;

      for (int i = 0; i < 4; i++) {
        level.addParticle(ParticleTypes.SMOKE, x, y, z, 0.0D, 5.0E-4D, 0.0D);
      }
    }
  }

  @Override
  protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
    super.saveAdditional(tag, registries);
    ContainerHelper.saveAllItems(tag, items, true, registries);
    tag.putIntArray("CookingTimes", cookingProgress);
    tag.putIntArray("CookingTotalTimes", cookingTime);
    tag.putInt("BurnTicks", remainingBurnTicks);
  }

  @Override
  protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
    super.loadAdditional(tag, registries);
    items.clear();
    ContainerHelper.loadAllItems(tag, items, registries);

    int[] progress = tag.getIntArray("CookingTimes");
    int[] totals = tag.getIntArray("CookingTotalTimes");

    for (int slot = 0; slot < SLOT_COUNT; slot++) {
      cookingProgress[slot] = slot < progress.length ? Math.max(progress[slot], 0) : 0;
      cookingTime[slot] = slot < totals.length ? Math.max(totals[slot], 0) : 0;
    }

    if (tag.contains("BurnTicks", Tag.TAG_INT)) {
      remainingBurnTicks = Math.clamp(tag.getInt("BurnTicks"), 0, MAX_SAVED_BURN_TICKS);
      return;
    }

    long legacyCharges = Math.max(tag.getInt("RemainingFuel"), 0);
    int[] fueled = tag.getIntArray("FueledSlots");
    for (int slot = 0; slot < Math.min(SLOT_COUNT, fueled.length); slot++) {
      if (fueled[slot] > 0 && !items.get(slot).isEmpty()) {
        legacyCharges++;
      }
    }
    remainingBurnTicks = (int) Math.min(MAX_SAVED_BURN_TICKS, legacyCharges * LEGACY_TICKS_PER_CHARGE);
  }

  @Override
  public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
    CompoundTag tag = new CompoundTag();
    saveAdditional(tag, registries);
    return tag;
  }

  @Override
  public Packet<ClientGamePacketListener> getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }

  @Override
  public void clearContent() {
    items.clear();
    for (int slot = 0; slot < SLOT_COUNT; slot++) {
      cookingProgress[slot] = 0;
      cookingTime[slot] = 0;
    }
    extinguish();
  }

  private void setLit(boolean lit) {
    if (level != null && !level.isClientSide) {
      BlockState state = getBlockState();
      if (state.getValue(CampfireBlock.LIT) != lit) {
        level.setBlock(worldPosition, state.setValue(CampfireBlock.LIT, lit), Block.UPDATE_ALL);
      }
    }
  }

  private void markUpdated() {
    setChanged();

    if (level != null && !level.isClientSide) {
      BlockState state = getBlockState();
      level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_ALL);
    }
  }
}
