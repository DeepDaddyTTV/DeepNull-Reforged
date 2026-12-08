package dev.deepdaddyttv.deepnullreforged.platform.fluids;

import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** A fluid and an amount in millibuckets, saved in the same NBT layout as Forge's FluidStack. */
public class FluidStack {
    public static final FluidStack EMPTY = new FluidStack(Fluids.EMPTY, 0);

    private final Fluid fluid;
    private int amount;
    private CompoundTag tag;

    public FluidStack(Fluid fluid, int amount) {
        this.fluid = fluid == null ? Fluids.EMPTY : fluid;
        this.amount = amount;
    }

    public FluidStack(Fluid fluid, int amount, CompoundTag tag) {
        this(fluid, amount);
        if (tag != null) this.tag = tag.copy();
    }

    public FluidStack(FluidStack stack, int amount) {
        this(stack.getFluid(), amount, stack.tag);
    }

    public static FluidStack loadFluidStackFromNBT(CompoundTag nbt) {
        if (nbt == null || !nbt.contains("FluidName", 8)) return EMPTY;
        Fluid fluid = Registry.FLUID.get(new ResourceLocation(nbt.getString("FluidName")));
        if (fluid == Fluids.EMPTY) return EMPTY;
        FluidStack stack = new FluidStack(fluid, nbt.getInt("Amount"));
        if (nbt.contains("Tag", 10)) stack.tag = nbt.getCompound("Tag");
        return stack;
    }

    public CompoundTag writeToNBT(CompoundTag nbt) {
        nbt.putString("FluidName", Registry.FLUID.getKey(getFluid()).toString());
        nbt.putInt("Amount", amount);
        if (tag != null) nbt.put("Tag", tag);
        return nbt;
    }

    public void writeToPacket(FriendlyByteBuf buf) {
        buf.writeVarInt(Registry.FLUID.getId(getFluid()));
        buf.writeVarInt(getAmount());
        buf.writeNbt(tag);
    }

    public static FluidStack readFromPacket(FriendlyByteBuf buf) {
        Fluid fluid = Registry.FLUID.byId(buf.readVarInt());
        int amount = buf.readVarInt();
        CompoundTag tag = buf.readNbt();
        if (fluid == Fluids.EMPTY) return EMPTY;
        return new FluidStack(fluid, amount, tag);
    }

    public final Fluid getFluid() {
        return isEmpty() ? Fluids.EMPTY : fluid;
    }

    public final Fluid getRawFluid() {
        return fluid;
    }

    public boolean isEmpty() {
        return fluid == Fluids.EMPTY || amount <= 0;
    }

    public int getAmount() {
        return isEmpty() ? 0 : amount;
    }

    public void setAmount(int amount) {
        if (this == EMPTY) throw new IllegalStateException("Can't modify the empty stack.");
        this.amount = amount;
    }

    public void grow(int amount) {
        setAmount(this.amount + amount);
    }

    public void shrink(int amount) {
        setAmount(this.amount - amount);
    }

    public boolean hasTag() {
        return tag != null;
    }

    public CompoundTag getTag() {
        return tag;
    }

    public void setTag(CompoundTag tag) {
        if (this == EMPTY) throw new IllegalStateException("Can't modify the empty stack.");
        this.tag = tag;
    }

    public CompoundTag getOrCreateTag() {
        if (tag == null) setTag(new CompoundTag());
        return tag;
    }

    public ResourceLocation getRegistryName() {
        return Registry.FLUID.getKey(getFluid());
    }

    public String getTranslationKey() {
        ResourceLocation id = getRegistryName();
        if (fluid == Fluids.WATER || fluid == Fluids.FLOWING_WATER) return "block.minecraft.water";
        if (fluid == Fluids.LAVA || fluid == Fluids.FLOWING_LAVA) return "block.minecraft.lava";
        return "block." + id.getNamespace() + "." + id.getPath();
    }

    public Component getDisplayName() {
        return new TranslatableComponent(getTranslationKey());
    }

    public FluidStack copy() {
        return new FluidStack(getFluid(), amount, tag);
    }

    public boolean isFluidEqual(FluidStack other) {
        return getFluid() == other.getFluid() && isFluidStackTagEqual(other);
    }

    private boolean isFluidStackTagEqual(FluidStack other) {
        return tag == null ? other.tag == null : other.tag != null && tag.equals(other.tag);
    }

    public boolean containsFluid(FluidStack other) {
        return isFluidEqual(other) && amount >= other.amount;
    }

    public boolean isFluidStackIdentical(FluidStack other) {
        return isFluidEqual(other) && amount == other.amount;
    }

    @Override
    public final int hashCode() {
        int code = 1;
        code = 31 * code + getFluid().hashCode();
        code = 31 * code + amount;
        if (tag != null) code = 31 * code + tag.hashCode();
        return code;
    }

    @Override
    public final boolean equals(Object o) {
        return o instanceof FluidStack && isFluidEqual((FluidStack) o);
    }
}
