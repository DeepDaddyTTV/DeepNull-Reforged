package dev.deepdaddyttv.deepnullreforged.client;

import net.minecraft.client.renderer.Rect2i;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/** What the Null screens draw outside their panel, such as side tabs, for JEI, REI and EMI to keep their item lists off. */
public final class ViewerExtraAreas {
    private ViewerExtraAreas() {
    }

    public static List<Rect2i> of(DeepNullScreen screen) {
        return present(screen.getInfoPanelArea(), screen.getShortcutRailArea(), screen.getSideTabArea(), screen.getLeftSideTabArea());
    }

    public static List<Rect2i> of(DeepNullFluidScreen screen) {
        return present(screen.getInfoPanelArea(), screen.getShortcutRailArea(), screen.getSideTabArea(), screen.getLeftSideTabArea());
    }

    public static List<Rect2i> of(DeepNullFilterScreen screen) {
        return present(screen.getSideTabArea(), screen.getPresetsPanelArea());
    }

    private static List<Rect2i> present(@Nullable Rect2i... areas) {
        return Stream.of(areas).filter(Objects::nonNull).toList();
    }
}
