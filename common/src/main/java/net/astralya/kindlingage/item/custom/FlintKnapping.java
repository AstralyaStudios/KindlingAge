package net.astralya.kindlingage.item.custom;

import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.InteractionEvent;
import net.astralya.kindlingage.advancement.ModAdvancement;
import net.astralya.kindlingage.item.ModItems;
import net.astralya.kindlingage.util.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class FlintKnapping {
  public static final int FLAKE_COUNT = 2;

  private FlintKnapping() {}

  public static void init() {
    InteractionEvent.RIGHT_CLICK_BLOCK.register(FlintKnapping::knap);
  }

  private static EventResult knap(
      Player player, InteractionHand hand, BlockPos pos, Direction face) {
    ItemStack stack = player.getItemInHand(hand);
    if (!stack.is(Items.FLINT) || player.isSpectator()) {
      return EventResult.pass();
    }

    Level level = player.level();
    BlockState state = level.getBlockState(pos);
    if (!state.is(ModTags.Blocks.FLINT_KNAPPING_SURFACES)) {
      return EventResult.pass();
    }

    if (level instanceof ServerLevel serverLevel) {
      if (!level.mayInteract(player, pos)) {
        return EventResult.interruptFalse();
      }
      stack.shrink(1);
      Vec3 chipPosition = pos.getCenter().relative(face, 0.65D);
      boolean producedFlakes =
          FlintInteractions.spawnResource(
              serverLevel, chipPosition, new ItemStack(ModItems.FLINT_FLAKE.get(), FLAKE_COUNT));
      FlintInteractions.play(serverLevel, chipPosition, state, SoundEvents.STONE_HIT, 0.45F, 1.2F);
      if (producedFlakes) {
        ModAdvancement.ROOT.awardInteraction(player);
      }
    }
    return EventResult.interruptTrue();
  }
}
