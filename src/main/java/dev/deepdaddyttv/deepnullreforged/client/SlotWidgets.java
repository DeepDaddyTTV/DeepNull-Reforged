package dev.deepdaddyttv.deepnullreforged.client;

import java.util.List;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;

/** Minecraft 26.4 draws and clicks container slots through slot widgets; these find the widget for a menu slot. */
public final class SlotWidgets {
    private SlotWidgets() {}

    public static @Nullable SlotWidget find(List<? extends GuiEventListener> children, @Nullable Slot slot) {
        if (slot == null) {
            return null;
        }
        for (GuiEventListener child : children) {
            if (child instanceof SlotGroup group) {
                for (SlotWidget widget : group.children()) {
                    if (widget.slot() == slot) {
                        return widget;
                    }
                }
            }
        }
        return null;
    }

    public static @Nullable Slot slot(@Nullable SlotWidget widget) {
        return widget == null ? null : widget.slot();
    }
}
