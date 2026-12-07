package net.astralya.kindlingage.item.custom;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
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
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import org.apache.commons.lang3.math.Fraction;

public final class CrudeBagItem extends BundleItem {
  private static final int CAPACITY_UNITS = 32;

  public CrudeBagItem(Properties properties) {
    super(properties.component(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY));
  }

  @Override
  public boolean canFitInsideContainerItems() {
    return false;
  }

  @Override
  public void inventoryTick(ItemStack bag, Level level, Entity owner, int slot, boolean selected) {
    if (!level.isClientSide) {
      migrateLegacy(bag, level.registryAccess());
    }
  }

  @Override
  public boolean overrideStackedOnOther(
      ItemStack bag, Slot slot, ClickAction action, Player player) {
    if (action != ClickAction.SECONDARY) {
      return false;
    }
    if (player.level().isClientSide || !migrateLegacy(bag, player.registryAccess())) {
      return true;
    }

    ItemStack offered = slot.getItem();
    if (offered.isEmpty()) {
      ItemStack first = firstItem(bag);
      if (!first.isEmpty()) {
        ItemStack remainder = slot.safeInsert(first.copy());
        if (remainder.getCount() < first.getCount()) {
          replaceFirst(bag, remainder);
          playSound(player, SoundEvents.BUNDLE_REMOVE_ONE, 0.6F);
        }
      }
      return true;
    }

    int amount = insertionLimit(bag, offered);
    if (amount == 0) {
      playRejection(player);
      return true;
    }
    ItemStack taken = slot.safeTake(offered.getCount(), amount, player);
    if (!taken.isEmpty()) {
      if (insert(bag, taken) > 0) {
        playSound(player, SoundEvents.BUNDLE_INSERT, 0.6F);
      }
      if (!taken.isEmpty()) {
        ItemStack remainder = slot.safeInsert(taken);
        if (!remainder.isEmpty() && !player.getInventory().add(remainder)) {
          player.drop(remainder, false);
        }
      }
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
    if (player.level().isClientSide || !migrateLegacy(bag, player.registryAccess())) {
      return true;
    }

    if (cursor.isEmpty()) {
      ItemStack first = firstItem(bag);
      if (!first.isEmpty() && cursorAccess.set(first.copy())) {
        replaceFirst(bag, ItemStack.EMPTY);
        playSound(player, SoundEvents.BUNDLE_REMOVE_ONE, 0.6F);
      }
      return true;
    }

    int amount = insertionLimit(bag, cursor);
    if (amount == 0) {
      playRejection(player);
      return true;
    }
    int inserted = insert(bag, cursor.copyWithCount(amount));
    if (inserted > 0) {
      cursor.shrink(inserted);
      playSound(player, SoundEvents.BUNDLE_INSERT, 0.6F);
    } else {
      playRejection(player);
    }
    return true;
  }

  @Override
  public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
    ItemStack bag = player.getItemInHand(hand);
    if (level.isClientSide) {
      return !firstItem(bag).isEmpty() || hasLegacyContents(bag)
          ? InteractionResultHolder.success(bag)
          : InteractionResultHolder.fail(bag);
    }
    if (!migrateLegacy(bag, level.registryAccess())) {
      return InteractionResultHolder.fail(bag);
    }
    ItemContainerContents overflow = bag.remove(DataComponents.CONTAINER);
    if (overflow != null) {
      overflow.nonEmptyItemsCopy().forEach(stack -> player.drop(stack, true));
      playSound(player, SoundEvents.BUNDLE_DROP_CONTENTS, 0.6F);
      player.awardStat(Stats.ITEM_USED.get(this));
      return InteractionResultHolder.consume(bag);
    }
    return super.use(level, player, hand);
  }

  @Override
  public void onDestroyed(ItemEntity entity) {
    ItemStack bag = entity.getItem();
    if (!entity.level().isClientSide && migrateLegacy(bag, entity.level().registryAccess())) {
      ItemContainerContents overflow = bag.remove(DataComponents.CONTAINER);
      if (overflow != null) {
        ItemUtils.onContainerDestroyed(entity, overflow.nonEmptyItemsCopy());
      }
      super.onDestroyed(entity);
    }
  }

  @Override
  public Optional<TooltipComponent> getTooltipImage(ItemStack bag) {
    ItemContainerContents overflow = bag.get(DataComponents.CONTAINER);
    if (overflow == null) {
      return super.getTooltipImage(bag);
    }
    if (bag.has(DataComponents.HIDE_TOOLTIP) || bag.has(DataComponents.HIDE_ADDITIONAL_TOOLTIP)) {
      return Optional.empty();
    }
    return overflow
        .nonEmptyStream()
        .findFirst()
        .map(first -> new BundleTooltip(new BundleContents(List.of(first.copy()))));
  }

  @Override
  public boolean isBarVisible(ItemStack bag) {
    return bag.has(DataComponents.CONTAINER) || super.isBarVisible(bag);
  }

  @Override
  public int getBarWidth(ItemStack bag) {
    if (bag.has(DataComponents.CONTAINER)) {
      return 13;
    }
    Fraction weight = contents(bag).weight();
    return 1
        + Mth.mulAndTruncate(
            weight.compareTo(Fraction.ONE_HALF) < 0 ? weight : Fraction.ONE_HALF, 24);
  }

  @Override
  public void appendHoverText(
      ItemStack bag, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
    int used =
        bag.has(DataComponents.CONTAINER)
            ? CAPACITY_UNITS
            : Mth.mulAndTruncate(contents(bag).weight(), 64);
    tooltip.add(
        Component.translatable("item.minecraft.bundle.fullness", used, CAPACITY_UNITS)
            .withStyle(ChatFormatting.GRAY));
  }

  private static BundleContents contents(ItemStack bag) {
    return bag.getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY);
  }

  private static boolean canStore(ItemStack stack) {
    return stack.getItem().canFitInsideContainerItems()
        && !(stack.getItem() instanceof BundleItem)
        && !stack.has(DataComponents.BUNDLE_CONTENTS)
        && !stack.has(DataComponents.CONTAINER)
        && !stack.has(DataComponents.BLOCK_ENTITY_DATA);
  }

  private static int insertionLimit(ItemStack bag, ItemStack stack) {
    BundleContents contents = contents(bag);
    if (bag.has(DataComponents.CONTAINER)
        || !canStore(stack)
        || contents.weight().compareTo(Fraction.ONE_HALF) >= 0) {
      return 0;
    }
    for (ItemStack stored : contents.items()) {
      if (!canStore(stored)) {
        return 0;
      }
    }
    try {
      Fraction unitWeight = new BundleContents(List.of(stack.copyWithCount(1))).weight();
      return Math.min(
          stack.getCount(),
          Fraction.ONE_HALF.subtract(contents.weight()).divideBy(unitWeight).intValue());
    } catch (ArithmeticException ignored) {
      return 0;
    }
  }

  private static int insert(ItemStack bag, ItemStack portion) {
    BundleContents.Mutable updated = new BundleContents.Mutable(contents(bag));
    try {
      int inserted = updated.tryInsert(portion);
      if (inserted > 0) {
        bag.set(DataComponents.BUNDLE_CONTENTS, updated.toImmutable());
      }
      return inserted;
    } catch (ArithmeticException ignored) {
      return 0;
    }
  }

  private static Stream<ItemStack> storedItems(ItemStack bag) {
    ItemContainerContents overflow = bag.get(DataComponents.CONTAINER);
    return overflow == null ? contents(bag).itemCopyStream() : overflow.nonEmptyStream();
  }

  private static ItemStack firstItem(ItemStack bag) {
    return storedItems(bag).findFirst().orElse(ItemStack.EMPTY);
  }

  private static void replaceFirst(ItemStack bag, ItemStack remainder) {
    List<ItemStack> remaining = new ArrayList<>();
    if (!remainder.isEmpty()) {
      remaining.add(remainder);
    }
    storedItems(bag).skip(1).forEach(remaining::add);
    storeContents(bag, remaining);
  }

  private static void storeContents(ItemStack bag, List<ItemStack> items) {
    try {
      bag.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(items));
      bag.remove(DataComponents.CONTAINER);
    } catch (ArithmeticException ignored) {
      bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
      bag.set(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY);
    }
  }

  private static boolean hasLegacyContents(ItemStack bag) {
    return bag.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).contains("Items");
  }

  private static boolean migrateLegacy(ItemStack bag, HolderLookup.Provider registries) {
    if (!hasLegacyContents(bag)) {
      return true;
    }

    CompoundTag customData =
        bag.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    if (!(customData.get("Items") instanceof ListTag saved)
        || (!saved.isEmpty() && saved.getElementType() != Tag.TAG_COMPOUND)) {
      return false;
    }
    List<ItemStack> items = new ArrayList<>();
    storedItems(bag).forEach(items::add);
    for (int i = 0; i < saved.size(); i++) {
      ItemStack stack =
          ItemStack.parse(registries, saved.getCompound(i).getCompound("Item"))
              .orElse(ItemStack.EMPTY);
      if (stack.isEmpty()) {
        return false;
      }
      while (!stack.isEmpty()) {
        items.add(stack.split(stack.getMaxStackSize()));
      }
    }

    storeContents(bag, items);
    customData.remove("Items");
    if (customData.isEmpty()) {
      bag.remove(DataComponents.CUSTOM_DATA);
    } else {
      bag.set(DataComponents.CUSTOM_DATA, CustomData.of(customData));
    }
    return true;
  }

  private static void playSound(Player player, SoundEvent sound, float volume) {
    player.level().playSound(null, player, sound, SoundSource.PLAYERS, volume, 1.0F);
  }

  private static void playRejection(Player player) {
    player.playNotifySound(SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 0.2F, 0.65F);
  }
}
