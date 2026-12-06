package net.astralya.kindlingage.block.entity.custom;

import java.util.ArrayDeque;
import java.util.Deque;
import net.astralya.kindlingage.block.entity.ModBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.Clearable;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class WickerBasketBlockEntity extends BlockEntity implements Clearable {
  public static final int COLUMNS = 4;
  public static final int SIZE = COLUMNS * 2;

  private static final int LEGACY_SIZE = 18;

  private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
  private final Deque<ItemStack> overflow = new ArrayDeque<>();

  public WickerBasketBlockEntity(BlockPos pos, BlockState state) {
    super(ModBlockEntityTypes.WICKER_BASKET.get(), pos, state);
  }

  public ItemStack getItem(int slot) {
    return items.get(slot);
  }

  public boolean insert(int slot, ItemStack carried) {
    if (!overflow.isEmpty() || carried.isEmpty()) {
      return false;
    }

    ItemStack stored = items.get(slot);
    if (!stored.isEmpty() && !ItemStack.isSameItemSameComponents(stored, carried)) {
      return false;
    }

    int amount = Math.min(carried.getCount(), carried.getMaxStackSize() - stored.getCount());
    if (amount <= 0) {
      return false;
    }

    if (stored.isEmpty()) {
      items.set(slot, carried.split(amount));
    } else {
      stored.grow(amount);
      carried.shrink(amount);
    }
    sync();
    return true;
  }

  public ItemStack take(int slot) {
    ItemStack stack = items.get(slot);
    if (!stack.isEmpty()) {
      items.set(slot, ItemStack.EMPTY);
      refillFromOverflow();
      sync();
    }
    return stack;
  }

  public int getComparatorSignal() {
    if (!overflow.isEmpty()) {
      return 15;
    }

    float fullness = 0.0F;
    for (ItemStack stack : items) {
      if (!stack.isEmpty()) {
        fullness += (float) stack.getCount() / stack.getMaxStackSize();
      }
    }
    return fullness > 0.0F ? 1 + Mth.floor(14.0F * fullness / SIZE) : 0;
  }

  public void dropContents(Level level, BlockPos pos) {
    Containers.dropContents(level, pos, items);
    for (ItemStack stack : overflow) {
      Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
    }
    overflow.clear();
  }

  @Override
  public void clearContent() {
    items.clear();
    overflow.clear();
    sync();
  }

  private void refillFromOverflow() {
    for (int slot = 0; slot < SIZE && !overflow.isEmpty(); slot++) {
      if (items.get(slot).isEmpty()) {
        ItemStack next = overflow.getFirst();
        items.set(slot, next.split(next.getMaxStackSize()));
        if (next.isEmpty()) {
          overflow.removeFirst();
        }
      }
    }
  }

  private void sync() {
    setChanged();
    if (level != null && !level.isClientSide) {
      BlockState state = getBlockState();
      level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_ALL);
    }
  }

  @Override
  protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
    super.loadAdditional(tag, registries);
    items.clear();
    overflow.clear();
    NonNullList<ItemStack> saved = NonNullList.withSize(LEGACY_SIZE, ItemStack.EMPTY);
    ContainerHelper.loadAllItems(tag, saved, registries);
    for (int slot = 0; slot < saved.size(); slot++) {
      ItemStack stack = saved.get(slot);
      if (stack.isEmpty()) {
        continue;
      }
      if (slot < SIZE) {
        items.set(slot, stack.split(stack.getMaxStackSize()));
      }
      if (!stack.isEmpty()) {
        overflow.addLast(stack);
      }
    }
    for (Tag entry : tag.getList("LegacyOverflow", Tag.TAG_COMPOUND)) {
      ItemStack.parse(registries, entry).ifPresent(overflow::addLast);
    }
    refillFromOverflow();
  }

  @Override
  protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
    super.saveAdditional(tag, registries);
    ContainerHelper.saveAllItems(tag, items, registries);
    if (!overflow.isEmpty()) {
      ListTag savedOverflow = new ListTag();
      for (ItemStack stack : overflow) {
        savedOverflow.add(stack.save(registries));
      }
      tag.put("LegacyOverflow", savedOverflow);
    }
  }

  @Override
  public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
    return ContainerHelper.saveAllItems(new CompoundTag(), items, registries);
  }

  @Override
  public Packet<ClientGamePacketListener> getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }
}
