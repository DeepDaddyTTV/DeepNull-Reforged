package dev.deepdaddyttv.deepnullreforged.entity;

import dev.deepdaddyttv.deepnullreforged.capability.DeepNullFluidHandler;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.registry.ModEntityTypes;
import dev.deepdaddyttv.deepnullreforged.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.FluidUtil;

/**
 * A thrown bucket of a DampNull's fluid. The balloon carries no fluid of its own: the bucket leaves the thrower's
 * DampNull only when the balloon lands and the fluid is really placed, so a miss costs nothing and nothing can be
 * placed twice.
 */
public class DampNullBalloon extends ThrowableItemProjectile {
    private static final String INVENTORY_SLOT_TAG = "InventorySlot";
    private static final String TANK_TAG = "Tank";
    private static final String FLUID_TAG = "Fluid";
    /** The override in the Balloon Upgrade's item model that shows only the balloon. */
    private static final int WATER_BALLOON_MODEL = 1;

    private int inventorySlot = -1;
    private int tank = -1;
    private FluidStack fluid = FluidStack.EMPTY;

    public DampNullBalloon(EntityType<? extends DampNullBalloon> type, Level level) {
        super(type, level);
    }

    public DampNullBalloon(Level level, LivingEntity owner, int inventorySlot, int tank, FluidStack fluid) {
        super(ModEntityTypes.DAMP_NULL_BALLOON.get(), owner, level);
        setItem(balloonStack());
        this.inventorySlot = inventorySlot;
        this.tank = tank;
        this.fluid = fluid.copyWithAmount(FluidType.BUCKET_VOLUME);
    }

    /** What flies through the air: only the balloon from the upgrade's icon, without the card round it. */
    private static ItemStack balloonStack() {
        ItemStack stack = new ItemStack(ModItems.BALLOON_UPGRADE.get());
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(WATER_BALLOON_MODEL));
        return stack;
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.BALLOON_UPGRADE.get();
    }

    @Override
    public void tick() {
        Vec3 from = position();
        super.tick();
        if (!level().isClientSide && !isRemoved()) {
            burstOnOtherFluid(from);
        }
    }

    /** Projectiles fly through fluids. A water balloon thrown at a lava lake should burst on it, not sink. */
    private void burstOnOtherFluid(Vec3 from) {
        BlockHitResult surface = level().clip(new ClipContext(from, position(), ClipContext.Block.COLLIDER, ClipContext.Fluid.SOURCE_ONLY, this));
        if (surface.getType() != HitResult.Type.BLOCK) {
            return;
        }
        FluidState state = level().getFluidState(surface.getBlockPos());
        if (state.isEmpty() || fluid.isEmpty() || state.getType().isSame(fluid.getFluid())) {
            return;
        }
        if (!EventHooks.onProjectileImpact(this, surface)) {
            hitTargetOrDeflectSelf(surface);
        }
    }

    @Override
    protected void onHit(HitResult hitResult) {
        super.onHit(hitResult);
        if (level() instanceof ServerLevel serverLevel) {
            if (hitResult instanceof BlockHitResult blockHit && getOwner() instanceof ServerPlayer player && player.level() == serverLevel) {
                splash(serverLevel, player, blockHit);
            }
            serverLevel.broadcastEntityEvent(this, (byte) 3);
            discard();
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id != 3) {
            super.handleEntityEvent(id);
            return;
        }
        ItemStack item = getItem();
        if (!item.isEmpty()) {
            ItemParticleOption particle = new ItemParticleOption(ParticleTypes.ITEM, item);
            for (int i = 0; i < 8; i++) {
                level().addParticle(particle, getX(), getY(), getZ(), 0.0D, 0.0D, 0.0D);
            }
        }
    }

    /** Places one bucket where a vanilla bucket would have put it. Returns whether the DampNull paid for it. */
    private boolean splash(ServerLevel level, ServerPlayer player, BlockHitResult hit) {
        if (fluid.isEmpty()) {
            return false;
        }
        BlockPos hitPos = hit.getBlockPos();
        Direction side = hit.getDirection();
        BlockPos target = DeepNullItem.bucketTarget(level, player, hitPos, side, fluid.getFluid());
        FluidState existing = level.getFluidState(target);
        if (existing.isSource() && existing.getType().isSame(fluid.getFluid())) {
            return false;
        }

        ItemStack dampNull = findDampNull(player, inventorySlot);
        for (int slot = 0; dampNull == null && slot < player.getInventory().getContainerSize(); slot++) {
            dampNull = findDampNull(player, slot);
        }
        if (dampNull == null
                || !level.mayInteract(player, hitPos)
                || !level.mayInteract(player, target)
                || !player.mayUseItemAt(target, side, dampNull)
                || EventHooks.onBlockPlace(player, BlockSnapshot.create(level.dimension(), level, target), side)) {
            return false;
        }

        // Read the stack again: the place event runs other mods' code, which may have touched the inventory.
        DeepNullInventory inventory = inventoryOf(level, dampNull);
        int sourceTank = inventory == null ? -1 : findTank(inventory);
        if (sourceTank < 0) {
            return false;
        }
        DeepNullFluidHandler source = new DeepNullFluidHandler(inventory, dampNull, sourceTank);
        if (!FluidUtil.tryPlaceFluid(player, level, InteractionHand.MAIN_HAND, target, source, fluid.copy())) {
            return false;
        }
        // An open Null screen works on its own copy; refresh it before it can handle another click.
        player.containerMenu.broadcastChanges();
        return true;
    }

    private @org.jetbrains.annotations.Nullable ItemStack findDampNull(ServerPlayer player, int slot) {
        if (slot < 0 || slot >= player.getInventory().getContainerSize()) {
            return null;
        }
        ItemStack stack = player.getInventory().getItem(slot);
        DeepNullInventory inventory = inventoryOf(player.level(), stack);
        return inventory != null && findTank(inventory) >= 0 ? stack : null;
    }

    private static @org.jetbrains.annotations.Nullable DeepNullInventory inventoryOf(Level level, ItemStack stack) {
        if (!(stack.getItem() instanceof DampNullItem dampNullItem)) {
            return null;
        }
        DeepNullInventory inventory = new DeepNullInventory(dampNullItem.tier(), stack, level.registryAccess(), null);
        return inventory.canThrowBalloons() ? inventory : null;
    }

    private int findTank(DeepNullInventory inventory) {
        if (holdsBucket(inventory, tank)) {
            return tank;
        }
        for (int candidate = 0; candidate < inventory.getFluidSlotCount(); candidate++) {
            if (holdsBucket(inventory, candidate)) {
                return candidate;
            }
        }
        return -1;
    }

    private boolean holdsBucket(DeepNullInventory inventory, int candidate) {
        if (candidate < 0 || candidate >= inventory.getFluidSlotCount()) {
            return false;
        }
        FluidStack stored = inventory.getFluidInSlot(candidate);
        return stored.getAmount() >= FluidType.BUCKET_VOLUME && FluidStack.isSameFluidSameComponents(stored, fluid);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag output) {
        super.addAdditionalSaveData(output);
        output.putInt(INVENTORY_SLOT_TAG, inventorySlot);
        output.putInt(TANK_TAG, tank);
        output.put(FLUID_TAG, fluid.saveOptional(registryAccess()));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag input) {
        super.readAdditionalSaveData(input);
        inventorySlot = input.contains(INVENTORY_SLOT_TAG) ? input.getInt(INVENTORY_SLOT_TAG) : -1;
        tank = input.contains(TANK_TAG) ? input.getInt(TANK_TAG) : -1;
        fluid = FluidStack.parseOptional(registryAccess(), input.getCompound(FLUID_TAG));
    }
}
