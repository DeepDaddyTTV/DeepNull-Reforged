package dev.deepdaddyttv.deepnullreforged.inventory;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.capability.DampNullFluidHandler;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import dev.deepdaddyttv.deepnullreforged.platform.Constants;
import dev.deepdaddyttv.deepnullreforged.platform.fluids.FluidStack;
import dev.deepdaddyttv.deepnullreforged.platform.fluids.IFluidHandler;
import dev.deepdaddyttv.deepnullreforged.platform.items.ItemHandlerHelper;
import net.minecraft.core.Registry;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Stoneworks Upgrade (main line): turns stored cobblestone into dirt, gravel, sand, dust, clay and glass, keeping
 * each monitored material topped up to the Null's target count. Clay needs water from a carried water DampNull, or
 * for a docked Null, from a DampNull docked in a dock touching it. Glass needs the Auto-Smelting Upgrade.
 * Settings live at the stack tag root like the Null's other per-Null settings.
 */
public final class Stoneworks {
    public static final String AMOUNT_TAG = "StoneworksAmount";
    public static final String MONITOR_TAG = "StoneworksMonitor";
    public static final String CURSOR_TAG = "StoneworksCursor";
    /** Water, in mB, that Stoneworks draws from a water DampNull for each block of clay. */
    public static final int CLAY_WATER = 250;
    private static final int OPERATIONS_PER_CYCLE = 64;

    /** Where Stoneworks gets the water for clay. */
    public interface Water {
        Water NONE = new Water() {
            @Override public boolean has(int amount) { return false; }
            @Override public void use(int amount) { }
        };

        boolean has(int amount);

        void use(int amount);
    }

    private Stoneworks() {
    }

    public static boolean isInstalled(ItemStack stack) {
        return DeepNullData.hasUpgrade(stack, DeepNullUpgradeType.STONEWORKS.itemId());
    }

    public static int targetAmount(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(AMOUNT_TAG, Constants.NBT.TAG_ANY_NUMERIC)
                ? Math.max(0, tag.getInt(AMOUNT_TAG)) : DeepNullConfig.defaultStoneworksAmount();
    }

    public static void setTargetAmount(ItemStack stack, int amount) {
        stack.getOrCreateTag().putInt(AMOUNT_TAG, Math.max(0, amount));
    }

    public static boolean isMonitoring(ItemStack stack, StoneworksMaterial material) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(MONITOR_TAG, Constants.NBT.TAG_BYTE_ARRAY)) return true;
        byte[] flags = tag.getByteArray(MONITOR_TAG);
        return material.ordinal() >= flags.length || flags[material.ordinal()] != 0;
    }

    public static void setMonitoring(ItemStack stack, StoneworksMaterial material, boolean monitoring) {
        byte[] flags = new byte[StoneworksMaterial.values().length];
        for (StoneworksMaterial each : StoneworksMaterial.values()) flags[each.ordinal()] = (byte) (isMonitoring(stack, each) ? 1 : 0);
        flags[material.ordinal()] = (byte) (monitoring ? 1 : 0);
        stack.getOrCreateTag().putByteArray(MONITOR_TAG, flags);
    }

    public static void toggleMonitoring(ItemStack stack, StoneworksMaterial material) {
        setMonitoring(stack, material, !isMonitoring(stack, material));
    }

    /** The materials the panel shows: Dust only when some mod adds a dust block. */
    public static List<StoneworksMaterial> visibleMaterials(DeepNullItemHandler handler) {
        List<StoneworksMaterial> visible = new ArrayList<>();
        for (StoneworksMaterial material : StoneworksMaterial.values()) {
            if (material != StoneworksMaterial.DUST || !dustOutput(handler).isEmpty()) visible.add(material);
        }
        return visible;
    }

    public static ItemStack displayStack(DeepNullItemHandler handler, StoneworksMaterial material, @Nullable Level world) {
        switch (material) {
            case DIRT: return new ItemStack(Items.DIRT);
            case GRAVEL: return new ItemStack(Items.GRAVEL);
            case SAND: return new ItemStack(Items.SAND);
            case DUST: return dustOutput(handler);
            case CLAY: return new ItemStack(Items.CLAY);
            default: return glassOutput(world);
        }
    }

    /**
     * Runs up to 64 Stoneworks steps, one block each, round-robin from where the last cycle stopped. Every step
     * uses one cobblestone (within the slot's Keep rule) and adds one block of the chosen material.
     */
    public static boolean runCycle(DeepNullItemHandler handler, @Nullable Level world, Water water) {
        ItemStack owner = handler.getOwner();
        if (!isInstalled(owner) || !DeepNullConfig.isStoneworksEnabled()) return false;
        if (extractableCobble(handler) <= 0) return false;

        StoneworksMaterial[] order = StoneworksMaterial.roundRobinOrder();
        CompoundTag tag = owner.getTag();
        int cursor = tag == null ? 0 : Math.floorMod(tag.getInt(CURSOR_TAG), order.length);
        boolean changed = false;
        for (int operation = 0; operation < OPERATIONS_PER_CYCLE; operation++) {
            boolean progressed = false;
            boolean hasWater = water.has(CLAY_WATER);
            for (int offset = 0; offset < order.length; offset++) {
                int index = (cursor + offset) % order.length;
                StoneworksMaterial material = order[index];
                ItemStack output = displayStack(handler, material, world);
                if (!canRun(handler, material, output, hasWater)) continue;
                if (!consumeCobble(handler, true) || !insertOutput(handler, output, true).isEmpty()) continue;
                consumeCobble(handler, false);
                insertOutput(handler, output, false);
                if (material == StoneworksMaterial.CLAY) water.use(CLAY_WATER);
                cursor = (index + 1) % order.length;
                changed = true;
                progressed = true;
                break;
            }
            if (!progressed) break;
        }
        if (changed) owner.getOrCreateTag().putInt(CURSOR_TAG, cursor);
        return changed;
    }

    private static boolean canRun(DeepNullItemHandler handler, StoneworksMaterial material, ItemStack output, boolean hasWater) {
        if (output.isEmpty()) return false;
        if (material == StoneworksMaterial.CLAY && !hasWater) return false;
        if (material == StoneworksMaterial.GLASS && !DeepNullData.hasUpgrade(handler.getOwner(), DeepNullUpgradeType.AUTO_SMELTING.itemId())) {
            return false;
        }
        if (!insertOutput(handler, output, true).isEmpty()) return false;
        if (!isMonitoring(handler.getOwner(), material)) return true;
        return countStored(handler, output) < targetAmount(handler.getOwner());
    }

    private static int extractableCobble(DeepNullItemHandler handler) {
        int total = 0;
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            if (handler.getStackInSlot(slot).getItem() == Items.COBBLESTONE) total += handler.getExtractableAmount(slot);
        }
        return total;
    }

    private static boolean consumeCobble(DeepNullItemHandler handler, boolean simulate) {
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            if (handler.getStackInSlot(slot).getItem() != Items.COBBLESTONE) continue;
            if (!handler.extractItem(slot, 1, simulate).isEmpty()) return true;
        }
        return false;
    }

    private static int countStored(DeepNullItemHandler handler, ItemStack sample) {
        int total = 0;
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stored = handler.getStackInSlot(slot);
            if (!stored.isEmpty() && stored.getItem() == sample.getItem()) total += stored.getCount();
        }
        return total;
    }

    /** One block into a matching slot first, else the first empty slot the filter allows. */
    private static ItemStack insertOutput(DeepNullItemHandler handler, ItemStack output, boolean simulate) {
        ItemStack one = ItemHandlerHelper.copyStackWithSize(output, 1);
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stored = handler.getStackInSlot(slot);
            if (!stored.isEmpty() && ItemHandlerHelper.canItemStacksStack(stored, one)) {
                one = handler.insertItem(slot, one, simulate);
                if (one.isEmpty()) return ItemStack.EMPTY;
            }
        }
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            if (handler.getStackInSlot(slot).isEmpty()) {
                one = handler.insertItem(slot, one, simulate);
                if (one.isEmpty()) return ItemStack.EMPTY;
            }
        }
        return one;
    }

    private static ItemStack glassOutput(@Nullable Level world) {
        if (world != null) {
            Optional<SmeltingRecipe> recipe = world.getRecipeManager()
                    .getRecipeFor(RecipeType.SMELTING, new SimpleContainer(new ItemStack(Items.SAND)), world);
            if (recipe.isPresent() && !recipe.get().getResultItem().isEmpty()) {
                return ItemHandlerHelper.copyStackWithSize(recipe.get().getResultItem(), 1);
            }
        }
        return new ItemStack(Items.GLASS);
    }

    private static ItemStack dustOutput(DeepNullItemHandler handler) {
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stored = handler.getStackInSlot(slot);
            if (isDust(stored.getItem())) return ItemHandlerHelper.copyStackWithSize(stored, 1);
        }
        for (Item item : Registry.ITEM) {
            if (isDust(item)) return new ItemStack(item);
        }
        return ItemStack.EMPTY;
    }

    static boolean isDust(Item item) {
        ResourceLocation id = Registry.ITEM.getKey(item);
        return item instanceof BlockItem && id != null && id.getPath().equalsIgnoreCase("dust");
    }

    /** Water from the first carried DampNull holding enough of it. */
    public static Water carriedWater(Player player) {
        return new Water() {
            @Override
            public boolean has(int amount) {
                return carriedWaterDampNull(player, amount) != null;
            }

            @Override
            public void use(int amount) {
                DampNullFluidHandler damp = carriedWaterDampNull(player, amount);
                if (damp != null) damp.drain(new FluidStack(Fluids.WATER, amount), IFluidHandler.FluidAction.EXECUTE);
            }
        };
    }

    @Nullable
    private static DampNullFluidHandler carriedWaterDampNull(Player player, int amount) {
        for (int slot = 0; slot < player.inventory.getContainerSize(); slot++) {
            ItemStack candidate = player.inventory.getItem(slot);
            if (!(candidate.getItem() instanceof DampNullItem)) continue;
            DampNullFluidHandler fluids = ((DampNullItem) candidate.getItem()).createHandler(candidate);
            if (hasWater(fluids, amount)) return fluids;
        }
        return null;
    }

    /** Water from a DampNull docked in a dock touching this one (sides, edges or corners). */
    public static Water nearbyDockWater(Level world, BlockPos pos) {
        return new Water() {
            @Override
            public boolean has(int amount) {
                return nearbyWaterDock(world, pos, amount) != null;
            }

            @Override
            public void use(int amount) {
                DeepNullDockBlockEntity dock = nearbyWaterDock(world, pos, amount);
                if (dock == null) return;
                ItemStack damp = dock.getNull();
                ((DampNullItem) damp.getItem()).createHandler(damp)
                        .drain(new FluidStack(Fluids.WATER, amount), IFluidHandler.FluidAction.EXECUTE);
                dock.markNullChanged();
            }
        };
    }

    @Nullable
    private static DeepNullDockBlockEntity nearbyWaterDock(Level world, BlockPos pos, int amount) {
        for (BlockPos neighbor : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
            if (neighbor.equals(pos) || !world.isLoaded(neighbor)) continue;
            BlockEntity tile = world.getBlockEntity(neighbor);
            if (!(tile instanceof DeepNullDockBlockEntity)) continue;
            DeepNullDockBlockEntity dock = (DeepNullDockBlockEntity) tile;
            ItemStack damp = dock.getNull();
            if (damp.getItem() instanceof DampNullItem && hasWater(((DampNullItem) damp.getItem()).createHandler(damp), amount)) {
                return dock;
            }
        }
        return null;
    }

    private static boolean hasWater(DampNullFluidHandler fluids, int amount) {
        return fluids.drain(new FluidStack(Fluids.WATER, amount), IFluidHandler.FluidAction.SIMULATE).getAmount() >= amount;
    }
}
