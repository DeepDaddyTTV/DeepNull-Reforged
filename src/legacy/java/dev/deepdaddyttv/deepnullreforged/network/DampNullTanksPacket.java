package dev.deepdaddyttv.deepnullreforged.network;

import net.minecraft.network.PacketBuffer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

/** The open DampNull screen's tanks, selected tank and transfer mode, sent whenever they change. */
public class DampNullTanksPacket {
    final int containerId;
    final FluidStack[] tanks;
    final int selectedTank;
    final int outputMode;
    final int capacity;
    // Mekanism gases per tank: id ("" for none) and amount.
    final String[] gasIds;
    final long[] gasAmounts;

    public DampNullTanksPacket(int containerId, FluidStack[] tanks, String[] gasIds, long[] gasAmounts, int selectedTank, int outputMode, int capacity) {
        this.containerId = containerId;
        this.tanks = tanks;
        this.gasIds = gasIds;
        this.gasAmounts = gasAmounts;
        this.selectedTank = selectedTank;
        this.outputMode = outputMode;
        this.capacity = capacity;
    }

    public static void encode(DampNullTanksPacket message, PacketBuffer buffer) {
        buffer.writeVarInt(message.containerId);
        buffer.writeVarInt(message.tanks.length);
        for (FluidStack tank : message.tanks) tank.writeToPacket(buffer);
        for (int i = 0; i < message.tanks.length; i++) {
            buffer.writeUtf(message.gasIds[i]);
            buffer.writeVarLong(message.gasAmounts[i]);
        }
        buffer.writeVarInt(message.selectedTank);
        buffer.writeVarInt(message.outputMode);
        buffer.writeVarInt(message.capacity);
    }

    public static DampNullTanksPacket decode(PacketBuffer buffer) {
        int containerId = buffer.readVarInt();
        FluidStack[] tanks = new FluidStack[Math.min(256, buffer.readVarInt())];
        for (int i = 0; i < tanks.length; i++) tanks[i] = FluidStack.readFromPacket(buffer);
        String[] gasIds = new String[tanks.length];
        long[] gasAmounts = new long[tanks.length];
        for (int i = 0; i < tanks.length; i++) {
            gasIds[i] = buffer.readUtf(256);
            gasAmounts[i] = buffer.readVarLong();
        }
        return new DampNullTanksPacket(containerId, tanks, gasIds, gasAmounts, buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt());
    }

    public static void handle(final DampNullTanksPacket message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.apply(message)));
        context.setPacketHandled(true);
    }
}
