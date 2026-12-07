package net.astralya.kindlingage.forge;

import dev.architectury.platform.forge.EventBuses;
import java.util.UUID;
import net.astralya.kindlingage.KindlingAge;
import net.astralya.kindlingage.item.custom.HuntingSpearItem;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(KindlingAge.MOD_ID)
public final class KindlingAgeForge {
  private static final AttributeModifier SPEAR_REACH =
      new AttributeModifier(
          UUID.fromString("f1a41e5b-6960-4049-a362-069685ed3dae"),
          "Kindling Age hunting spear reach",
          HuntingSpearItem.MELEE_REACH_BONUS,
          AttributeModifier.Operation.ADDITION);

  public KindlingAgeForge() {
    var modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
    EventBuses.registerModEventBus(KindlingAge.MOD_ID, modEventBus);
    KindlingAgeForgeConfig.init(modEventBus);
    KindlingAge.init();
    MinecraftForge.EVENT_BUS.addListener(KindlingAgeForge::addSpearReach);
  }

  private static void addSpearReach(ItemAttributeModifierEvent event) {
    if (event.getSlotType() == EquipmentSlot.MAINHAND
        && event.getItemStack().getItem() instanceof HuntingSpearItem
        && (event.getItemStack().getTag() == null
            || !event.getItemStack().getTag().contains("AttributeModifiers", Tag.TAG_LIST))) {
      event.addModifier(ForgeMod.ENTITY_REACH.get(), SPEAR_REACH);
    }
  }
}
