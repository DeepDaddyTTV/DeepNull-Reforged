package dev.deepdaddyttv.deepnullreforged.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.gametest.GameTestHooks;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * An inventory for tests that promises more than it takes: on the GameTest server a target block says yes to a whole
 * stack, then keeps only part of it and is full from then on.
 */
public final class TestChest {
    private static final Block BLOCK = Blocks.TARGET;
    private static final Map<BlockPos, ItemStackHandler> CHESTS = new ConcurrentHashMap<>();

    private TestChest() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((RegisterCapabilitiesEvent event) -> {
            if (GameTestHooks.isGametestServer()) {
                event.registerBlock(Capabilities.ItemHandler.BLOCK, (level, pos, state, blockEntity, side) -> CHESTS.get(pos), BLOCK);
            }
        });
    }

    static ItemStackHandler place(GameTestHelper helper, BlockPos pos, int takes) {
        ItemStackHandler chest = new ItemStackHandler(1) {
            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                if (!getStackInSlot(0).isEmpty()) {
                    return stack;
                }
                if (simulate || stack.getCount() <= takes) {
                    return super.insertItem(slot, stack, simulate);
                }
                super.insertItem(slot, stack.copyWithCount(takes), false);
                return stack.copyWithCount(stack.getCount() - takes);
            }
        };
        CHESTS.put(helper.absolutePos(pos).immutable(), chest);
        helper.setBlock(pos, BLOCK);
        return chest;
    }

    /** A chest that shows {@code gives} as {@code promised} until it is really taken. */
    static ItemStackHandler promising(GameTestHelper helper, BlockPos pos, ItemStack promised, ItemStack gives, boolean takesBack) {
        ItemStackHandler chest = new ItemStackHandler(1) {
            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (getStackInSlot(0).isEmpty()) {
                    return ItemStack.EMPTY;
                }
                return simulate ? promised.copyWithCount(Math.min(amount, promised.getCount())) : super.extractItem(slot, amount, false);
            }

            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return takesBack ? super.insertItem(slot, stack, simulate) : stack;
            }
        };
        chest.setStackInSlot(0, gives.copy());
        CHESTS.put(helper.absolutePos(pos).immutable(), chest);
        helper.setBlock(pos, BLOCK);
        return chest;
    }
}
