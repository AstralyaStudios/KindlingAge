package net.astralya.kindlingage.item.custom;

import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.BundleTooltip;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.apache.commons.lang3.math.Fraction;

public final class CrudeBagItem extends BundleItem {
  private static final int CAPACITY_UNITS = 32;
  private static final String ITEMS = "Items";

  public CrudeBagItem(Properties properties) {
    super(properties);
  }

  @Override
  public boolean canFitInsideContainerItems() {
    return false;
  }

  @Override
  public void inventoryTick(ItemStack bag, Level level, Entity owner, int slot, boolean selected) {
    if (!level.isClientSide) {
      migrateLegacy(bag);
    }
  }

  @Override
  public boolean overrideStackedOnOther(
      ItemStack bag, Slot slot, ClickAction action, Player player) {
    if (action != ClickAction.SECONDARY) {
      return false;
    }
    if (player.level().isClientSide || !migrateLegacy(bag)) {
      return true;
    }

    NonNullList<ItemStack> items = readContents(bag);
    ItemStack offered = slot.getItem();
    if (offered.isEmpty()) {
      if (!items.isEmpty()) {
        ItemStack first = items.get(0);
        ItemStack remainder = slot.safeInsert(first.copy());
        if (remainder.getCount() < first.getCount()) {
          replaceFirst(bag, items, remainder);
          playSound(player, SoundEvents.BUNDLE_REMOVE_ONE);
        }
      }
      return true;
    }

    int amount = insertionLimit(items, offered);
    if (amount == 0) {
      playRejection(player);
      return true;
    }
    ItemStack taken = slot.safeTake(offered.getCount(), amount, player);
    if (!taken.isEmpty()) {
      insert(bag, items, taken);
      playSound(player, SoundEvents.BUNDLE_INSERT);
    }
    return true;
  }

  @Override
  public boolean overrideOtherStackedOnMe(
      ItemStack bag,
      ItemStack cursor,
      Slot slot,
      ClickAction action,
      Player player,
      SlotAccess cursorAccess) {
    if (action != ClickAction.SECONDARY || !slot.allowModification(player)) {
      return false;
    }
    if (player.level().isClientSide || !migrateLegacy(bag)) {
      return true;
    }

    NonNullList<ItemStack> items = readContents(bag);
    if (cursor.isEmpty()) {
      if (!items.isEmpty() && cursorAccess.set(items.get(0).copy())) {
        replaceFirst(bag, items, ItemStack.EMPTY);
        playSound(player, SoundEvents.BUNDLE_REMOVE_ONE);
      }
      return true;
    }

    int amount = insertionLimit(items, cursor);
    if (amount > 0) {
      insert(bag, items, cursor.split(amount));
      playSound(player, SoundEvents.BUNDLE_INSERT);
    } else {
      playRejection(player);
    }
    return true;
  }

  @Override
  public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
    ItemStack bag = player.getItemInHand(hand);
    if (level.isClientSide) {
      return readContents(bag).isEmpty()
          ? InteractionResultHolder.fail(bag)
          : InteractionResultHolder.success(bag);
    }
    return migrateLegacy(bag) && !savedItems(bag).isEmpty()
        ? super.use(level, player, hand)
        : InteractionResultHolder.fail(bag);
  }

  @Override
  public void onDestroyed(ItemEntity entity) {
    if (!entity.level().isClientSide && migrateLegacy(entity.getItem())) {
      super.onDestroyed(entity);
    }
  }

  @Override
  public Optional<TooltipComponent> getTooltipImage(ItemStack bag) {
    NonNullList<ItemStack> items = readContents(bag);
    return Optional.of(new BundleTooltip(items, Math.min(64, usedUnits(items) * 2)));
  }

  @Override
  public boolean isBarVisible(ItemStack bag) {
    return !savedItems(bag).isEmpty();
  }

  @Override
  public int getBarWidth(ItemStack bag) {
    return 1 + 12 * Math.min(CAPACITY_UNITS, usedUnits(readContents(bag))) / CAPACITY_UNITS;
  }

  @Override
  public void appendHoverText(
      ItemStack bag, Level level, List<Component> tooltip, TooltipFlag flag) {
    tooltip.add(
        Component.translatable(
                "item.minecraft.bundle.fullness", usedUnits(readContents(bag)), CAPACITY_UNITS)
            .withStyle(ChatFormatting.GRAY));
  }

  private static boolean canStore(ItemStack stack) {
    CompoundTag tag = stack.getTag();
    return stack.getItem().canFitInsideContainerItems()
        && !(stack.getItem() instanceof BundleItem)
        && (tag == null || (!tag.contains(ITEMS) && !tag.contains("BlockEntityTag")));
  }

  private static Fraction weight(List<ItemStack> items) {
    Fraction weight = Fraction.ZERO;
    for (ItemStack stack : items) {
      weight = weight.add(Fraction.getReducedFraction(stack.getCount(), stack.getMaxStackSize()));
    }
    return weight;
  }

  private static int usedUnits(List<ItemStack> items) {
    try {
      return weight(items).multiplyBy(Fraction.getFraction(64, 1)).intValue();
    } catch (ArithmeticException ignored) {
      return CAPACITY_UNITS;
    }
  }

  private static int insertionLimit(List<ItemStack> items, ItemStack stack) {
    if (!canStore(stack) || items.stream().anyMatch(stored -> !canStore(stored))) {
      return 0;
    }
    try {
      Fraction available = Fraction.ONE_HALF.subtract(weight(items));
      if (available.compareTo(Fraction.ZERO) <= 0) {
        return 0;
      }
      Fraction unitWeight = Fraction.getFraction(1, stack.getMaxStackSize());
      return Math.min(stack.getCount(), available.divideBy(unitWeight).intValue());
    } catch (ArithmeticException ignored) {
      return 0;
    }
  }

  private static void insert(ItemStack bag, List<ItemStack> items, ItemStack portion) {
    for (int index = 0; index < items.size(); index++) {
      ItemStack stored = items.get(index);
      if (ItemStack.isSameItemSameTags(stored, portion)
          && stored.getCount() + portion.getCount() <= stored.getMaxStackSize()) {
        portion.grow(items.remove(index).getCount());
        break;
      }
    }
    items.add(0, portion);
    storeContents(bag, items);
  }

  private static void replaceFirst(ItemStack bag, List<ItemStack> items, ItemStack remainder) {
    if (remainder.isEmpty()) {
      items.remove(0);
    } else {
      items.set(0, remainder);
    }
    storeContents(bag, items);
  }

  private static ListTag savedItems(ItemStack bag) {
    CompoundTag tag = bag.getTag();
    return tag == null ? new ListTag() : tag.getList(ITEMS, Tag.TAG_COMPOUND);
  }

  private static ItemStack readStack(CompoundTag entry) {
    return ItemStack.of(
        entry.contains("Item", Tag.TAG_COMPOUND) ? entry.getCompound("Item") : entry);
  }

  private static NonNullList<ItemStack> readContents(ItemStack bag) {
    NonNullList<ItemStack> items = NonNullList.create();
    ListTag saved = savedItems(bag);
    for (int index = 0; index < saved.size(); index++) {
      ItemStack stack = readStack(saved.getCompound(index));
      if (!stack.isEmpty()) {
        items.add(stack);
      }
    }
    return items;
  }

  private static void storeContents(ItemStack bag, List<ItemStack> items) {
    if (items.isEmpty()) {
      bag.removeTagKey(ITEMS);
      return;
    }
    ListTag saved = new ListTag();
    for (ItemStack stack : items) {
      saved.add(stack.save(new CompoundTag()));
    }
    bag.addTagElement(ITEMS, saved);
  }

  private static boolean migrateLegacy(ItemStack bag) {
    CompoundTag tag = bag.getTag();
    if (tag == null || !tag.contains(ITEMS)) {
      return true;
    }
    if (!(tag.get(ITEMS) instanceof ListTag saved)
        || (!saved.isEmpty() && saved.getElementType() != Tag.TAG_COMPOUND)) {
      return false;
    }
    boolean legacy = saved.stream().anyMatch(entry -> ((CompoundTag) entry).contains("Item"));
    if (!legacy) {
      return true;
    }

    NonNullList<ItemStack> items = NonNullList.create();
    for (int index = 0; index < saved.size(); index++) {
      ItemStack stack = readStack(saved.getCompound(index));
      if (stack.isEmpty()) {
        return false;
      }
      while (!stack.isEmpty()) {
        items.add(stack.split(stack.getMaxStackSize()));
      }
    }
    storeContents(bag, items);
    return true;
  }

  private static void playSound(Player player, SoundEvent sound) {
    player.level().playSound(null, player, sound, SoundSource.PLAYERS, 0.6F, 1.0F);
  }

  private static void playRejection(Player player) {
    player.playNotifySound(SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 0.2F, 0.65F);
  }
}
