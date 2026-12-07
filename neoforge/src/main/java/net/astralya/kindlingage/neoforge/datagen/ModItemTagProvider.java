package net.astralya.kindlingage.neoforge.datagen;

import java.util.concurrent.CompletableFuture;
import net.astralya.kindlingage.KindlingAge;
import net.astralya.kindlingage.item.ModItems;
import net.astralya.kindlingage.util.ModTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public final class ModItemTagProvider extends ItemTagsProvider {
  public ModItemTagProvider(
      PackOutput output,
      CompletableFuture<HolderLookup.Provider> lookupProvider,
      CompletableFuture<TagLookup<net.minecraft.world.level.block.Block>> blockTags,
      ExistingFileHelper existingFileHelper) {
    super(output, lookupProvider, blockTags, KindlingAge.MOD_ID, existingFileHelper);
  }

  @Override
  protected void addTags(HolderLookup.Provider lookupProvider) {
    tag(ModTags.Items.WOODCUTTING_TOOLS).addTag(ItemTags.AXES).add(ModItems.FLINT_HATCHET.get());

    tag(ModTags.Items.HEARTH_MEAT)
        .add(ModItems.JERKY.get())
        .addOptionalTag(ResourceLocation.fromNamespaceAndPath("c", "foods/raw_meat"))
        .addOptionalTag(ResourceLocation.fromNamespaceAndPath("c", "foods/cooked_meat"));
    tag(ModTags.Items.HEARTH_FISH)
        .add(ModItems.DRIED_FISH.get())
        .addOptionalTag(ResourceLocation.fromNamespaceAndPath("c", "foods/raw_fish"))
        .addOptionalTag(ResourceLocation.fromNamespaceAndPath("c", "foods/cooked_fish"));
    tag(ModTags.Items.HEARTH_MUSHROOMS)
        .add(ModItems.ROASTED_MUSHROOM.get())
        .addOptionalTag(ResourceLocation.fromNamespaceAndPath("c", "mushrooms"));
    tag(ModTags.Items.HEARTH_SEEDS)
        .add(ModItems.WILD_SEEDS.get(), ModItems.ROASTED_SEEDS.get())
        .addOptionalTag(ResourceLocation.fromNamespaceAndPath("c", "seeds"));

    tag(TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "tools/knife")))
        .add(ModItems.FLINT_KNIFE.get());
    tag(
            TagKey.create(
                Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath("farmersdelight", "tools/knives")))
        .add(ModItems.FLINT_KNIFE.get());

    tag(ItemTags.PICKAXES).add(ModItems.FLINT_PICK.get());

    tag(ItemTags.TRIDENT_ENCHANTABLE).add(ModItems.HUNTING_SPEAR.get());

    tag(ItemTags.DURABILITY_ENCHANTABLE)
        .add(ModItems.HUNTING_SPEAR.get())
        .add(ModItems.FLINT_HATCHET.get())
        .add(ModItems.FLINT_KNIFE.get());

    tag(ItemTags.MINING_ENCHANTABLE).add(ModItems.FLINT_HATCHET.get());

    tag(ItemTags.MINING_LOOT_ENCHANTABLE).add(ModItems.FLINT_HATCHET.get());
  }
}
