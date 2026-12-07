package net.astralya.mixin;

import java.util.ArrayList;
import java.util.List;
import net.astralya.kindlingage.item.custom.HuntingSpearItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnchantmentHelper.class)
abstract class SpearEnchantmentTableMixin {
  @Inject(method = "getAvailableEnchantmentResults", at = @At("RETURN"), cancellable = true)
  private static void kindlingage$spearTableOptions(
      int power,
      ItemStack stack,
      boolean allowTreasure,
      CallbackInfoReturnable<List<EnchantmentInstance>> result) {
    if (!(stack.getItem() instanceof HuntingSpearItem)) {
      return;
    }

    List<EnchantmentInstance> options = new ArrayList<>(result.getReturnValue());
    options.removeIf(
        option ->
            option.enchantment == Enchantments.CHANNELING
                || option.enchantment == Enchantments.RIPTIDE);
    for (Enchantment enchantment : List.of(Enchantments.LOYALTY, Enchantments.IMPALING)) {
      if (!enchantment.isDiscoverable()
          || (enchantment.isTreasureOnly() && !allowTreasure)
          || options.stream().anyMatch(option -> option.enchantment == enchantment)) {
        continue;
      }
      for (int level = enchantment.getMaxLevel(); level >= enchantment.getMinLevel(); level--) {
        if (power >= enchantment.getMinCost(level) && power <= enchantment.getMaxCost(level)) {
          options.add(new EnchantmentInstance(enchantment, level));
          break;
        }
      }
    }
    result.setReturnValue(options);
  }
}
