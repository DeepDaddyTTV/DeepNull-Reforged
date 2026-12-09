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
        if (external == null) return ActionResultType.PASS;
        if (context.getLevel().isClientSide) return ActionResultType.SUCCESS;
        // Generic bucket interaction discards the filled copy for creative players.
        // Persistent storage must transfer against the live held stack on the server.
        DampNullFluidHandler storage = createHandler(context.getItemInHand());
        if (!FluidUtil.tryFluidTransfer(storage, external, Integer.MAX_VALUE, true).isEmpty()
                || !FluidUtil.tryFluidTransfer(external, storage, Integer.MAX_VALUE, true).isEmpty())
            return ActionResultType.CONSUME;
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
            FluidActionResult pickedUp = FluidUtil.tryPickUpFluid(stack, player, world, hit.getBlockPos(), hit.getDirection());
            if (pickedUp.isSuccess()) {
                player.setItemInHand(hand, pickedUp.getResult());
                return ActionResult.success(pickedUp.getResult());
            }

            DampNullFluidHandler handler = createHandler(stack);
            // The tank selected in the screen places first (main line), else the first tank with fluid.
            FluidStack selected = handler.drainTank(stack.getOrCreateTag().getInt(DeepNullItem.SELECTED_SLOT_TAG), 1000,
                    net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE);
            if (selected.isEmpty()) selected = handler.drain(1000, net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE);
            if (!selected.isEmpty() && FluidUtil.tryPlaceFluid(player, world, hand, hit.getBlockPos().relative(hit.getDirection()), handler, selected)) {
                return ActionResult.success(stack);
            }
        }
        return ActionResult.sidedSuccess(stack, world.isClientSide);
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
                    if (fits) handler.fill(fluid, net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                    world.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                    absorbed++;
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
