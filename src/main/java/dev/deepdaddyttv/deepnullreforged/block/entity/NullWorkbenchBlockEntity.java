package dev.deepdaddyttv.deepnullreforged.block.entity;

import dev.deepdaddyttv.deepnullreforged.api.DockableNull;
import dev.deepdaddyttv.deepnullreforged.api.StyleableNull;
import dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchPart;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.NullTrimPattern;
import dev.deepdaddyttv.deepnullreforged.inventory.StyleGlassVariant;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem;
import dev.deepdaddyttv.deepnullreforged.item.SynchronizerItem;
import dev.deepdaddyttv.deepnullreforged.recipe.NullUpgradeRecipe;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipe;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipes;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlockEntities;
import dev.deepdaddyttv.deepnullreforged.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import dev.deepdaddyttv.deepnullreforged.compat.items.IItemHandler;
import dev.deepdaddyttv.deepnullreforged.compat.items.IItemHandlerModifiable;
import dev.deepdaddyttv.deepnullreforged.compat.items.ItemStackHandler;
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
    /** Holds the smithing template that unlocks a trim pattern on the Style tab. */
    public static final int STYLE_TEMPLATE_SLOT = 10;
    public static final int SLOT_COUNT = 11;
    private static final int CRAFT_DURATION = 72;
    private static final int SYNC_DURATION = 60;
    private static final String ITEMS_TAG = "Items";
    private static final String CRAFT_PROGRESS_TAG = "CraftProgress";
    private static final String CRAFT_DURATION_TAG = "CraftDuration";
    private static final String SYNC_PROGRESS_TAG = "SyncProgress";
    private static final String SYNC_ACTION_TAG = "SyncAction";
    private static final String OUTPUT_QUEUE_TAG = "OutputQueue";
    /** Which placement the bench's facing follows: 0 = original (pre-5.0.0, no tag), 1 = 5.0.0. */
    private static final String LAYOUT_TAG = "Layout";
    public static final int LAYOUT_ORIGINAL = 0;
    public static final int LAYOUT_4_4 = 1;

    private final ItemStackHandler items = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public void deserialize(ValueInput input) {
            setSize(SLOT_COUNT);
            super.deserialize(input);
            // The saved Size wins inside deserialize, so a Workbench saved before a slot was added
            // (4.3.x had 10, the Template slot made 11) comes back too small. Grow it, keeping its items.
            if (stacks.size() != SLOT_COUNT) {
                net.minecraft.core.NonNullList<ItemStack> loaded = stacks;
                stacks = net.minecraft.core.NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
                for (int slot = 0; slot < Math.min(loaded.size(), SLOT_COUNT); slot++) {
                    stacks.set(slot, loaded.get(slot));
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
        protected int getStackLimit(int slot, ItemStack stack) {
            // One template trims one Null, also when an add-on's Null stacks.
            return slot == NULL_SLOT && stack.getItem() instanceof StyleableNull ? 1 : super.getStackLimit(slot, stack);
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
                return DeepNullInventory.styleTier(stack) != null || isCardToCopy(stack);
            }
            if (slot == SYNCHRONIZER_SLOT) {
                return stack.is(ModItems.SYNCHRONIZER.get()) || isBlankCard(stack);
            }
            if (slot == STYLE_MODIFIER_SLOT) {
                return StyleGlassVariant.isSupportedModifier(stack);
            }
            if (slot == STYLE_TEMPLATE_SLOT) {
                return NullTrimPattern.isTemplate(stack);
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
        // A bench made now follows the current placement; a saved one says which it follows (none = original).
        layout = currentLayout();
    }

    private int layout;

    public static int currentLayout() {
        return dev.deepdaddyttv.deepnullreforged.DeepNullConfig.replaceBlocksWithLegacy() ? LAYOUT_ORIGINAL : LAYOUT_4_4;
    }

    public int layout() {
        return layout;
    }

    public void setLayout(int layout) {
        this.layout = layout;
        setChanged();
    }

    private void mergeIntoMainAndRemove(Level level, BlockPos pos, BlockState state) {
        BlockPos mainPos = dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchBlock.mainPosOf(state, pos);
        NullWorkbenchBlockEntity main = level.getBlockEntity(mainPos) instanceof NullWorkbenchBlockEntity found && found != this ? found : null;
        java.util.List<ItemStack> leftovers = new java.util.ArrayList<>();
        for (int slot = 0; slot < items.getSlots(); slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack rest = stack.copy();
            if (main != null && main.items.getStackInSlot(slot).isEmpty()) {
                main.items.setStackInSlot(slot, rest);
                rest = ItemStack.EMPTY;
            } else if (main != null && ItemStack.isSameItemSameComponents(main.items.getStackInSlot(slot), rest)) {
                ItemStack there = main.items.getStackInSlot(slot);
                int move = Math.min(rest.getCount(), there.getMaxStackSize() - there.getCount());
                if (move > 0) {
                    there.grow(move);
                    main.items.setStackInSlot(slot, there);
                    rest.shrink(move);
                }
            }
            if (!rest.isEmpty()) {
                leftovers.add(rest);
            }
        }
        leftovers.addAll(outputQueue);
        if (main != null) {
            main.outputQueue.addAll(leftovers);
            main.setChanged();
        } else {
            for (ItemStack stack : leftovers) {
                Containers.dropItemStack(level, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, stack);
            }
        }
        clearForMove();
        level.removeBlockEntity(pos);
    }

    /** Empties the bench without dropping anything, after its data was copied to the other half. */
    public void clearForMove() {
        for (int slot = 0; slot < items.getSlots(); slot++) {
            items.setStackInSlot(slot, ItemStack.EMPTY);
        }
        outputQueue.clear();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, NullWorkbenchBlockEntity workbench) {
        if (level.isClientSide()) {
            return;
        }
        if (state.getValue(dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchBlock.PART) != NullWorkbenchPart.MAIN) {
            // A stray block entity on the extension (left by the 110f2ad layout turn): hand its items to the real bench
            // and remove it.
            workbench.mergeIntoMainAndRemove(level, pos, state);
            return;
        }
        if (workbench.layout != currentLayout()) {
            // Placed under the other placement (pre-5.0.0 benches, or replaceBlocksWithLegacy switched): turn it to face
            // the same way it did before.
            dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchBlock.convertLayout(level, pos, state, workbench, currentLayout());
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

    /** Everything a Fabric transfer can change, so an aborted transaction restores it exactly. */
    public record AutomationState(java.util.List<ItemStack> stacks, int craftProgress, int syncProgress, SyncAction syncAction) {
    }

    public AutomationState snapshotAutomationState() {
        java.util.List<ItemStack> stacks = new java.util.ArrayList<>(items.getSlots());
        for (int slot = 0; slot < items.getSlots(); slot++) {
            stacks.add(items.getStackInSlot(slot).copy());
        }
        return new AutomationState(stacks, craftProgress, syncProgress, syncAction);
    }

    public void restoreAutomationState(AutomationState state) {
        for (int slot = 0; slot < state.stacks().size() && slot < items.getSlots(); slot++) {
            items.setStackInSlot(slot, state.stacks().get(slot).copy());
        }
        // setStackInSlot resets the progress; put it back as it was.
        craftProgress = state.craftProgress();
        syncProgress = state.syncProgress();
        syncAction = state.syncAction();
    }

    private final dev.deepdaddyttv.deepnullreforged.capability.WorkbenchTransferStorage transferStorage =
            new dev.deepdaddyttv.deepnullreforged.capability.WorkbenchTransferStorage(this);

    public dev.deepdaddyttv.deepnullreforged.capability.WorkbenchTransferStorage getTransferStorage() {
        return transferStorage;
    }

    public ItemStackHandler getItemHandler() {
        return items;
    }

    public IItemHandler getAutomationHandler() {
        return automationHandler;
    }

    /** How many items are still waiting to come out of the Craft output slot. */
    public int getQueuedOutputCount() {
        return outputQueue.size();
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
            case BACKUP -> Component.translatable("container.deepnullreforged.null_workbench.backup");
            case RESTORE -> Component.translatable("container.deepnullreforged.null_workbench.restore");
            case COPY -> Component.translatable("container.deepnullreforged.null_workbench.copy_card");
            case NONE -> Component.empty();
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

    /**
     * Sync tab: an Ender card on a channel in the Null slot plus a blank Ender Upgrade in the Synchronizer slot make
     * a second card on the same channel. The original card comes back in the left output and the copy in the right.
     */
    public boolean startCopy() {
        if (isSyncing() || !canCopy()) {
            return false;
        }
        syncAction = SyncAction.COPY;
        syncProgress = 0;
        setChangedAndSync();
        return true;
    }

    public boolean canCopy() {
        ItemStack card = items.getStackInSlot(NULL_SLOT);
        ItemStack copy = EnderUpgradeItem.channelCopy(card, items.getStackInSlot(SYNCHRONIZER_SLOT));
        return !copy.isEmpty() && canSyncOutput(card, copy);
    }

    /** True when the Sync tab holds an Ender card to copy rather than a Null. */
    public boolean holdsCardToCopy() {
        return isCardToCopy(items.getStackInSlot(NULL_SLOT));
    }

    private static boolean isCardToCopy(ItemStack stack) {
        return stack.getItem() instanceof EnderUpgradeItem && EnderUpgradeItem.getChannel(stack) != null;
    }

    private static boolean isBlankCard(ItemStack stack) {
        return stack.getItem() instanceof EnderUpgradeItem && !EnderUpgradeItem.isLinked(stack);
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
        return applyStyleColors(frameColor, glassColor, (Player) null);
    }

    /** Applies colours and keeps the Null's current trim colour. */
    public boolean applyStyleColors(int frameColor, int glassColor, @Nullable Player player) {
        int trimColor = DeepNullInventory.readStyleRenderData(items.getStackInSlot(NULL_SLOT), DeepNullTier.IRON, false).trimColor();
        return applyStyleColors(frameColor, glassColor, trimColor, player);
    }

    public boolean applyStyleColors(int frameColor, int glassColor, int trimColor) {
        return applyStyleColors(frameColor, glassColor, trimColor, null);
    }

    /**
     * Applies colours, a glass variant when a style item is in its slot, and a trim pattern when a smithing template
     * is in the Template slot. Any item or template replaced is handed back.
     */
    public boolean applyStyleColors(int frameColor, int glassColor, int trimColor, @Nullable Player player) {
        ItemStack input = items.getStackInSlot(NULL_SLOT);
        boolean addOn = input.getItem() instanceof StyleableNull && input.getCount() == 1;
        if (!addOn && !(input.getItem() instanceof DeepNullItem) || level == null) {
            return false;
        }
        ItemStack modifier = items.getStackInSlot(STYLE_MODIFIER_SLOT);
        // A loot-only rare Null keeps its design, colours and name; only a trim can be added.
        boolean rareLocked = isRareNull(input);
        if (rareLocked && !modifier.isEmpty()) {
            return false;
        }
        if (rareLocked) {
            DeepNullInventory.StyleRenderData current = DeepNullInventory.readStyleRenderData(input);
            frameColor = current.frameColor();
            glassColor = current.glassColor();
        }
        StyleGlassVariant variant = modifier.isEmpty()
                ? DeepNullInventory.getStyleVariant(input)
                : StyleGlassVariant.fromModifier(input, modifier);
        if (!modifier.isEmpty() && variant == StyleGlassVariant.DEFAULT) {
            return false;
        }
        ItemStack template = items.getStackInSlot(STYLE_TEMPLATE_SLOT);
        NullTrimPattern trim = template.isEmpty()
                ? DeepNullInventory.getTrimPattern(input)
                : NullTrimPattern.fromTemplate(template);
        if (!template.isEmpty() && trim == NullTrimPattern.NONE) {
            return false;
        }
        ItemStack styled = input.copy();
        StyleGlassVariant before = DeepNullInventory.getStyleVariant(input);
        if (styled.getItem() instanceof DeepNullItem deepNullItem) {
            DeepNullInventory inventory = new DeepNullInventory(deepNullItem.tier(), styled, level.registryAccess(), null);
            inventory.setStyle(frameColor, glassColor, variant);
            applyRareName(styled, before, DeepNullInventory.getStyleVariant(styled));
            inventory.setTrim(trim, trimColor);
        } else {
            DeepNullInventory.writeAddOnStyle(styled, frameColor, glassColor, trim, trimColor);
        }
        if (!template.isEmpty()) {
            ItemStack remaining = template.copy();
            remaining.shrink(1);
            items.setStackInSlot(STYLE_TEMPLATE_SLOT, remaining.isEmpty() ? ItemStack.EMPTY : remaining);
            refund(DeepNullInventory.takeTrimTemplate(styled), player);
            DeepNullInventory.rememberTrimTemplate(styled, template);
        }
        if (!modifier.isEmpty() && variant != StyleGlassVariant.DEFAULT) {
            ItemStack remaining = modifier.copy();
            remaining.shrink(1);
            items.setStackInSlot(STYLE_MODIFIER_SLOT, remaining.isEmpty() ? ItemStack.EMPTY : remaining);
            refund(DeepNullInventory.takeStyleModifier(styled), player);
            DeepNullInventory.rememberStyleModifier(styled, modifier);
        }
        items.setStackInSlot(NULL_SLOT, styled);
        setChangedAndSync();
        if (!rareLocked) {
            dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.fire(player, dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.STYLED, styled);
        }
        if (!template.isEmpty()) {
            dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.fire(player, dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.TRIMMED, template.copyWithCount(1));
        }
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
        if (input.getItem() instanceof StyleableNull && level != null) {
            ItemStack plain = input.copy();
            DeepNullInventory.resetAddOnStyle(plain);
            refund(DeepNullInventory.takeTrimTemplate(plain), player);
            items.setStackInSlot(NULL_SLOT, plain);
            setChangedAndSync();
            return true;
        }
        if (!(input.getItem() instanceof DeepNullItem deepNullItem) || level == null) {
            return false;
        }
        ItemStack styled = input.copy();
        StyleGlassVariant before = DeepNullInventory.getStyleVariant(input);
        DeepNullInventory inventory = new DeepNullInventory(deepNullItem.tier(), styled, level.registryAccess(), null);
        if (isRareNull(input)) {
            // Reset on a loot-only rare Null only takes its trim off; the design and name stay.
            if (inventory.getTrimPattern() == dev.deepdaddyttv.deepnullreforged.inventory.NullTrimPattern.NONE) {
                return false;
            }
            inventory.setTrim(dev.deepdaddyttv.deepnullreforged.inventory.NullTrimPattern.NONE, dev.deepdaddyttv.deepnullreforged.inventory.NullTrimPattern.DEFAULT_COLOR);
            refund(DeepNullInventory.takeTrimTemplate(styled), player);
            items.setStackInSlot(NULL_SLOT, styled);
            setChangedAndSync();
            return true;
        }
        inventory.resetStyleColors();
        applyRareName(styled, before, StyleGlassVariant.DEFAULT);
        refund(DeepNullInventory.takeStyleModifier(styled), player);
        refund(DeepNullInventory.takeTrimTemplate(styled), player);
        items.setStackInSlot(NULL_SLOT, styled);
        setChangedAndSync();
        return true;
    }

    /**
     * NetherNull, EnderNull, CakeNull and TerraNull are loot only: the Workbench neither restyles nor resets them, unless
     * the server turns on enableRareNullCrafting.
     */
    public static boolean isRareNull(ItemStack stack) {
        return !dev.deepdaddyttv.deepnullreforged.DeepNullConfig.enableRareNullCrafting()
                && DeepNullInventory.getStyleVariant(stack).rareName() != null;
    }

    /**
     * Rare glass designs come named (CakeNull, NetherNull, EnderNull, TerraNull). The name is only given to a Null that has no
     * name of its own, and is taken off again when the design goes, unless the player has renamed it since.
     */
    static void applyRareName(ItemStack styled, StyleGlassVariant before, StyleGlassVariant after) {
        if (before == after) {
            return;
        }
        StyleGlassVariant.applyRareMarks(styled, before, after);
    }

    private void refund(ItemStack stack, @Nullable Player player) {
        if (stack.isEmpty() || level == null) {
            return;
        }
        if (player != null) {
            player.getInventory().placeItemBackInInventory(stack, net.minecraft.util.Prediction.SERVER_ONLY);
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
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        items.serialize(output.child(ITEMS_TAG));
        output.putInt(CRAFT_PROGRESS_TAG, craftProgress);
        output.putInt(LAYOUT_TAG, layout);
        output.putInt(CRAFT_DURATION_TAG, craftDuration);
        output.putInt(SYNC_PROGRESS_TAG, syncProgress);
        output.putInt(SYNC_ACTION_TAG, syncAction.ordinal());
        if (!outputQueue.isEmpty()) {
            output.store(OUTPUT_QUEUE_TAG, ItemStack.CODEC.listOf(), List.copyOf(outputQueue));
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items.deserialize(input.childOrEmpty(ITEMS_TAG));
        craftProgress = input.getIntOr(CRAFT_PROGRESS_TAG, 0);
        layout = input.getIntOr(LAYOUT_TAG, LAYOUT_ORIGINAL);
        craftDuration = input.getIntOr(CRAFT_DURATION_TAG, CRAFT_DURATION);
        syncProgress = input.getIntOr(SYNC_PROGRESS_TAG, 0);
        syncAction = SyncAction.byId(input.getIntOr(SYNC_ACTION_TAG, SyncAction.NONE.ordinal()));
        outputQueue.clear();
        input.read(OUTPUT_QUEUE_TAG, ItemStack.CODEC.listOf()).ifPresent(queued -> queued.forEach(stack -> outputQueue.add(stack.copy())));
    }

    @Override
    public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level == null || dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchBlock.isConverting()) {
            return;
        }
        for (int slot = 0; slot < items.getSlots(); slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
            }
        }
        for (ItemStack queued : outputQueue) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), queued.copy());
        }
        outputQueue.clear();
    }

    private void tickCrafting() {
        if (level == null || level.isClientSide()) {
            return;
        }

        // Queued items come out of the output slot one at a time, and no new craft starts until they're all out.
        if (!outputQueue.isEmpty()) {
            if (items.getStackInSlot(OUTPUT_SLOT).isEmpty()) {
                items.setStackInSlot(OUTPUT_SLOT, outputQueue.removeFirst());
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
        if (level == null || level.isClientSide() || syncAction == SyncAction.NONE) {
            return;
        }

        if ((syncAction == SyncAction.BACKUP && !canBackup()) || (syncAction == SyncAction.RESTORE && !canRestore())
                || (syncAction == SyncAction.COPY && !canCopy())) {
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
            case COPY -> performCopy();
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

    private void performCopy() {
        ItemStack card = items.getStackInSlot(NULL_SLOT).copy();
        ItemStack blanks = items.getStackInSlot(SYNCHRONIZER_SLOT).copy();
        ItemStack copy = EnderUpgradeItem.channelCopy(card, blanks);
        if (copy.isEmpty() || !canSyncOutput(card, copy)) {
            return;
        }
        blanks.shrink(1);
        items.setStackInSlot(NULL_SLOT, ItemStack.EMPTY);
        items.setStackInSlot(SYNCHRONIZER_SLOT, blanks.isEmpty() ? ItemStack.EMPTY : blanks);
        placeSyncOutputs(card, copy);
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
        return ItemStack.isSameItemSameComponents(output, result)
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
        return ItemStack.isSameItemSameComponents(existing, result)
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

    /** What the Craft tab will make, and how it takes its inputs. */
    private record WorkbenchCraft(ItemStack result, Runnable consume) {
    }

    private @Nullable WorkbenchCraft findCraft() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return null;
        }
        List<ItemStack> grid = new ArrayList<>(INPUT_SLOT_COUNT);
        for (int i = 0; i < INPUT_SLOT_COUNT; i++) {
            grid.add(items.getStackInSlot(INPUT_SLOT_START + i));
        }
        NullWorkbenchRecipe.Input input = new NullWorkbenchRecipe.Input(grid);
        for (RecipeHolder<NullWorkbenchRecipe> holder : NullWorkbenchRecipes.matching(serverLevel, input)) {
            WorkbenchCraft craft = prepareCraft(holder.value(), input, serverLevel);
            if (craft != null) {
                return craft;
            }
        }
        return null;
    }

    /**
     * Works out what a recipe makes from the stacks in the grid, or null when it would lose something.
     *
     * <p>A Null that becomes a Null of the same kind and at least the same tier keeps everything in it. Any other Null
     * a recipe takes must be empty: its name and upgrades move over to a Null result (an add-on's Null only takes the
     * name), and an upgrade the result can't hold comes out of the output slot after it. Empty buckets and other
     * leftovers come out the same way.
     */
    private @Nullable WorkbenchCraft prepareCraft(NullWorkbenchRecipe recipe, NullWorkbenchRecipe.Input input, ServerLevel serverLevel) {
        int[] slots = recipe.assignSlots(input);
        if (slots == null) {
            return null;
        }
        ItemStack result = recipe.result();
        // Only one result can take over what a Null holds, or a recipe that makes two would copy it.
        boolean resultTakesOver = result.getItem() instanceof DeepNullItem && result.getCount() == 1;
        List<ItemStack> leftovers = new ArrayList<>();
        for (int i = 0; i < slots.length; i++) {
            ItemStack stack = input.getItem(slots[i]);
            int count = recipe.ingredients().get(i).count();
            if (!(stack.getItem() instanceof DeepNullItem nullItem)) {
                addRemainder(leftovers, stack, count);
                continue;
            }
            if (count != 1) {
                return null;
            }
            if (resultTakesOver && NullUpgradeRecipe.canUpgrade(stack, result.getItem())) {
                result = NullUpgradeRecipe.upgrade(stack, recipe.resultTemplate());
                resultTakesOver = false;
                continue;
            }
            DeepNullInventory source = new DeepNullInventory(nullItem.tier(), stack.copyWithCount(1), serverLevel.registryAccess(), null);
            if (holdsAnything(source)) {
                return null;
            }
            IItemHandlerModifiable target = null;
            if (resultTakesOver && result.getItem() instanceof DeepNullItem resultItem) {
                result.set(DataComponents.CUSTOM_NAME, stack.get(DataComponents.CUSTOM_NAME));
                target = new DeepNullInventory(resultItem.tier(), result, serverLevel.registryAccess(), null).getUpgradeHandler();
                resultTakesOver = false;
            } else if (result.getItem() instanceof DockableNull && result.getCount() == 1 && !result.has(DataComponents.CUSTOM_NAME)) {
                result.set(DataComponents.CUSTOM_NAME, stack.get(DataComponents.CUSTOM_NAME)); // an add-on's Null has upgrades of its own, so only the name moves over
            }
            moveUpgrades(source.getUpgradeHandler(), target, leftovers);
        }
        return new WorkbenchCraft(result, () -> {
            for (int i = 0; i < slots.length; i++) {
                int slot = INPUT_SLOT_START + slots[i];
                ItemStack rest = items.getStackInSlot(slot).copy();
                rest.shrink(recipe.ingredients().get(i).count());
                items.setStackInSlot(slot, rest.isEmpty() ? ItemStack.EMPTY : rest);
            }
            for (ItemStack leftover : leftovers) {
                outputQueue.add(leftover.copy());
            }
        });
    }

    /** What this recipe would make from these stacks, or empty when it would lose something. For tests. */
    public ItemStack previewCraft(NullWorkbenchRecipe recipe, NullWorkbenchRecipe.Input input) {
        WorkbenchCraft craft = level instanceof ServerLevel serverLevel ? prepareCraft(recipe, input, serverLevel) : null;
        return craft == null ? ItemStack.EMPTY : craft.result();
    }

    /** The empty buckets and the like that {@code count} of this ingredient leave behind. */
    private static void addRemainder(List<ItemStack> leftovers, ItemStack ingredient, int count) {
        ItemStackTemplate remainder = ingredient.getCraftingRemainder();
        if (remainder == null) {
            return;
        }
        ItemStack left = remainder.create();
        int total = left.getCount() * count;
        while (total > 0) {
            int size = Math.min(total, left.getMaxStackSize());
            leftovers.add(left.copyWithCount(size));
            total -= size;
        }
    }

    private static void moveUpgrades(IItemHandlerModifiable from, @Nullable IItemHandlerModifiable to, List<ItemStack> leftovers) {
        for (int slot = 0; slot < from.getSlots(); slot++) {
            ItemStack upgrade = from.getStackInSlot(slot);
            if (upgrade.isEmpty()) {
                continue;
            }
            if (to == null || slot >= to.getSlots() || !to.isItemValid(slot, upgrade)) {
                leftovers.add(upgrade.copy());
                continue;
            }
            to.setStackInSlot(slot, upgrade.copy());
        }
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

    public enum SyncAction {
        NONE,
        BACKUP,
        RESTORE,
        COPY;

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
