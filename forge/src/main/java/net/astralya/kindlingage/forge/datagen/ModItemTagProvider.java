package net.astralya.kindlingage.forge.datagen;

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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.Nullable;

public final class ModItemTagProvider extends ItemTagsProvider {
  public ModItemTagProvider(
      PackOutput output,
      CompletableFuture<HolderLookup.Provider> lookupProvider,
      CompletableFuture<TagLookup<Block>> blockTags,
      @Nullable ExistingFileHelper existingFileHelper) {
    super(output, lookupProvider, blockTags, KindlingAge.MOD_ID, existingFileHelper);
  }

  @Override
  protected void addTags(HolderLookup.Provider provider) {
    tag(ModTags.Items.WOODCUTTING_TOOLS).addTag(ItemTags.AXES).add(ModItems.FLINT_HATCHET.get());

    tag(ModTags.Items.RAW_MEAT)
        .add(Items.BEEF, Items.PORKCHOP, Items.CHICKEN, Items.RABBIT, Items.MUTTON)
        .addOptionalTag(new ResourceLocation("c", "foods/raw_meats"));
    tag(ModTags.Items.COOKED_MEAT)
        .add(Items.COOKED_BEEF, Items.COOKED_PORKCHOP, Items.COOKED_CHICKEN, Items.COOKED_RABBIT, Items.COOKED_MUTTON)
        .addOptionalTag(new ResourceLocation("c", "foods/cooked_meats"));
    tag(ModTags.Items.RAW_FISH)
        .add(Items.COD, Items.SALMON, Items.TROPICAL_FISH, Items.PUFFERFISH)
        .addOptionalTag(new ResourceLocation("c", "foods/raw_fishes"));
    tag(ModTags.Items.COOKED_FISH)
        .add(Items.COOKED_COD, Items.COOKED_SALMON)
        .addOptionalTag(new ResourceLocation("c", "foods/cooked_fishes"));

    tag(ModTags.Items.HEARTH_MEAT)
        .add(ModItems.JERKY.get())
        .addTag(ModTags.Items.RAW_MEAT)
        .addTag(ModTags.Items.COOKED_MEAT);
    tag(ModTags.Items.HEARTH_FISH)
        .add(ModItems.DRIED_FISH.get())
        .addTag(ModTags.Items.RAW_FISH)
        .addTag(ModTags.Items.COOKED_FISH);
    tag(ModTags.Items.HEARTH_MUSHROOMS)
        .addTag(ModTags.Items.MUSHROOMS)
        .add(ModItems.ROASTED_MUSHROOM.get());
    tag(ModTags.Items.HEARTH_SEEDS)
        .add(
            Items.WHEAT_SEEDS,
            Items.PUMPKIN_SEEDS,
            Items.MELON_SEEDS,
            Items.BEETROOT_SEEDS,
            Items.TORCHFLOWER_SEEDS,
            ModItems.WILD_SEEDS.get(),
            ModItems.ROASTED_SEEDS.get())
        .addOptionalTag(new ResourceLocation("c", "seeds"))
        .addOptionalTag(new ResourceLocation("forge", "seeds"));

    tag(TagKey.create(Registries.ITEM, new ResourceLocation("c", "tools/knife")))
        .add(ModItems.FLINT_KNIFE.get());
    tag(
            TagKey.create(
                Registries.ITEM, new ResourceLocation("c", "tools/knives")))
        .add(ModItems.FLINT_KNIFE.get());
    tag(
            TagKey.create(
                Registries.ITEM, new ResourceLocation("forge", "tools/knives")))
        .add(ModItems.FLINT_KNIFE.get());
    tag(
            TagKey.create(
                Registries.ITEM, new ResourceLocation("farmersdelight", "tools/knives")))
        .add(ModItems.FLINT_KNIFE.get());

    tag(ItemTags.PICKAXES).add(ModItems.FLINT_PICK.get());

    tag(ModTags.Items.MUSHROOMS)
        .add(Items.BROWN_MUSHROOM, Items.RED_MUSHROOM)
        .addOptionalTag(new ResourceLocation("forge", "mushrooms"));
  }
}
