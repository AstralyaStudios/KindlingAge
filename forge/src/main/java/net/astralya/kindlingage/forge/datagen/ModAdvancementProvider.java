package net.astralya.kindlingage.forge.datagen;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.astralya.kindlingage.advancement.ModAdvancement;
import net.astralya.kindlingage.block.ModBlocks;
import net.astralya.kindlingage.item.ModItems;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.FrameType;
import net.minecraft.advancements.RequirementsStrategy;
import net.minecraft.advancements.critereon.ImpossibleTrigger;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.common.data.ExistingFileHelper;
import net.minecraftforge.common.data.ForgeAdvancementProvider;

public final class ModAdvancementProvider extends ForgeAdvancementProvider {
  private static final ResourceLocation BACKGROUND =
      new ResourceLocation("textures/gui/advancements/backgrounds/adventure.png");

  public ModAdvancementProvider(
      PackOutput output,
      CompletableFuture<HolderLookup.Provider> registries,
      ExistingFileHelper existingFileHelper) {
    super(
        output,
        registries,
        existingFileHelper,
        List.of((lookup, writer, files) -> generate(writer)));
  }

  private static void generate(Consumer<Advancement> writer) {
    Advancement root =
        interaction(node(ModAdvancement.ROOT, ModItems.FLINT_FLAKE.get(), FrameType.TASK, true))
            .save(writer, ModAdvancement.ROOT.id().toString());

    Advancement tools =
        node(ModAdvancement.TOOLS_OF_THE_TRADE, ModItems.FLINT_HATCHET.get(), FrameType.TASK, true)
            .parent(root)
            .addCriterion(
                "has_flint_knife",
                InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.FLINT_KNIFE.get()))
            .addCriterion(
                "has_flint_hatchet",
                InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.FLINT_HATCHET.get()))
            .addCriterion(
                "has_flint_pick",
                InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.FLINT_PICK.get()))
            .save(writer, ModAdvancement.TOOLS_OF_THE_TRADE.id().toString());

    Advancement hearth =
        interaction(
                node(
                    ModAdvancement.WHERE_THERES_SMOKE,
                    ModItems.HEARTH_PIT.get(),
                    FrameType.TASK,
                    true))
            .parent(tools)
            .save(writer, ModAdvancement.WHERE_THERES_SMOKE.id().toString());

    Advancement camp =
        interaction(node(ModAdvancement.MAKE_CAMP, ModItems.REED_MAT.get(), FrameType.TASK, true))
            .parent(hearth)
            .save(writer, ModAdvancement.MAKE_CAMP.id().toString());

    node(ModAdvancement.NEW_AGE, Items.IRON_INGOT, FrameType.GOAL, true)
        .parent(camp)
        .addCriterion(
            ModAdvancement.HAS_IRON_INGOT,
            InventoryChangeTrigger.TriggerInstance.hasItems(Items.IRON_INGOT))
        .save(writer, ModAdvancement.NEW_AGE.id().toString());

    interaction(node(ModAdvancement.GONE_FISHING, ModBlocks.FISH_TRAP.get(), FrameType.TASK, false))
        .parent(hearth)
        .save(writer, ModAdvancement.GONE_FISHING.id().toString());

    node(ModAdvancement.PRESERVED_PROVISIONS, ModItems.JERKY.get(), FrameType.TASK, false)
        .parent(hearth)
        .addCriterion(
            "has_dried_fish",
            InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.DRIED_FISH.get()))
        .addCriterion(
            "has_jerky", InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.JERKY.get()))
        .requirements(RequirementsStrategy.OR)
        .save(writer, ModAdvancement.PRESERVED_PROVISIONS.id().toString());

    interaction(node(ModAdvancement.POT_LUCK, ModBlocks.CLAY_POT.get(), FrameType.TASK, false))
        .parent(hearth)
        .save(writer, ModAdvancement.POT_LUCK.id().toString());
  }

  private static Advancement.Builder interaction(Advancement.Builder builder) {
    return builder.addCriterion(
        ModAdvancement.INTERACTION, new ImpossibleTrigger.TriggerInstance());
  }

  private static Advancement.Builder node(
      ModAdvancement advancement, ItemLike icon, FrameType type, boolean notify) {
    String translation = "advancements.kindlingage." + advancement.id().getPath();
    return Advancement.Builder.advancement()
        .display(
            icon,
            Component.translatable(translation + ".title"),
            Component.translatable(translation + ".description"),
            advancement == ModAdvancement.ROOT ? BACKGROUND : null,
            type,
            notify,
            advancement == ModAdvancement.NEW_AGE,
            false);
  }
}
