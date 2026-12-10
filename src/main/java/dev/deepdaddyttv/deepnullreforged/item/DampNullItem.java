package dev.deepdaddyttv.deepnullreforged.item;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.capability.DampNullFluidHandler;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullData;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.InteractionResult;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.ClipContext;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FluidState;
import dev.deepdaddyttv.deepnullreforged.platform.fluids.FluidActionResult;
import dev.deepdaddyttv.deepnullreforged.platform.fluids.FluidStack;
import dev.deepdaddyttv.deepnullreforged.platform.fluids.FluidUtil;
import dev.deepdaddyttv.deepnullreforged.platform.fluids.IFluidHandler;

import javax.annotation.Nullable;
import java.util.List;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;

public class DampNullItem extends Item {
    private final DeepNullTier tier;

    public DampNullItem(DeepNullTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public DeepNullTier getTier() { return tier; }

    public DampNullFluidHandler createHandler(ItemStack stack) {
        return new DampNullFluidHandler(stack, tier);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        // Shift+right-click moves fluids between the DampNull and the block's tanks, following the transfer modes (main line).
        if (player.isShiftKeyDown()) return dev.deepdaddyttv.deepnullreforged.inventory.NullTransfers.tryShiftTransfer(context);
        IFluidHandler external = FluidUtil.getFluidHandler(context.getLevel(), context.getClickedPos(),
                context.getClickedFace());
        if (external == null) return useStoredFluid(context, player);
        if (context.getLevel().isClientSide) return InteractionResult.SUCCESS;
        // Generic bucket interaction discards the filled copy for creative players.
        // Persistent storage must transfer against the live held stack on the server.
        DampNullFluidHandler storage = createHandler(context.getItemInHand());
        if (!FluidUtil.tryFluidTransfer(storage, external, Integer.MAX_VALUE, true).isEmpty()
                || !FluidUtil.tryFluidTransfer(external, storage, Integer.MAX_VALUE, true).isEmpty())
            return InteractionResult.CONSUME;
        return InteractionResult.PASS;
    }

    /**
     * Right-click on a block that has no fluid storage (main line): an aimed fluid source is left to {@link #use} for
     * pickup, otherwise the selected tank places into the clicked block, or the block on the clicked face.
     */
    private InteractionResult useStoredFluid(UseOnContext context, Player player) {
        Level world = context.getLevel();
        ItemStack stack = context.getItemInHand();
        BlockHitResult sourceHit = getPlayerPOVHitResult(world, player, ClipContext.Fluid.SOURCE_ONLY);
        if (sourceHit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK && world.getFluidState(sourceHit.getBlockPos()).isSource()) {
            return InteractionResult.PASS;
        }
        if (world.getFluidState(context.getClickedPos()).isSource()) return InteractionResult.PASS;
        DampNullFluidHandler handler = createHandler(stack);
        boolean sponge = DeepNullConfig.isSpongeUpgradeEnabled()
                && dev.deepdaddyttv.deepnullreforged.inventory.DeepNullData.hasUpgrade(stack, "sponge_upgrade");
        // The tank selected in the screen places first (main line), else the first tank with fluid.
        FluidStack selected = handler.drainTank(stack.getOrCreateTag().getInt(DeepNullItem.SELECTED_SLOT_TAG), 1000,
                dev.deepdaddyttv.deepnullreforged.platform.fluids.IFluidHandler.FluidAction.SIMULATE);
        if (selected.isEmpty()) selected = handler.drain(1000, dev.deepdaddyttv.deepnullreforged.platform.fluids.IFluidHandler.FluidAction.SIMULATE);
        if (world.isClientSide) return sponge || !selected.isEmpty() ? InteractionResult.SUCCESS : InteractionResult.PASS;
        if (sponge && absorbSources(world, context.getClickedPos(), handler) > 0) return InteractionResult.CONSUME;
        if (selected.isEmpty()) return InteractionResult.PASS;
        // Place like a vanilla bucket: into the clicked block only when it can hold the fluid (a waterloggable block),
        // otherwise on the clicked face. Trying the clicked block first replaced any replaceable block (tall grass,
        // snow, modded fluid blocks) instead of placing next to it.
        BlockPos clicked = context.getClickedPos();
        net.minecraft.world.level.block.state.BlockState clickedState = world.getBlockState(clicked);
        boolean fillsClicked = clickedState.getBlock() instanceof net.minecraft.world.level.block.LiquidBlockContainer
                && ((net.minecraft.world.level.block.LiquidBlockContainer) clickedState.getBlock()).canPlaceLiquid(world, clicked, clickedState, selected.getFluid());
        BlockPos target = fillsClicked ? clicked : clicked.relative(context.getClickedFace());
        if (FluidUtil.tryPlaceFluid(player, world, context.getHand(), target, handler, selected)) {
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        // Shift+right-click into the air opens the tank screen (main line).
        if (player.isShiftKeyDown()
                && getPlayerPOVHitResult(world, player, ClipContext.Fluid.NONE).getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) {
            if (!world.isClientSide && player instanceof net.minecraft.server.level.ServerPlayer) {
                dev.deepdaddyttv.deepnullreforged.menu.DampNullMenu.openHeld((net.minecraft.server.level.ServerPlayer) player, hand);
            }
            return InteractionResultHolder.sidedSuccess(stack, world.isClientSide);
        }
        BlockHitResult hit = getPlayerPOVHitResult(world, player, ClipContext.Fluid.SOURCE_ONLY);
        if (!world.isClientSide) {
            if (DeepNullConfig.isSpongeUpgradeEnabled()
                    && dev.deepdaddyttv.deepnullreforged.inventory.DeepNullData.hasUpgrade(stack, "sponge_upgrade")) {
                int absorbed = absorbSources(world, hit.getBlockPos(), createHandler(stack));
                if (absorbed > 0) return InteractionResultHolder.success(stack);
            }
            FluidActionResult pickedUp = FluidUtil.tryPickUpFluid(stack, player, world, hit.getBlockPos(), hit.getDirection(), pickupHandler(createHandler(stack)));
            if (pickedUp.isSuccess()) {
                player.setItemInHand(hand, pickedUp.getResult());
                return InteractionResultHolder.success(pickedUp.getResult());
            }
            // Aiming at a fluid source the tanks refuse does nothing (main line): never place the selected fluid instead.
            if (hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK && world.getFluidState(hit.getBlockPos()).isSource()) {
                return InteractionResultHolder.fail(stack);
            }

            // Placing happens on the clicked block in useOn (main line), never along this ray.
        }
        return InteractionResultHolder.sidedSuccess(stack, world.isClientSide);
    }

    /** The DampNull's tanks as world pickups see them: a held fluid tops up its own tank or is voided when full. */
    public static dev.deepdaddyttv.deepnullreforged.platform.fluids.IFluidHandler pickupHandler(final DampNullFluidHandler tanks) {
        return new dev.deepdaddyttv.deepnullreforged.platform.fluids.IFluidHandler() {
            @Override public int getTanks() { return tanks.getTanks(); }
            @Override public FluidStack getFluidInTank(int tank) { return tanks.getFluidInTank(tank); }
            @Override public int getTankCapacity(int tank) { return tanks.getTankCapacity(tank); }
            @Override public boolean isFluidValid(int tank, FluidStack stack) { return tanks.isFluidValid(tank, stack); }
            @Override public int fill(FluidStack resource, FluidAction action) { return tanks.fillPickup(resource, action); }
            @Override public FluidStack drain(FluidStack resource, FluidAction action) { return tanks.drain(resource, action); }
            @Override public FluidStack drain(int maxDrain, FluidAction action) { return tanks.drain(maxDrain, action); }
        };
    }

    private int absorbSources(Level world, net.minecraft.core.BlockPos origin, DampNullFluidHandler handler) {
        Queue<net.minecraft.core.BlockPos> queue = new ArrayDeque<net.minecraft.core.BlockPos>();
        Set<Long> visited = new HashSet<Long>();
        queue.add(origin);
        int absorbed = 0;
        while (!queue.isEmpty() && absorbed < tier.spongeLimit()) {
            net.minecraft.core.BlockPos pos = queue.remove();
            if (!visited.add(pos.asLong()) || pos.distManhattan(origin) > 8) continue;
            FluidState state = world.getFluidState(pos);
            if (!state.isEmpty() && state.isSource()) {
                FluidStack fluid = new FluidStack(state.getType(), 1000);
                // A full matching tank still clears the source when voiding is enabled; it never starts a second tank.
                boolean fits = handler.fillPickup(fluid, dev.deepdaddyttv.deepnullreforged.platform.fluids.IFluidHandler.FluidAction.SIMULATE) == 1000;
                if (fits) {
                    net.minecraft.world.level.block.state.BlockState blockState = world.getBlockState(pos);
                    boolean removed = true;
                    if (blockState.getBlock() instanceof net.minecraft.world.level.block.BucketPickup) {
                        // Bucket pickup drains waterlogged blocks instead of deleting them.
                        removed = ((net.minecraft.world.level.block.BucketPickup) blockState.getBlock()).takeLiquid(world, pos, blockState)
                                != net.minecraft.world.level.material.Fluids.EMPTY;
                    } else {
                        world.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                    }
                    if (removed) {
                        handler.fillPickup(fluid, dev.deepdaddyttv.deepnullreforged.platform.fluids.IFluidHandler.FluidAction.EXECUTE);
                        absorbed++;
                    }
                }
            }
            for (Direction direction : Direction.values()) queue.add(pos.relative(direction));
        }
        return absorbed;
    }

    @Override
    public net.minecraft.world.item.Rarity getRarity(ItemStack stack) { return tier.rarity(); }

    @Override
    public boolean isFoil(ItemStack stack) { return tier.creative(); }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level world, List<Component> tooltip, TooltipFlag flag) {
        // Main-line tooltip: tank count, per-tank capacity, current fluid and generator/sponge upgrades.
        tooltip.add(new TranslatableComponent("dn.number_of_tanks.desc")
                .append(new TextComponent(": " + tier.tanks()).withStyle(ChatFormatting.GRAY)));
        String capacity = tier.creative() ? new TranslatableComponent("dn.infinite.desc").getString() : Integer.toString(tier.fluidCapacity() / 1000);
        tooltip.add(new TextComponent(capacity + " ").append(new TranslatableComponent("dn.buckets_per_tank.desc")).withStyle(ChatFormatting.GRAY));
        DampNullFluidHandler handler = createHandler(stack);
        for (int tank = 0; tank < handler.getTanks(); tank++) {
            FluidStack fluid = handler.getFluidInTank(tank);
            if (!fluid.isEmpty()) {
                tooltip.add(new TranslatableComponent("dn.fluid.desc").append(": ").append(fluid.getDisplayName()).withStyle(ChatFormatting.GRAY));
                break;
            }
        }
        for (String id : new String[]{"stone_generator_upgrade", "obsidian_generator_upgrade", "sponge_upgrade", "gas_upgrade"}) {
            if (DeepNullData.hasUpgrade(stack, id)) {
                tooltip.add(new TranslatableComponent("item.deepnullreforged." + id).withStyle(ChatFormatting.GRAY));
            }
        }
    }
}
