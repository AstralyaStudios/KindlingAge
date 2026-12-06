package net.astralya.kindlingage.advancement;

import net.astralya.kindlingage.KindlingAge;
import net.minecraft.advancements.Advancement;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.CommandStorage;

public enum ModAdvancement {
  ROOT("root"),
  TOOLS_OF_THE_TRADE("tools_of_the_trade"),
  WHERE_THERES_SMOKE("where_theres_smoke"),
  MAKE_CAMP("make_camp"),
  NEW_AGE("new_age"),
  GONE_FISHING("gone_fishing"),
  PRESERVED_PROVISIONS("something_in_the_air"),
  POT_LUCK("pot_luck");

  public static final String INTERACTION = "successful_interaction";
  public static final String HAS_IRON_INGOT = "has_iron_ingot";
  private static final ResourceLocation PROGRESSION = id("progression");
  private static final ResourceLocation ACQUIRE_HARDWARE =
      new ResourceLocation("story/smelt_iron");

  private final ResourceLocation id;

  ModAdvancement(String path) {
    id = id(path);
  }

  public ResourceLocation id() {
    return id;
  }

  public void awardInteraction(Player player) {
    if (player instanceof ServerPlayer serverPlayer) {
      award(serverPlayer, INTERACTION);
    }
  }

  public static boolean isVisibleAdvancement(ResourceLocation id) {
    if (!KindlingAge.MOD_ID.equals(id.getNamespace())) {
      return false;
    }
    for (ModAdvancement advancement : values()) {
      if (advancement.id.equals(id)) {
        return true;
      }
    }
    return false;
  }

  public static boolean hasGraduated(ServerPlayer player) {
    return server(player).getCommandStorage().get(PROGRESSION).getBoolean(player.getStringUUID());
  }

  public static void graduate(ServerPlayer player) {
    CommandStorage storage = server(player).getCommandStorage();
    CompoundTag progress = storage.get(PROGRESSION);
    String uuid = player.getStringUUID();
    if (!progress.getBoolean(uuid)) {
      progress = progress.copy();
      progress.putBoolean(uuid, true);
      storage.set(PROGRESSION, progress);
    }
  }

  public static void recognizeExistingProgress(ServerPlayer player) {
    if (hasGraduated(player)) {
      return;
    }
    if (hasCompleted(player, NEW_AGE.id)) {
      graduate(player);
    } else if (hasCompleted(player, ACQUIRE_HARDWARE)
        || hasIronIngot(player.getInventory())) {
      NEW_AGE.award(player, HAS_IRON_INGOT);
      graduate(player);
    }
  }

  private static boolean hasIronIngot(Inventory inventory) {
    for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
      if (inventory.getItem(slot).is(Items.IRON_INGOT)) {
        return true;
      }
    }
    return false;
  }

  private void award(ServerPlayer player, String criterion) {
    Advancement advancement = server(player).getAdvancements().getAdvancement(id);
    if (advancement != null) {
      player.getAdvancements().award(advancement, criterion);
    }
  }

  private static boolean hasCompleted(ServerPlayer player, ResourceLocation id) {
    Advancement advancement = server(player).getAdvancements().getAdvancement(id);
    return advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone();
  }

  private static MinecraftServer server(ServerPlayer player) {
    return player.serverLevel().getServer();
  }

  private static ResourceLocation id(String path) {
    return new ResourceLocation(KindlingAge.MOD_ID, path);
  }
}
