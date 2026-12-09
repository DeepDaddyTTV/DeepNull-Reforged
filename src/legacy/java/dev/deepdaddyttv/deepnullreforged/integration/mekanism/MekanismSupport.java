package dev.deepdaddyttv.deepnullreforged.integration.mekanism;

import dev.deepdaddyttv.deepnullreforged.capability.DampNullFluidHandler;
import dev.deepdaddyttv.deepnullreforged.inventory.TransferDirectionMode;
import dev.deepdaddyttv.deepnullreforged.inventory.TransferOutputMode;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fml.ModList;

import javax.annotation.Nullable;
import java.util.function.Supplier;

/**
 * Mekanism gas support (main line Chemical Upgrade; gases only before 1.21). This class never touches Mekanism
 * classes itself, so the mod loads without Mekanism; every Mekanism call goes through {@link MekanismCompat}.
 */
public final class MekanismSupport {
    private static Boolean loaded;

    private MekanismSupport() {
    }

    /** Mekanism is installed and the server's enableChemicalStorage option is on. */
    public static boolean isEnabled() {
        return isLoaded() && dev.deepdaddyttv.deepnullreforged.DeepNullConfig.isChemicalStorageEnabled();
    }

    public static boolean isLoaded() {
        if (loaded == null) {
            ModList list = ModList.get();
            if (list == null) return false;
            loaded = list.isLoaded("mekanism");
        }
        return loaded;
    }

    /** Mekanism's gas handler capability, or null without Mekanism. */
    @Nullable
    public static Capability<?> gasCapability() {
        return isLoaded() ? MekanismCompat.gasCapability() : null;
    }

    public static boolean isGasCapability(Capability<?> capability) {
        Capability<?> gas = gasCapability();
        return gas != null && capability == gas;
    }

    /** A gas handler over the DampNull the supplier gives (resolved per call), as the capability's type. */
    public static Object createGasHandler(Supplier<ItemStack> owner, Runnable onChange) {
        return MekanismCompat.createGasHandler(owner, onChange);
    }

    /**
     * Shift+right-click gas transfer between a DampNull and a block's gas tanks. -1 when the block has no gas
     * tanks, otherwise 1 when something moved and 0 when nothing did.
     */
    public static int shiftTransfer(TileEntity tile, @Nullable Direction side, ItemStack nullStack, DampNullFluidHandler storage,
                                    TransferDirectionMode direction, TransferOutputMode mode) {
        return isEnabled() ? MekanismCompat.shiftTransfer(tile, side, nullStack, storage, direction, mode) : -1;
    }

    /** A gas's texture in the block atlas, or null. */
    @Nullable
    public static net.minecraft.util.ResourceLocation gasIcon(String id) {
        return isLoaded() ? MekanismCompat.gasIcon(id) : null;
    }

    public static int gasTint(String id) {
        return isLoaded() ? MekanismCompat.gasTint(id) : 0xFFFFFF;
    }

    /** A gas's display name; the raw id without Mekanism. */
    public static ITextComponent gasName(String id) {
        return isLoaded() ? MekanismCompat.gasName(id) : new StringTextComponent(id);
    }
}
