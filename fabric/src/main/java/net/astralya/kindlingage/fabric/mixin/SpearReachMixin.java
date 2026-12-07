package net.astralya.kindlingage.fabric.mixin;

import net.astralya.kindlingage.item.custom.HuntingSpearItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(GameRenderer.class)
abstract class SpearReachMixin {
  @Shadow @Final private Minecraft minecraft;

  // The vanilla survival entity cutoff is squared. Block picking keeps its own range.
  @ModifyConstant(method = "pick", constant = @Constant(doubleValue = 9.0D))
  private double kindlingage$spearSurvivalReach(double distanceSquared) {
    double reach = Math.sqrt(distanceSquared) + kindlingage$spearReachBonus();
    return reach * reach;
  }

  @ModifyConstant(method = "pick", constant = @Constant(doubleValue = 6.0D))
  private double kindlingage$spearCreativeReach(double reach) {
    return reach + kindlingage$spearReachBonus();
  }

  @Unique
  private double kindlingage$spearReachBonus() {
    if (minecraft.getCameraEntity() instanceof Player player) {
      ItemStack stack = player.getMainHandItem();
      if (stack.getItem() instanceof HuntingSpearItem
          && (stack.getTag() == null || !stack.getTag().contains("AttributeModifiers", Tag.TAG_LIST))) {
        return HuntingSpearItem.MELEE_REACH_BONUS;
      }
    }
    return 0.0D;
  }
}
