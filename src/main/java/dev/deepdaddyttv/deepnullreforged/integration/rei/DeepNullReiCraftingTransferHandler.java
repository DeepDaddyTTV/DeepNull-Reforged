package dev.deepdaddyttv.deepnullreforged.integration.rei;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.client.ClientDeepNullJeiSession;
import dev.deepdaddyttv.deepnullreforged.compat.network.PacketDistributor;
import dev.deepdaddyttv.deepnullreforged.integration.jei.DeepNullCraftingTransferSupport;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandler;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.api.common.entry.type.VanillaEntryTypes;
import me.shedaniel.rei.plugin.common.displays.crafting.CraftingDisplay;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Fills a crafting grid from carried DeepNulls when the player clicks REI's "+" button, the same way the JEI handler
 * does. The server does the real work through {@link DeepNullPayloads.CraftingTransferPayload}; this side only decides
 * whether DeepNull should take the click. When it should not, REI's own handler runs instead.
 */
public final class DeepNullReiCraftingTransferHandler implements TransferHandler {
    @Override
    public double getPriority() {
        return 10.0D;
    }

    @Override
    public Result handle(Context context) {
        if (!DeepNullConfig.enableJeiCraftingTransfer() || !(context.getDisplay() instanceof CraftingDisplay display)) {
            return Result.createNotApplicable();
        }

        AbstractContainerMenu menu = context.getMenu();
        Player player = context.getMinecraft().player;
        DeepNullCraftingTransferSupport.CraftingContext craftingContext = DeepNullCraftingTransferSupport.resolveContext(menu);
        Optional<Identifier> recipeId = display.getDisplayLocation();
        if (player == null || craftingContext == null || recipeId.isEmpty() || !carriesDeepNull(player)) {
            return Result.createNotApplicable();
        }

        List<EntryIngredient> inputs = display.getOrganisedInputEntries(craftingContext.gridWidth(), craftingContext.gridHeight());
        List<@Nullable Predicate<ItemStack>> slots = new ArrayList<>(inputs.size());
        for (EntryIngredient input : inputs) {
            slots.add(toPredicate(input));
        }
        if (!DeepNullCraftingTransferSupport.canFillLayout(menu, player, slots)) {
            return Result.createNotApplicable();
        }

        if (context.isActuallyCrafting()) {
            ClientDeepNullJeiSession.markTransfer(menu);
            PacketDistributor.sendToServer(new DeepNullPayloads.CraftingTransferPayload(recipeId.get(), context.isStackedCrafting()));
        }
        return Result.createSuccessful().blocksFurtherHandling();
    }

    static boolean carriesDeepNull(Player player) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < 36; slot++) {
            if (inventory.getItem(slot).getItem() instanceof DeepNullItem) {
                return true;
            }
        }
        return inventory.getItem(40).getItem() instanceof DeepNullItem;
    }

    static @Nullable Predicate<ItemStack> toPredicate(EntryIngredient input) {
        List<ItemStack> options = new ArrayList<>(input.size());
        for (EntryStack<?> entry : input) {
            if (entry.getType() == VanillaEntryTypes.ITEM) {
                ItemStack option = entry.castValue();
                if (!option.isEmpty()) {
                    options.add(option);
                }
            }
        }
        if (options.isEmpty()) {
            return null;
        }
        return candidate -> {
            for (ItemStack option : options) {
                if (ItemStack.isSameItem(option, candidate)) {
                    return true;
                }
            }
            return false;
        };
    }
}
