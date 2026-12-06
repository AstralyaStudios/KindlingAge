package net.astralya.kindlingage.forge;

import dev.architectury.platform.forge.EventBuses;
import net.astralya.kindlingage.KindlingAge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(KindlingAge.MOD_ID)
public final class KindlingAgeForge {
  public KindlingAgeForge() {
    var modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
    EventBuses.registerModEventBus(KindlingAge.MOD_ID, modEventBus);
    KindlingAgeForgeConfig.init(modEventBus);
    KindlingAge.init();
  }
}
