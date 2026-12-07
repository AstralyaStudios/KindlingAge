package net.astralya.mixin;

import net.astralya.kindlingage.item.custom.HuntingSpearItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Enchantment.class)
abstract class SpearEnchantmentMixin {
  @Inject(method = "canEnchant", at = @At("HEAD"), cancellable = true)
  private void kindlingage$spearEnchantment(
      ItemStack stack, CallbackInfoReturnable<Boolean> result) {
    if (!(stack.getItem() instanceof HuntingSpearItem)) {
      return;
    }
    Enchantment enchantment = (Enchantment) (Object) this;
    if (enchantment == Enchantments.LOYALTY || enchantment == Enchantments.IMPALING) {
      result.setReturnValue(true);
    } else if (enchantment == Enchantments.CHANNELING || enchantment == Enchantments.RIPTIDE) {
      result.setReturnValue(false);
    }
  }
}
