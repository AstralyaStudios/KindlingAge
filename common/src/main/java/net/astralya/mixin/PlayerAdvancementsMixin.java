package net.astralya.mixin;

import java.util.Set;
import java.util.function.Predicate;
import net.astralya.kindlingage.advancement.ModAdvancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.AdvancementTree;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.advancements.AdvancementVisibilityEvaluator;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerAdvancements.class)
abstract class PlayerAdvancementsMixin {
  @Shadow private AdvancementTree tree;
  @Shadow private boolean isFirstPacket;
  @Shadow private ServerPlayer player;
  @Shadow @Final private Set<AdvancementNode> rootsToUpdate;

  @Inject(method = "award", at = @At("RETURN"))
  private void kindlingage$recordGraduation(
      AdvancementHolder advancement, String criterion, CallbackInfoReturnable<Boolean> cir) {
    if (cir.getReturnValue() && advancement.id().equals(ModAdvancement.NEW_AGE.id())) {
      PlayerAdvancements advancements = (PlayerAdvancements) (Object) this;
      if (advancements.getOrStartProgress(advancement).isDone()) {
        ModAdvancement.graduate(player);
      }
    }
  }

  @Inject(method = "flushDirty", at = @At("HEAD"))
  private void kindlingage$initializeProgression(ServerPlayer player, CallbackInfo ci) {
    if (isFirstPacket) {
      ModAdvancement.recognizeExistingProgress(player);
      AdvancementNode root = tree.get(ModAdvancement.ROOT.id());
      if (root != null) {
        rootsToUpdate.add(root.root());
      }
    }
  }

  @Redirect(
      method = "updateTreeVisibility",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/server/advancements/AdvancementVisibilityEvaluator;evaluateVisibility("
                      + "Lnet/minecraft/advancements/AdvancementNode;Ljava/util/function/Predicate;"
                      + "Lnet/minecraft/server/advancements/AdvancementVisibilityEvaluator$Output;)V"))
  private void kindlingage$showProgression(
      AdvancementNode root,
      Predicate<AdvancementNode> isDone,
      AdvancementVisibilityEvaluator.Output output) {
    if (!ModAdvancement.isVisibleAdvancement(root.holder().id())) {
      AdvancementVisibilityEvaluator.evaluateVisibility(root, isDone, output);
      return;
    }
    AdvancementVisibilityEvaluator.evaluateVisibility(
        root,
        isDone,
        (node, visible) ->
            output.accept(
                node, visible || ModAdvancement.isVisibleAdvancement(node.holder().id())));
  }
}
