package net.astralya.mixin;

import net.astralya.kindlingage.item.custom.HuntingSpearItem;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Enchantment.class)
abstract class EnchantmentMixin {
  @Shadow
  public abstract Component description();

  @Inject(
      method = {"isSupportedItem", "canEnchant"},
      at = @At("HEAD"),
      cancellable = true)
  private void kindlingage$excludeSpearEnchantments(
      ItemStack stack, CallbackInfoReturnable<Boolean> result) {
    if (stack.getItem() instanceof HuntingSpearItem
        && description().getContents() instanceof TranslatableContents name
        && (name.getKey().equals("enchantment.minecraft.channeling")
            || name.getKey().equals("enchantment.minecraft.riptide"))) {
      result.setReturnValue(false);
    }
  }
}
