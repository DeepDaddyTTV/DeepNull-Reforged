package dev.deepdaddyttv.deepnullreforged.block.entity;

import dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem;

import dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchBlock;
import dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchPart;
import dev.deepdaddyttv.deepnullreforged.inventory.EnderLink;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullConfiguration;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullStyle;
import dev.deepdaddyttv.deepnullreforged.inventory.StyleGlassVariant;
import dev.deepdaddyttv.deepnullreforged.item.SynchronizerItem;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullData;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullItemHandler;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemStackHandler;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipes;
import dev.deepdaddyttv.deepnullreforged.registry.ModContent;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.ITickableTileEntity;
import net.minecraft.block.BlockState;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraft.util.Direction;

/** The Null Workbench machine: crafts on the Craft tab, backs up and restores settings on Sync, restyles on Style. */
public class NullWorkbenchBlockEntity extends TileEntity implements ITickableTileEntity {
    public static final int INPUT_SLOT_START = 0;
    public static final int INPUT_SLOT_COUNT = 4;
    public static final int OUTPUT_SLOT = 4;
    public static final int NULL_SLOT = 5;
    public static final int SYNCHRONIZER_SLOT = 6;
    public static final int SYNC_NULL_OUTPUT_SLOT = 7;
    public static final int SYNC_SYNCHRONIZER_OUTPUT_SLOT = 8;
    public static final int STYLE_MODIFIER_SLOT = 9;
    public static final int SLOT_COUNT = 10;
    private static final int CRAFT_DURATION = 72;
    private static final int SYNC_DURATION = 60;
    private static final String ITEMS_TAG = "Items";
    private static final String CRAFT_PROGRESS_TAG = "CraftProgress";
    private static final String CRAFT_DURATION_TAG = "CraftDuration";
    private static final String SYNC_PROGRESS_TAG = "SyncProgress";
    private static final String SYNC_ACTION_TAG = "SyncAction";
    private static final String OUTPUT_QUEUE_TAG = "OutputQueue";

    private final ItemStackHandler items = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public void deserializeNBT(CompoundNBT nbt) {
            super.deserializeNBT(nbt);
            if (stacks.size() != SLOT_COUNT) {
                net.minecraft.util.NonNullList<ItemStack> loaded = stacks;
                setSize(SLOT_COUNT);
                for (int slot = 0; slot < Math.min(SLOT_COUNT, loaded.size()); slot++) stacks.set(slot, loaded.get(slot));
            }
        }

        @Override
        protected void onContentsChanged(int slot) {
            craftProgress = 0;
            syncProgress = 0;
            syncAction = SyncAction.NONE;
            setChangedAndSync();
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == NULL_SLOT || slot == SYNCHRONIZER_SLOT || slot == SYNC_NULL_OUTPUT_SLOT || slot == SYNC_SYNCHRONIZER_OUTPUT_SLOT ? 1 : 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot >= INPUT_SLOT_START && slot < INPUT_SLOT_START + INPUT_SLOT_COUNT) return true;
            if (slot == NULL_SLOT) return DeepNullStyle.isNull(stack);
            if (slot == SYNCHRONIZER_SLOT) return stack.getItem() == ModContent.SYNCHRONIZER.get();
            if (slot == STYLE_MODIFIER_SLOT) return StyleGlassVariant.isSupportedModifier(stack);
            return false;
        }
    };

    private int craftProgress;
    /** Items waiting to come out of the Craft output slot one by one, after the crafted item is taken. */
    private final java.util.List<ItemStack> outputQueue = new java.util.ArrayList<>();
    private int craftDuration = CRAFT_DURATION;
    private int syncProgress;
    private SyncAction syncAction = SyncAction.NONE;
    private final IItemHandler automationHandler = new AutomationItemHandler();
    private final LazyOptional<IItemHandler> automationCapability = LazyOptional.of(() -> automationHandler);

    public NullWorkbenchBlockEntity() {
        super(ModContent.NULL_WORKBENCH_TILE.get());
    }

    @Override
    public void tick() {
        if (level == null || level.isClientSide) return;
        BlockState state = getBlockState();
        if (!(state.getBlock() instanceof NullWorkbenchBlock) || state.getValue(NullWorkbenchBlock.PART) != NullWorkbenchPart.MAIN) return;
        tickCrafting();
        tickSync();
    }

    /** Item handler capability for hoppers and pipes, on either half of the workbench. */
    @Nonnull
    @Override
    public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> capability, @Nullable Direction side) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            NullWorkbenchBlockEntity main = mainWorkbench();
            if (main != null) return main.automationCapability.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        automationCapability.invalidate();
    }

    /** This block entity on the main half, or the main half's when this one sits on the extension. */
    @Nullable
    public NullWorkbenchBlockEntity mainWorkbench() {
        BlockState state = getBlockState();
        if (!(state.getBlock() instanceof NullWorkbenchBlock) || state.getValue(NullWorkbenchBlock.PART) == NullWorkbenchPart.MAIN) return this;
        if (level == null) return null;
        TileEntity main = level.getBlockEntity(NullWorkbenchBlock.resolveMainPos(state, worldPosition));
        return main instanceof NullWorkbenchBlockEntity ? (NullWorkbenchBlockEntity) main : null;
    }

    public ItemStackHandler getItemHandler() {
        return items;
    }

    /** Hoppers and pipes: insert into the four inputs, extract from the inputs and the output. */
    public IItemHandler getAutomationHandler() {
        return automationHandler;
    }

    /** How many items are still waiting to come out of the Craft output slot. */
    public int getQueuedOutputCount() {
        return outputQueue.size();
    }

    /** Takes everything still queued behind the output slot, for dropping when the Workbench is broken. */
    public java.util.List<ItemStack> takeQueuedOutput() {
        java.util.List<ItemStack> queued = new java.util.ArrayList<>(outputQueue);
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

    public ITextComponent getSyncStatus() {
        switch (syncAction) {
            case BACKUP: return new TranslationTextComponent("container.deepnullreforged.null_workbench.backup");
            case RESTORE: return new TranslationTextComponent("container.deepnullreforged.null_workbench.restore");
            default: return StringTextComponent.EMPTY;
        }
    }

    public ItemStack getStackInSlot(int slot) {
        return items.getStackInSlot(slot);
    }

    public boolean startBackup() {
        if (isSyncing() || !canBackup()) return false;
        syncAction = SyncAction.BACKUP;
        syncProgress = 0;
        setChangedAndSync();
        return true;
    }

    public boolean startRestore() {
        if (isSyncing() || !canRestore()) return false;
        syncAction = SyncAction.RESTORE;
        syncProgress = 0;
        setChangedAndSync();
        return true;
    }

    public boolean canBackup() {
        ItemStack nullStack = items.getStackInSlot(NULL_SLOT);
        ItemStack synchronizer = items.getStackInSlot(SYNCHRONIZER_SLOT);
        return DeepNullStyle.isNull(nullStack) && !synchronizer.isEmpty() && canSyncOutput(nullStack, synchronizer);
    }

    public boolean canRestore() {
        ItemStack nullStack = items.getStackInSlot(NULL_SLOT);
        ItemStack synchronizer = items.getStackInSlot(SYNCHRONIZER_SLOT);
        return DeepNullStyle.isNull(nullStack)
                && !synchronizer.isEmpty()
                && SynchronizerItem.hasConfiguration(synchronizer)
                && SynchronizerItem.matchesNullType(synchronizer, DeepNullStyle.isDampNull(nullStack))
                && canSyncOutput(nullStack, synchronizer);
    }

    public boolean applyStyleColors(int frameColor, int glassColor) {
        return applyStyleColors(frameColor, glassColor, null);
    }

    /** Applies colours, and a glass variant when a style item is in its slot. The item replaced is handed back. */
    public boolean applyStyleColors(int frameColor, int glassColor, @Nullable net.minecraft.entity.player.PlayerEntity player) {
        ItemStack input = items.getStackInSlot(NULL_SLOT);
        if (!DeepNullStyle.isNull(input)) return false;
        ItemStack modifier = items.getStackInSlot(STYLE_MODIFIER_SLOT);
        StyleGlassVariant variant = modifier.isEmpty() ? DeepNullStyle.variant(input) : StyleGlassVariant.fromModifier(input, modifier);
        if (!modifier.isEmpty() && variant == StyleGlassVariant.DEFAULT) return false;
        ItemStack styled = input.copy();
        DeepNullStyle.setStyle(styled, frameColor, glassColor, variant);
        if (!modifier.isEmpty()) {
            ItemStack remaining = modifier.copy();
            remaining.shrink(1);
            items.setStackInSlot(STYLE_MODIFIER_SLOT, remaining.isEmpty() ? ItemStack.EMPTY : remaining);
            refund(DeepNullStyle.takeStyleModifier(styled), player);
            DeepNullStyle.rememberStyleModifier(styled, modifier);
        }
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
    public boolean resetStyleColors(@Nullable net.minecraft.entity.player.PlayerEntity player) {
        ItemStack input = items.getStackInSlot(NULL_SLOT);
        if (!DeepNullStyle.isNull(input)) return false;
        ItemStack styled = input.copy();
        refund(DeepNullStyle.takeStyleModifier(styled), player);
        DeepNullStyle.resetStyle(styled);
        items.setStackInSlot(NULL_SLOT, styled);
        setChangedAndSync();
        return true;
    }

    private void refund(ItemStack stack, @Nullable net.minecraft.entity.player.PlayerEntity player) {
        if (stack.isEmpty() || level == null) return;
        if (player != null) {
            if (!player.inventory.add(stack)) player.drop(stack, false);
        } else {
            net.minecraft.inventory.InventoryHelper.dropItemStack(level, worldPosition.getX() + 0.5D, worldPosition.getY() + 1.0D,
                    worldPosition.getZ() + 0.5D, stack);
        }
    }

    public void setChangedAndSync() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public CompoundNBT save(CompoundNBT root) {
        super.save(root);
        return writeState(root);
    }

    @Override
    public void load(BlockState state, CompoundNBT root) {
        super.load(state, root);
        readState(root);
    }

    @Override
    public CompoundNBT getUpdateTag() {
        return save(new CompoundNBT());
    }

    @Nullable
    @Override
    public net.minecraft.network.play.server.SUpdateTileEntityPacket getUpdatePacket() {
        return new net.minecraft.network.play.server.SUpdateTileEntityPacket(worldPosition, 0, writeState(new CompoundNBT()));
    }

    @Override
    public void onDataPacket(net.minecraft.network.NetworkManager network, net.minecraft.network.play.server.SUpdateTileEntityPacket packet) {
        readState(packet.getTag());
    }

    private CompoundNBT writeState(CompoundNBT root) {
        root.put(ITEMS_TAG, items.serializeNBT());
        root.putInt(CRAFT_PROGRESS_TAG, craftProgress);
        root.putInt(CRAFT_DURATION_TAG, craftDuration);
        root.putInt(SYNC_PROGRESS_TAG, syncProgress);
        root.putInt(SYNC_ACTION_TAG, syncAction.ordinal());
        if (!outputQueue.isEmpty()) {
            net.minecraft.nbt.ListNBT queue = new net.minecraft.nbt.ListNBT();
            for (ItemStack queued : outputQueue) queue.add(queued.save(new CompoundNBT()));
            root.put(OUTPUT_QUEUE_TAG, queue);
        }
        return root;
    }

    private void readState(CompoundNBT root) {
        items.deserializeNBT(root.getCompound(ITEMS_TAG));
        craftProgress = root.getInt(CRAFT_PROGRESS_TAG);
        craftDuration = root.contains(CRAFT_DURATION_TAG) ? root.getInt(CRAFT_DURATION_TAG) : CRAFT_DURATION;
        syncProgress = root.getInt(SYNC_PROGRESS_TAG);
        syncAction = SyncAction.byId(root.getInt(SYNC_ACTION_TAG));
        outputQueue.clear();
        net.minecraft.nbt.ListNBT queue = root.getList(OUTPUT_QUEUE_TAG, net.minecraftforge.common.util.Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < queue.size(); i++) {
            ItemStack queued = ItemStack.of(queue.getCompound(i));
            if (!queued.isEmpty()) outputQueue.add(queued);
        }
    }

    private void tickCrafting() {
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
        int enderBlank = enderCopyBlankSlot();
        NullWorkbenchRecipes.CraftRecipe recipe = enderBlank >= 0 ? null : findCraftRecipe();
        ItemStack result = enderBlank >= 0 ? enderCopyResult() : recipe == null ? null : craftResult(recipe);
        if (result == null || !canOutput(result)) {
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
        if (enderBlank >= 0) {
            // The blank card is used up; the original card stays in its slot.
            ItemStack blank = items.getStackInSlot(enderBlank).copy();
            blank.shrink(1);
            items.setStackInSlot(enderBlank, blank.isEmpty() ? ItemStack.EMPTY : blank);
        } else {
            // Upgrades a DampNull can't hold come out of the output slot after it, one at a time.
            if (recipe.result().getItem() instanceof DampNullItem) outputQueue.addAll(dampNullRefunds(recipe));
            ItemStack[] grid = inputGridCopy();
            consumeIngredients(recipe, grid);
            for (int i = 0; i < INPUT_SLOT_COUNT; i++) {
                items.setStackInSlot(INPUT_SLOT_START + i, grid[i].isEmpty() ? ItemStack.EMPTY : grid[i]);
            }
        }
        ItemStack output = items.getStackInSlot(OUTPUT_SLOT);
        if (output.isEmpty()) {
            items.setStackInSlot(OUTPUT_SLOT, result);
        } else {
            ItemStack grown = output.copy();
            grown.grow(result.getCount());
            items.setStackInSlot(OUTPUT_SLOT, grown);
        }
        craftProgress = 0;
        setChangedAndSync();
    }

    private void tickSync() {
        if (syncAction == SyncAction.NONE) return;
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
        SyncAction action = syncAction;
        if (action == SyncAction.BACKUP) performBackup();
        if (action == SyncAction.RESTORE) performRestore();
        syncProgress = 0;
        syncAction = SyncAction.NONE;
        setChangedAndSync();
    }

    private void performBackup() {
        ItemStack nullStack = items.getStackInSlot(NULL_SLOT);
        ItemStack synchronizer = items.getStackInSlot(SYNCHRONIZER_SLOT);
        if (!DeepNullStyle.isNull(nullStack) || synchronizer.isEmpty()) return;
        ItemStack outputNull = nullStack.copy();
        ItemStack outputSynchronizer = synchronizer.copy();
        SynchronizerItem.storeConfiguration(outputSynchronizer, DeepNullConfiguration.export(nullStack),
                DeepNullStyle.tier(nullStack), DeepNullStyle.isDampNull(nullStack));
        if (!canSyncOutput(outputNull, outputSynchronizer)) return;
        items.setStackInSlot(NULL_SLOT, ItemStack.EMPTY);
        items.setStackInSlot(SYNCHRONIZER_SLOT, ItemStack.EMPTY);
        mergeIntoSlot(SYNC_NULL_OUTPUT_SLOT, outputNull);
        mergeIntoSlot(SYNC_SYNCHRONIZER_OUTPUT_SLOT, outputSynchronizer);
    }

    private void performRestore() {
        ItemStack nullStack = items.getStackInSlot(NULL_SLOT);
        ItemStack synchronizer = items.getStackInSlot(SYNCHRONIZER_SLOT);
        CompoundNBT configuration = SynchronizerItem.getConfiguration(synchronizer);
        if (!DeepNullStyle.isNull(nullStack) || configuration == null) return;
        ItemStack outputNull = nullStack.copy();
        DeepNullConfiguration.apply(outputNull, configuration);
        ItemStack outputSynchronizer = synchronizer.copy();
        if (!canSyncOutput(outputNull, outputSynchronizer)) return;
        items.setStackInSlot(NULL_SLOT, ItemStack.EMPTY);
        items.setStackInSlot(SYNCHRONIZER_SLOT, ItemStack.EMPTY);
        mergeIntoSlot(SYNC_NULL_OUTPUT_SLOT, outputNull);
        mergeIntoSlot(SYNC_SYNCHRONIZER_OUTPUT_SLOT, outputSynchronizer);
    }

    private boolean canOutput(ItemStack result) {
        ItemStack output = items.getStackInSlot(OUTPUT_SLOT);
        if (output.isEmpty()) return true;
        return sameItemAndTag(output, result) && output.getCount() + result.getCount() <= output.getMaxStackSize();
    }

    private boolean canSyncOutput(ItemStack nullResult, ItemStack synchronizerResult) {
        return canPlaceSyncOutput(SYNC_NULL_OUTPUT_SLOT, nullResult) && canPlaceSyncOutput(SYNC_SYNCHRONIZER_OUTPUT_SLOT, synchronizerResult);
    }

    private boolean canPlaceSyncOutput(int slot, ItemStack result) {
        if (result.isEmpty()) return true;
        ItemStack existing = items.getStackInSlot(slot);
        if (existing.isEmpty()) return true;
        return sameItemAndTag(existing, result) && existing.getCount() + result.getCount() <= Math.min(existing.getMaxStackSize(), items.getSlotLimit(slot));
    }

    private void mergeIntoSlot(int slot, ItemStack result) {
        if (result.isEmpty()) return;
        ItemStack existing = items.getStackInSlot(slot);
        if (existing.isEmpty()) {
            items.setStackInSlot(slot, result.copy());
            return;
        }
        ItemStack grown = existing.copy();
        grown.grow(result.getCount());
        items.setStackInSlot(slot, grown);
    }

    private static boolean sameItemAndTag(ItemStack first, ItemStack second) {
        return ItemStack.isSame(first, second) && ItemStack.tagMatches(first, second);
    }

    private static void consumeIngredients(NullWorkbenchRecipes.CraftRecipe recipe, ItemStack[] grid) {
        boolean[] consumed = new boolean[grid.length];
        for (NullWorkbenchRecipes.IngredientCount ingredient : recipe.ingredients()) {
            for (int i = 0; i < grid.length; i++) {
                if (consumed[i]) continue;
                if (ingredient.matches(grid[i])) {
                    grid[i].shrink(ingredient.stack().getCount());
                    if (grid[i].isEmpty()) grid[i] = ItemStack.EMPTY;
                    consumed[i] = true;
                    break;
                }
            }
        }
    }

    private ItemStack[] inputGridCopy() {
        ItemStack[] grid = new ItemStack[INPUT_SLOT_COUNT];
        for (int i = 0; i < INPUT_SLOT_COUNT; i++) grid[i] = items.getStackInSlot(INPUT_SLOT_START + i).copy();
        return grid;
    }


    /** The stack a recipe makes now, or null while the craft must wait. */
    @Nullable
    /**
     * A card on an Ender channel plus a blank Ender Upgrade, and nothing else, copy the card (main line): the output
     * is a second card on the same channel. Returns the blank card's slot, or -1 when the grid is not a copy.
     */
    private int enderCopyBlankSlot() {
        int linkedSlot = -1;
        int blankSlot = -1;
        for (int slot = INPUT_SLOT_START; slot < INPUT_SLOT_START + INPUT_SLOT_COUNT; slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (stack.isEmpty()) continue;
            if (!(stack.getItem() instanceof EnderUpgradeItem)) return -1;
            if (EnderUpgradeItem.isLinked(stack)) {
                if (linkedSlot >= 0) return -1;
                linkedSlot = slot;
            } else if (blankSlot < 0) {
                blankSlot = slot;
            }
        }
        return linkedSlot >= 0 && blankSlot >= 0 ? blankSlot : -1;
    }

    private ItemStack enderCopyResult() {
        ItemStack linked = ItemStack.EMPTY;
        ItemStack blank = ItemStack.EMPTY;
        for (int slot = INPUT_SLOT_START; slot < INPUT_SLOT_START + INPUT_SLOT_COUNT; slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (EnderUpgradeItem.isLinked(stack)) linked = stack; else if (!stack.isEmpty()) blank = stack;
        }
        ItemStack copy = EnderUpgradeItem.channelCopy(linked, blank);
        return copy.isEmpty() ? null : copy;
    }

    private ItemStack craftResult(NullWorkbenchRecipes.CraftRecipe recipe) {
        if (recipe.result().getItem() instanceof DampNullItem) return dampNullResult(recipe);
        return recipe.result().copy();
    }

    /**
     * Null + Fluid Upgrade makes a DampNull (main line). A DampNull holds no items, so a Null that still holds any
     * is refused instead of having them wiped. Its installed upgrades move over to the DampNull; one that can't go
     * on a DampNull of that tier (or an Ender card linked to the Null's item channel) comes out of the output slot
     * after the DampNull is taken.
     */
    @Nullable
    private ItemStack dampNullResult(NullWorkbenchRecipes.CraftRecipe recipe) {
        ItemStack source = ItemStack.EMPTY;
        for (int slot = INPUT_SLOT_START; slot < INPUT_SLOT_START + INPUT_SLOT_COUNT; slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (stack.getItem() instanceof DeepNullItem) {
                source = stack;
                break;
            }
        }
        if (source.isEmpty()) return null;
        if (EnderLink.isOnChannel(source)) {
            // A Null on an Ender channel shows the channel's items, but they stay on the channel: its card comes back
            // still linked, so only the Null's own storage has to be empty.
            CompoundNBT own = source.getTagElement(EnderLink.ownStorageTag(source));
            if (own != null && !EnderLink.isStorageEmpty(own)) return null;
        } else {
            DeepNullItemHandler contents = ((DeepNullItem) source.getItem()).createHandler(source.copy());
            for (int slot = 0; slot < contents.getSlots(); slot++) {
                if (!contents.getStackInSlot(slot).isEmpty()) return null;
            }
        }
        ItemStack result = recipe.result().copy();
        DeepNullTier tier = ((DampNullItem) result.getItem()).getTier();
        for (DeepNullUpgradeType type : DeepNullUpgradeType.values()) {
            if (!DeepNullUpgrades.has(source, type) || !carriesOver(source, tier, type)) continue;
            if (!DeepNullData.addUpgrade(result, type.itemId())) return null;
        }
        if (source.hasCustomHoverName()) result.setHoverName(source.getHoverName());
        return result;
    }

    /** An Ender card linked to the Null's item channel can't serve a DampNull, so it comes back linked instead. */
    private static boolean carriesOver(ItemStack source, DeepNullTier tier, DeepNullUpgradeType type) {
        if (!DeepNullUpgrades.supports(tier, true, type)) return false;
        return type != DeepNullUpgradeType.ENDER || !EnderLink.isOnChannel(source);
    }

    /** The upgrade items on the grid's Null that a DampNull of the recipe's tier can't hold. */
    private java.util.List<ItemStack> dampNullRefunds(NullWorkbenchRecipes.CraftRecipe recipe) {
        java.util.List<ItemStack> refunds = new java.util.ArrayList<>();
        ItemStack source = ItemStack.EMPTY;
        for (int slot = INPUT_SLOT_START; slot < INPUT_SLOT_START + INPUT_SLOT_COUNT; slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (stack.getItem() instanceof DeepNullItem) {
                source = stack;
                break;
            }
        }
        if (source.isEmpty()) return refunds;
        DeepNullTier tier = ((DampNullItem) recipe.result().getItem()).getTier();
        for (DeepNullUpgradeType type : DeepNullUpgradeType.values()) {
            if (!DeepNullUpgrades.has(source, type) || carriesOver(source, tier, type)) continue;
            ItemStack item = DeepNullUpgrades.itemFor(source, type);
            if (!item.isEmpty()) refunds.add(item);
        }
        return refunds;
    }

    @Nullable
    private NullWorkbenchRecipes.CraftRecipe findCraftRecipe() {
        for (NullWorkbenchRecipes.CraftRecipe recipe : NullWorkbenchRecipes.all()) {
            if (matches(recipe)) return recipe;
        }
        return null;
    }

    private boolean matches(NullWorkbenchRecipes.CraftRecipe recipe) {
        boolean[] used = new boolean[INPUT_SLOT_COUNT];
        for (NullWorkbenchRecipes.IngredientCount ingredient : recipe.ingredients()) {
            boolean matched = false;
            for (int slot = INPUT_SLOT_START; slot < INPUT_SLOT_START + INPUT_SLOT_COUNT; slot++) {
                if (used[slot - INPUT_SLOT_START]) continue;
                if (ingredient.matches(items.getStackInSlot(slot))) {
                    used[slot - INPUT_SLOT_START] = true;
                    matched = true;
                    break;
                }
            }
            if (!matched) return false;
        }
        for (int slot = INPUT_SLOT_START; slot < INPUT_SLOT_START + INPUT_SLOT_COUNT; slot++) {
            if (!used[slot - INPUT_SLOT_START] && !items.getStackInSlot(slot).isEmpty()) return false;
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
            if (slot < INPUT_SLOT_START || slot >= INPUT_SLOT_START + INPUT_SLOT_COUNT) return stack;
            return items.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot < INPUT_SLOT_START || slot > OUTPUT_SLOT) return ItemStack.EMPTY;
            return items.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot >= 0 && slot <= OUTPUT_SLOT ? items.getSlotLimit(slot) : 0;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot >= INPUT_SLOT_START && slot < INPUT_SLOT_START + INPUT_SLOT_COUNT && items.isItemValid(slot, stack);
        }

        @Override
        public void setStackInSlot(int slot, ItemStack stack) {
            if (slot >= 0 && slot <= OUTPUT_SLOT) items.setStackInSlot(slot, stack);
        }
    }
}
