package net.astralya.kindlingage.item.custom;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.astralya.kindlingage.util.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class FlintHatchetItem extends AxeItem {
  public FlintHatchetItem(Tier tier, Properties properties) {
    super(tier, 0.0F, 0.0F, properties);
  }

  @Override
  public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
    return ImmutableMultimap.of();
  }

  @Override
  public InteractionResult useOn(UseOnContext context) {
    Level level = context.getLevel();
    BlockPos pos = context.getClickedPos();
    BlockState state = level.getBlockState(pos);
    Player player = context.getPlayer();
    if (player == null || !state.is(ModTags.Blocks.FLINT_HATCHET_STICK_SOURCES)) {
      return super.useOn(context);
    }

    if (!(level instanceof ServerLevel serverLevel)) {
      return InteractionResult.SUCCESS;
    }
    if (!level.removeBlock(pos, false)) {
      return InteractionResult.FAIL;
    }

    FlintInteractions.spawnResource(serverLevel, pos.getCenter(), new ItemStack(Items.STICK));
    FlintInteractions.play(
        serverLevel, pos.getCenter(), state, SoundEvents.BAMBOO_BREAK, 0.35F, 1.2F);
    context
        .getItemInHand()
        .hurtAndBreak(1, player, entity -> entity.broadcastBreakEvent(context.getHand()));
    return InteractionResult.CONSUME;
  }
}
