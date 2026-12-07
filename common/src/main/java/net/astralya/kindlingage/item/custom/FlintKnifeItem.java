package net.astralya.kindlingage.item.custom;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.util.function.Supplier;
import net.astralya.kindlingage.config.KindlingAgeConfig;
import net.astralya.kindlingage.util.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

public final class FlintKnifeItem extends Item {
  public static final int FIBER_COUNT = 1;
  public static final int WILD_SEED_COUNT = 1;

  private final Multimap<Attribute, AttributeModifier> meleeAttributes;
  private final Supplier<Item> fiberItem;
  private final int fiberCount;
  private final Supplier<Item> wildSeedItem;
  private final int wildSeedCount;

  public FlintKnifeItem(
      Tier tier,
      Supplier<Item> fiberItem,
      int fiberCount,
      Supplier<Item> wildSeedItem,
      int wildSeedCount,
      Properties properties) {
    super(properties);
    meleeAttributes =
        ImmutableMultimap.of(
            Attributes.ATTACK_DAMAGE,
            new AttributeModifier(
                BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", 1 + tier.getAttackDamageBonus(),
                AttributeModifier.Operation.ADDITION),
            Attributes.ATTACK_SPEED,
            new AttributeModifier(
                BASE_ATTACK_SPEED_UUID, "Weapon modifier", -2.6F,
                AttributeModifier.Operation.ADDITION));
    this.fiberItem = fiberItem;
    this.fiberCount = fiberCount;
    this.wildSeedItem = wildSeedItem;
    this.wildSeedCount = wildSeedCount;
  }

  @Override
  public InteractionResult useOn(UseOnContext context) {
    Level level = context.getLevel();
    BlockPos pos = context.getClickedPos();
    BlockState state = level.getBlockState(pos);
    boolean fiber = state.is(ModTags.Blocks.FLINT_KNIFE_FIBER_SOURCES);
    Player player = context.getPlayer();
    if (player == null || (!fiber && !state.is(ModTags.Blocks.FLINT_KNIFE_WILD_SEED_SOURCES))) {
      return InteractionResult.PASS;
    }

    if (!(level instanceof ServerLevel serverLevel)) {
      return InteractionResult.SUCCESS;
    }

    if (state.getBlock() instanceof DoublePlantBlock) {
      DoubleBlockHalf half = state.getValue(DoublePlantBlock.HALF);
      BlockPos otherPos = half == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
      BlockState otherState = level.getBlockState(otherPos);
      if (otherState.is(state.getBlock()) && otherState.getValue(DoublePlantBlock.HALF) != half) {
        if (!level.mayInteract(player, otherPos)
            || !level.setBlock(
                otherPos,
                otherState.getFluidState().createLegacyBlock(),
                Block.UPDATE_ALL | Block.UPDATE_KNOWN_SHAPE)) {
          return InteractionResult.FAIL;
        }
      }
    }
    if (!level.removeBlock(pos, false)) {
      return InteractionResult.FAIL;
    }

    if (fiber) {
      FlintInteractions.spawnResource(
          serverLevel, pos.getCenter(), new ItemStack(fiberItem.get(), fiberCount));
    } else if (level.random.nextFloat() < KindlingAgeConfig.snapshot().wildSeedDropChance()) {
      FlintInteractions.spawnResource(
          serverLevel, pos.getCenter(), new ItemStack(wildSeedItem.get(), wildSeedCount));
    }
    FlintInteractions.play(
        serverLevel, pos.getCenter(), state, SoundEvents.SHEEP_SHEAR, 0.25F, 1.4F);
    context
        .getItemInHand()
        .hurtAndBreak(1, player, entity -> entity.broadcastBreakEvent(context.getHand()));
    return InteractionResult.CONSUME;
  }

  @Override
  public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
    damageHeldStack(stack, attacker);
    return true;
  }

  @Override
  public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
    return slot == EquipmentSlot.MAINHAND ? meleeAttributes : super.getDefaultAttributeModifiers(slot);
  }

  @Override
  public int getEnchantmentValue() {
    return 10;
  }

  private static void damageHeldStack(ItemStack stack, LivingEntity entity) {
    InteractionHand hand =
        entity.getOffhandItem() == stack ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    EquipmentSlot slot =
        hand == InteractionHand.OFF_HAND ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND;
    stack.hurtAndBreak(1, entity, livingEntity -> livingEntity.broadcastBreakEvent(slot));
  }
}
