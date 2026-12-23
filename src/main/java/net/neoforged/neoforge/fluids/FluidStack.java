package net.neoforged.neoforge.fluids;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

public final class FluidStack {
    private static final String FLUID_TAG = "FluidName";
    private static final String AMOUNT_TAG = "Amount";

    public static final FluidStack EMPTY = new FluidStack(Fluids.EMPTY, 0);

    public static final StreamCodec<RegistryFriendlyByteBuf, FluidStack> OPTIONAL_STREAM_CODEC = StreamCodec.of(
            (buffer, stack) -> {
                if (stack == null || stack.isEmpty()) {
                    buffer.writeVarInt(0);
                    return;
                }
                buffer.writeVarInt(stack.getAmount());
                buffer.writeResourceLocation(BuiltInRegistries.FLUID.getKey(stack.getFluid()));
            },
            buffer -> {
                int amount = buffer.readVarInt();
                if (amount <= 0) {
                    return EMPTY;
                }
                Fluid fluid = BuiltInRegistries.FLUID.get(buffer.readResourceLocation());
                return fluid == null || fluid == Fluids.EMPTY ? EMPTY : new FluidStack(fluid, amount);
            }
    );

    private final Fluid fluid;
    private int amount;

    public FluidStack(Fluid fluid, int amount) {
        this.fluid = fluid == null ? Fluids.EMPTY : fluid;
        this.amount = Math.max(0, amount);
    }

    public Fluid getFluid() {
        return fluid;
    }

    public int getAmount() {
        return amount;
    }

    public boolean isEmpty() {
        return fluid == Fluids.EMPTY || amount <= 0;
    }

    public FluidStack copy() {
        return isEmpty() ? EMPTY : new FluidStack(fluid, amount);
    }

    public FluidStack copyWithAmount(int newAmount) {
        return newAmount <= 0 || isEmpty() ? EMPTY : new FluidStack(fluid, newAmount);
    }

    public void setAmount(int newAmount) {
        this.amount = Math.max(0, newAmount);
    }

    public void grow(int amount) {
        setAmount(this.amount + amount);
    }

    public void shrink(int amount) {
        setAmount(this.amount - amount);
    }

    public Component getHoverName() {
        if (isEmpty()) {
            return Component.empty();
        }
        // The fluid's own name ("Water"), not its bucket item's ("Water Bucket").
        return net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes.getName(
                net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(fluid));
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        if (isEmpty()) {
            return tag;
        }
        tag.putString(FLUID_TAG, BuiltInRegistries.FLUID.getKey(fluid).toString());
        tag.putInt(AMOUNT_TAG, amount);
        return tag;
    }

    public CompoundTag saveOptional(HolderLookup.Provider registries) {
        return save();
    }

    public static FluidStack parseOptional(HolderLookup.Provider registries, CompoundTag tag) {
        if (tag == null || !tag.contains(FLUID_TAG) || !tag.contains(AMOUNT_TAG)) {
            return EMPTY;
        }

        ResourceLocation id = ResourceLocation.tryParse(tag.getString(FLUID_TAG));
        if (id == null) {
            return EMPTY;
        }

        Fluid fluid = BuiltInRegistries.FLUID.getOptional(id).orElse(Fluids.EMPTY);
        // Repair tanks written by the old bucket lookup, which could store flowing variants.
        if (fluid instanceof net.minecraft.world.level.material.FlowingFluid flowing) {
            fluid = flowing.getSource(false).getType();
        }
        return fluid == Fluids.EMPTY ? EMPTY : new FluidStack(fluid, tag.getInt(AMOUNT_TAG));
    }

    public static boolean isSameFluidSameComponents(FluidStack first, FluidStack second) {
        if (first == null || second == null) {
            return false;
        }
        if (first.isEmpty() || second.isEmpty()) {
            return first.isEmpty() && second.isEmpty();
        }
        return first.fluid == second.fluid;
    }

    public boolean is(Fluid other) {
        return fluid == other;
    }

    public static boolean isSameFluid(FluidStack first, FluidStack second) {
        return first.fluid == second.fluid;
    }
}
