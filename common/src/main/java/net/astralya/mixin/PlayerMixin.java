package net.astralya.mixin;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import net.astralya.kindlingage.advancement.ModAdvancement;
import net.astralya.kindlingage.config.KindlingAgeConfig;
import net.astralya.kindlingage.util.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
abstract class PlayerMixin {
  @Unique private static final Cache<UUID, Boolean> kindlingage$woodcuttingMessages =
      CacheBuilder.newBuilder().expireAfterWrite(3, TimeUnit.SECONDS).build();

  @Inject(method = "blockActionRestricted", at = @At("RETURN"), cancellable = true)
  private void kindlingage$requireWoodcuttingTool(
      Level level, BlockPos pos, GameType gameType, CallbackInfoReturnable<Boolean> cir) {
    if (cir.getReturnValue()
        || !KindlingAgeConfig.preventHandBreakingLogs()
        || !((Object) this instanceof ServerPlayer player)
        || player.getAbilities().instabuild
        || !level.getBlockState(pos).is(BlockTags.LOGS)
        || player.getMainHandItem().is(ModTags.Items.WOODCUTTING_TOOLS)
        || ModAdvancement.hasGraduated(player)) {
      return;
    }

    if (kindlingage$woodcuttingMessages.asMap().putIfAbsent(player.getUUID(), true) == null) {
      player.displayClientMessage(
          Component.translatable("message.kindlingage.woodcutting_tool_required"), true);
    }
    cir.setReturnValue(true);
  }
}
