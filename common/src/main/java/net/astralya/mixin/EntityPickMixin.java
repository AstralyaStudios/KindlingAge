package net.astralya.mixin;

import net.astralya.kindlingage.util.MountedPotClipContext;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Entity.class)
abstract class EntityPickMixin {
  @Redirect(
      method = "pick",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/world/level/Level;clip(Lnet/minecraft/world/level/ClipContext;)Lnet/minecraft/world/phys/BlockHitResult;"))
  private BlockHitResult kindlingage$clipMountedPot(Level level, ClipContext context) {
    if ((Object) this instanceof Player player) {
      MountedPotClipContext mounted = new MountedPotClipContext(context, player);
      return mounted.resolvePotHit(level, level.clip(mounted));
    }
    return level.clip(context);
  }
}
