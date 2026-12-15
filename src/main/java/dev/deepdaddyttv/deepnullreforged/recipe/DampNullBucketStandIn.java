package dev.deepdaddyttv.deepnullreforged.recipe;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import dev.deepdaddyttv.deepnullreforged.compat.fluids.FluidStack;
import dev.deepdaddyttv.deepnullreforged.compat.fluids.FluidType;
import dev.deepdaddyttv.deepnullreforged.compat.server.ServerLifecycleHooks;

import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Lets a carried DampNull count as a filled bucket in shaped and shapeless crafting recipes.
 *
 * <p>A DampNull stands in for a bucket when its selected tank holds at least 1000 mB of a fluid that has a bucket item,
 * with no extra fluid data. The recipe classes first match as usual; only when that fails and the grid holds such a
 * DampNull do they match again with stand-ins allowed, so ordinary recipes (including ones that ask for the DampNull
 * itself) are untouched. A DampNull used as a bucket comes back with 1000 mB drained. Ender-linked DampNulls are left
 * out, because their fluid lives in the channel rather than in the item.
 */
public final class DampNullBucketStandIn {
    private static final ThreadLocal<Boolean> MATCHING_WITH_STAND_INS = ThreadLocal.withInitial(() -> false);

    private DampNullBucketStandIn() {
    }

    /** True while a recipe is matching again with DampNull stand-ins allowed (read by the Ingredient mixin). */
    public static boolean isMatchingWithStandIns() {
        return MATCHING_WITH_STAND_INS.get();
    }

    /** Runs {@code match} with stand-ins allowed, if the option is on and the grid holds a DampNull that can stand in. */
    public static boolean matchWithStandIns(CraftingInput input, BooleanSupplier match) {
        if (MATCHING_WITH_STAND_INS.get() || !DeepNullConfig.allowDampNullInRecipes() || !hasStandIn(input)) {
            return false;
        }
        MATCHING_WITH_STAND_INS.set(true);
        try {
            return match.getAsBoolean();
        } finally {
            MATCHING_WITH_STAND_INS.set(false);
        }
    }

    /**
     * True when every item can be paired with its own ingredient and every ingredient gets one item (a shapeless match,
     * tried by backtracking; crafting grids hold at most nine items).
     */
    public static boolean allMatched(List<ItemStack> items, List<Ingredient> ingredients) {
        if (items.size() != ingredients.size()) {
            return false;
        }
        return pair(items, ingredients, 0, new boolean[ingredients.size()]);
    }

    private static boolean pair(List<ItemStack> items, List<Ingredient> ingredients, int item, boolean[] used) {
        if (item == items.size()) {
            return true;
        }
        for (int i = 0; i < ingredients.size(); i++) {
            if (!used[i] && ingredients.get(i).test(items.get(item))) {
                used[i] = true;
                if (pair(items, ingredients, item + 1, used)) {
                    return true;
                }
                used[i] = false;
            }
        }
        return false;
    }

    /** The filled bucket this DampNull can stand in for, or empty. */
    public static ItemStack bucketFor(ItemStack stack) {
        if (!(stack.getItem() instanceof DampNullItem) || stack.getCount() != 1 || DeepNullInventory.isEnderLinked(stack)) {
            return ItemStack.EMPTY;
        }
        FluidStack fluid = DeepNullInventory.peekSelectedForRender(stack, true).fluidStack();
        if (fluid.isEmpty() || fluid.getAmount() < FluidType.BUCKET_VOLUME) {
            return ItemStack.EMPTY;
        }
        Item bucket = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValueOrThrow(fluid.getFluid().getBucket());
        if (bucket == Items.AIR || bucket == Items.BUCKET) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(bucket);
    }

    /** Whether {@code ingredient} takes the DampNull as the bucket it stands in for. Called with stand-ins allowed. */
    public static boolean acceptsAsBucket(Ingredient ingredient, ItemStack stack) {
        ItemStack bucket = bucketFor(stack);
        return !bucket.isEmpty() && ingredient.test(bucket);
    }

    private static boolean hasStandIn(CraftingInput input) {
        for (ItemStack stack : input.items()) {
            if (!bucketFor(stack).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /**
     * The usual remainders, except that a DampNull no ingredient takes as itself (so it matched as a bucket) comes back
     * with 1000 mB drained from its selected tank.
     */
    public static NonNullList<ItemStack> remainders(CraftingInput input, List<Ingredient> ingredients) {
        NonNullList<ItemStack> result = CraftingRecipe.defaultCraftingReminder(input);
        if (!DeepNullConfig.allowDampNullInRecipes()) {
            return result;
        }
        for (int slot = 0; slot < input.size(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (bucketFor(stack).isEmpty() || acceptedAsItself(ingredients, stack)) {
                continue;
            }
            result.set(slot, drained(stack));
        }
        return result;
    }

    private static boolean acceptedAsItself(List<Ingredient> ingredients, ItemStack stack) {
        boolean previous = MATCHING_WITH_STAND_INS.get();
        MATCHING_WITH_STAND_INS.set(false);
        try {
            for (Ingredient ingredient : ingredients) {
                if (ingredient.test(stack)) {
                    return true;
                }
            }
            return false;
        } finally {
            MATCHING_WITH_STAND_INS.set(previous);
        }
    }

    private static ItemStack drained(ItemStack stack) {
        ItemStack copy = stack.copyWithCount(1);
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            // Client-side prediction only; the server sends the real result.
            return copy;
        }
        HolderLookup.Provider registries = server.registryAccess();
        DampNullItem item = (DampNullItem) copy.getItem();
        DeepNullInventory inventory = new DeepNullInventory(item.tier(), copy, registries, null);
        inventory.drainFluid(inventory.getSelectedSlot(), FluidType.BUCKET_VOLUME, false);
        return copy;
    }
}
