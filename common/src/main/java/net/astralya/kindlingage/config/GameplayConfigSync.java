package net.astralya.kindlingage.config;

import dev.architectury.event.events.client.ClientPlayerEvent;
import dev.architectury.event.events.client.ClientTooltipEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
import java.math.BigDecimal;
import net.astralya.kindlingage.KindlingAge;
import net.astralya.kindlingage.item.ModItems;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class GameplayConfigSync {
  private static final ResourceLocation ID =
      ResourceLocation.fromNamespaceAndPath(KindlingAge.MOD_ID, "gameplay_config");
  private static final CustomPacketPayload.Type<Settings> TYPE = new CustomPacketPayload.Type<>(ID);
  private static final StreamCodec<RegistryFriendlyByteBuf, Settings> CODEC =
      StreamCodec.of(
          (buffer, value) -> {
            buffer.writeDouble(value.cookingMultiplier());
            buffer.writeDouble(value.seedChance());
            buffer.writeDouble(value.gravelChance());
            buffer.writeInt(value.wetClayPotDuration());
          },
          buffer ->
              new Settings(
                  buffer.readDouble(),
                  buffer.readDouble(),
                  buffer.readDouble(),
                  buffer.readableBytes() >= Integer.BYTES ? buffer.readInt() : 0));

  private static volatile MinecraftServer server;
  private static volatile Settings clientSettings;

  private GameplayConfigSync() {}

  public static void init() {
    if (Platform.getEnvironment() == Env.SERVER) {
      NetworkManager.registerS2CPayloadType(TYPE, CODEC);
    }
    LifecycleEvent.SERVER_STARTED.register(started -> server = started);
    LifecycleEvent.SERVER_STOPPED.register(
        stopped -> {
          if (server == stopped) {
            server = null;
          }
        });
    PlayerEvent.PLAYER_JOIN.register(GameplayConfigSync::send);
  }

  public static void initClient() {
    NetworkManager.registerReceiver(
        NetworkManager.Side.S2C,
        TYPE,
        CODEC,
        (settings, context) -> context.queue(() -> clientSettings = settings));
    ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(player -> clientSettings = null);
    ClientTooltipEvent.ITEM.register(
        (stack, lines, context, flags) -> {
          Settings settings = clientSettings;
          if (stack.is(ModItems.HEARTH_PIT.get())) {
            lines.add(
                settings == null
                    ? unavailable()
                    : Component.translatable(
                        "recipe.kindlingage.hearth_time", settings.cookingMultiplier()));
          } else if (stack.is(ModItems.FLINT_KNIFE.get())) {
            lines.add(
                settings == null
                    ? unavailable()
                    : Component.translatable(
                        "recipe.kindlingage.config_seed_chance", percent(settings.seedChance())));
          }
        });
  }

  public static void broadcast() {
    MinecraftServer active = server;
    if (active != null) {
      active.execute(() -> active.getPlayerList().getPlayers().forEach(GameplayConfigSync::send));
    }
  }

  public static Settings clientSettings() {
    return clientSettings;
  }

  public static Component unavailable() {
    return Component.translatable("recipe.kindlingage.server_config_unavailable");
  }

  public static String percent(double chance) {
    return BigDecimal.valueOf(chance).movePointRight(2).stripTrailingZeros().toPlainString() + "%";
  }

  private static void send(ServerPlayer player) {
    if (NetworkManager.canPlayerReceive(player, TYPE)) {
      KindlingAgeCommonConfig.Values values = KindlingAgeConfig.snapshot();
      NetworkManager.sendToPlayer(
          player,
          new Settings(
              values.hearthCookingMultiplier(),
              values.wildSeedDropChance(),
              values.gravelWashingSuccessChance(),
              values.wetClayPotDuration()));
    }
  }

  public record Settings(double cookingMultiplier, double seedChance, double gravelChance, int wetClayPotDuration)
      implements CustomPacketPayload {
    @Override
    public Type<Settings> type() {
      return TYPE;
    }
  }
}
