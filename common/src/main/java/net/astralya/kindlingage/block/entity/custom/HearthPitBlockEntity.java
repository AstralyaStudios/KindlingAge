package net.astralya.kindlingage.block.entity.custom;

import net.astralya.kindlingage.KindlingAgeConfig;
import net.astralya.kindlingage.KindlingAgeCommonConfig;
import net.astralya.kindlingage.block.custom.HearthPitBlock;
import net.astralya.kindlingage.block.entity.ModBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

public final class HearthPitBlockEntity extends BlockEntity {
  public static final int SLOT_COUNT = 2;
  private static final int MAX_SAVED_BURN_TICKS = KindlingAgeCommonConfig.MAX_HEARTH_FUEL_DURATION * 8;

  private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
  private final int[] cookingProgress = new int[SLOT_COUNT];
  private final int[] cookingTime = new int[SLOT_COUNT];
  private final RecipeManager.CachedCheck<Container, CampfireCookingRecipe> quickCheck =
      RecipeManager.createCheck(RecipeType.CAMPFIRE_COOKING);

  private int remainingBurnTicks;

  public HearthPitBlockEntity(BlockPos pos, BlockState state) {
    super(ModBlockEntityTypes.HEARTH_PIT.get(), pos, state);
  }

  public static int adjustedCookTime(int originalCookTime) {
    long ticks = Math.round(originalCookTime * KindlingAgeConfig.snapshot().hearthCookingMultiplier());
    return (int) Math.min(Integer.MAX_VALUE, Math.max(1L, ticks));
  }

  public NonNullList<ItemStack> getItems() {
    return items;
  }

  public boolean isBurning() {
    return remainingBurnTicks > 0 && getBlockState().getValue(HearthPitBlock.LIT);
  }

  public boolean addKindling(Player player, ItemStack stack) {
    int fuelDuration = KindlingAgeConfig.snapshot().hearthFuelDuration();
    if (level == null || level.isClientSide
        || remainingBurnTicks > fuelDuration * 7) {
      return false;
    }

    remainingBurnTicks += fuelDuration;
    if (!player.getAbilities().instabuild) {
      stack.shrink(1);
    }
    setLit(true);
    setChanged();
    return true;
  }

  public void extinguish() {
    remainingBurnTicks = 0;
    setLit(false);
    setChanged();
  }

  public CampfireCookingRecipe getCookableRecipe(ItemStack stack) {
    if (findEmptySlot() < 0 || level == null) {
      return null;
    }

    return quickCheck.getRecipeFor(new SimpleContainer(stack), level).orElse(null);
  }

  public boolean insertItem(Player player, ItemStack stack, int totalCookTime) {
    if (stack.isEmpty() || totalCookTime <= 0 || getCookableRecipe(stack) == null) {
      return false;
    }

    int slot = findEmptySlot();
    if (slot < 0) {
      return false;
    }

    items.set(slot, stack.copyWithCount(1));
    if (!player.getAbilities().instabuild) {
      stack.shrink(1);
    }
    cookingProgress[slot] = 0;
    cookingTime[slot] = totalCookTime;
    if (level != null) {
      level.gameEvent(
          GameEvent.BLOCK_CHANGE, worldPosition, GameEvent.Context.of(player, getBlockState()));
    }
    markUpdated();
    return true;
  }

  public boolean canExtract() {
    return findOccupiedSlot() >= 0;
  }

  public boolean extractItem(Player player) {
    int slot = findOccupiedSlot();
    if (slot < 0) {
      return false;
    }

    giveOrDrop(player, items.get(slot));
    items.set(slot, ItemStack.EMPTY);
    cookingProgress[slot] = 0;
    cookingTime[slot] = 0;
    markUpdated();
    return true;
  }

  public void dropContents(Level level, BlockPos pos) {
    Containers.dropContents(level, pos, items);
    items.clear();
    for (int slot = 0; slot < SLOT_COUNT; slot++) {
      cookingProgress[slot] = 0;
      cookingTime[slot] = 0;
    }
  }

  public static void serverTick(
      Level level, BlockPos pos, BlockState state, HearthPitBlockEntity blockEntity) {
    if (!blockEntity.isBurning()) {
      if (state.getValue(HearthPitBlock.LIT)) {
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

      if (blockEntity.cookingTime[slot] <= 0) {
        CampfireCookingRecipe recipe =
            blockEntity.quickCheck.getRecipeFor(new SimpleContainer(stack), level).orElse(null);
        blockEntity.cookingTime[slot] = recipe == null ? 1 : adjustedCookTime(recipe.getCookingTime());
      }

      blockEntity.cookingProgress[slot]++;
      if (blockEntity.cookingProgress[slot] < blockEntity.cookingTime[slot]) {
        continue;
      }

      SimpleContainer input = new SimpleContainer(stack);
      ItemStack result =
          blockEntity.quickCheck
              .getRecipeFor(input, level)
              .map(recipe -> recipe.assemble(input, level.registryAccess()))
              .orElseGet(stack::copy);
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
    if (!state.getValue(HearthPitBlock.LIT)) {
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
    int facing = state.getValue(HearthPitBlock.FACING).get2DDataValue();
    for (int slot = 0; slot < SLOT_COUNT; slot++) {
      if (blockEntity.items.get(slot).isEmpty() || random.nextFloat() >= 0.2F) {
        continue;
      }

      Direction direction = Direction.from2DDataValue(Math.floorMod(facing + slot * 2, 4));
      double x = pos.getX() + 0.5D
          + (direction.getClockWise().getStepX() - direction.getStepX()) * 0.3125D;
      double y = pos.getY() + 0.5D;
      double z = pos.getZ() + 0.5D
          + (direction.getClockWise().getStepZ() - direction.getStepZ()) * 0.3125D;

      for (int i = 0; i < 4; i++) {
        level.addParticle(ParticleTypes.SMOKE, x, y, z, 0.0D, 5.0E-4D, 0.0D);
      }
    }
  }

  @Override
  protected void saveAdditional(CompoundTag tag) {
    super.saveAdditional(tag);
    ContainerHelper.saveAllItems(tag, items, true);
    tag.putIntArray("CookingProgress", cookingProgress);
    tag.putIntArray("CookingTime", cookingTime);
    tag.putInt("BurnTicks", remainingBurnTicks);
  }

  @Override
  public void load(CompoundTag tag) {
    super.load(tag);
    items.clear();
    if (tag.contains("Item", Tag.TAG_COMPOUND)) {
      items.set(0, ItemStack.of(tag.getCompound("Item")));
    } else {
      ContainerHelper.loadAllItems(tag, items);
    }

    int[] savedProgress = tag.getIntArray("CookingProgress");
    int[] savedTimes = tag.getIntArray("CookingTime");
    for (int slot = 0; slot < SLOT_COUNT; slot++) {
      cookingProgress[slot] = slot < savedProgress.length ? Math.max(savedProgress[slot], 0) : 0;
      cookingTime[slot] = slot < savedTimes.length ? Math.max(savedTimes[slot], 0) : 0;
    }

    if (tag.contains("BurnTicks", Tag.TAG_INT)) {
      remainingBurnTicks = Math.min(MAX_SAVED_BURN_TICKS, Math.max(0, tag.getInt("BurnTicks")));
    } else {
      remainingBurnTicks = getBlockState().getValue(HearthPitBlock.LIT) ? KindlingAgeCommonConfig.DEFAULT_HEARTH_FUEL_DURATION : 0;
    }
  }

  @Override
  public CompoundTag getUpdateTag() {
    CompoundTag tag = new CompoundTag();
    saveAdditional(tag);
    return tag;
  }

  @Override
  public Packet<ClientGamePacketListener> getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }

  private void setLit(boolean lit) {
    if (level != null && !level.isClientSide) {
      BlockState state = getBlockState();
      if (state.getValue(HearthPitBlock.LIT) != lit) {
        level.setBlock(worldPosition, state.setValue(HearthPitBlock.LIT, lit), Block.UPDATE_ALL);
      }
    }
  }

  private int findEmptySlot() {
    for (int slot = 0; slot < SLOT_COUNT; slot++) {
      if (items.get(slot).isEmpty()) {
        return slot;
      }
    }

    return -1;
  }

  private int findOccupiedSlot() {
    for (int slot = 0; slot < SLOT_COUNT; slot++) {
      if (!items.get(slot).isEmpty()) {
        return slot;
      }
    }

    return -1;
  }

  private void giveOrDrop(Player player, ItemStack stack) {
    if (!player.getInventory().add(stack)) {
      player.drop(stack, false);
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
