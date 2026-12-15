package dev.deepdaddyttv.deepnullreforged.integration.jei;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;

/**
 * Finds the crafting grid of the Crafting Station mod's menu (craftingstation, by Leclowndu93150)
 * without a compile-time dependency. Its menu is not an AbstractCraftingMenu, but it exposes the
 * grid and result containers as public fields.
 */
final class CraftingStationCompat {
    static final String MENU_CLASS = "com.leclowndu93150.craftingstationjei.menu.CraftingStationMenu";
    private static volatile boolean looked;
    private static @Nullable Class<?> menuClass;
    private static @Nullable Field matrixField;
    private static @Nullable Field resultField;

    private CraftingStationCompat() {
    }

    static boolean isCraftingStation(AbstractContainerMenu menu) {
        lookup();
        return menuClass != null && menuClass.isInstance(menu);
    }

    static DeepNullCraftingTransferSupport.@Nullable CraftingContext resolveContext(AbstractContainerMenu menu) {
        if (!isCraftingStation(menu)) {
            return null;
        }
        try {
            if (!(matrixField.get(menu) instanceof CraftingContainer matrix) || !(resultField.get(menu) instanceof ResultContainer result)) {
                return null;
            }
            List<Integer> craftSlots = new ArrayList<>();
            int resultSlot = -1;
            for (int i = 0; i < menu.slots.size(); i++) {
                Slot slot = menu.slots.get(i);
                if (slot.container == matrix) {
                    craftSlots.add(i);
                } else if (slot.container == result && resultSlot < 0) {
                    resultSlot = i;
                }
            }
            if (resultSlot < 0 || craftSlots.size() != matrix.getContainerSize()) {
                return null;
            }
            craftSlots.sort((a, b) -> Integer.compare(menu.slots.get(a).getContainerSlot(), menu.slots.get(b).getContainerSlot()));
            return new DeepNullCraftingTransferSupport.CraftingContext(matrix, result, craftSlots, resultSlot, matrix.getWidth(), matrix.getHeight());
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private static void lookup() {
        if (looked) {
            return;
        }
        synchronized (CraftingStationCompat.class) {
            if (looked) {
                return;
            }
            try {
                Class<?> type = Class.forName(MENU_CLASS, false, CraftingStationCompat.class.getClassLoader());
                matrixField = type.getField("craftMatrix");
                resultField = type.getField("craftResult");
                menuClass = type;
            } catch (ReflectiveOperationException | LinkageError e) {
                menuClass = null;
            }
            looked = true;
        }
    }
}
