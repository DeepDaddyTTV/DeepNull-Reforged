package dev.deepdaddyttv.deepnullreforged.block.entity;

import dev.deepdaddyttv.deepnullreforged.compat.Components;

import dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchPart;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.StyleGlassVariant;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem;
import dev.deepdaddyttv.deepnullreforged.item.SynchronizerItem;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipes;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlockEntities;
import dev.deepdaddyttv.deepnullreforged.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;
import java.util.ArrayList;
import java.util.List;

public class NullWorkbenchBlockEntity extends BlockEntity {
    public static final int INPUT_SLOT_START = 0;
    public static final int INPUT_SLOT_COUNT = 4;
    public static final int OUTPUT_SLOT = 4;
    public static final int NULL_SLOT = 5;
    public static final int SYNCHRONIZER_SLOT = 6;
    public static final int SYNC_NULL_OUTPUT_SLOT = 7;
    public static final int SYNC_SYNCHRONIZER_OUTPUT_SLOT = 8;
    public static final int STYLE_MODIFIER_SLOT = 9;
    private static final int CRAFT_DURATION = 72;
    private static final int SYNC_DURATION = 60;
    private static final String ITEMS_TAG = "Items";
    private static final String CRAFT_PROGRESS_TAG = "CraftProgress";
    private static final String CRAFT_DURATION_TAG = "CraftDuration";
    private static final String SYNC_PROGRESS_TAG = "SyncProgress";
    private static final String SYNC_ACTION_TAG = "SyncAction";
    private static final String OUTPUT_QUEUE_TAG = "OutputQueue";

    private final ItemStackHandler items = new ItemStackHandler(10) {
        @Override
        public void deserializeNBT(RegistryAccess provider, CompoundTag nbt) {
            setSize(10);
            ListTag tagList = nbt.getList("Items", Tag.TAG_COMPOUND);
            for (int i = 0; i < tagList.size(); i++) {
                CompoundTag itemTags = tagList.getCompound(i);
                int slot = itemTags.getInt("Slot");
                if (slot >= 0 && slot < getSlots()) {
                    ItemStack parsed = dev.deepdaddyttv.deepnullreforged.compat.ItemStacks.parse(itemTags);
                    if (!parsed.isEmpty()) {
                        stacks.set(slot, parsed);
                    }
                }
            }
            onLoad();
        }

        @Override
        protected void onContentsChanged(int slot) {
            craftProgress = 0;
            syncProgress = 0;
            syncAction = SyncAction.NONE;
            setChangedAndSync();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot >= INPUT_SLOT_START && slot < INPUT_SLOT_START + INPUT_SLOT_COUNT) {
                return true;
            }
            if (slot == OUTPUT_SLOT) {
                return false;
            }
            if (slot == NULL_SLOT) {
                return stack.getItem() instanceof DeepNullItem;
            }
            if (slot == SYNCHRONIZER_SLOT) {
                return stack.is(ModItems.SYNCHRONIZER.get());
            }
            if (slot == STYLE_MODIFIER_SLOT) {
                return StyleGlassVariant.isSupportedModifier(stack);
            }
            if (slot == SYNC_NULL_OUTPUT_SLOT || slot == SYNC_SYNCHRONIZER_OUTPUT_SLOT) {
                return false;
            }
            return false;
        }
    };

    private int craftProgress;
    private int craftDuration = CRAFT_DURATION;
    /** Items waiting to come out of the Craft output slot one by one, after the crafted item is taken. */
    private final List<ItemStack> outputQueue = new ArrayList<>();
    private int syncProgress;
    private int ticksUntilMirrorRefresh;
    private SyncAction syncAction = SyncAction.NONE;
    private final IItemHandler automationHandler = new AutomationItemHandler();

    public NullWorkbenchBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.NULL_WORKBENCH.get(), pos, blockState);
        ticksUntilMirrorRefresh = Math.floorMod(pos.hashCode(), 5);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, NullWorkbenchBlockEntity workbench) {
        if (level.isClientSide() || state.getValue(dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchBlock.PART) != NullWorkbenchPart.MAIN) {
            return;
        }
        workbench.tickCrafting();
        workbench.tickSync();
        if (workbench.ticksUntilMirrorRefresh-- <= 0) {
            workbench.ticksUntilMirrorRefresh = 4;
            if (DeepNullInventory.peekHasAnyUpgrade(workbench.items.getStackInSlot(NULL_SLOT), DeepNullUpgradeType.ENDER)) {
                workbench.createNullInventory();
            }
        }
    }

    public ItemStackHandler getItemHandler() {
        return items;
    }

    public IItemHandler getAutomationHandler() {
        return automationHandler;
    }

    private final dev.deepdaddyttv.deepnullreforged.capability.WorkbenchTransferStorage transferStorage =
            new dev.deepdaddyttv.deepnullreforged.capability.WorkbenchTransferStorage(this);

    /** The automation slots for Fabric Transfer API hoppers and pipes, on either half of the Workbench. */
    public dev.deepdaddyttv.deepnullreforged.capability.WorkbenchTransferStorage getTransferStorage() {
        return transferStorage;
    }

    /** What a transfer can change: the automation slots and the crafting progress that edits to them reset. */
    public record AutomationSnapshot(java.util.List<ItemStack> stacks, int craftProgress) {
    }

    public AutomationSnapshot snapshotAutomation() {
        java.util.List<ItemStack> stacks = new java.util.ArrayList<>();
        for (int slot = 0; slot <= OUTPUT_SLOT; slot++) {
            stacks.add(items.getStackInSlot(slot).copy());
        }
        return new AutomationSnapshot(stacks, craftProgress);
    }

    public void restoreAutomation(AutomationSnapshot snapshot) {
        for (int slot = 0; slot < snapshot.stacks().size(); slot++) {
            items.setStackInSlot(slot, snapshot.stacks().get(slot).copy());
        }
        craftProgress = snapshot.craftProgress();
    }

    /** How many items are still waiting to come out of the Craft output slot. */
    public int getQueuedOutputCount() {
        return outputQueue.size();
    }

    /** Items still waiting to come out of the output slot; the Workbench drops them when it is broken. */
    public List<ItemStack> takeQueuedOutputs() {
        List<ItemStack> queued = new ArrayList<>(outputQueue);
        outputQueue.clear();
        return queued;
    }

    public int getCraftProgress() {
        return craftProgress;
    }

    public int getCraftDuration() {
        return craftDuration;
    }

    public int getSyncProgress() {
        return syncProgress;
    }

    public int getSyncDuration() {
        return SYNC_DURATION;
    }

    public boolean isSyncing() {
        return syncAction != SyncAction.NONE;
    }

    public Component getSyncStatus() {
        return switch (syncAction) {
            case BACKUP -> Components.translatable("container.deepnullreforged.null_workbench.backup");
            case RESTORE -> Components.translatable("container.deepnullreforged.null_workbench.restore");
            case NONE -> Components.empty();
        };
    }

    public ItemStack getStackInSlot(int slot) {
        return items.getStackInSlot(slot);
    }

    public boolean startBackup() {
        if (isSyncing() || !canBackup()) {
            return false;
        }
        syncAction = SyncAction.BACKUP;
        syncProgress = 0;
        setChangedAndSync();
        return true;
    }

    public boolean startRestore() {
        if (isSyncing() || !canRestore()) {
            return false;
        }
        syncAction = SyncAction.RESTORE;
        syncProgress = 0;
        setChangedAndSync();
        return true;
    }

    public boolean canBackup() {
        return createNullInventory() != null
                && !items.getStackInSlot(SYNCHRONIZER_SLOT).isEmpty()
                && canSyncOutput(items.getStackInSlot(NULL_SLOT), items.getStackInSlot(SYNCHRONIZER_SLOT));
    }

    public boolean canRestore() {
        DeepNullInventory inventory = createNullInventory();
        ItemStack synchronizer = items.getStackInSlot(SYNCHRONIZER_SLOT);
        return inventory != null
                && !synchronizer.isEmpty()
                && SynchronizerItem.hasConfiguration(synchronizer)
                && SynchronizerItem.matchesNullType(synchronizer, inventory.isFluidOnly())
                && canSyncOutput(items.getStackInSlot(NULL_SLOT), synchronizer);
    }

    public boolean applyStyleColors(int frameColor, int glassColor) {
        return applyStyleColors(frameColor, glassColor, null);
    }

    /** Applies colours, and a glass variant when a style item is in its slot. The item replaced is handed back. */
    public boolean applyStyleColors(int frameColor, int glassColor, @Nullable Player player) {
        ItemStack input = items.getStackInSlot(NULL_SLOT);
        if (!(input.getItem() instanceof DeepNullItem deepNullItem) || level == null) {
            return false;
        }
        ItemStack modifier = items.getStackInSlot(STYLE_MODIFIER_SLOT);
        StyleGlassVariant variant = modifier.isEmpty()
                ? DeepNullInventory.getStyleVariant(input)
                : StyleGlassVariant.fromModifier(input, modifier);
        if (!modifier.isEmpty() && variant == StyleGlassVariant.DEFAULT) {
            return false;
        }
        ItemStack styled = input.copy();
        DeepNullInventory inventory = new DeepNullInventory(deepNullItem.tier(), styled, level.registryAccess(), null);
        inventory.setStyle(frameColor, glassColor, variant);
        if (!modifier.isEmpty() && variant != StyleGlassVariant.DEFAULT) {
            ItemStack remaining = modifier.copy();
            remaining.shrink(1);
            items.setStackInSlot(STYLE_MODIFIER_SLOT, remaining.isEmpty() ? ItemStack.EMPTY : remaining);
            refund(DeepNullInventory.takeStyleModifier(styled, level.registryAccess()), player);
            DeepNullInventory.rememberStyleModifier(styled, modifier, level.registryAccess());
        }
        // Style in place so the Null stays in its slot (and on the workbench display).
        items.setStackInSlot(NULL_SLOT, styled);
        setChangedAndSync();
        return true;
    }

    public boolean resetStyleColors() {
        return resetStyleColors(null);
    }

    /**
     * Puts the Null's style back to default and hands back the item that gave it its glass variant. The item goes
     * to the player, not the style slot, so the next Apply uses nothing unless the player puts a new item in.
     */
    public boolean resetStyleColors(@Nullable Player player) {
        ItemStack input = items.getStackInSlot(NULL_SLOT);
        if (!(input.getItem() instanceof DeepNullItem deepNullItem) || level == null) {
            return false;
        }
        ItemStack styled = input.copy();
        DeepNullInventory inventory = new DeepNullInventory(deepNullItem.tier(), styled, level.registryAccess(), null);
        inventory.resetStyleColors();
        refund(DeepNullInventory.takeStyleModifier(styled, level.registryAccess()), player);
        items.setStackInSlot(NULL_SLOT, styled);
        setChangedAndSync();
        return true;
    }

    private void refund(ItemStack stack, @Nullable Player player) {
        if (stack.isEmpty() || level == null) {
            return;
        }
        if (player != null) {
            player.getInventory().placeItemBackInInventory(stack);
        } else {
            net.minecraft.world.Containers.dropItemStack(level, worldPosition.getX() + 0.5D, worldPosition.getY() + 1.0D,
                    worldPosition.getZ() + 0.5D, stack);
        }
    }

    public @Nullable DeepNullInventory createNullInventory() {
        ItemStack stack = items.getStackInSlot(NULL_SLOT);
        if (!(stack.getItem() instanceof DeepNullItem deepNullItem) || level == null) {
            return null;
        }
        return new DeepNullInventory(deepNullItem.tier(), stack, level.registryAccess(), () -> {
            // The inventory writes components directly to this stack. Reinserting it would
            // look like a slot replacement and cancel the workbench's current operation.
            if (items.getStackInSlot(NULL_SLOT) == stack) setChangedAndSync();
        });
    }

    public void setChangedAndSync() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        RegistryAccess registries = level == null ? null : level.registryAccess();
        tag.put(ITEMS_TAG, items.serializeNBT(registries));
        tag.putInt(CRAFT_PROGRESS_TAG, craftProgress);
        tag.putInt(CRAFT_DURATION_TAG, craftDuration);
        tag.putInt(SYNC_PROGRESS_TAG, syncProgress);
        tag.putInt(SYNC_ACTION_TAG, syncAction.ordinal());
        if (!outputQueue.isEmpty()) {
            ListTag queued = new ListTag();
            for (ItemStack stack : outputQueue) {
                queued.add(stack.save(new CompoundTag()));
            }
            tag.put(OUTPUT_QUEUE_TAG, queued);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        RegistryAccess registries = level == null ? null : level.registryAccess();
        if (tag.contains(ITEMS_TAG, Tag.TAG_COMPOUND)) {
            items.deserializeNBT(registries, tag.getCompound(ITEMS_TAG));
        }
        craftProgress = tag.getInt(CRAFT_PROGRESS_TAG);
        craftDuration = tag.contains(CRAFT_DURATION_TAG) ? tag.getInt(CRAFT_DURATION_TAG) : CRAFT_DURATION;
        syncProgress = tag.getInt(SYNC_PROGRESS_TAG);
        syncAction = SyncAction.byId(tag.getInt(SYNC_ACTION_TAG));
        outputQueue.clear();
        for (Tag queued : tag.getList(OUTPUT_QUEUE_TAG, Tag.TAG_COMPOUND)) {
            ItemStack stack = ItemStack.of((CompoundTag) queued);
            if (!stack.isEmpty()) {
                outputQueue.add(stack);
            }
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        saveAdditional(tag);
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void tickCrafting() {
        if (level == null || level.isClientSide) {
            return;
        }

        // Queued items come out of the output slot one at a time, and no new craft starts until they're all out.
        if (!outputQueue.isEmpty()) {
            if (items.getStackInSlot(OUTPUT_SLOT).isEmpty()) {
                items.setStackInSlot(OUTPUT_SLOT, outputQueue.remove(0));
                setChangedAndSync();
            }
            if (craftProgress != 0) {
                craftProgress = 0;
                setChangedAndSync();
            }
            return;
        }

        WorkbenchCraft recipe = findCraft();
        if (recipe == null || !canOutput(recipe.result())) {
            if (craftProgress != 0) {
                craftProgress = 0;
                setChangedAndSync();
            }
            return;
        }

        craftDuration = CRAFT_DURATION;
        craftProgress++;
        if (craftProgress < craftDuration) {
            setChanged();
            return;
        }

        craftProgress = 0;
        recipe.consume().run();
        ItemStack output = items.getStackInSlot(OUTPUT_SLOT);
        if (output.isEmpty()) {
            items.setStackInSlot(OUTPUT_SLOT, recipe.result().copy());
        } else {
            output.grow(recipe.result().getCount());
            items.setStackInSlot(OUTPUT_SLOT, output);
        }
        setChangedAndSync();
    }

    private void tickSync() {
        if (level == null || level.isClientSide || syncAction == SyncAction.NONE) {
            return;
        }

        if ((syncAction == SyncAction.BACKUP && !canBackup()) || (syncAction == SyncAction.RESTORE && !canRestore())) {
            syncAction = SyncAction.NONE;
            syncProgress = 0;
            setChangedAndSync();
            return;
        }

        syncProgress++;
        if (syncProgress < SYNC_DURATION) {
            setChanged();
            return;
        }

        syncProgress = 0;
        switch (syncAction) {
            case BACKUP -> performBackup();
            case RESTORE -> performRestore();
            case NONE -> {
            }
        }
        syncAction = SyncAction.NONE;
        setChangedAndSync();
    }

    private void performBackup() {
        DeepNullInventory inventory = createNullInventory();
        ItemStack synchronizer = items.getStackInSlot(SYNCHRONIZER_SLOT);
        if (inventory == null || synchronizer.isEmpty()) {
            return;
        }
        ItemStack outputNull = items.getStackInSlot(NULL_SLOT).copy();
        ItemStack outputSynchronizer = synchronizer.copy();
        SynchronizerItem.storeConfiguration(outputSynchronizer, inventory.exportConfiguration(), inventory.tier(), inventory.isFluidOnly());
        if (!canSyncOutput(outputNull, outputSynchronizer)) {
            return;
        }
        items.setStackInSlot(NULL_SLOT, ItemStack.EMPTY);
        items.setStackInSlot(SYNCHRONIZER_SLOT, ItemStack.EMPTY);
        placeSyncOutputs(outputNull, outputSynchronizer);
    }

    private void performRestore() {
        ItemStack synchronizer = items.getStackInSlot(SYNCHRONIZER_SLOT);
        ItemStack inputNull = items.getStackInSlot(NULL_SLOT);
        if (!(inputNull.getItem() instanceof DeepNullItem deepNullItem) || synchronizer.isEmpty() || level == null) {
            return;
        }
        CompoundTag configuration = SynchronizerItem.getConfiguration(synchronizer);
        if (configuration == null) {
            return;
        }
        ItemStack outputNull = inputNull.copy();
        DeepNullInventory inventory = new DeepNullInventory(deepNullItem.tier(), outputNull, level.registryAccess(), null);
        inventory.importConfiguration(configuration);
        ItemStack outputSynchronizer = synchronizer.copy();
        if (!canSyncOutput(inventory.backingStack(), outputSynchronizer)) {
            return;
        }
        items.setStackInSlot(NULL_SLOT, ItemStack.EMPTY);
        items.setStackInSlot(SYNCHRONIZER_SLOT, ItemStack.EMPTY);
        placeSyncOutputs(inventory.backingStack(), outputSynchronizer);
    }

    private boolean canOutput(ItemStack result) {
        ItemStack output = items.getStackInSlot(OUTPUT_SLOT);
        if (output.isEmpty()) {
            return true;
        }
        return ItemStack.isSameItemSameTags(output, result)
                && output.getCount() + result.getCount() <= output.getMaxStackSize();
    }

    private boolean canSyncOutput(ItemStack nullResult, ItemStack synchronizerResult) {
        return canPlaceSyncOutput(SYNC_NULL_OUTPUT_SLOT, nullResult)
                && canPlaceSyncOutput(SYNC_SYNCHRONIZER_OUTPUT_SLOT, synchronizerResult);
    }

    private boolean canPlaceSyncOutput(int slot, ItemStack result) {
        if (result.isEmpty()) {
            return true;
        }
        ItemStack existing = items.getStackInSlot(slot);
        if (existing.isEmpty()) {
            return true;
        }
        return ItemStack.isSameItemSameTags(existing, result)
                && existing.getCount() + result.getCount() <= existing.getMaxStackSize();
    }

    private void placeSyncOutputs(ItemStack nullResult, ItemStack synchronizerResult) {
        mergeIntoSlot(SYNC_NULL_OUTPUT_SLOT, nullResult);
        mergeIntoSlot(SYNC_SYNCHRONIZER_OUTPUT_SLOT, synchronizerResult);
    }

    private void mergeIntoSlot(int slot, ItemStack result) {
        if (result.isEmpty()) {
            return;
        }
        ItemStack existing = items.getStackInSlot(slot);
        if (existing.isEmpty()) {
            items.setStackInSlot(slot, result.copy());
            return;
        }
        existing.grow(result.getCount());
        items.setStackInSlot(slot, existing);
    }

    private void consumeIngredients(NullWorkbenchRecipes.CraftRecipe recipe) {
        ItemStack[] grid = inputGridCopy();
        consumeIngredients(recipe, grid);
        for (int i = 0; i < INPUT_SLOT_COUNT; i++) {
            items.setStackInSlot(INPUT_SLOT_START + i, grid[i].isEmpty() ? ItemStack.EMPTY : grid[i]);
        }
    }

    private static void consumeIngredients(NullWorkbenchRecipes.CraftRecipe recipe, ItemStack[] grid) {
        boolean[] consumed = new boolean[grid.length];
        for (NullWorkbenchRecipes.IngredientCount ingredient : recipe.ingredients()) {
            for (int i = 0; i < grid.length; i++) {
                if (consumed[i]) {
                    continue;
                }
                if (ingredient.matches(grid[i])) {
                    grid[i].shrink(ingredient.stack().getCount());
                    if (grid[i].isEmpty()) {
                        grid[i] = ItemStack.EMPTY;
                    }
                    consumed[i] = true;
                    break;
                }
            }
        }
    }

    /** What the Craft tab will make, and how it takes its inputs. */
    private record WorkbenchCraft(ItemStack result, Runnable consume) {
    }

    private @Nullable WorkbenchCraft findCraft() {
        WorkbenchCraft enderCopy = findEnderCopy();
        if (enderCopy != null) {
            return enderCopy;
        }
        NullWorkbenchRecipes.CraftRecipe recipe = findCraftRecipe();
        if (recipe == null) {
            return null;
        }
        if (recipe.result().getItem() instanceof DampNullItem) {
            return findDampNullCraft(recipe);
        }
        return new WorkbenchCraft(recipe.result(), () -> consumeIngredients(recipe));
    }

    /**
     * Null + Fluid Upgrade makes a DampNull. A DampNull holds no items, so a Null that still holds anything is
     * refused instead of having its contents wiped. Its installed upgrades move over to the DampNull; one that
     * can't go on a DampNull of that tier comes out of the output slot after the DampNull is taken.
     */
    private @Nullable WorkbenchCraft findDampNullCraft(NullWorkbenchRecipes.CraftRecipe recipe) {
        if (level == null) {
            return null;
        }
        ItemStack source = ItemStack.EMPTY;
        for (int slot = INPUT_SLOT_START; slot < INPUT_SLOT_START + INPUT_SLOT_COUNT; slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (stack.getItem() instanceof DeepNullItem && !(stack.getItem() instanceof DampNullItem)) {
                source = stack;
                break;
            }
        }
        if (source.isEmpty() || !(recipe.result().getItem() instanceof DampNullItem dampNullItem)) {
            return null;
        }
        DeepNullInventory sourceInventory = new DeepNullInventory(dampNullItem.tier(), source.copyWithCount(1), level.registryAccess(), null);
        if (holdsAnything(sourceInventory)) {
            return null;
        }
        ItemStack result = recipe.result().copy();
        if (source.hasCustomHoverName()) {
            result.setHoverName(source.getHoverName());
        }
        DeepNullInventory resultInventory = new DeepNullInventory(dampNullItem.tier(), result, level.registryAccess(), null);
        IItemHandlerModifiable from = sourceInventory.getUpgradeHandler();
        IItemHandlerModifiable to = resultInventory.getUpgradeHandler();
        List<ItemStack> refunds = new ArrayList<>();
        for (int slot = 0; slot < from.getSlots(); slot++) {
            ItemStack upgrade = from.getStackInSlot(slot);
            if (upgrade.isEmpty()) {
                continue;
            }
            if (slot >= to.getSlots() || !to.isItemValid(slot, upgrade)) {
                refunds.add(upgrade.copy());
                continue;
            }
            to.setStackInSlot(slot, upgrade.copy());
        }
        return new WorkbenchCraft(result, () -> {
            consumeIngredients(recipe);
            // Upgrades the DampNull can't hold come out of the output slot after it, one at a time.
            for (ItemStack refund : refunds) {
                outputQueue.add(refund.copy());
            }
        });
    }

    private ItemStack[] inputGridCopy() {
        ItemStack[] grid = new ItemStack[INPUT_SLOT_COUNT];
        for (int i = 0; i < INPUT_SLOT_COUNT; i++) {
            grid[i] = items.getStackInSlot(INPUT_SLOT_START + i).copy();
        }
        return grid;
    }

    public static boolean holdsAnything(DeepNullInventory inventory) {
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            if (!inventory.getStackInSlot(slot).isEmpty()) {
                return true;
            }
        }
        for (var fluid : inventory.copyFluidStacks()) {
            if (!fluid.isEmpty()) {
                return true;
            }
        }
        for (var chemical : inventory.copyChemicalStacks()) {
            if (!chemical.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /**
     * A card on an Ender channel plus a blank Ender Upgrade, and nothing else, copy the card: the output is a
     * second card on the same channel, the blank card is used up, and the original stays in its slot.
     */
    private @Nullable WorkbenchCraft findEnderCopy() {
        int linkedSlot = -1;
        int blankSlot = -1;
        for (int slot = INPUT_SLOT_START; slot < INPUT_SLOT_START + INPUT_SLOT_COUNT; slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (!(stack.getItem() instanceof EnderUpgradeItem)) {
                return null;
            }
            if (EnderUpgradeItem.getChannel(stack) != null && linkedSlot < 0) {
                linkedSlot = slot;
            } else if (!EnderUpgradeItem.isLinked(stack) && blankSlot < 0) {
                blankSlot = slot;
            } else {
                return null;
            }
        }
        if (linkedSlot < 0 || blankSlot < 0) {
            return null;
        }
        ItemStack copy = EnderUpgradeItem.channelCopy(items.getStackInSlot(linkedSlot), items.getStackInSlot(blankSlot));
        if (copy.isEmpty()) {
            return null;
        }
        int consumedSlot = blankSlot;
        return new WorkbenchCraft(copy, () -> {
            ItemStack blank = items.getStackInSlot(consumedSlot).copy();
            blank.shrink(1);
            items.setStackInSlot(consumedSlot, blank.isEmpty() ? ItemStack.EMPTY : blank);
        });
    }

    private @Nullable NullWorkbenchRecipes.CraftRecipe findCraftRecipe() {
        for (NullWorkbenchRecipes.CraftRecipe recipe : NullWorkbenchRecipes.all()) {
            if (matches(recipe)) {
                return recipe;
            }
        }
        return null;
    }

    private boolean matches(NullWorkbenchRecipes.CraftRecipe recipe) {
        boolean[] used = new boolean[INPUT_SLOT_COUNT];
        for (NullWorkbenchRecipes.IngredientCount ingredient : recipe.ingredients()) {
            boolean matched = false;
            for (int slot = INPUT_SLOT_START; slot < INPUT_SLOT_START + INPUT_SLOT_COUNT; slot++) {
                if (used[slot - INPUT_SLOT_START]) {
                    continue;
                }
                if (ingredient.matches(items.getStackInSlot(slot))) {
                    used[slot - INPUT_SLOT_START] = true;
                    matched = true;
                    break;
                }
            }
            if (!matched) {
                return false;
            }
        }
        for (int slot = INPUT_SLOT_START; slot < INPUT_SLOT_START + INPUT_SLOT_COUNT; slot++) {
            if (!used[slot - INPUT_SLOT_START] && !items.getStackInSlot(slot).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public enum SyncAction {
        NONE,
        BACKUP,
        RESTORE;

        public static SyncAction byId(int id) {
            SyncAction[] values = values();
            return id >= 0 && id < values.length ? values[id] : NONE;
        }
    }

    private final class AutomationItemHandler implements IItemHandlerModifiable {
        @Override
        public int getSlots() {
            return INPUT_SLOT_COUNT + 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot >= 0 && slot < getSlots() ? items.getStackInSlot(slot) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot < INPUT_SLOT_START || slot >= INPUT_SLOT_START + INPUT_SLOT_COUNT) {
                return stack;
            }
            return items.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot < INPUT_SLOT_START || slot > OUTPUT_SLOT) {
                return ItemStack.EMPTY;
            }
            return items.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot >= 0 && slot <= OUTPUT_SLOT ? items.getSlotLimit(slot) : 0;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot >= INPUT_SLOT_START
                    && slot < INPUT_SLOT_START + INPUT_SLOT_COUNT
                    && items.isItemValid(slot, stack);
        }

        @Override
        public void setStackInSlot(int slot, ItemStack stack) {
            if (slot >= 0 && slot <= OUTPUT_SLOT) {
                items.setStackInSlot(slot, stack);
            }
        }
    }
}
