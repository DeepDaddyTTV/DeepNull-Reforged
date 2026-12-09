package dev.deepdaddyttv.deepnullreforged.inventory;

import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.CraftResultInventory;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.CraftingResultSlot;
import net.minecraft.inventory.container.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.ICraftingRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.item.crafting.ShapedRecipe;
import net.minecraft.network.play.server.SSetSlotPacket;
import net.minecraft.util.NonNullList;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * JEI's transfer button for crafting grids (main line): fills the inventory 2x2 grid or a crafting table from the
 * player's inventory and the extractable contents of carried DeepNulls. Items the transfer took from Nulls go back
 * into those Nulls when the screen closes. Kept free of JEI classes so the server can run it.
 */
public final class NullCraftingTransfer {
    private static final Map<UUID, Session> SESSIONS = new ConcurrentHashMap<UUID, Session>();

    private NullCraftingTransfer() {
    }

    // ---- Planning ----

    @Nullable
    public static TransferPlan planTransfer(Container menu, PlayerEntity player, ICraftingRecipe recipe, boolean maxTransfer) {
        CraftingContext context = resolveContext(menu);
        if (context == null) return null;
        Ingredient[] layout = buildLayout(recipe, context.gridWidth, context.gridHeight);
        if (layout == null) return null;
        Selection selection = selectLayout(layout, scanSources(player, context), maxTransfer);
        return selection == null ? null : new TransferPlan(context, selection.slotItems, selection.craftCount);
    }

    public static boolean executeTransfer(Container menu, PlayerEntity player, ICraftingRecipe recipe, boolean maxTransfer) {
        TransferPlan plan = planTransfer(menu, player, recipe, maxTransfer);
        if (plan == null) return false;

        List<ItemStack> previousGrid = new ArrayList<ItemStack>(plan.context.craftSlotIndices.size());
        for (int slotIndex : plan.context.craftSlotIndices) {
            Slot slot = menu.getSlot(slotIndex);
            previousGrid.add(slot.getItem().copy());
            if (!slot.getItem().isEmpty()) slot.set(ItemStack.EMPTY);
        }

        LinkedHashSet<Integer> sourceNulls = new LinkedHashSet<Integer>();
        for (int gridIndex = 0; gridIndex < plan.slotItems.length; gridIndex++) {
            Slot slot = menu.getSlot(plan.context.craftSlotIndices.get(gridIndex));
            ItemStack wanted = plan.slotItems[gridIndex];
            if (wanted.isEmpty()) continue;
            if (!pullMatchingItems(player, wanted, previousGrid, sourceNulls)) {
                restoreGrid(menu, player, plan.context, previousGrid);
                return false;
            }
            slot.set(wanted.copy());
        }

        SESSIONS.put(player.getUUID(), new Session(menu.containerId, new ArrayList<Integer>(sourceNulls)));
        for (ItemStack leftover : previousGrid) {
            if (!leftover.isEmpty()) returnStackToPlayer(player, leftover, new ArrayList<Integer>(sourceNulls));
        }

        // JEI picked this recipe: show its result, not whichever recipe matches the grid first.
        if (player instanceof ServerPlayerEntity) {
            ServerPlayerEntity serverPlayer = (ServerPlayerEntity) player;
            ItemStack result = ItemStack.EMPTY;
            if (recipe.matches(plan.context.craftMatrix, player.level)
                    && plan.context.resultContainer.setRecipeUsed(player.level, serverPlayer, recipe)) {
                result = recipe.assemble(plan.context.craftMatrix);
            }
            plan.context.resultContainer.setItem(0, result);
            serverPlayer.connection.send(new SSetSlotPacket(menu.containerId, plan.context.resultSlotIndex, result));
        } else {
            menu.slotsChanged(plan.context.craftMatrix);
        }
        menu.broadcastChanges();
        player.inventory.setChanged();
        return true;
    }

    private static void restoreGrid(Container menu, PlayerEntity player, CraftingContext context, List<ItemStack> previousGrid) {
        for (int gridIndex = 0; gridIndex < context.craftSlotIndices.size(); gridIndex++) {
            menu.getSlot(context.craftSlotIndices.get(gridIndex)).set(previousGrid.get(gridIndex).copy());
            previousGrid.set(gridIndex, ItemStack.EMPTY);
        }
        menu.slotsChanged(context.craftMatrix);
        menu.broadcastChanges();
        player.inventory.setChanged();
    }

    @Nullable
    public static CraftingContext resolveContext(Container menu) {
        Slot resultSlot = null;
        CraftingInventory matrix = null;
        List<Integer> craftSlots = new ArrayList<Integer>();
        for (int index = 0; index < menu.slots.size(); index++) {
            Slot slot = menu.slots.get(index);
            if (slot instanceof CraftingResultSlot && resultSlot == null) {
                resultSlot = slot;
            } else if (slot.container instanceof CraftingInventory) {
                if (matrix == null) matrix = (CraftingInventory) slot.container;
                else if (slot.container != matrix) return null;
                craftSlots.add(index);
            }
        }
        if (resultSlot == null || matrix == null || !(resultSlot.container instanceof CraftResultInventory)
                || craftSlots.size() != matrix.getContainerSize()) {
            return null;
        }
        return new CraftingContext(matrix, (CraftResultInventory) resultSlot.container, craftSlots,
                menu.slots.indexOf(resultSlot), matrix.getWidth(), matrix.getHeight());
    }

    @Nullable
    private static Ingredient[] buildLayout(ICraftingRecipe recipe, int gridWidth, int gridHeight) {
        Ingredient[] layout = new Ingredient[gridWidth * gridHeight];
        NonNullList<Ingredient> ingredients = recipe.getIngredients();
        if (recipe instanceof ShapedRecipe) {
            ShapedRecipe shaped = (ShapedRecipe) recipe;
            if (shaped.getWidth() > gridWidth || shaped.getHeight() > gridHeight) return null;
            for (int y = 0; y < shaped.getHeight(); y++) {
                for (int x = 0; x < shaped.getWidth(); x++) {
                    int recipeIndex = y * shaped.getWidth() + x;
                    if (recipeIndex < ingredients.size() && !ingredients.get(recipeIndex).isEmpty()) {
                        layout[y * gridWidth + x] = ingredients.get(recipeIndex);
                    }
                }
            }
            return layout;
        }
        int next = 0;
        for (Ingredient ingredient : ingredients) {
            if (ingredient.isEmpty()) continue;
            if (next >= layout.length) return null;
            layout[next++] = ingredient;
        }
        return next == 0 ? null : layout;
    }

    private static Map<StackKey, Integer> scanSources(PlayerEntity player, CraftingContext context) {
        Map<StackKey, Integer> available = new LinkedHashMap<StackKey, Integer>();
        for (int slotIndex = 0; slotIndex < context.craftMatrix.getContainerSize(); slotIndex++) {
            ItemStack stack = context.craftMatrix.getItem(slotIndex);
            addCount(available, stack, stack.getCount());
        }
        PlayerInventory inventory = player.inventory;
        for (int rawSlot : eligibleInventorySlots(inventory)) {
            ItemStack stack = inventory.getItem(rawSlot);
            addCount(available, stack, stack.getCount());
            DeepNullItemHandler handler = handlerOf(stack);
            if (handler == null) continue;
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                addCount(available, handler.getStackInSlot(slot), handler.getExtractableAmount(slot));
            }
        }
        return available;
    }

    @Nullable
    private static Selection selectLayout(Ingredient[] layout, Map<StackKey, Integer> available, boolean maxTransfer) {
        List<SlotRequirement> requirements = new ArrayList<SlotRequirement>();
        for (int index = 0; index < layout.length; index++) {
            Ingredient ingredient = layout[index];
            if (ingredient == null || ingredient.isEmpty()) continue;
            List<StackKey> candidates = new ArrayList<StackKey>();
            for (StackKey key : available.keySet()) if (ingredient.test(key.sample)) candidates.add(key);
            if (candidates.isEmpty()) return null;
            requirements.add(new SlotRequirement(index, candidates));
        }
        if (requirements.isEmpty()) return null;
        requirements.sort(Comparator.comparingInt(requirement -> requirement.candidates.size()));
        SearchState state = new SearchState(layout.length, available, maxTransfer);
        search(0, requirements, new HashMap<Integer, StackKey>(), new HashMap<StackKey, Integer>(), state);
        return state.best;
    }

    private static void search(int index, List<SlotRequirement> requirements, Map<Integer, StackKey> assignments,
                               Map<StackKey, Integer> perCraft, SearchState state) {
        if (state.budget-- <= 0) return;
        if (index >= requirements.size()) {
            int craftCount = Integer.MAX_VALUE;
            for (Map.Entry<StackKey, Integer> entry : perCraft.entrySet()) {
                craftCount = Math.min(craftCount, state.available.getOrDefault(entry.getKey(), 0) / entry.getValue());
            }
            for (StackKey key : assignments.values()) craftCount = Math.min(craftCount, key.sample.getMaxStackSize());
            if (craftCount <= 0) return;
            if (!state.maxTransfer) craftCount = 1;
            ItemStack[] slotItems = new ItemStack[state.gridSize];
            Arrays.fill(slotItems, ItemStack.EMPTY);
            for (Map.Entry<Integer, StackKey> entry : assignments.entrySet()) {
                ItemStack stack = entry.getValue().sample.copy();
                stack.setCount(craftCount);
                slotItems[entry.getKey()] = stack;
            }
            if (state.best == null || craftCount > state.best.craftCount) state.best = new Selection(slotItems, craftCount);
            return;
        }
        SlotRequirement requirement = requirements.get(index);
        for (StackKey candidate : requirement.candidates) {
            assignments.put(requirement.slotIndex, candidate);
            perCraft.merge(candidate, 1, Integer::sum);
            search(index + 1, requirements, assignments, perCraft, state);
            perCraft.computeIfPresent(candidate, (key, value) -> value == 1 ? null : value - 1);
            assignments.remove(requirement.slotIndex);
            if (!state.maxTransfer && state.best != null) return;
        }
    }

    // ---- Moving items ----

    /** Takes {@code target} from the old grid first, then loose inventory items, then carried Nulls (within Keep rules). */
    private static boolean pullMatchingItems(PlayerEntity player, ItemStack target, List<ItemStack> previousGrid, LinkedHashSet<Integer> sourceNulls) {
        int remaining = target.getCount();
        for (int index = 0; index < previousGrid.size() && remaining > 0; index++) {
            ItemStack stack = previousGrid.get(index);
            if (!sameItem(stack, target)) continue;
            int taken = Math.min(remaining, stack.getCount());
            stack.shrink(taken);
            if (stack.isEmpty()) previousGrid.set(index, ItemStack.EMPTY);
            remaining -= taken;
        }
        PlayerInventory inventory = player.inventory;
        for (int rawSlot : eligibleInventorySlots(inventory)) {
            DeepNullItemHandler handler = handlerOf(inventory.getItem(rawSlot));
            if (handler != null && extractableMatching(handler, target)) sourceNulls.add(rawSlot);
        }
        for (int rawSlot : eligibleInventorySlots(inventory)) {
            if (remaining <= 0) break;
            ItemStack stack = inventory.getItem(rawSlot);
            if (!sameItem(stack, target)) continue;
            int taken = Math.min(remaining, stack.getCount());
            stack.shrink(taken);
            if (stack.isEmpty()) inventory.setItem(rawSlot, ItemStack.EMPTY);
            remaining -= taken;
        }
        for (int rawSlot : eligibleInventorySlots(inventory)) {
            if (remaining <= 0) break;
            DeepNullItemHandler handler = handlerOf(inventory.getItem(rawSlot));
            if (handler == null) continue;
            for (int slot = 0; slot < handler.getSlots() && remaining > 0; slot++) {
                if (!sameItem(handler.getStackInSlot(slot), target)) continue;
                ItemStack extracted = handler.extractItem(slot, remaining, false);
                if (!extracted.isEmpty()) sourceNulls.add(rawSlot);
                remaining -= extracted.getCount();
            }
        }
        return remaining <= 0;
    }

    private static boolean extractableMatching(DeepNullItemHandler handler, ItemStack target) {
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            if (sameItem(handler.getStackInSlot(slot), target) && handler.getExtractableAmount(slot) > 0) return true;
        }
        return false;
    }

    private static void returnStackToPlayer(PlayerEntity player, ItemStack stack, List<Integer> preferredNulls) {
        ItemStack remaining = returnStackToNulls(player, stack, preferredNulls);
        if (!remaining.isEmpty() && !player.inventory.add(remaining)) player.drop(remaining, false);
    }

    /** Into the Nulls the transfer took from first (matching slots, then any), then other carried Nulls that hold it. */
    private static ItemStack returnStackToNulls(PlayerEntity player, ItemStack stack, List<Integer> preferredNulls) {
        ItemStack remaining = stack.copy();
        PlayerInventory inventory = player.inventory;
        for (int rawSlot : preferredNulls) remaining = returnToNullAt(inventory, rawSlot, remaining, true);
        for (int rawSlot : preferredNulls) remaining = returnToNullAt(inventory, rawSlot, remaining, false);
        for (int rawSlot : eligibleInventorySlots(inventory)) {
            if (!preferredNulls.contains(rawSlot)) remaining = returnToNullAt(inventory, rawSlot, remaining, true);
        }
        return remaining;
    }

    private static ItemStack returnToNullAt(PlayerInventory inventory, int rawSlot, ItemStack stack, boolean matchingOnly) {
        if (stack.isEmpty() || rawSlot < 0 || rawSlot >= inventory.getContainerSize()) return stack;
        DeepNullItemHandler handler = handlerOf(inventory.getItem(rawSlot));
        if (handler == null || (matchingOnly && !handler.containsMatching(stack))) return stack;
        return handler.insertMatching(stack, !matchingOnly);
    }

    // ---- Returning on close ----

    /** While a screen filled by JEI is open, remembers its grid so the items can go back to the Nulls on close. */
    public static void captureGrid(PlayerEntity player) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null) return;
        if (player.containerMenu.containerId != session.menuId) {
            SESSIONS.remove(player.getUUID());
            return;
        }
        CraftingContext context = resolveContext(player.containerMenu);
        if (context == null) return;
        List<ItemStack> grid = new ArrayList<ItemStack>();
        for (int slot = 0; slot < context.craftMatrix.getContainerSize(); slot++) {
            ItemStack stack = context.craftMatrix.getItem(slot);
            if (!stack.isEmpty()) grid.add(stack.copy());
        }
        session.grid = grid;
    }

    /**
     * After a JEI-filled screen closes, the game has already moved its grid into the inventory: take those items back
     * out of the inventory and return them to the Nulls they came from.
     */
    public static boolean returnOnClose(PlayerEntity player, Container closed) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null || session.menuId != closed.containerId) return false;
        SESSIONS.remove(player.getUUID());
        if (session.preferredNulls.isEmpty()) return false;
        boolean changed = false;
        PlayerInventory inventory = player.inventory;
        for (ItemStack snapshot : session.grid) {
            ItemStack taken = takeLooseItems(inventory, snapshot, snapshot.getCount());
            if (taken.isEmpty()) continue;
            ItemStack remaining = returnStackToNulls(player, taken, session.preferredNulls);
            if (!remaining.isEmpty() && !inventory.add(remaining)) player.drop(remaining, false);
            changed = true;
        }
        if (changed) inventory.setChanged();
        return changed;
    }

    public static boolean hasSession(PlayerEntity player, int menuId) {
        Session session = SESSIONS.get(player.getUUID());
        return session != null && session.menuId == menuId;
    }

    public static void clearSession(PlayerEntity player) {
        SESSIONS.remove(player.getUUID());
    }

    private static ItemStack takeLooseItems(PlayerInventory inventory, ItemStack target, int amount) {
        ItemStack taken = ItemStack.EMPTY;
        int remaining = amount;
        for (int rawSlot : eligibleInventorySlots(inventory)) {
            if (remaining <= 0) break;
            ItemStack stack = inventory.getItem(rawSlot);
            if (stack.getItem() instanceof DeepNullItem || !sameItem(stack, target)) continue;
            int count = Math.min(remaining, stack.getCount());
            if (taken.isEmpty()) {
                taken = stack.copy();
                taken.setCount(count);
            } else {
                taken.grow(count);
            }
            stack.shrink(count);
            if (stack.isEmpty()) inventory.setItem(rawSlot, ItemStack.EMPTY);
            remaining -= count;
        }
        return taken;
    }

    // ---- Helpers ----

    /** Selected hotbar slot first, then the rest of the main inventory, then the off hand. */
    private static List<Integer> eligibleInventorySlots(PlayerInventory inventory) {
        List<Integer> slots = new ArrayList<Integer>(37);
        if (inventory.selected >= 0 && inventory.selected < 36) slots.add(inventory.selected);
        for (int slot = 0; slot < 36; slot++) if (slot != inventory.selected) slots.add(slot);
        slots.add(40);
        return slots;
    }

    @Nullable
    private static DeepNullItemHandler handlerOf(ItemStack stack) {
        return stack.getItem() instanceof DeepNullItem ? ((DeepNullItem) stack.getItem()).createHandler(stack) : null;
    }

    private static boolean sameItem(ItemStack first, ItemStack second) {
        return !first.isEmpty() && !second.isEmpty() && ItemStack.isSame(first, second) && ItemStack.tagMatches(first, second);
    }

    private static void addCount(Map<StackKey, Integer> available, ItemStack stack, int count) {
        if (stack.isEmpty() || count <= 0) return;
        available.merge(new StackKey(stack), count, Integer::sum);
    }

    public static final class CraftingContext {
        final CraftingInventory craftMatrix;
        final CraftResultInventory resultContainer;
        final List<Integer> craftSlotIndices;
        final int resultSlotIndex;
        final int gridWidth;
        final int gridHeight;

        CraftingContext(CraftingInventory craftMatrix, CraftResultInventory resultContainer, List<Integer> craftSlotIndices,
                        int resultSlotIndex, int gridWidth, int gridHeight) {
            this.craftMatrix = craftMatrix;
            this.resultContainer = resultContainer;
            this.craftSlotIndices = Collections.unmodifiableList(craftSlotIndices);
            this.resultSlotIndex = resultSlotIndex;
            this.gridWidth = gridWidth;
            this.gridHeight = gridHeight;
        }
    }

    public static final class TransferPlan {
        final CraftingContext context;
        final ItemStack[] slotItems;
        final int craftCount;

        TransferPlan(CraftingContext context, ItemStack[] slotItems, int craftCount) {
            this.context = context;
            this.slotItems = slotItems;
            this.craftCount = craftCount;
        }

        public int craftCount() {
            return craftCount;
        }
    }

    private static final class Session {
        final int menuId;
        final List<Integer> preferredNulls;
        List<ItemStack> grid = Collections.emptyList();

        Session(int menuId, List<Integer> preferredNulls) {
            this.menuId = menuId;
            this.preferredNulls = preferredNulls;
        }
    }

    private static final class Selection {
        final ItemStack[] slotItems;
        final int craftCount;

        Selection(ItemStack[] slotItems, int craftCount) {
            this.slotItems = slotItems;
            this.craftCount = craftCount;
        }
    }

    private static final class SlotRequirement {
        final int slotIndex;
        final List<StackKey> candidates;

        SlotRequirement(int slotIndex, List<StackKey> candidates) {
            this.slotIndex = slotIndex;
            this.candidates = candidates;
        }
    }

    private static final class SearchState {
        final int gridSize;
        final Map<StackKey, Integer> available;
        final boolean maxTransfer;
        @Nullable Selection best;
        /** Caps the search on recipes with many interchangeable ingredients. */
        int budget = 20000;

        SearchState(int gridSize, Map<StackKey, Integer> available, boolean maxTransfer) {
            this.gridSize = gridSize;
            this.available = available;
            this.maxTransfer = maxTransfer;
        }
    }

    private static final class StackKey {
        final ItemStack sample;
        private final int hash;

        StackKey(ItemStack stack) {
            this.sample = stack.copy();
            this.sample.setCount(1);
            this.hash = 31 * sample.getItem().hashCode() + (sample.getTag() == null ? 0 : sample.getTag().hashCode());
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof StackKey && sameItem(sample, ((StackKey) other).sample);
        }

        @Override
        public int hashCode() {
            return hash;
        }
    }
}
