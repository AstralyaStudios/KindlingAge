package net.astralya.kindlingage.entity.projectile;

import net.astralya.kindlingage.entity.ModEntityTypes;
import net.astralya.kindlingage.item.ModItems;
import net.astralya.kindlingage.item.custom.HuntingSpearItem;
import net.astralya.kindlingage.util.ModTags;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public final class ThrownSpearEntity extends AbstractArrow {
  private static final String PICKUP_ITEM_TAG = "SpearItem";

  private static final EntityDataAccessor<Byte> ID_LOYALTY =
      SynchedEntityData.defineId(ThrownSpearEntity.class, EntityDataSerializers.BYTE);

  private ItemStack spearItem = new ItemStack(ModItems.HUNTING_SPEAR.get());
  private boolean dealtDamage;
  private int returnTicks;

  public ThrownSpearEntity(EntityType<? extends ThrownSpearEntity> entityType, Level level) {
    super(entityType, level);
  }

  public ThrownSpearEntity(Level level, LivingEntity shooter, ItemStack pickupItemStack) {
    super(ModEntityTypes.THROWN_SPEAR.get(), shooter, level);
    this.spearItem = pickupItemStack.copy();
    this.updateLoyaltyFromItem();
  }

  @Override
  protected void defineSynchedData() {
    super.defineSynchedData();
    this.entityData.define(ID_LOYALTY, (byte) 0);
  }

  @Override
  public void tick() {
    if (this.inGroundTime > 2) {
      this.dealtDamage = true;
    }

    Entity owner = this.getOwner();
    int loyalty = this.entityData.get(ID_LOYALTY);

    if (loyalty > 0 && (this.dealtDamage || this.isNoPhysics())) {
      if (owner == null
          || !owner.isAlive()
          || owner.isSpectator()
          || owner.level() != this.level()) {
        if (this.level() instanceof ServerLevel serverLevel) {
          if (this.pickup == Pickup.ALLOWED) {
            ItemEntity droppedSpear =
                new ItemEntity(
                    serverLevel,
                    this.getX(),
                    this.getY() + 0.1D,
                    this.getZ(),
                    this.getPickupItem());
            droppedSpear.setDefaultPickUpDelay();
            if (!serverLevel.addFreshEntity(droppedSpear)) {
              return;
            }
          }
          this.discard();
          return;
        }
      } else {
        this.setNoPhysics(true);

        Vec3 offset = owner.getEyePosition().subtract(this.position());
        this.setPosRaw(this.getX(), this.getY() + offset.y * 0.008D * loyalty, this.getZ());

        if (this.level().isClientSide) {
          this.yOld = this.getY();
        }

        this.setDeltaMovement(
            this.getDeltaMovement().scale(0.94D).add(offset.normalize().scale(0.065D * loyalty)));

        if (this.returnTicks++ == 0) {
          this.playSound(SoundEvents.TRIDENT_RETURN, 10.0F, 1.0F);
        }
      }
    }

    super.tick();
  }

  @Override
  protected ItemStack getPickupItem() {
    return this.spearItem.copy();
  }

  public ItemStack getSpearItem() {
    return this.spearItem;
  }

  @Override
  protected EntityHitResult findHitEntity(Vec3 start, Vec3 end) {
    return this.dealtDamage ? null : super.findHitEntity(start, end);
  }

  @Override
  protected void onHitEntity(EntityHitResult result) {
    if (this.level().isClientSide || this.dealtDamage) {
      return;
    }

    this.dealtDamage = true;
    Entity entity = result.getEntity();
    Entity owner = this.getOwner();
    DamageSource damageSource = this.damageSources().trident(this, owner == null ? this : owner);

    float damage = HuntingSpearItem.PROJECTILE_BASE_DAMAGE;
    if (entity.getType().is(ModTags.EntityTypes.SMALL_GAME)) {
      damage =
          (float)
              (damage * HuntingSpearItem.getSmallGameDamageMultiplier()
                  + HuntingSpearItem.getSmallGameDamageBonus());
    }

    boolean boosted = damage > HuntingSpearItem.PROJECTILE_BASE_DAMAGE;
    if (entity instanceof LivingEntity livingTarget) {
      damage += EnchantmentHelper.getDamageBonus(this.spearItem, livingTarget.getMobType());
    }

    if (entity.hurt(damageSource, damage)) {
      if (owner instanceof LivingEntity livingOwner) {
        if (entity instanceof LivingEntity livingTarget) {
          EnchantmentHelper.doPostHurtEffects(livingTarget, livingOwner);
        }
        EnchantmentHelper.getEnchantments(this.spearItem)
            .forEach((enchantment, level) -> enchantment.doPostAttack(livingOwner, entity, level));
      }

      if (entity instanceof LivingEntity livingTarget) {
        this.applyEnchantmentKnockback(livingTarget);
        this.doPostHurtEffects(livingTarget);
      }

      this.playSound(SoundEvents.TRIDENT_HIT, 0.55F, 0.94F);
      if (boosted) {
        this.playSound(SoundEvents.PLAYER_ATTACK_CRIT, 0.28F, 0.9F);
      }
    }

    this.setDeltaMovement(this.getDeltaMovement().scale(0.01D));
  }

  private void applyEnchantmentKnockback(LivingEntity target) {
    int strength =
        EnchantmentHelper.getItemEnchantmentLevel(Enchantments.KNOCKBACK, this.spearItem);
    if (strength <= 0) {
      return;
    }

    double resistance =
        Math.max(0.0D, 1.0D - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
    Vec3 push =
        this.getDeltaMovement()
            .multiply(1.0D, 0.0D, 1.0D)
            .normalize()
            .scale(strength * 0.6D * resistance);
    if (push.lengthSqr() > 0.0D) {
      target.push(push.x, 0.1D, push.z);
    }
  }

  @Override
  protected boolean tryPickup(Player player) {
    return !player.isSpectator()
        && (!this.isNoPhysics() || this.ownedBy(player))
        && (this.pickup != Pickup.ALLOWED || player.getInventory().getFreeSlot() >= 0)
        && super.tryPickup(player);
  }

  @Override
  protected void tickDespawn() {
    if (this.entityData.get(ID_LOYALTY) <= 0) {
      super.tickDespawn();
    }
  }

  @Override
  protected SoundEvent getDefaultHitGroundSoundEvent() {
    return SoundEvents.TRIDENT_HIT_GROUND;
  }

  @Override
  protected float getWaterInertia() {
    return 0.99F;
  }

  @Override
  public boolean shouldRender(double x, double y, double z) {
    return true;
  }

  @Override
  public void addAdditionalSaveData(CompoundTag tag) {
    super.addAdditionalSaveData(tag);
    tag.putBoolean("DealtDamage", this.dealtDamage);
    if (!this.spearItem.isEmpty()) {
      tag.put(PICKUP_ITEM_TAG, this.spearItem.save(new CompoundTag()));
    }
  }

  @Override
  public void readAdditionalSaveData(CompoundTag tag) {
    super.readAdditionalSaveData(tag);
    this.dealtDamage = tag.getBoolean("DealtDamage");
    if (tag.contains(PICKUP_ITEM_TAG, Tag.TAG_COMPOUND)) {
      this.spearItem = ItemStack.of(tag.getCompound(PICKUP_ITEM_TAG));
    }
    this.updateLoyaltyFromItem();
  }

  private void updateLoyaltyFromItem() {
    if (!this.level().isClientSide) {
      int loyalty = EnchantmentHelper.getLoyalty(this.spearItem);
      this.entityData.set(ID_LOYALTY, (byte) Math.max(0, Math.min(Byte.MAX_VALUE, loyalty)));
    }
  }
}
