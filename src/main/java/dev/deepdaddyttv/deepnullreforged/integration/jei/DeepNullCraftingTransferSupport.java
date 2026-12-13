package dev.deepdaddyttv.deepnullreforged.integration.jei;

import dev.deepdaddyttv.deepnullreforged.compat.Stacks;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraftforge.common.crafting.IRecipeContainer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class DeepNullCraftingTransferSupport {
    private DeepNullCraftingTransferSupport() {
    }

    public static @Nullable TransferPlan planTransfer(AbstractContainerMenu menu, Player player, CraftingRecipe recipeHolder, boolean maxTransfer) {
        CraftingContext context = resolveContext(menu);
        if (context == null) {
            return null;
        }

        Ingredient[] layout = buildLayout(recipeHolder, context.gridWidth(), context.gridHeight());
        if (layout == null) {
            return null;
        }

        SourceSnapshot sourceSnapshot = scanSources(menu, player, context);
        Selection selection = selectLayout(layout, sourceSnapshot.availableCounts(), maxTransfer);
        if (selection == null) {
            return null;
        }

        return new TransferPlan(context, layout, selection.slotItems(), selection.craftCount());
    }

    public static boolean executeTransfer(AbstractContainerMenu menu, Player player, CraftingRecipe recipeHolder, boolean maxTransfer) {
        TransferPlan plan = planTransfer(menu, player, recipeHolder, maxTransfer);
        if (plan == null) {
            return false;
        }

        List<ItemStack> temporaryCraftContents = new ArrayList<>(plan.context().craftSlotIndices().size());
        for (int slotIndex : plan.context().craftSlotIndices()) {
            Slot slot = menu.getSlot(slotIndex);
            ItemStack stack = slot.getItem();
            temporaryCraftContents.add(stack.copy());
            if (!stack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            }
        }

        LinkedHashSet<Integer> preferredDeepNullInventorySlots = new LinkedHashSet<>();
        for (int gridIndex = 0; gridIndex < plan.slotItems().length; gridIndex++) {
            int slotIndex = plan.context().craftSlotIndices().get(gridIndex);
            ItemStack slotItem = plan.slotItems()[gridIndex];
            Slot slot = menu.getSlot(slotIndex);
            if (slotItem.isEmpty()) {
                slot.set(ItemStack.EMPTY);
                continue;
            }

            if (!pullMatchingItems(menu, plan.context(), player, slotItem, temporaryCraftContents, preferredDeepNullInventorySlots)) {
                restoreCraftingContents(menu, player, plan.context(), temporaryCraftContents);
                return false;
            }

            slot.set(slotItem.copy());
        }

        ServerDeepNullJeiSession.mark(player, menu, List.copyOf(preferredDeepNullInventorySlots));
        List<Integer> preferredInventorySlots = ServerDeepNullJeiSession.preferredInventorySlots(player, menu);
        for (ItemStack leftover : temporaryCraftContents) {
            if (!leftover.isEmpty()) {
                returnStackToPlayer(player, leftover, preferredInventorySlots);
            }
        }

        if (player instanceof ServerPlayer serverPlayer && player.level instanceof ServerLevel level) {
            // JEI selects a specific server recipe, not whichever recipe matches the grid first.
            var context = plan.context();
            var input = context.craftMatrix();
            ItemStack result = ItemStack.EMPTY;
            if (recipeHolder.matches(input, level) && context.resultContainer().setRecipeUsed(level, serverPlayer, recipeHolder)) {
                ItemStack assembled = recipeHolder.assemble(input);
                result = assembled;
            }
            context.resultContainer().setItem(0, result);
            // Earlier per-slot callbacks may already have sent a competing result.
            serverPlayer.connection.send(new net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket(
                    menu.containerId, menu.incrementStateId(), context.resultSlotIndex(), result));
            menu.setRemoteSlot(context.resultSlotIndex(), result);
        } else {
            menu.slotsChanged(plan.context().craftMatrix());
        }
        menu.broadcastChanges();
        player.getInventory().setChanged();
        return true;
    }

    private static void restoreCraftingContents(AbstractContainerMenu menu, Player player, CraftingContext context, List<ItemStack> temporaryCraftContents) {
        for (int gridIndex = 0; gridIndex < context.craftSlotIndices().size(); gridIndex++) {
            int slotIndex = context.craftSlotIndices().get(gridIndex);
            Slot slot = menu.getSlot(slotIndex);
            ItemStack stack = temporaryCraftContents.get(gridIndex);
            slot.set(stack.copy());
            temporaryCraftContents.set(gridIndex, ItemStack.EMPTY);
        }
        menu.slotsChanged(context.craftMatrix());
        menu.broadcastChanges();
        player.getInventory().setChanged();
    }

    public static @Nullable CraftingContext resolveContext(AbstractContainerMenu menu) {
        if (menu instanceof IRecipeContainer recipeContainer) {
            CraftingContainer craftMatrix = recipeContainer.getCraftMatrix();
            ResultContainer resultContainer = recipeContainer.getCraftResult();
            List<Integer> craftSlotIndices = new ArrayList<>();
            int resultSlotIndex = -1;
            for (int index = 0; index < menu.slots.size(); index++) {
                Slot slot = menu.slots.get(index);
                if (slot.container == craftMatrix) {
                    craftSlotIndices.add(index);
                } else if (slot.container == resultContainer) {
                    resultSlotIndex = index;
                }
            }
            if (craftSlotIndices.size() == craftMatrix.getContainerSize()) {
                return new CraftingContext(craftMatrix, resultContainer, craftSlotIndices, resultSlotIndex, craftMatrix.getWidth(), craftMatrix.getHeight());
            }
        }

        if (menu instanceof RecipeBookMenu<?> recipeBookMenu) {
            int resultSlotIndex = recipeBookMenu.getResultSlotIndex();
            if (resultSlotIndex < 0 || resultSlotIndex >= menu.slots.size()) {
                return null;
            }

            if (!(menu.getSlot(resultSlotIndex).container instanceof ResultContainer resultContainer)) {
                return null;
            }

            CraftingContainer craftMatrix = null;
            for (int index = 0; index < menu.slots.size(); index++) {
                if (index == resultSlotIndex) {
                    continue;
                }
                if (menu.getSlot(index).container instanceof CraftingContainer candidate) {
                    craftMatrix = candidate;
                    break;
                }
            }
            if (craftMatrix == null) {
                return null;
            }

            List<Integer> craftSlotIndices = new ArrayList<>(craftMatrix.getContainerSize());
            for (int index = 0; index < menu.slots.size(); index++) {
                if (menu.getSlot(index).container == craftMatrix) {
                    craftSlotIndices.add(index);
                }
            }
            if (craftSlotIndices.size() != craftMatrix.getContainerSize()) {
                return null;
            }
            return new CraftingContext(
                    craftMatrix,
                    resultContainer,
                    craftSlotIndices,
                    resultSlotIndex,
                    craftMatrix.getWidth(),
                    craftMatrix.getHeight()
            );
        }

        // Other crafting menus, such as the Crafting Station's: a result slot plus every slot of one crafting grid.
        int resultSlotIndex = -1;
        CraftingContainer craftMatrix = null;
        for (int index = 0; index < menu.slots.size(); index++) {
            Container container = menu.getSlot(index).container;
            if (resultSlotIndex < 0 && container instanceof ResultContainer) {
                resultSlotIndex = index;
            } else if (craftMatrix == null && container instanceof CraftingContainer candidate) {
                craftMatrix = candidate;
            }
        }
        if (resultSlotIndex < 0 || craftMatrix == null) {
            return null;
        }
        List<Integer> craftSlotIndices = new ArrayList<>(craftMatrix.getContainerSize());
        for (int index = 0; index < menu.slots.size(); index++) {
            if (menu.getSlot(index).container == craftMatrix) {
                craftSlotIndices.add(index);
            }
        }
        if (craftSlotIndices.size() != craftMatrix.getContainerSize()) {
            return null;
        }
        return new CraftingContext(craftMatrix, (ResultContainer) menu.getSlot(resultSlotIndex).container, craftSlotIndices,
                resultSlotIndex, craftMatrix.getWidth(), craftMatrix.getHeight());
    }

    private static @Nullable Ingredient[] buildLayout(CraftingRecipe recipe, int gridWidth, int gridHeight) {
        if (!recipe.canCraftInDimensions(gridWidth, gridHeight)) {
            return null;
        }

        Ingredient[] layout = new Ingredient[gridWidth * gridHeight];
        Arrays.fill(layout, Ingredient.EMPTY);

        if (recipe instanceof ShapedRecipe shapedRecipe) {
            NonNullList<Ingredient> ingredients = shapedRecipe.getIngredients();
            for (int y = 0; y < shapedRecipe.getHeight(); y++) {
                for (int x = 0; x < shapedRecipe.getWidth(); x++) {
                    int recipeIndex = y * shapedRecipe.getWidth() + x;
                    if (recipeIndex < ingredients.size()) {
                        layout[y * gridWidth + x] = ingredients.get(recipeIndex);
                    }
                }
            }
            return layout;
        }

        int nextSlot = 0;
        for (Ingredient ingredient : recipe.getIngredients()) {
            if (ingredient.isEmpty()) {
                continue;
            }
            while (nextSlot < layout.length && !layout[nextSlot].isEmpty()) {
                nextSlot++;
            }
            if (nextSlot >= layout.length) {
                return null;
            }
            layout[nextSlot++] = ingredient;
        }
        return layout;
    }

    private static SourceSnapshot scanSources(AbstractContainerMenu menu, Player player, CraftingContext context) {
        Map<StackKey, Integer> availableCounts = new LinkedHashMap<>();
        for (int slotIndex : context.craftSlotIndices()) {
            ItemStack stack = context.craftMatrix().getItem(slotIndexForCraftSlot(context, slotIndex));
            addCount(availableCounts, stack, stack.getCount());
        }

        for (Slot slot : sideSourceSlots(menu, player, context)) {
            addCount(availableCounts, slot.getItem(), slot.getItem().getCount());
        }

        Inventory inventory = player.getInventory();
        for (int rawSlot : eligibleInventorySlots(inventory)) {
            ItemStack stack = inventory.getItem(rawSlot);
            addCount(availableCounts, stack, stack.getCount());

            if (stack.getItem() instanceof DeepNullItem deepNullItem) {
                DeepNullInventory deepNullInventory = new DeepNullInventory(deepNullItem.tier(), stack, player.level.registryAccess(), null);
                if (deepNullInventory.isFluidOnly()) {
                    continue;
                }
                for (int deepSlot = 0; deepSlot < deepNullInventory.getSlots(); deepSlot++) {
                    ItemStack stored = deepNullInventory.getStackInSlot(deepSlot);
                    addCount(availableCounts, stored, deepNullInventory.getExtractableAmount(deepSlot));
                }
            }
        }

        return new SourceSnapshot(availableCounts);
    }

    private static int slotIndexForCraftSlot(CraftingContext context, int menuSlotIndex) {
        return context.craftSlotIndices().indexOf(menuSlotIndex);
    }

    private static void addCount(Map<StackKey, Integer> availableCounts, ItemStack stack, int count) {
        if (stack.isEmpty() || count <= 0) {
            return;
        }
        availableCounts.merge(new StackKey(stack), count, Integer::sum);
    }

    private static @Nullable Selection selectLayout(Ingredient[] layout, Map<StackKey, Integer> availableCounts, boolean maxTransfer) {
        List<SlotRequirement> requirements = new ArrayList<>();
        for (int index = 0; index < layout.length; index++) {
            Ingredient ingredient = layout[index];
            if (ingredient.isEmpty()) {
                continue;
            }
            List<StackKey> candidates = new ArrayList<>();
            for (StackKey key : availableCounts.keySet()) {
                if (ingredient.test(key.sample())) {
                    candidates.add(key);
                }
            }
            if (candidates.isEmpty()) {
                return null;
            }
            requirements.add(new SlotRequirement(index, candidates));
        }

        requirements.sort(Comparator.comparingInt(requirement -> requirement.candidates().size()));
        SearchState state = new SearchState(layout.length, availableCounts, maxTransfer);
        searchAssignments(0, requirements, new HashMap<>(), new HashMap<>(), state);
        return state.bestSelection;
    }

    private static void searchAssignments(
            int requirementIndex,
            List<SlotRequirement> requirements,
            Map<Integer, StackKey> slotAssignments,
            Map<StackKey, Integer> perCraftUsage,
            SearchState state
    ) {
        if (requirementIndex >= requirements.size()) {
            int craftCount = Integer.MAX_VALUE;
            ItemStack[] slotItems = new ItemStack[state.gridSize];
            Arrays.fill(slotItems, ItemStack.EMPTY);
            for (Map.Entry<StackKey, Integer> entry : perCraftUsage.entrySet()) {
                int available = state.availableCounts.getOrDefault(entry.getKey(), 0);
                craftCount = Math.min(craftCount, available / entry.getValue());
            }
            for (Map.Entry<Integer, StackKey> entry : slotAssignments.entrySet()) {
                craftCount = Math.min(craftCount, entry.getValue().sample().getMaxStackSize());
            }
            if (craftCount <= 0) {
                return;
            }
            if (!state.maxTransfer) {
                craftCount = 1;
            }

            for (Map.Entry<Integer, StackKey> entry : slotAssignments.entrySet()) {
                slotItems[entry.getKey()] = Stacks.copyWithCount(entry.getValue().sample(), craftCount);
            }

            if (state.bestSelection == null || craftCount > state.bestSelection.craftCount()) {
                state.bestSelection = new Selection(slotItems, craftCount);
            }
            return;
        }

        SlotRequirement requirement = requirements.get(requirementIndex);
        for (StackKey candidate : requirement.candidates()) {
            slotAssignments.put(requirement.slotIndex(), candidate);
            perCraftUsage.merge(candidate, 1, Integer::sum);
            searchAssignments(requirementIndex + 1, requirements, slotAssignments, perCraftUsage, state);
            perCraftUsage.computeIfPresent(candidate, (key, value) -> value == 1 ? null : value - 1);
            slotAssignments.remove(requirement.slotIndex());
            if (!state.maxTransfer && state.bestSelection != null) {
                return;
            }
        }
    }

    /**
     * Slots of the open menu that belong to neither the player nor the crafting grid, such as the side
     * inventories a Crafting Station shows. JEI's own transfer pulls from them, so this one does too.
     */
    private static List<Slot> sideSourceSlots(AbstractContainerMenu menu, Player player, CraftingContext context) {
        List<Slot> slots = new ArrayList<>();
        for (Slot slot : menu.slots) {
            if (slot.container == player.getInventory() || slot.container == context.craftMatrix()
                    || slot.container == context.resultContainer() || !slot.hasItem() || !slot.mayPickup(player)) {
                continue;
            }
            slots.add(slot);
        }
        return slots;
    }

    private static boolean pullMatchingItems(
            AbstractContainerMenu menu,
            CraftingContext context,
            Player player,
            ItemStack target,
            List<ItemStack> temporaryCraftContents,
            LinkedHashSet<Integer> preferredDeepNullInventorySlots
    ) {
        int remaining = target.getCount();

        for (int index = 0; index < temporaryCraftContents.size() && remaining > 0; index++) {
            ItemStack stack = temporaryCraftContents.get(index);
            if (!Stacks.isSameItemSameComponents(stack, target)) {
                continue;
            }
            int taken = Math.min(remaining, stack.getCount());
            stack.shrink(taken);
            if (stack.isEmpty()) {
                temporaryCraftContents.set(index, ItemStack.EMPTY);
            }
            remaining -= taken;
        }

        for (Slot slot : sideSourceSlots(menu, player, context)) {
            if (remaining <= 0) {
                break;
            }
            if (!Stacks.isSameItemSameComponents(slot.getItem(), target)) {
                continue;
            }
            ItemStack taken = slot.remove(Math.min(remaining, slot.getItem().getCount()));
            slot.setChanged();
            remaining -= taken.getCount();
        }

        Inventory inventory = player.getInventory();
        for (int rawSlot : eligibleInventorySlots(inventory)) {
            ItemStack stack = inventory.getItem(rawSlot);
            if (!(stack.getItem() instanceof DeepNullItem deepNullItem)) {
                continue;
            }
            DeepNullInventory deepNullInventory = new DeepNullInventory(deepNullItem.tier(), stack, player.level.registryAccess(), null);
            if (deepNullInventory.isFluidOnly() || !deepNullInventory.containsExtractableMatchingStack(target)) {
                continue;
            }
            preferredDeepNullInventorySlots.add(rawSlot);
        }

        for (int rawSlot : eligibleInventorySlots(inventory)) {
            if (remaining <= 0) {
                break;
            }
            ItemStack stack = inventory.getItem(rawSlot);
            if (!Stacks.isSameItemSameComponents(stack, target)) {
                continue;
            }
            int taken = Math.min(remaining, stack.getCount());
            stack.shrink(taken);
            if (stack.isEmpty()) {
                inventory.setItem(rawSlot, ItemStack.EMPTY);
            }
            remaining -= taken;
        }

        for (int rawSlot : eligibleInventorySlots(inventory)) {
            if (remaining <= 0) {
                break;
            }
            ItemStack stack = inventory.getItem(rawSlot);
            if (!(stack.getItem() instanceof DeepNullItem deepNullItem)) {
                continue;
            }
            DeepNullInventory deepNullInventory = new DeepNullInventory(deepNullItem.tier(), stack, player.level.registryAccess(), null);
            if (deepNullInventory.isFluidOnly()) {
                continue;
            }
            for (int deepSlot = 0; deepSlot < deepNullInventory.getSlots() && remaining > 0; deepSlot++) {
                ItemStack stored = deepNullInventory.getStackInSlot(deepSlot);
                if (!Stacks.isSameItemSameComponents(stored, target)) {
                    continue;
                }
                ItemStack extracted = deepNullInventory.extractItem(deepSlot, remaining, false);
                if (!extracted.isEmpty()) {
                    preferredDeepNullInventorySlots.add(rawSlot);
                }
                remaining -= extracted.getCount();
            }
        }

        return remaining <= 0;
    }

    public static boolean returnCurrentCraftingContents(AbstractContainerMenu menu, Player player) {
        CraftingContext context = resolveContext(menu);
        if (context == null) {
            return false;
        }

        List<Integer> preferredInventorySlots = ServerDeepNullJeiSession.preferredInventorySlots(player, menu);
        boolean changed = false;
        for (int slotIndex : context.craftSlotIndices()) {
            Slot slot = menu.getSlot(slotIndex);
            ItemStack stack = slot.getItem();
            if (stack.isEmpty()) {
                continue;
            }

            ItemStack remaining = returnStackToDeepNulls(player, stack.copy(), preferredInventorySlots);
            if (remaining.getCount() == stack.getCount()) {
                continue;
            }

            slot.set(remaining);
            changed = true;
        }

        if (changed) {
            menu.slotsChanged(context.craftMatrix());
            menu.broadcastChanges();
            player.getInventory().setChanged();
        }
        return changed;
    }

    public static boolean returnCraftingSnapshotContents(AbstractContainerMenu menu, Player player, List<ItemStack> craftContents) {
        if (craftContents.isEmpty()) {
            return false;
        }

        return returnCraftingSnapshotContents(player, menu.containerId, craftContents);
    }

    public static boolean returnCraftingSnapshotContents(Player player, int menuId, List<ItemStack> craftContents) {
        if (craftContents.isEmpty()) {
            return false;
        }

        List<Integer> preferredInventorySlots = ServerDeepNullJeiSession.preferredInventorySlots(player, menuId);
        if (preferredInventorySlots.isEmpty()) {
            return false;
        }

        boolean changed = false;
        Inventory inventory = player.getInventory();
        for (ItemStack snapshotStack : craftContents) {
            if (snapshotStack.isEmpty()) {
                continue;
            }

            ItemStack extracted = extractMatchingPlayerInventoryItems(inventory, snapshotStack, snapshotStack.getCount());
            if (extracted.isEmpty()) {
                continue;
            }

            ItemStack remaining = returnStackToDeepNulls(player, extracted, preferredInventorySlots);
            if (!remaining.isEmpty()) {
                player.getInventory().placeItemBackInInventory(remaining);
            }
            changed = true;
        }

        if (changed) {
            player.getInventory().setChanged();
        }
        return changed;
    }

    private static void returnStackToPlayer(Player player, ItemStack stack) {
        returnStackToPlayer(player, stack, List.of());
    }

    private static void returnStackToPlayer(Player player, ItemStack stack, List<Integer> preferredInventorySlots) {
        if (stack.isEmpty()) {
            return;
        }

        ItemStack remaining = returnStackToDeepNulls(player, stack, preferredInventorySlots);
        if (!remaining.isEmpty()) {
            player.getInventory().placeItemBackInInventory(remaining);
        }
    }

    private static ItemStack returnStackToDeepNulls(Player player, ItemStack stack) {
        return returnStackToDeepNulls(player, stack, List.of());
    }

    private static ItemStack returnStackToDeepNulls(Player player, ItemStack stack, List<Integer> preferredInventorySlots) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }

        Inventory inventory = player.getInventory();
        ItemStack remaining = stack.copy();
        for (int rawSlot : preferredInventorySlots) {
            remaining = returnToDeepNullAtSlot(player, inventory, rawSlot, remaining, true);
            if (remaining.isEmpty()) {
                return ItemStack.EMPTY;
            }
        }
        for (int rawSlot : eligibleInventorySlots(inventory)) {
            if (remaining.isEmpty()) {
                return ItemStack.EMPTY;
            }
            if (preferredInventorySlots.contains(rawSlot)) {
                continue;
            }
            remaining = returnToDeepNullAtSlot(player, inventory, rawSlot, remaining, true);
        }

        for (int rawSlot : preferredInventorySlots) {
            remaining = returnToDeepNullAtSlot(player, inventory, rawSlot, remaining, false);
            if (remaining.isEmpty()) {
                return ItemStack.EMPTY;
            }
        }

        for (int rawSlot : eligibleInventorySlots(inventory)) {
            if (remaining.isEmpty()) {
                return ItemStack.EMPTY;
            }
            if (preferredInventorySlots.contains(rawSlot)) {
                continue;
            }
            remaining = returnToDeepNullAtSlot(player, inventory, rawSlot, remaining, false);
        }

        return remaining;
    }

    private static ItemStack returnToDeepNullAtSlot(
            Player player,
            Inventory inventory,
            int rawSlot,
            ItemStack stack,
            boolean matchingOnly
    ) {
        if (stack.isEmpty() || rawSlot < 0 || rawSlot >= inventory.getContainerSize()) {
            return stack;
        }

        ItemStack containerStack = inventory.getItem(rawSlot);
        if (!(containerStack.getItem() instanceof DeepNullItem deepNullItem)) {
            return stack;
        }
        DeepNullInventory deepNullInventory = new DeepNullInventory(deepNullItem.tier(), containerStack, player.level.registryAccess(), null);
        if (deepNullInventory.isFluidOnly()) {
            return stack;
        }
        if (matchingOnly && !deepNullInventory.containsMatchingStack(stack)) {
            return stack;
        }
        return deepNullInventory.insertReturnedCraftingStack(stack, false);
    }

    private static ItemStack extractMatchingPlayerInventoryItems(Inventory inventory, ItemStack target, int amount) {
        if (target.isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }

        ItemStack extracted = Stacks.copyWithCount(target, 0);
        int remaining = amount;
        for (int rawSlot : eligibleInventorySlots(inventory)) {
            if (remaining <= 0) {
                break;
            }

            ItemStack stack = inventory.getItem(rawSlot);
            if (stack.getItem() instanceof DeepNullItem || !Stacks.isSameItemSameComponents(stack, target)) {
                continue;
            }

            int taken = Math.min(remaining, stack.getCount());
            if (taken <= 0) {
                continue;
            }

            if (extracted.isEmpty()) {
                extracted = Stacks.copyWithCount(stack, taken);
            } else {
                extracted.grow(taken);
            }

            stack.shrink(taken);
            if (stack.isEmpty()) {
                inventory.setItem(rawSlot, ItemStack.EMPTY);
            }
            remaining -= taken;
        }
        return extracted;
    }

    private static List<Integer> eligibleInventorySlots(Inventory inventory) {
        List<Integer> slots = new ArrayList<>(37);
        int selected = inventory.selected;
        if (selected >= 0 && selected < 36) {
            slots.add(selected);
        }
        for (int slot = 0; slot < 36; slot++) {
            if (slot == selected) {
                continue;
            }
            slots.add(slot);
        }
        slots.add(40);
        return slots;
    }

    public record CraftingContext(
            CraftingContainer craftMatrix,
            ResultContainer resultContainer,
            List<Integer> craftSlotIndices,
            int resultSlotIndex,
            int gridWidth,
            int gridHeight
    ) {
    }

    public record TransferPlan(CraftingContext context, Ingredient[] layout, ItemStack[] slotItems, int craftCount) {
    }

    private record SourceSnapshot(Map<StackKey, Integer> availableCounts) {
    }

    private record Selection(ItemStack[] slotItems, int craftCount) {
    }

    private record SlotRequirement(int slotIndex, List<StackKey> candidates) {
    }

    private static final class SearchState {
        private final int gridSize;
        private final Map<StackKey, Integer> availableCounts;
        private final boolean maxTransfer;
        private @Nullable Selection bestSelection;

        private SearchState(int gridSize, Map<StackKey, Integer> availableCounts, boolean maxTransfer) {
            this.gridSize = gridSize;
            this.availableCounts = availableCounts;
            this.maxTransfer = maxTransfer;
        }
    }

    private static final class StackKey {
        private final ItemStack sample;
        private final int hash;

        private StackKey(ItemStack sample) {
            this.sample = Stacks.copyWithCount(sample, 1);
            this.hash = Stacks.hashItemAndComponents(this.sample);
        }

        public ItemStack sample() {
            return sample;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) {
                return true;
            }
            if (!(obj instanceof StackKey other)) {
                return false;
            }
            return Stacks.isSameItemSameComponents(sample, other.sample);
        }

        @Override
        public int hashCode() {
            return hash;
        }
    }
}
