package dev.deepdaddyttv.deepnullreforged.api;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * An item from an add-on mod that sits in a Docking Station like a DeepNull. Implement it on the item class.
 *
 * <p>The dock takes it, shows it, gives it back, drops it when broken, and links it to a Null Controller. It has no item,
 * fluid or energy storage of its own as far as the dock is concerned, so pipes and Dock Sides leave it alone.
 * {@link DeepNullDockBlockEntity#connectedDocks()} finds the docks it can work with.
 */
public interface DockableNull {
    /**
     * Opens the docked item's screen.
     *
     * @param controllerPos the Null Controller it is opened from, or null when the player clicked the dock itself
     */
    void openDocked(ServerPlayer player, DeepNullDockBlockEntity dock, @Nullable BlockPos controllerPos);

    /** Runs every tick on the server while the item is docked. Call {@link DeepNullDockBlockEntity#markStoredDeepNullChanged()} after changing the stack. */
    default void dockedTick(ServerLevel level, BlockPos pos, DeepNullDockBlockEntity dock, ItemStack docked) {
    }

    /**
     * A player right-clicks the dock with an item, before the dock does anything with the click (an upgrade to install,
     * for example). Runs on both sides. Return {@link InteractionResult#PASS} to let the dock carry on.
     */
    default InteractionResult useItemOnDocked(Player player, InteractionHand hand, ItemStack held, DeepNullDockBlockEntity dock) {
        return InteractionResult.PASS;
    }
}
