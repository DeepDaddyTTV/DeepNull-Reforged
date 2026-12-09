package dev.deepdaddyttv.deepnullreforged.item;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.capability.DampNullFluidHandler;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullData;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUseContext;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.ActionResult;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Direction;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.World;
import net.minecraft.block.Blocks;
import net.minecraft.fluid.FluidState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidActionResult;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;

import javax.annotation.Nonnull;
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
        return (DampNullFluidHandler) stack.getCapability(CapabilityFluidHandler.FLUID_HANDLER_ITEM_CAPABILITY)
                .orElseThrow(() -> new IllegalStateException("DampNull fluid capability missing"));
    }

    @Override
    public ICapabilityProvider initCapabilities(final ItemStack stack, @Nullable CompoundNBT nbt) {
        final LazyOptional<DampNullFluidHandler> handler = LazyOptional.of(() -> new DampNullFluidHandler(stack, tier));
        final LazyOptional<Object> gasHandler = LazyOptional.of(() -> dev.deepdaddyttv.deepnullreforged.integration.mekanism.MekanismSupport
                .createGasHandler(() -> stack, () -> { }));
        return new ICapabilityProvider() {
            @Nonnull
            @Override
            public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> capability, @Nullable Direction side) {
                if (capability == CapabilityFluidHandler.FLUID_HANDLER_ITEM_CAPABILITY
                        || capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) return handler.cast();
                if (dev.deepdaddyttv.deepnullreforged.integration.mekanism.MekanismSupport.isGasCapability(capability)) return gasHandler.cast();
                return LazyOptional.empty();
            }
        };
    }

    @Override
    public ActionResultType useOn(ItemUseContext context) {
        PlayerEntity player = context.getPlayer();
        if (player == null) return ActionResultType.PASS;
        // Shift+right-click moves fluids between the DampNull and the block's tanks, following the transfer modes (main line).
        if (player.isShiftKeyDown()) return dev.deepdaddyttv.deepnullreforged.inventory.NullTransfers.tryShiftTransfer(context);
        IFluidHandler external = FluidUtil.getFluidHandler(context.getLevel(), context.getClickedPos(),
                context.getClickedFace()).orElse(null);
        if (external == null) return useStoredFluid(context, player);
        if (context.getLevel().isClientSide) return ActionResultType.SUCCESS;
        // Generic bucket interaction discards the filled copy for creative players.
        // Persistent storage must transfer against the live held stack on the server.
        DampNullFluidHandler storage = createHandler(context.getItemInHand());
        if (!FluidUtil.tryFluidTransfer(storage, external, Integer.MAX_VALUE, true).isEmpty()
                || !FluidUtil.tryFluidTransfer(external, storage, Integer.MAX_VALUE, true).isEmpty())
            return ActionResultType.CONSUME;
        return ActionResultType.PASS;
    }

    /**
     * Right-click on a block that has no fluid storage (main line): an aimed fluid source is left to {@link #use} for
     * pickup, otherwise the selected tank places like a bucket: into a waterloggable clicked block, else on its face.
     */
    private ActionResultType useStoredFluid(ItemUseContext context, PlayerEntity player) {
        World world = context.getLevel();
        ItemStack stack = context.getItemInHand();
        BlockRayTraceResult sourceHit = getPlayerPOVHitResult(world, player, RayTraceContext.FluidMode.SOURCE_ONLY);
        if (sourceHit.getType() == net.minecraft.util.math.RayTraceResult.Type.BLOCK && world.getFluidState(sourceHit.getBlockPos()).isSource()) {
            return ActionResultType.PASS;
        }
        if (world.getFluidState(context.getClickedPos()).isSource()) return ActionResultType.PASS;
        DampNullFluidHandler handler = createHandler(stack);
        boolean sponge = DeepNullConfig.isSpongeUpgradeEnabled()
                && dev.deepdaddyttv.deepnullreforged.inventory.DeepNullData.hasUpgrade(stack, "sponge_upgrade");
        // The tank selected in the screen places first (main line), else the first tank with fluid.
        FluidStack selected = handler.drainTank(stack.getOrCreateTag().getInt(DeepNullItem.SELECTED_SLOT_TAG), 1000,
                IFluidHandler.FluidAction.SIMULATE);
        if (selected.isEmpty()) selected = handler.drain(1000, IFluidHandler.FluidAction.SIMULATE);
        if (world.isClientSide) return sponge || !selected.isEmpty() ? ActionResultType.SUCCESS : ActionResultType.PASS;
        if (sponge && absorbSources(world, context.getClickedPos(), handler) > 0) return ActionResultType.CONSUME;
        if (selected.isEmpty()) return ActionResultType.PASS;
        net.minecraft.util.math.BlockPos clicked = context.getClickedPos();
        // Place like a vanilla bucket: into the clicked block only when it can hold the fluid (a waterloggable
        // block), otherwise on the clicked face. Trying the clicked block first replaced any block that counts as
        // replaceable, such as tall grass, snow layers or modded fluid blocks, instead of placing next to it.
        net.minecraft.block.BlockState clickedState = world.getBlockState(clicked);
        boolean fillsClickedBlock = clickedState.getBlock() instanceof net.minecraft.block.ILiquidContainer
                && ((net.minecraft.block.ILiquidContainer) clickedState.getBlock()).canPlaceLiquid(world, clicked, clickedState, selected.getFluid());
        net.minecraft.util.math.BlockPos target = fillsClickedBlock ? clicked : clicked.relative(context.getClickedFace());
        if (FluidUtil.tryPlaceFluid(player, world, context.getHand(), target, handler, selected)) {
            return ActionResultType.CONSUME;
        }
        return ActionResultType.PASS;
    }

    @Override
    public ActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getItemInHand(hand);
        // Shift+right-click into the air opens the tank screen (main line).
        if (player.isShiftKeyDown()
                && getPlayerPOVHitResult(world, player, RayTraceContext.FluidMode.NONE).getType() != net.minecraft.util.math.RayTraceResult.Type.BLOCK) {
            if (!world.isClientSide && player instanceof net.minecraft.entity.player.ServerPlayerEntity) {
                dev.deepdaddyttv.deepnullreforged.menu.DampNullMenu.openHeld((net.minecraft.entity.player.ServerPlayerEntity) player, hand);
            }
            return ActionResult.sidedSuccess(stack, world.isClientSide);
        }
        BlockRayTraceResult hit = getPlayerPOVHitResult(world, player, RayTraceContext.FluidMode.SOURCE_ONLY);
        if (!world.isClientSide) {
            if (DeepNullConfig.isSpongeUpgradeEnabled()
                    && dev.deepdaddyttv.deepnullreforged.inventory.DeepNullData.hasUpgrade(stack, "sponge_upgrade")) {
                int absorbed = absorbSources(world, hit.getBlockPos(), createHandler(stack));
                if (absorbed > 0) return ActionResult.success(stack);
            }
            // Source blocks go straight into the held DampNull, checked before the block changes, so a source is
            // never removed unless its fluid is stored (Create's honey and chocolate were lost on Forge's path).
            PickupResult source = pickUpSource(world, hit.getBlockPos(), createHandler(stack), player);
            if (source == PickupResult.STORED) return ActionResult.success(stack);
            // Aiming at a fluid source the tanks refuse does nothing (main line): never place the selected fluid instead.
            if (source == PickupResult.REFUSED) return ActionResult.fail(stack);
            FluidActionResult pickedUp = FluidUtil.tryPickUpFluid(stack, player, world, hit.getBlockPos(), hit.getDirection());
            if (pickedUp.isSuccess()) {
                player.setItemInHand(hand, pickedUp.getResult());
                return ActionResult.success(pickedUp.getResult());
            }
            if (hit.getType() == net.minecraft.util.math.RayTraceResult.Type.BLOCK && world.getFluidState(hit.getBlockPos()).isSource()) {
                return ActionResult.fail(stack);
            }

            // Placing happens on the clicked block in useOn (main line), never along this ray.
        }
        return ActionResult.sidedSuccess(stack, world.isClientSide);
    }

    public enum PickupResult { NOT_A_SOURCE, REFUSED, STORED }

    /**
     * Picks up a fluid source block (anything with bucket pickup, waterlogged blocks included) into the tanks. The
     * tanks must take the full bucket before the block changes; if the pickup hands back something the tanks then
     * refuse, the block is put back. Blocks without bucket pickup are left to Forge's generic path.
     */
    public static PickupResult pickUpSource(World world, net.minecraft.util.math.BlockPos pos, DampNullFluidHandler handler,
                                            @Nullable PlayerEntity player) {
        net.minecraft.block.BlockState state = world.getBlockState(pos);
        FluidState fluidState = world.getFluidState(pos);
        if (fluidState.isEmpty() || !fluidState.isSource() || !(state.getBlock() instanceof net.minecraft.block.IBucketPickupHandler)) {
            return PickupResult.NOT_A_SOURCE;
        }
        FluidStack expected = new FluidStack(fluidState.getType(), net.minecraftforge.fluids.FluidAttributes.BUCKET_VOLUME);
        if (handler.fill(expected, IFluidHandler.FluidAction.SIMULATE) < expected.getAmount()) return PickupResult.REFUSED;
        net.minecraft.fluid.Fluid taken = ((net.minecraft.block.IBucketPickupHandler) state.getBlock()).takeLiquid(world, pos, state);
        if (taken == net.minecraft.fluid.Fluids.EMPTY) return PickupResult.REFUSED;
        // Some mods hand back the flowing variant of the source they removed: store the source that was there.
        FluidStack stored = taken.isSame(fluidState.getType()) ? expected : new FluidStack(taken, expected.getAmount());
        if (handler.fill(stored, IFluidHandler.FluidAction.SIMULATE) < stored.getAmount()) {
            world.setBlock(pos, state, 11);
            return PickupResult.REFUSED;
        }
        handler.fill(stored, IFluidHandler.FluidAction.EXECUTE);
        if (player != null) {
            net.minecraft.util.SoundEvent sound = stored.getFluid().getAttributes().getFillSound(stored);
            if (sound != null) world.playSound(null, pos, sound, net.minecraft.util.SoundCategory.BLOCKS, 1.0F, 1.0F);
        }
        return PickupResult.STORED;
    }

    private int absorbSources(World world, net.minecraft.util.math.BlockPos origin, DampNullFluidHandler handler) {
        Queue<net.minecraft.util.math.BlockPos> queue = new ArrayDeque<net.minecraft.util.math.BlockPos>();
        Set<Long> visited = new HashSet<Long>();
        queue.add(origin);
        int absorbed = 0;
        while (!queue.isEmpty() && absorbed < tier.spongeLimit()) {
            net.minecraft.util.math.BlockPos pos = queue.remove();
            if (!visited.add(pos.asLong()) || pos.distManhattan(origin) > 8) continue;
            FluidState state = world.getFluidState(pos);
            if (!state.isEmpty() && state.isSource()) {
                FluidStack fluid = new FluidStack(state.getType(), 1000);
                boolean fits = handler.fill(fluid, net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE) == 1000;
                // A full matching tank still clears the source when voiding is enabled.
                boolean voidable = !fits && DeepNullConfig.voidFullFluidsOnSponge() && handler.containsFluid(fluid);
                if (fits || voidable) {
                    net.minecraft.block.BlockState blockState = world.getBlockState(pos);
                    boolean removed = true;
                    if (blockState.getBlock() instanceof net.minecraft.block.IBucketPickupHandler) {
                        // Bucket pickup drains waterlogged blocks instead of deleting them.
                        removed = ((net.minecraft.block.IBucketPickupHandler) blockState.getBlock()).takeLiquid(world, pos, blockState)
                                != net.minecraft.fluid.Fluids.EMPTY;
                    } else {
                        world.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                    }
                    if (removed) {
                        if (fits) handler.fill(fluid, net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                        absorbed++;
                    }
                }
            }
            for (Direction direction : Direction.values()) queue.add(pos.relative(direction));
        }
        return absorbed;
    }

    @Override
    public net.minecraft.item.Rarity getRarity(ItemStack stack) { return tier.rarity(); }

    @Override
    public boolean isFoil(ItemStack stack) { return tier.creative(); }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable World world, List<ITextComponent> tooltip, ITooltipFlag flag) {
        // Main-line tooltip: tank count, per-tank capacity, current fluid and generator/sponge upgrades.
        tooltip.add(new TranslationTextComponent("dn.number_of_tanks.desc")
                .append(new StringTextComponent(": " + tier.tanks()).withStyle(TextFormatting.GRAY)));
        String capacity = tier.creative() ? new TranslationTextComponent("dn.infinite.desc").getString() : Integer.toString(tier.fluidCapacity() / 1000);
        tooltip.add(new StringTextComponent(capacity + " ").append(new TranslationTextComponent("dn.buckets_per_tank.desc")).withStyle(TextFormatting.GRAY));
        DampNullFluidHandler handler = createHandler(stack);
        for (int tank = 0; tank < handler.getTanks(); tank++) {
            FluidStack fluid = handler.getFluidInTank(tank);
            if (!fluid.isEmpty()) {
                tooltip.add(new TranslationTextComponent("dn.fluid.desc").append(": ").append(fluid.getDisplayName()).withStyle(TextFormatting.GRAY));
                break;
            }
        }
        for (int tank = 0; tank < handler.getTanks(); tank++) {
            String gas = handler.gasIn(tank);
            if (gas != null) {
                tooltip.add(new TranslationTextComponent("dn.chemical.desc").append(": ")
                        .append(dev.deepdaddyttv.deepnullreforged.integration.mekanism.MekanismSupport.gasName(gas)).withStyle(TextFormatting.GRAY));
                break;
            }
        }
        for (String id : new String[]{"stone_generator_upgrade", "obsidian_generator_upgrade", "sponge_upgrade", "gas_upgrade"}) {
            if (DeepNullData.hasUpgrade(stack, id)) {
                tooltip.add(new TranslationTextComponent("item.deepnullreforged." + id).withStyle(TextFormatting.GRAY));
            }
        }
    }
}
