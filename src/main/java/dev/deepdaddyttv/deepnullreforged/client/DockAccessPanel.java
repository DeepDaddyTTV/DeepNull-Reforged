package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.block.DockAccess;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.client.theme.NullTheme;
import dev.deepdaddyttv.deepnullreforged.client.theme.ThemedParts;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import dev.deepdaddyttv.deepnullreforged.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import dev.deepdaddyttv.deepnullreforged.client.gui.ClientPacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * The Dock Access popup on a docked Null's screen: who owns the dock, who may use it and link it to their Controller (only the
 * owner, the owner's FTB team too, or everyone), and the Controller it is linked to, with Unlink. Only the owner, or
 * anyone on a dock placed before 5.0.0 (no owner), can change it.
 */
public final class DockAccessPanel {
    private static final int BUTTON_H = 15;

    private static @Nullable DeepNullDockBlockEntity dock(@Nullable BlockPos dockPos) {
        Minecraft minecraft = Minecraft.getInstance();
        return dockPos != null && minecraft.level != null && minecraft.level.getBlockEntity(dockPos) instanceof DeepNullDockBlockEntity dock ? dock : null;
    }

    private static boolean mayChange(DeepNullDockBlockEntity dock) {
        Minecraft minecraft = Minecraft.getInstance();
        return dock.getOwner() == null || minecraft.player != null && minecraft.player.getUUID().equals(dock.getOwner());
    }

    private static int optionY(int panelY, int index) {
        return panelY + 58 + index * (BUTTON_H + 2);
    }

    private static int linkY(int panelY) {
        return optionY(panelY, 3) + 20;
    }

    private static int unlinkY(int panelY) {
        return linkY(panelY) + 24;
    }

    private static boolean within(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** Draws everything below the popup's title and close box. */
    public void render(GuiGraphicsExtractor graphics, NullTheme theme, Font font, @Nullable BlockPos dockPos,
                       int panelX, int panelY, int panelWidth, int mouseX, int mouseY) {
        DeepNullDockBlockEntity dock = dock(dockPos);
        int x = panelX + 12;
        int width = panelWidth - 24;
        if (dock == null) {
            graphics.text(font, Component.translatable("dn.dock_access.far"), x, panelY + 30, theme.mutedColor(), false);
            return;
        }
        boolean editable = mayChange(dock);
        graphics.text(font, Component.translatable("dn.dock_access.owner"), x, panelY + 26, theme.mutedColor(), false);
        InfoPanelScroll.fittedText(graphics, font, Component.literal(ownerName(dock.getOwner())), x, panelY + 36, width, theme.text(0xFFFBE86B));
        InfoPanelScroll.fittedText(graphics, font, Component.translatable("dn.dock_access.who"), x, panelY + 47, width, theme.mutedColor());
        DockAccess[] options = DockAccess.values();
        for (int i = 0; i < options.length; i++) {
            int y = optionY(panelY, i);
            boolean selected = dock.getAccess() == options[i];
            ThemedParts.button(graphics, theme, font, x, y, width, BUTTON_H,
                    Component.translatable(key(options[i])).getString(),
                    editable && within(mouseX, mouseY, x, y, width, BUTTON_H), editable || selected);
            if (selected) {
                graphics.outline(x - 1, y - 1, width + 2, BUTTON_H + 2, theme.text(0xFFFBE86B));
            }
        }
        int linkY = linkY(panelY);
        InfoPanelScroll.fittedText(graphics, font, Component.translatable("dn.dock_access.linked"), x, linkY - 10, width, theme.mutedColor());
        GlobalPos link = dock.getControllerLink();
        if (link == null) {
            InfoPanelScroll.fittedText(graphics, font, Component.translatable("dn.dock_access.no_link"), x, linkY + 2, width, theme.faintColor());
            return;
        }
        BlockPos at = link.pos();
        InfoPanelScroll.fittedText(graphics, font, Component.translatable("block.deepnullreforged.null_controller"), x, linkY + 2, width, theme.bodyColor());
        String where = at.getX() + " " + at.getY() + " " + at.getZ();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && !link.dimension().equals(minecraft.level.dimension())) {
            where += " (" + link.dimension().location().getPath() + ")";
        }
        InfoPanelScroll.fittedText(graphics, font, Component.literal(where), x, linkY + 12, width, theme.mutedColor());
        int unlinkY = unlinkY(panelY);
        ThemedParts.button(graphics, theme, font, x, unlinkY, width, BUTTON_H, Component.translatable("dn.dock_access.unlink").getString(),
                editable && within(mouseX, mouseY, x, unlinkY, width, BUTTON_H), editable);
    }

    private static String key(DockAccess access) {
        return switch (access) {
            case OWNER -> "dn.dock_access.owner_access";
            case TEAM -> "dn.dock_access.team";
            case EVERYONE -> "dn.dock_access.everyone";
        };
    }

    private static String ownerName(@Nullable UUID owner) {
        if (owner == null) {
            return Component.translatable("dn.dock_access.no_owner").getString();
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && owner.equals(minecraft.player.getUUID())) {
            return minecraft.player.getGameProfile().getName();
        }
        PlayerInfo info = minecraft.getConnection() == null ? null : minecraft.getConnection().getPlayerInfo(owner);
        return info != null ? info.getProfile().getName() : Component.translatable("dn.dock_access.offline_owner").getString();
    }

    public @Nullable Component tooltip(@Nullable BlockPos dockPos, int panelX, int panelY, int panelWidth, int mouseX, int mouseY) {
        DeepNullDockBlockEntity dock = dock(dockPos);
        if (dock == null) {
            return null;
        }
        int x = panelX + 12;
        int width = panelWidth - 24;
        if (!mayChange(dock)) {
            int top = optionY(panelY, 0);
            return within(mouseX, mouseY, x, top, width, unlinkY(panelY) + BUTTON_H - top)
                    ? Component.translatable("dn.dock_access.owner_only") : null;
        }
        DockAccess[] options = DockAccess.values();
        for (int i = 0; i < options.length; i++) {
            if (within(mouseX, mouseY, x, optionY(panelY, i), width, BUTTON_H)) {
                return Component.translatable(key(options[i]) + ".tooltip");
            }
        }
        return null;
    }

    public boolean click(@Nullable BlockPos dockPos, int panelX, int panelY, int panelWidth, double mouseX, double mouseY) {
        DeepNullDockBlockEntity dock = dock(dockPos);
        if (dock == null || !mayChange(dock)) {
            return false;
        }
        int x = panelX + 12;
        int width = panelWidth - 24;
        DockAccess[] options = DockAccess.values();
        for (int i = 0; i < options.length; i++) {
            if (within(mouseX, mouseY, x, optionY(panelY, i), width, BUTTON_H)) {
                ClientPacketDistributor.sendToServer(new DeepNullPayloads.MenuDockAccessPayload(DeepNullPayloads.MenuDockAccessPayload.SET_ACCESS, i));
                return true;
            }
        }
        if (dock.getControllerLink() != null && within(mouseX, mouseY, x, unlinkY(panelY), width, BUTTON_H)) {
            ClientPacketDistributor.sendToServer(new DeepNullPayloads.MenuDockAccessPayload(DeepNullPayloads.MenuDockAccessPayload.UNLINK, 0));
            return true;
        }
        return false;
    }
}
