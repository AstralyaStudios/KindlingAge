package net.astralya.kindlingage.item.custom;

import net.astralya.kindlingage.entity.projectile.ThrownSpearEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;

public class HuntingSpearItem extends Item {
  public static final String CONFIG_CATEGORY = "tools";
  public static final String CONFIG_SMALL_GAME_DAMAGE_MULTIPLIER_KEY =
      "huntingSpearSmallGameDamageMultiplier";
  public static final String CONFIG_SMALL_GAME_DAMAGE_BONUS_KEY =
      "huntingSpearSmallGameDamageBonus";
  public static final double DEFAULT_SMALL_GAME_DAMAGE_MULTIPLIER = 1.5D;
  public static final double MIN_SMALL_GAME_DAMAGE_MULTIPLIER = 1.0D;
  public static final double MAX_SMALL_GAME_DAMAGE_MULTIPLIER = 10.0D;
  public static final double DEFAULT_SMALL_GAME_DAMAGE_BONUS = 0.0D;
  public static final double MIN_SMALL_GAME_DAMAGE_BONUS = 0.0D;
  public static final double MAX_SMALL_GAME_DAMAGE_BONUS = 100.0D;
  public static final float MELEE_DAMAGE_BONUS = 4.5F;
  public static final double MELEE_ATTACK_SPEED = -2.8D;
  public static final double MELEE_REACH_BONUS = 0.5D;
  public static final float PROJECTILE_BASE_DAMAGE = 5.5F;
  public static final float SHOOT_POWER = 2.0F;
  public static final int COOLDOWN_TICKS = 8;

  private static final ResourceLocation ENTITY_REACH_ID =
      ResourceLocation.fromNamespaceAndPath("kindlingage", "hunting_spear_entity_reach");
  private static volatile double smallGameDamageMultiplier = DEFAULT_SMALL_GAME_DAMAGE_MULTIPLIER;
  private static volatile double smallGameDamageBonus = DEFAULT_SMALL_GAME_DAMAGE_BONUS;

  public HuntingSpearItem(Properties properties) {
    super(properties);
  }

  public static void applyConfig(double damageMultiplier, double damageBonus) {
    smallGameDamageMultiplier =
        clamp(damageMultiplier, MIN_SMALL_GAME_DAMAGE_MULTIPLIER, MAX_SMALL_GAME_DAMAGE_MULTIPLIER);
    smallGameDamageBonus =
        clamp(damageBonus, MIN_SMALL_GAME_DAMAGE_BONUS, MAX_SMALL_GAME_DAMAGE_BONUS);
  }

  public static double getSmallGameDamageMultiplier() {
    return smallGameDamageMultiplier;
  }

  public static double getSmallGameDamageBonus() {
    return smallGameDamageBonus;
  }

  public static ItemAttributeModifiers createAttributes() {
    return ItemAttributeModifiers.builder()
        .add(
            Attributes.ATTACK_DAMAGE,
            new AttributeModifier(
                BASE_ATTACK_DAMAGE_ID, MELEE_DAMAGE_BONUS, AttributeModifier.Operation.ADD_VALUE),
            EquipmentSlotGroup.MAINHAND)
        .add(
            Attributes.ATTACK_SPEED,
            new AttributeModifier(
                BASE_ATTACK_SPEED_ID, MELEE_ATTACK_SPEED, AttributeModifier.Operation.ADD_VALUE),
            EquipmentSlotGroup.MAINHAND)
        .add(
            Attributes.ENTITY_INTERACTION_RANGE,
            new AttributeModifier(
                ENTITY_REACH_ID, MELEE_REACH_BONUS, AttributeModifier.Operation.ADD_VALUE),
            EquipmentSlotGroup.MAINHAND)
        .build();
  }

  @Override
  public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
    ItemStack stack = player.getItemInHand(hand);

    if (stack.isDamageableItem() && stack.getDamageValue() >= stack.getMaxDamage() - 1) {
      return InteractionResultHolder.fail(stack);
    }

    if (level instanceof ServerLevel serverLevel) {
      ItemStack thrownStack = stack.copyWithCount(1);
      boolean creative = player.getAbilities().instabuild;

      if (!creative) {
        thrownStack.hurtAndBreak(
            1,
            serverLevel,
            player instanceof ServerPlayer serverPlayer ? serverPlayer : null,
            item -> {});
        if (thrownStack.isEmpty()) {
          return InteractionResultHolder.fail(stack);
        }
      }

      ThrownSpearEntity spear = new ThrownSpearEntity(serverLevel, player, thrownStack);
      spear.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, SHOOT_POWER, 1.0F);
      spear.setPosRaw(player.getX(), player.getEyeY() - 0.5D, player.getZ());
      spear.pickup =
          creative ? AbstractArrow.Pickup.CREATIVE_ONLY : AbstractArrow.Pickup.ALLOWED;

      if (!serverLevel.addFreshEntity(spear)) {
        return InteractionResultHolder.fail(stack);
      }
      level.playSound(
          null, spear, SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 1.0F, 1.0F);

      stack.consume(1, player);

      ItemCooldowns cooldowns = player.getCooldowns();
      cooldowns.addCooldown(this, COOLDOWN_TICKS);
      player.awardStat(Stats.ITEM_USED.get(this));
    }

    return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
  }

  @Override
  public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
    stack.hurtAndBreak(1, attacker, EquipmentSlot.MAINHAND);
  }

  @Override
  public int getEnchantmentValue() {
    return 10;
  }

  private static double clamp(double value, double min, double max) {
    return Math.max(min, Math.min(max, value));
  }
}
