package dev.deepdaddyttv.deepnullreforged;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullData;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullItemHandler;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullUpgradeItem;
import dev.deepdaddyttv.deepnullreforged.player.DeepNullPlayerState;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import dev.deepdaddyttv.deepnullreforged.capability.DampNullFluidHandler;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.item.Items;
import dev.deepdaddyttv.deepnullreforged.platform.fluids.FluidStack;
import dev.deepdaddyttv.deepnullreforged.platform.fluids.IFluidHandler;
import dev.deepdaddyttv.deepnullreforged.registry.ModContent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.ChatFormatting;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResultHolder;

public final class DeepNullEvents {
    private DeepNullEvents() {
    }

    public static void register() {
        ServerPlayerEvents.COPY_FROM.register((original, clone, alive) -> DeepNullPlayerState.copyForClone(original, clone));
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (hand != InteractionHand.MAIN_HAND || world.isClientSide) return InteractionResultHolder.pass(ItemStack.EMPTY);
            return onInstallUpgrade(player)
                    ? InteractionResultHolder.success(player.getItemInHand(hand))
                    : InteractionResultHolder.pass(ItemStack.EMPTY);
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) onPlayerTick(player);
        });
    }

    /** Returns true when the item entity was fully absorbed and vanilla pickup must not run. */
    public static boolean onPickup(Player player, ItemEntity entity) {
        if (player.level.isClientSide || !DeepNullConfig.isAutoPickupEnabled()
                || !DeepNullPlayerState.isGlobalAutoPickupEnabled(player)) return false;
        ItemStack incoming = entity.getItem();
        if (incoming.isEmpty()) return false;

        ItemStack remainder = incoming;
        for (int slot = 0; slot < player.inventory.getContainerSize() && !remainder.isEmpty(); slot++) {
            ItemStack carried = player.inventory.getItem(slot);
            if (!(carried.getItem() instanceof DeepNullItem)) continue;
            if (!DeepNullData.isAutoPickupEnabled(carried)) continue;
            DeepNullItemHandler handler = ((DeepNullItem) carried.getItem()).createHandler(carried);
            remainder = applyAutoSmelting(player, carried, handler, remainder);
            remainder = applyCompression(player, carried, handler, remainder, 3, "advanced_compression_upgrade");
            remainder = applyCompression(player, carried, handler, remainder, 2, "basic_compression_upgrade");
            if (handler.containsMatching(remainder)) {
                remainder = handler.insertMatching(remainder, false);
                // A full matching Null swallows the overflow instead of leaving it on the ground.
                if (!remainder.isEmpty() && DeepNullConfig.voidFullItemsOnPickup()) remainder = ItemStack.EMPTY;
            }
        }

        if (remainder.isEmpty()) {
            entity.remove();
            return true;
        }
        if (remainder.getCount() != incoming.getCount()) entity.setItem(remainder);
        return false;
    }

    private static ItemStack applyAutoSmelting(Player player, ItemStack carried, DeepNullItemHandler handler, ItemStack incoming) {
        if (incoming.isEmpty() || !DeepNullConfig.isAutoSmeltingEnabled()
                || !DeepNullData.hasUpgrade(carried, "auto_smelting_upgrade")
                || !DeepNullData.isAutoSmeltingEnabled(carried)) return incoming;
        SimpleContainer input = new SimpleContainer(incoming.copy());
        java.util.Optional<SmeltingRecipe> recipe = player.level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, player.level);
        if (!recipe.isPresent()) return incoming;
        ItemStack output = recipe.get().getResultItem().copy();
        if (output.isEmpty() || !handler.containsMatching(output)) return incoming;
        long total = (long) output.getCount() * incoming.getCount();
        output.setCount((int) Math.min(Integer.MAX_VALUE, total));
        ItemStack remainder = handler.insertMatching(output, false);
        int inserted = output.getCount() - remainder.getCount();
        int consumed = inserted / Math.max(1, recipe.get().getResultItem().getCount());
        ItemStack inputRemainder = incoming.copy();
        inputRemainder.shrink(Math.min(consumed, incoming.getCount()));
        return inputRemainder;
    }

    private static ItemStack applyCompression(Player player, ItemStack carried, DeepNullItemHandler handler,
                                       ItemStack incoming, int size, String upgrade) {
        int ingredients = size * size;
        if (incoming.isEmpty() || incoming.getCount() < ingredients || !DeepNullConfig.isCompressionEnabled()
                || !DeepNullData.hasUpgrade(carried, upgrade)) return incoming;
        CraftingContainer crafting = new CraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override
            public boolean stillValid(Player player) { return false; }
        }, size, size);
        for (int slot = 0; slot < ingredients; slot++) {
            ItemStack one = incoming.copy();
            one.setCount(1);
            crafting.setItem(slot, one);
        }
        java.util.Optional<CraftingRecipe> recipe = player.level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, crafting, player.level);
        if (!recipe.isPresent()) return incoming;
        ItemStack singleResult = recipe.get().assemble(crafting);
        if (singleResult.isEmpty() || !handler.containsMatching(singleResult)) return incoming;
        int groups = incoming.getCount() / ingredients;
        long wanted = (long) groups * singleResult.getCount();
        ItemStack output = singleResult.copy();
        output.setCount((int) Math.min(Integer.MAX_VALUE, wanted));
        ItemStack outputRemainder = handler.insertMatching(output, false);
        int inserted = output.getCount() - outputRemainder.getCount();
        int completedGroups = inserted / Math.max(1, singleResult.getCount());
        ItemStack result = incoming.copy();
        result.shrink(completedGroups * ingredients);
        return result;
    }

    /** Off-hand upgrade install and Synchronizer use. Returns true when the click was consumed. */
    public static boolean onInstallUpgrade(Player player) {
        ItemStack nullStack = player.getMainHandItem();
        ItemStack upgradeStack = player.getOffhandItem();
        if (!(nullStack.getItem() instanceof DeepNullItem || nullStack.getItem() instanceof DampNullItem)) return false;
        if (upgradeStack.getItem() == ModContent.SYNCHRONIZER.get()) {
            synchronize(nullStack, upgradeStack, player);
            return true;
        }
        if (!(upgradeStack.getItem() instanceof DeepNullUpgradeItem)) return false;

        String id = ((DeepNullUpgradeItem) upgradeStack.getItem()).getUpgradeId();
        if (DeepNullData.addUpgrade(nullStack, id)) {
            // Named from the upgrade id: the offhand stack may be empty once it is consumed.
            if (!player.abilities.instabuild) upgradeStack.shrink(1);
            player.displayClientMessage(new net.minecraft.network.chat.TranslatableComponent("upgrade." + id + ".installed")
                    .withStyle(ChatFormatting.GREEN), false);
            return true;
        }
        return false;
    }

    private static void synchronize(ItemStack nullStack, ItemStack synchronizer, Player player) {
        CompoundTag synchronizerTag = synchronizer.getOrCreateTag();
        if (!synchronizerTag.contains("StoredConfig", dev.deepdaddyttv.deepnullreforged.platform.Constants.NBT.TAG_COMPOUND)) {
            CompoundTag source = nullStack.getOrCreateTag();
            CompoundTag config = new CompoundTag();
            copyConfigKey(source, config, "DeepNullUpgrades");
            copyConfigKey(source, config, "SelectedSlot");
            copyConfigKey(source, config, "AutoPickup");
            copyConfigKey(source, config, "AutoPickupInitialized");
            copyConfigKey(source, config, "Style");
            copyConfigKey(source, config, "FrameColor");
            copyConfigKey(source, config, "GlassColor");
            synchronizerTag.put("StoredConfig", config);
            player.displayClientMessage(new TextComponent("Null configuration saved").withStyle(ChatFormatting.AQUA), false);
        } else {
            CompoundTag target = nullStack.getOrCreateTag();
            CompoundTag config = synchronizerTag.getCompound("StoredConfig");
            for (String key : config.getAllKeys()) target.put(key, config.get(key).copy());
            player.displayClientMessage(new TextComponent("Null configuration restored").withStyle(ChatFormatting.AQUA), false);
        }
    }

    private static void copyConfigKey(CompoundTag source, CompoundTag destination, String key) {
        if (source.contains(key)) destination.put(key, source.get(key).copy());
    }

    static void onPlayerTick(Player player) {
        if (player.level.isClientSide || player.tickCount % 20 != 0) return;
        runDampNullGenerators(player);
        if (!DeepNullConfig.isAutoFeedingEnabled() || !player.canEat(false)) return;

        for (int slot = 0; slot < player.inventory.getContainerSize(); slot++) {
            ItemStack carried = player.inventory.getItem(slot);
            if (!(carried.getItem() instanceof DeepNullItem) || !DeepNullData.hasUpgrade(carried, "auto_feeding_upgrade")
                    || !DeepNullData.isAutoFeedingEnabled(carried)) continue;
            DeepNullItemHandler handler = ((DeepNullItem) carried.getItem()).createHandler(carried);
            for (int storedSlot = 0; storedSlot < handler.getSlots(); storedSlot++) {
                ItemStack food = handler.getStackInSlot(storedSlot);
                if (!food.isEmpty() && food.isEdible()) {
                    ItemStack serving = food.copy();
                    serving.setCount(1);
                    player.eat(player.level, serving);
                    handler.extractItemIgnoreExtractionMode(storedSlot, 1, false);
                    return;
                }
            }
        }
    }

    private static void runDampNullGenerators(Player player) {
        for (int slot = 0; slot < player.inventory.getContainerSize(); slot++) {
            ItemStack dampStack = player.inventory.getItem(slot);
            if (!(dampStack.getItem() instanceof DampNullItem)) continue;
            DampNullItem dampItem = (DampNullItem) dampStack.getItem();
            DampNullFluidHandler fluids = dampItem.createHandler(dampStack);
            if (!hasFluid(fluids, Fluids.WATER) || !hasFluid(fluids, Fluids.LAVA)) continue;

            if (DeepNullConfig.isStoneGeneratorEnabled() && DeepNullData.hasUpgrade(dampStack, "stone_generator_upgrade")) {
                routeGenerated(player, new ItemStack(Items.COBBLESTONE, dampItem.getTier().stoneRate()));
            }
            if (player.tickCount % 100 == 0 && DeepNullConfig.isObsidianGeneratorEnabled()
                    && DeepNullData.hasUpgrade(dampStack, "obsidian_generator_upgrade")) {
                ItemStack obsidian = new ItemStack(Items.OBSIDIAN);
                if (canRouteGenerated(player, obsidian)) {
                    fluids.drain(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE);
                    fluids.drain(new FluidStack(Fluids.LAVA, 1000), IFluidHandler.FluidAction.EXECUTE);
                    routeGenerated(player, obsidian);
                }
            }
        }
    }

    private static boolean hasFluid(DampNullFluidHandler handler, net.minecraft.world.level.material.Fluid fluid) {
        return handler.drain(new FluidStack(fluid, 1000), IFluidHandler.FluidAction.SIMULATE).getAmount() >= 1000;
    }

    private static boolean canRouteGenerated(Player player, ItemStack output) {
        for (int slot = 0; slot < player.inventory.getContainerSize(); slot++) {
            ItemStack carried = player.inventory.getItem(slot);
            if (carried.getItem() instanceof DeepNullItem) {
                DeepNullItemHandler handler = ((DeepNullItem) carried.getItem()).createHandler(carried);
                if (handler.containsMatching(output) && handler.canAcceptMatching(output)) return true;
            }
        }
        return false;
    }

    private static void routeGenerated(Player player, ItemStack output) {
        for (int slot = 0; slot < player.inventory.getContainerSize() && !output.isEmpty(); slot++) {
            ItemStack carried = player.inventory.getItem(slot);
            if (carried.getItem() instanceof DeepNullItem) {
                DeepNullItemHandler handler = ((DeepNullItem) carried.getItem()).createHandler(carried);
                if (handler.containsMatching(output)) output = handler.insertMatching(output, false);
            }
        }
    }
}
