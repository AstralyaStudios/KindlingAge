package net.astralya.kindlingage.block.entity.custom;

import java.util.ArrayList;
import java.util.List;
import net.astralya.kindlingage.block.custom.ClayPotBlock;
import net.astralya.kindlingage.block.custom.HearthPitBlock;
import net.astralya.kindlingage.block.entity.ModBlockEntityTypes;
import net.astralya.kindlingage.recipe.ModRecipeTypes;
import net.astralya.kindlingage.recipe.custom.ClayPotRecipe;
import net.astralya.kindlingage.util.SunlightCheck;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Clearable;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class ClayPotBlockEntity extends BlockEntity implements Clearable {
  public static final String CONFIG_CATEGORY = "blocks";
  public static final String CONFIG_WET_DURATION_KEY = "wetClayPotDuration";
  public static final int CAPACITY_MB = 2000;
  public static final int MAX_DISPLAY_INGREDIENTS = 4;
  public static final int DEFAULT_WET_DURATION = 2400;
  public static final int MIN_WET_DURATION = 200;
  public static final int MAX_WET_DURATION = 72000;

  private static final int DEFAULT_MEAL_COLOR = 0xA88456;
  private static final int LEGACY_BATCH_WATER_MB = 500;
  private static final int LEGACY_BATCH_DURATION = 1800;
  private static final int LEGACY_BATCH_SERVINGS = 2;

  private static volatile int wetClayPotDuration = DEFAULT_WET_DURATION;

  private float dryingProgress;
  private int waterMb;
  private final List<ItemStack> ingredients = new ArrayList<>();
  private final List<ItemStack> cookingVisuals = new ArrayList<>(MAX_DISPLAY_INGREDIENTS);
  private ResourceLocation batchRecipe;
  private ItemStack meal = ItemStack.EMPTY;
  private int cookingTicksLeft;
  private int servingsLeft;
  private int batchWaterMb;
  private int batchDuration;
  private int batchServings;
  private int mealColor = DEFAULT_MEAL_COLOR;
  private boolean wasCooking;
  private boolean wasHeatingWater;

  private SunlightCheck sunlightCheck;

  public ClayPotBlockEntity(BlockPos pos, BlockState state) {
    super(ModBlockEntityTypes.CLAY_POT.get(), pos, state);
  }

  public static void applyConfig(int dryingDuration) {
    wetClayPotDuration = Math.clamp(dryingDuration, MIN_WET_DURATION, MAX_WET_DURATION);
  }

  public static int getWetClayPotDuration() {
    return wetClayPotDuration;
  }

  public int getWaterMb() {
    return waterMb;
  }

  public boolean hasVisibleLiquid() {
    return waterMb > 0 || (!meal.isEmpty() && batchWaterMb > 0 && servingsLeft > 0);
  }

  public int getMealColor() {
    return mealColor;
  }

  public float getMealColorProgress() {
    if (meal.isEmpty() || batchDuration <= 0) {
      return 0.0F;
    }
    return Math.clamp(1.0F - cookingTicksLeft / (float) batchDuration, 0.0F, 1.0F);
  }

  public float getWaterSurfaceHeight() {
    float minY = 4.02F / 16.0F;
    float maxY = 7.02F / 16.0F;
    float mealVolume =
        batchServings > 0 && !meal.isEmpty()
            ? batchWaterMb * (servingsLeft / (float) batchServings)
            : 0.0F;
    float fill = Math.clamp((waterMb + mealVolume) / CAPACITY_MB, 0.0F, 1.0F);
    return minY + (maxY - minY) * fill + getMountOffset();
  }

  public float getMountOffset() {
    return ClayPotBlock.isMounted(getBlockState()) ? ClayPotBlock.MOUNTED_OFFSET : 0.0F;
  }

  public ItemStack getDisplayIngredient(int slot) {
    List<ItemStack> display = cookingTicksLeft > 0 ? cookingVisuals : ingredients;
    return slot < display.size() ? display.get(slot) : ItemStack.EMPTY;
  }

  public boolean fillWater(int amountMb) {
    if (hasMealContents() || amountMb <= 0 || amountMb > CAPACITY_MB - waterMb) {
      return false;
    }

    waterMb += amountMb;
    sync();
    return true;
  }

  public boolean drainWater(int amountMb) {
    if (hasMealContents() || amountMb <= 0 || amountMb > waterMb) {
      return false;
    }

    waterMb -= amountMb;
    sync();
    return true;
  }

  public boolean hasMealContents() {
    return !ingredients.isEmpty() || !meal.isEmpty();
  }

  public boolean insertIngredient(Player player, ItemStack stack) {
    if (!(level instanceof ServerLevel serverLevel)
        || !meal.isEmpty()
        || stack.isEmpty()
        || !HearthPitBlock.isLitHearth(level.getBlockState(worldPosition.below()))) {
      return false;
    }

    ItemStack portion = stack.copyWithCount(1);
    List<ItemStack> proposed = new ArrayList<>(ingredients);
    proposed.add(portion);
    RecipeHolder<ClayPotRecipe> recipe =
        findRecipe(serverLevel, new ClayPotRecipe.Input(proposed), false);
    if (recipe == null) {
      return false;
    }

    stack.consume(1, player);
    ingredients.add(portion);
    if (ingredients.size() == recipe.value().ingredientCount()) {
      startBatch(recipe);
    }
    sync();
    return true;
  }

  public boolean retrieveIngredient(Player player) {
    if (ingredients.isEmpty()) {
      return false;
    }

    ItemStack stack = ingredients.removeLast();
    if (!player.getInventory().add(stack)) {
      player.drop(stack, false);
    }
    sync();
    return true;
  }

  public ItemStack takeServing() {
    if (meal.isEmpty() || cookingTicksLeft > 0 || servingsLeft <= 0) {
      return ItemStack.EMPTY;
    }

    ItemStack serving = meal.copy();
    if (--servingsLeft == 0) {
      clearBatch();
    }
    sync();
    return serving;
  }

  public void dropUncommittedIngredients(Level level, BlockPos pos) {
    for (ItemStack stack : ingredients) {
      Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
    }
    ingredients.clear();
  }

  @Override
  public void clearContent() {
    ingredients.clear();
    clearBatch();
    waterMb = 0;
    sync();
  }

  private void clearBatch() {
    cookingVisuals.clear();
    batchRecipe = null;
    meal = ItemStack.EMPTY;
    cookingTicksLeft = 0;
    servingsLeft = 0;
    batchWaterMb = 0;
    batchDuration = 0;
    batchServings = 0;
    mealColor = DEFAULT_MEAL_COLOR;
    wasCooking = false;
  }

  private RecipeHolder<ClayPotRecipe> findRecipe(
      ServerLevel level, ClayPotRecipe.Input input, boolean completeOnly) {
    RecipeHolder<ClayPotRecipe> best = null;
    boolean bestComplete = false;
    for (RecipeHolder<ClayPotRecipe> candidate :
        level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.CLAY_POT_COOKING.get())) {
      ClayPotRecipe recipe = candidate.value();
      boolean complete = input.size() == recipe.ingredientCount();
      if ((completeOnly && !complete)
          || recipe.waterMb() > waterMb
          || !recipe.result().isItemEnabled(level.enabledFeatures())
          || !recipe.accepts(input)) {
        continue;
      }
      if (best == null
          || (complete && !bestComplete)
          || (complete == bestComplete && candidate.id().compareTo(best.id()) < 0)) {
        best = candidate;
        bestComplete = complete;
      }
    }
    return best;
  }

  private void startBatch(RecipeHolder<ClayPotRecipe> recipe) {
    ClayPotRecipe batch = recipe.value();
    cookingVisuals.clear();
    for (int i = 0; i < Math.min(MAX_DISPLAY_INGREDIENTS, ingredients.size()); i++) {
      cookingVisuals.add(ingredients.get(i).copyWithCount(1));
    }
    ingredients.clear();
    waterMb -= batch.waterMb();
    batchRecipe = recipe.id();
    meal = batch.result().copy();
    batchWaterMb = batch.waterMb();
    batchDuration = batch.duration();
    batchServings = batch.servings();
    mealColor = batch.liquidColor().orElse(DEFAULT_MEAL_COLOR);
    cookingTicksLeft = batchDuration;
    servingsLeft = batchServings;
  }

  public static void serverTick(
      Level level, BlockPos pos, BlockState state, ClayPotBlockEntity pot) {
    if (!(level instanceof ServerLevel serverLevel)) {
      return;
    }

    BlockState support = level.getBlockState(pos.below());
    boolean mounted = support.getBlock() instanceof HearthPitBlock;
    if (state.getValue(ClayPotBlock.MOUNTED) != mounted) {
      level.setBlock(pos, state.setValue(ClayPotBlock.MOUNTED, mounted), Block.UPDATE_ALL);
    }

    if (pot.cookingTicksLeft <= 0 && pot.ingredients.isEmpty()) {
      return;
    }

    if (!HearthPitBlock.isLitHearth(support)) {
      if (pot.wasCooking) {
        pot.wasCooking = false;
        pot.sync();
      }
      return;
    }

    if (pot.cookingTicksLeft <= 0) {
      if (level.getGameTime() % 20 == 0 && pot.meal.isEmpty()) {
        RecipeHolder<ClayPotRecipe> recipe =
            pot.findRecipe(serverLevel, new ClayPotRecipe.Input(pot.ingredients), true);
        if (recipe != null) {
          pot.startBatch(recipe);
          pot.sync();
        }
      }
      return;
    }

    pot.wasCooking = true;
    if (--pot.cookingTicksLeft == 0) {
      pot.cookingVisuals.clear();
      pot.wasCooking = false;
      level.playSound(
          null, pos, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.BLOCKS, 0.45F, 0.9F);
      serverLevel.sendParticles(
          ParticleTypes.WHITE_SMOKE,
          pos.getX() + 0.5D,
          pos.getY() + pot.getMountOffset() + 0.53D,
          pos.getZ() + 0.5D,
          3,
          0.08D,
          0.025D,
          0.08D,
          0.014D);
      pot.sync();
      return;
    }

    if (level.getGameTime() % 20 == 0) {
      pot.sync();
    } else {
      level.blockEntityChanged(pos);
    }
  }

  public static void clientTick(
      Level level, BlockPos pos, BlockState state, ClayPotBlockEntity pot) {
    if (!HearthPitBlock.isLitHearth(level.getBlockState(pos.below()))) {
      pot.wasHeatingWater = false;
      return;
    }

    RandomSource random = level.random;
    boolean cooking = pot.cookingTicksLeft > 0;
    boolean hasWater = pot.waterMb > 0 || (cooking && pot.hasVisibleLiquid());
    double surface = pos.getY() + pot.getWaterSurfaceHeight();
    if (hasWater && (!pot.wasHeatingWater || random.nextInt(cooking ? 14 : 28) == 0)) {
      level.addParticle(
          ParticleTypes.BUBBLE_POP,
          pos.getX() + 0.5D + (random.nextDouble() - 0.5D) * 0.28D,
          surface,
          pos.getZ() + 0.5D + (random.nextDouble() - 0.5D) * 0.28D,
          0.0D,
          0.0D,
          0.0D);
    }
    pot.wasHeatingWater = hasWater;

    if (!pot.meal.isEmpty() && random.nextInt(cooking ? 36 : 70) == 0) {
      level.addParticle(
          ParticleTypes.WHITE_SMOKE,
          pos.getX() + 0.5D,
          pos.getY() + pot.getMountOffset() + 0.53D,
          pos.getZ() + 0.5D,
          0.0D,
          0.018D,
          0.0D);
    }
  }

  public void resetDrying() {
    if (dryingProgress != 0.0F) {
      dryingProgress = 0.0F;
      setChanged();
    }
  }

  public boolean tickDryingFinished(Level level, BlockPos pos, boolean heated) {
    int target = getWetClayPotDuration();
    if (target <= 0) {
      return true;
    }

    float increment = heated ? 2.0F : getSunIncrement(level, pos);
    if (increment <= 0.0F) {
      return false;
    }

    dryingProgress += increment;
    setChanged();

    return dryingProgress >= target;
  }

  private float getSunIncrement(Level level, BlockPos pos) {
    if (level == null) {
      return 0.0F;
    }

    if (sunlightCheck == null) {
      sunlightCheck = new SunlightCheck(level, pos);
    } else {
      sunlightCheck.moveTo(pos);
    }

    sunlightCheck.recheckCanSeeSun();
    return sunlightCheck.getGenerationMultiplier();
  }

  private void sync() {
    setChanged();
    Level level = getLevel();
    if (level != null && !level.isClientSide) {
      BlockState state = getBlockState();
      level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_ALL);
    }
  }

  @Override
  protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
    super.saveAdditional(tag, registries);
    tag.putInt("WaterMb", waterMb);
    tag.putFloat("DryingProgress", dryingProgress);
    if (!ingredients.isEmpty()) {
      ListTag saved = new ListTag();
      for (ItemStack stack : ingredients) {
        saved.add(stack.save(registries));
      }
      tag.put("Ingredients", saved);
    }
    if (!meal.isEmpty()) {
      tag.put("Meal", meal.save(registries));
      if (batchRecipe != null) {
        tag.putString("BatchRecipe", batchRecipe.toString());
      }
      tag.putInt("CookingTicksLeft", cookingTicksLeft);
      tag.putInt("ServingsLeft", servingsLeft);
      tag.putInt("BatchWaterMb", batchWaterMb);
      tag.putInt("BatchDuration", batchDuration);
      tag.putInt("BatchServings", batchServings);
      tag.putInt("MealColor", mealColor);
      if (cookingTicksLeft > 0 && !cookingVisuals.isEmpty()) {
        ListTag visualTag = new ListTag();
        for (ItemStack stack : cookingVisuals) {
          visualTag.add(stack.save(registries));
        }
        tag.put("CookingVisuals", visualTag);
      }
    }
  }

  @Override
  protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
    super.loadAdditional(tag, registries);

    waterMb = Math.max(0, tag.getInt("WaterMb"));
    ingredients.clear();
    for (Tag ingredient : tag.getList("Ingredients", Tag.TAG_COMPOUND)) {
      ItemStack.parse(registries, ingredient).ifPresent(ingredients::add);
    }
    meal = ItemStack.parseOptional(registries, tag.getCompound("Meal"));
    servingsLeft = Math.max(0, tag.getInt("ServingsLeft"));
    if (servingsLeft == 0 || meal.isEmpty()) {
      clearBatch();
    } else {
      batchRecipe = ResourceLocation.tryParse(tag.getString("BatchRecipe"));
      cookingTicksLeft = Math.max(0, tag.getInt("CookingTicksLeft"));
      batchWaterMb =
          tag.contains("BatchWaterMb", Tag.TAG_INT)
              ? Math.clamp(tag.getInt("BatchWaterMb"), 0, CAPACITY_MB)
              : LEGACY_BATCH_WATER_MB;
      batchDuration =
          Math.max(
              cookingTicksLeft,
              tag.contains("BatchDuration", Tag.TAG_INT)
                  ? tag.getInt("BatchDuration")
                  : LEGACY_BATCH_DURATION);
      batchServings =
          Math.max(
              servingsLeft,
              tag.contains("BatchServings", Tag.TAG_INT)
                  ? tag.getInt("BatchServings")
                  : LEGACY_BATCH_SERVINGS);
      mealColor =
          tag.contains("MealColor", Tag.TAG_INT)
              ? tag.getInt("MealColor") & 0xFFFFFF
              : DEFAULT_MEAL_COLOR;
    }
    cookingVisuals.clear();
    if (cookingTicksLeft > 0) {
      ListTag visualTag = tag.getList("CookingVisuals", Tag.TAG_COMPOUND);
      for (int i = 0; i < Math.min(MAX_DISPLAY_INGREDIENTS, visualTag.size()); i++) {
        ItemStack.parse(registries, visualTag.get(i))
            .ifPresent(stack -> cookingVisuals.add(stack.copyWithCount(1)));
      }
    }
    wasCooking = false;

    dryingProgress = tag.getFloat("DryingProgress");
    if (dryingProgress < 0.0F) {
      dryingProgress = 0.0F;
    } else if (dryingProgress > getWetClayPotDuration()) {
      dryingProgress = getWetClayPotDuration();
    }

    sunlightCheck = null;
  }

  @Override
  public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
    CompoundTag tag = new CompoundTag();
    saveAdditional(tag, registries);
    return tag;
  }

  public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
    loadAdditional(tag, registries);
  }

  @Override
  public Packet<ClientGamePacketListener> getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }
}
