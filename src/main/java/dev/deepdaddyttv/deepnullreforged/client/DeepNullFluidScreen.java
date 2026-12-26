package dev.deepdaddyttv.deepnullreforged.client;

import com.mojang.blaze3d.platform.NativeImage;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.integration.mekanism.MekanismClientCompat;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.NullSlotDomain;
import dev.deepdaddyttv.deepnullreforged.inventory.NullStorageAction;
import dev.deepdaddyttv.deepnullreforged.inventory.StoneGeneratorVariant;
import dev.deepdaddyttv.deepnullreforged.inventory.StoredChemical;
import dev.deepdaddyttv.deepnullreforged.inventory.TransferDirectionMode;
import dev.deepdaddyttv.deepnullreforged.inventory.TransferOutputMode;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.gui.GuiPipeline;
import dev.deepdaddyttv.deepnullreforged.client.render.StoredFluidVisual;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.player.Inventory;
import dev.deepdaddyttv.deepnullreforged.compat.fml.ModList;
import dev.deepdaddyttv.deepnullreforged.compat.fluids.FluidStack;
import dev.deepdaddyttv.deepnullreforged.compat.network.PacketDistributor;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import dev.deepdaddyttv.deepnullreforged.client.theme.NullTheme;
import dev.deepdaddyttv.deepnullreforged.client.theme.ThemeSwitch;
import dev.deepdaddyttv.deepnullreforged.client.theme.ThemedParts;

public class DeepNullFluidScreen extends AbstractContainerScreen<DeepNullMenu> implements StorageActionResultListener {
    private static final List<NullShortcutController.Action> SHORTCUT_ACTIONS = List.of(
            NullShortcutController.Action.SWAP,
            NullShortcutController.Action.MERGE,
            NullShortcutController.Action.CLEAR,
            NullShortcutController.Action.SELECT
    );
    private static final int BASE_IMAGE_WIDTH = 202;
    private static final int INFO_PANEL_WIDTH = 146;
    private static final int INFO_PANEL_PADDING = 6;
    private static final int INFO_PANEL_LINE_HEIGHT = 10;
    private static final Identifier INFO_BUTTON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_info_button.png");
    private static final Identifier LOCK_BUTTON_OFF_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_lock_button_off.png");
    private static final Identifier LOCK_BUTTON_ON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_lock_button_on.png");
    private static final Identifier UPGRADE_BUTTON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_upgrade_button.png");
    private static final Identifier STONE_BUTTON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_stone_generator_button.png");
    private static final Identifier INFO_TAB_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_info_tab.png");
    private static final int TAB_BUTTON_U = 98;
    private static final int INFO_BUTTON_V = 16;
    private static final int LOCK_BUTTON_V = 37;
    private static final int UPGRADE_BUTTON_V = 37;
    private static final int STONE_BUTTON_V = 37;
    private static final int TAB_BUTTON_WIDTH = 13;
    private static final int TAB_BUTTON_HEIGHT = 19;
    private static final int INFO_TAB_U = 105;
    private static final int INFO_TAB_V = 6;
    private static final int INFO_TAB_WIDTH = 146;
    private static final int INFO_TAB_HEIGHT = 170;
    private static final int STONE_PANEL_LABEL_Y = 30;
    private static final int STONE_GRID_START_Y = 44;
    private static final int STONE_GRID_SPACING = 22;
    private static final int STONE_GRID_COLUMNS = 3;
    private static final int TANK_SCAN_MAX_X = 220;
    private static final int TANK_SCAN_MIN_Y = 10;
    private static final int TANK_SCAN_MAX_Y = 180;
    private static final int TANK_INTERIOR_THRESHOLD = 35;
    private static final int TANK_MIN_WIDTH = 10;
    private static final int TANK_MAX_WIDTH = 18;
    private static final int TANK_MIN_HEIGHT = 18;
    private static final int TANK_FILL_INSET_X = 1;
    private static final int TANK_FILL_INSET_Y = 2;
    private static final Map<Identifier, List<Rect2i>> TANK_WINDOW_CACHE = new ConcurrentHashMap<>();

    private final Identifier backgroundTexture;
    private final NullTheme theme;
    private final Identifier tankOverlayTexture;
    private final List<Rect2i> tankWindows;
    private final TankHitboxes tankHitboxes;
    private boolean infoPanelOpen;
    private boolean dockSidesOpen;
    private final DockSidesPanel dockSidesPanel = new DockSidesPanel();
    private boolean dockAccessOpen;
    private final DockAccessPanel dockAccessPanel = new DockAccessPanel();
    private static final Identifier DOCK_ACCESS_BUTTON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_dock_access_button.png");
    private static final Identifier DOCK_SIDES_BUTTON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_dock_sides_button.png");
    private boolean stonePanelOpen;
    private int hoveredTankIndex = -1;
    private final NullShortcutController shortcutController = new NullShortcutController(0);
    private float infoTextScale = 1F;
    private final InfoPanelScroll infoScroll = new InfoPanelScroll();
    private final NullShortcutActionAnimations shortcutAnimations = new NullShortcutActionAnimations();
    private final Map<Long, PendingTankAction> pendingTankActions = new HashMap<>();
    private final List<TankVisualAnimation> tankAnimations = new ArrayList<>();
    private long nextStorageNonce = 1L;
    private int pendingSwapTank = -1;
    private int pendingMergeTank = -1;
    private int pendingClearTank = -1;
    private final ClearConfirmPrompt clearConfirm = new ClearConfirmPrompt();
    private TankContents pendingClearContents = TankContents.EMPTY;

    public DeepNullFluidScreen(DeepNullMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, menu.getLayout().width(false), imageHeightFor(menu));
        this.theme = ThemeSwitch.themeFor(menu);
        this.shortcutController.setTheme(theme, menu.getTier());
        this.inventoryLabelX = menu.getLayout().isLegacy() ? 7 : menu.getLayout().storageX() - 1;
        this.inventoryLabelY = this.imageHeight - (menu.getLayout().isLegacy() ? 103 : 94);
        this.titleLabelX = 7;
        this.titleLabelY = 6;
        this.backgroundTexture = DeepNullReforged.id("textures/gui/dampnullscreen" + menu.getTier().ordinalId() + ".png");
        this.tankOverlayTexture = DeepNullReforged.id("textures/gui/dampnullscreen" + menu.getTier().ordinalId() + "_tank.png");
        this.tankWindows = menu.getLayout().isLegacy()
                ? resolveTankWindows(backgroundTexture, menu.getStorageSlotCount())
                : themedTankWindows(menu);
        this.tankHitboxes = new TankHitboxes(tankWindows);
        for (int i = 0; i < tankWindows.size(); i++) {
            var slot = menu.getSlot(i);
            tankHitboxes.bind(i, slot.x, slot.y);
        }
    }

    @Override
    protected void init() {
        super.init();
        shortcutController.setLeftTabClearance(leftTabReach());
        if (menu.getControllerPos() != null) {
            // Opened through a Null Controller: a Back button under the panel returns to its list.
            int backWidth = 60;
            addRenderableWidget(new ThemedButton(leftPos + (imageWidth - backWidth) / 2, Math.min(height - 16, topPos + imageHeight + 2), backWidth, 14,
                    Component.translatable("screen.deepnullreforged.controller.back"),
                    button -> PacketDistributor.sendToServer(new dev.deepdaddyttv.deepnullreforged.controller.ControllerPayloads.ControllerBackPayload()),
                    () -> theme));
        }
    }

    @Override
    public void containerTick() {
        super.containerTick();
        shortcutController.setLeftTabClearance(leftTabReach());
        if (pendingClearTank >= 0
                && !clearConfirm.isOpen()
                && shortcutController.activeAction(SHORTCUT_ACTIONS) != NullShortcutController.Action.CLEAR
                && !isShiftDown()) {
            clearPendingClear();
        } else if (pendingClearTank >= 0 && !tankContents(pendingClearTank).matches(pendingClearContents)) {
            clearPendingClear();
        }
        if (!menu.getDankInventory().supportsFluidStorage()) {
            PacketDistributor.sendToServer(new DeepNullPayloads.OpenMenuViewPayload(DeepNullMenu.ViewMode.MAIN.ordinal()));
        }
    }

    @Override
    public void extractContents(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        if (theme.isLegacy()) {
            graphics.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, backgroundTexture, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
            TitleBarDecoration.coverForTitle(graphics, backgroundTexture, leftPos, topPos, TitleBarDecoration.STANDARD_X,
                    titleLabelX, Math.min(font.width(title), titleRoom()));
        } else {
            renderSideButtons(graphics);
            theme.panel(graphics, leftPos, topPos, imageWidth, imageHeight);
            ThemedParts.circuitHeader(graphics, theme, leftPos, topPos, imageWidth, leftPos + titleLabelX + Math.min(font.width(title), titleRoom()));
            for (int index = menu.getStorageSlotCount(); index < menu.slots.size(); index++) {
                Slot slot = menu.slots.get(index);
                theme.slot(graphics, leftPos + slot.x, topPos + slot.y);
            }
            for (int tank = 0; tank < tankWindows.size(); tank++) {
                Rect2i bounds = tankBounds(tank);
                theme.blit(graphics, "tank_back", bounds.getX(), bounds.getY(), bounds.getWidth(), bounds.getHeight());
            }
        }
        renderSelectedTank(graphics);
        renderTankContents(graphics);
        renderTankActionContents(graphics);
        if (theme.isLegacy()) {
            graphics.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, tankOverlayTexture, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
        } else {
            for (int tank = 0; tank < tankWindows.size(); tank++) {
                Rect2i bounds = tankBounds(tank);
                theme.blit(graphics, "tank_gauge", bounds.getX(), bounds.getY() + 1, bounds.getWidth(), bounds.getHeight() - 2);
                theme.blit(graphics, "tank_glass", bounds.getX(), bounds.getY(), bounds.getWidth(), bounds.getHeight());
            }
        }
        hoveredTankIndex = getTankIndexAt(mouseX, mouseY);
        if (hoveredTankIndex >= 0) {
            Rect2i bounds = tankBounds(hoveredTankIndex);
            graphics.fill(bounds.getX(), bounds.getY(), bounds.getX() + bounds.getWidth(), bounds.getY() + bounds.getHeight(), 0x40FFFFFF);
        }
        if (theme.isLegacy()) {
            renderSideButtons(graphics);
        }

        super.extractContents(graphics);

        // Chips first: an open side popup draws over a Left rail and takes its clicks (as on the item screen).
        graphics.nextStratum();
        shortcutAnimations.render(graphics, font);
        shortcutController.render(
                graphics,
                font,
                mouseX,
                mouseY,
                leftPos,
                topPos,
                imageWidth,
                imageHeight,
                SHORTCUT_ACTIONS,
                getInfoPanelArea(),
                this::hasPendingAction
        );

        if (infoPanelOpen) {
            graphics.nextStratum();
            renderInfoPanel(graphics);
        } else if (stonePanelOpen) {
            graphics.nextStratum();
            renderStoneGeneratorPanel(graphics, mouseX, mouseY);
        } else if (dockSidesOpen && isDocked()) {
            graphics.nextStratum();
            int panelX = infoPanelX();
            ThemedParts.sidePanel(graphics, theme, INFO_TAB_TEXTURE, panelX, topPos + 4, INFO_TAB_WIDTH);
            graphics.text(font, Component.translatable("dn.dock_side.title"), panelX + 14, topPos + 16, theme.titleColor(), false);
            int closeX = panelX + INFO_TAB_WIDTH - ThemedParts.closeSize(theme) - 8;
            ThemedParts.closeButton(graphics, theme, closeX, topPos + 15,
                    isWithin(mouseX, mouseY, closeX, topPos + 15, ThemedParts.closeSize(theme), ThemedParts.closeSize(theme)));
            dockSidesPanel.render(graphics, theme, font, menu.getDockPos(), panelX, topPos + 4, INFO_TAB_WIDTH, mouseX, mouseY);
        } else if (dockAccessOpen && isDocked()) {
            graphics.nextStratum();
            int panelX = infoPanelX();
            ThemedParts.sidePanel(graphics, theme, INFO_TAB_TEXTURE, panelX, topPos + 4, INFO_TAB_WIDTH);
            graphics.text(font, Component.translatable("dn.dock_access.title"), panelX + 14, topPos + 16, theme.titleColor(), false);
            int closeX = panelX + INFO_TAB_WIDTH - ThemedParts.closeSize(theme) - 8;
            ThemedParts.closeButton(graphics, theme, closeX, topPos + 15,
                    isWithin(mouseX, mouseY, closeX, topPos + 15, ThemedParts.closeSize(theme), ThemedParts.closeSize(theme)));
            dockAccessPanel.render(graphics, theme, font, menu.getDockPos(), panelX, topPos + 4, INFO_TAB_WIDTH, mouseX, mouseY);
            Component accessTip = dockAccessPanel.tooltip(menu.getDockPos(), panelX, topPos + 4, INFO_TAB_WIDTH, mouseX, mouseY);
            if (accessTip != null) {
                graphics.setTooltipForNextFrame(font, font.split(accessTip, 180), mouseX, mouseY);
            }
        }
        if (clearConfirm.isOpen()) {
            graphics.nextStratum();
            clearConfirm.layout(font, leftPos, topPos, imageWidth, imageHeight);
            clearConfirm.render(graphics, font, mouseX, mouseY);
        }
    }

    private void confirmPendingClear() {
        int tank = pendingClearTank;
        clearConfirm.close();
        if (tank >= 0 && tankContents(tank).matches(pendingClearContents)) {
            requestStorageAction(NullStorageAction.CLEAR, tank, tank);
        } else {
            clearPendingClear();
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        InfoPanelScroll.fittedText(graphics, font, title, titleLabelX, titleLabelY, titleRoom(), theme.titleColor());
    }

    private int titleRoom() {
        return shortcutController.titleWidthClearOfRail(leftPos, topPos, imageWidth, imageHeight, SHORTCUT_ACTIONS,
                getInfoPanelArea(), titleLabelX, titleLabelY, font.lineHeight);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        slideForSidePanel();
        super.extractRenderState(graphics);
        if (clearConfirm.isOpen()) {
            return;
        }
        renderTankTooltip(graphics, mouseX, mouseY);
        renderSideButtonTooltip(graphics, mouseX, mouseY);
        shortcutController.renderTooltip(graphics, font, mouseX, mouseY, SHORTCUT_ACTIONS);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (clearConfirm.isOpen()) {
            ClearConfirmPrompt.Click click = clearConfirm.click(event.x(), event.y());
            if (click == ClearConfirmPrompt.Click.CONFIRM) {
                confirmPendingClear();
            } else if (click == ClearConfirmPrompt.Click.CANCEL) {
                clearPendingClear();
            }
            return true;
        }
        Rect2i popup = getInfoPanelArea();
        NullShortcutController.Action chip = popup != null && isWithin(event.x(), event.y(), popup.getX(), popup.getY(), popup.getWidth(), popup.getHeight())
                ? null : shortcutController.handleClick(event.x(), event.y(), event.button(), SHORTCUT_ACTIONS);
        if (chip != null) {
            if (shortcutController.isArmed(chip)) {
                cancelPendingExcept(chip);
            } else {
                cancelAllPendingActions();
            }
            return true;
        }
        if (shortcutController.consumedLastClick()) {
            return true;
        }
        if (ClientModEvents.isTertiaryGuiButton(event.button()) && isWithin(event.x(), event.y(), leftPos, topPos, imageWidth, imageHeight)) {
            return true;
        }
        int tankIndex = getTankIndexAt(event.x(), event.y());
        if (pendingClearTank >= 0 && tankIndex != pendingClearTank) {
            clearPendingClear();
        }
        if (ClientModEvents.isPrimaryGuiButton(event.button()) && isWithinTab(event.x(), event.y(), themeButtonY())) {
            ThemeSwitch.cycle(menu);
            return true;
        }
        if (ClientModEvents.isPrimaryGuiButton(event.button()) && isWithinTab(event.x(), event.y(), railTop())) {
            cancelAllPendingActions();
            infoPanelOpen = !infoPanelOpen;
            infoScroll.reset();
            if (infoPanelOpen) {
                stonePanelOpen = false;
                dockSidesOpen = false;
                dockAccessOpen = false;
            }
            return true;
        }
        if (ClientModEvents.isPrimaryGuiButton(event.button()) && isWithinTab(event.x(), event.y(), railTop() + 21)) {
            cancelAllPendingActions();
            toggleTransferOutputMode();
            return true;
        }
        if (ClientModEvents.isPrimaryGuiButton(event.button()) && isWithinTab(event.x(), event.y(), railTop() + 42)) {
            cancelAllPendingActions();
            PacketDistributor.sendToServer(new DeepNullPayloads.OpenMenuViewPayload(DeepNullMenu.ViewMode.UPGRADES.ordinal()));
            return true;
        }
        if (menu.hasUpgrade(DeepNullUpgradeType.STONE_GENERATOR)
                && ClientModEvents.isPrimaryGuiButton(event.button())
                && isWithinTab(event.x(), event.y(), railTop() + 63)) {
            cancelAllPendingActions();
            stonePanelOpen = !stonePanelOpen;
            if (stonePanelOpen) {
                infoPanelOpen = false;
                dockSidesOpen = false;
                dockAccessOpen = false;
            }
            return true;
        }
        if (isDocked() && ClientModEvents.isPrimaryGuiButton(event.button())
                && isWithinTab(event.x(), event.y(), dockSidesButtonY())) {
            cancelAllPendingActions();
            dockSidesOpen = !dockSidesOpen;
            dockSidesPanel.stopEditing();
            if (dockSidesOpen) {
                dockAccessOpen = false;
                infoPanelOpen = false;
                stonePanelOpen = false;
            }
            return true;
        }
        if (isDocked() && ClientModEvents.isPrimaryGuiButton(event.button())
                && isWithinTab(event.x(), event.y(), dockAccessButtonY())) {
            cancelAllPendingActions();
            dockAccessOpen = !dockAccessOpen;
            if (dockAccessOpen) {
                dockSidesOpen = false;
                dockSidesPanel.stopEditing();
                infoPanelOpen = false;
                stonePanelOpen = false;
            }
            return true;
        }
        if (dockAccessOpen && isDocked()) {
            int closeX = infoPanelX() + INFO_TAB_WIDTH - ThemedParts.closeSize(theme) - 8;
            if (ClientModEvents.isPrimaryGuiButton(event.button())
                    && isWithin(event.x(), event.y(), closeX, topPos + 15, ThemedParts.closeSize(theme), ThemedParts.closeSize(theme))) {
                dockAccessOpen = false;
                return true;
            }
            if ((ClientModEvents.isPrimaryGuiButton(event.button()) && dockAccessPanel.click(menu.getDockPos(), infoPanelX(), topPos + 4, INFO_TAB_WIDTH, event.x(), event.y()))
                    || isWithin(event.x(), event.y(), infoPanelX(), topPos + 4, INFO_TAB_WIDTH, INFO_TAB_HEIGHT)) {
                return true;
            }
        }
        if (dockSidesOpen && isDocked()) {
            int closeX = infoPanelX() + INFO_TAB_WIDTH - ThemedParts.closeSize(theme) - 8;
            if (ClientModEvents.isPrimaryGuiButton(event.button())
                    && isWithin(event.x(), event.y(), closeX, topPos + 15, ThemedParts.closeSize(theme), ThemedParts.closeSize(theme))) {
                dockSidesOpen = false;
                return true;
            }
            if (dockSidesPanel.click(menu.getDockPos(), infoPanelX(), topPos + 4, INFO_TAB_WIDTH, event.x(), event.y(), ClientModEvents.containerClickButton(event.button()))
                    || isWithin(event.x(), event.y(), infoPanelX(), topPos + 4, INFO_TAB_WIDTH, INFO_TAB_HEIGHT)) {
                return true;
            }
        }

        if (stonePanelOpen && ClientModEvents.isPrimaryGuiButton(event.button())
                && isWithin(event.x(), event.y(), infoPanelX() + INFO_TAB_WIDTH - ThemedParts.closeSize(theme) - 8, topPos + 4 + 11, ThemedParts.closeSize(theme), ThemedParts.closeSize(theme))) {
            stonePanelOpen = false;
            return true;
        }
        if (stonePanelOpen && ClientModEvents.isPrimaryGuiButton(event.button())) {
            StoneGeneratorVariant clickedVariant = stoneVariantAt(event.x(), event.y());
            if (clickedVariant != null) {
                menu.getDankInventory().setStoneGeneratorVariant(clickedVariant);
                PacketDistributor.sendToServer(new DeepNullPayloads.MenuStoneVariantPayload(clickedVariant.ordinal()));
                return true;
            }
        }

        if (tankIndex >= 0 && menu.getCarried().isEmpty()) {
            if (ClientModEvents.isPrimaryGuiButton(event.button()) && event.hasShiftDown()) {
                handleTankClearConfirmation(tankIndex);
                return true;
            }
            if (handleShortcutTankClick(tankIndex, event.button())) {
                return true;
            }
            if (ClientModEvents.isPrimaryGuiButton(event.button())) {
                requestStorageAction(NullStorageAction.SELECT, tankIndex, tankIndex);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean charTyped(net.minecraft.client.input.CharacterEvent event) {
        if (dockSidesOpen && dockSidesPanel.charTyped(event)) {
            return true;
        }
        return super.charTyped(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (dockSidesOpen && dockSidesPanel.keyPressed(menu.getDockPos(), event)) {
            return true;
        }
        if (clearConfirm.isOpen()) {
            if (event.isConfirmation()) {
                confirmPendingClear();
            } else if (event.isEscape()) {
                clearPendingClear();
            }
            return true;
        }
        if (shortcutController.handleEscape(event.key())) {
            cancelAllPendingActions();
            return true;
        }
        if (shortcutController.handleKeyPressed(event, SHORTCUT_ACTIONS) != null) {
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        shortcutController.handleKeyReleased(event, SHORTCUT_ACTIONS);
        if (shortcutController.shouldCancelPendingOnRelease(NullShortcutController.Action.SWAP)) {
            pendingSwapTank = -1;
        }
        if (shortcutController.shouldCancelPendingOnRelease(NullShortcutController.Action.MERGE)) {
            pendingMergeTank = -1;
        }
        if (shortcutController.shouldCancelPendingOnRelease(NullShortcutController.Action.CLEAR) && !clearConfirm.isOpen()) {
            clearPendingClear();
        }
        return super.keyReleased(event);
    }

    private boolean handleShortcutTankClick(int tankIndex, int button) {
        boolean primary = ClientModEvents.isPrimaryGuiButton(button);
        boolean secondary = ClientModEvents.isSecondaryGuiButton(button);
        if (!primary && !secondary) {
            return false;
        }
        TankContents contents = tankContents(tankIndex);
        NullShortcutController.Action activeAction = shortcutController.activeAction(SHORTCUT_ACTIONS);
        if (activeAction == NullShortcutController.Action.CLEAR) {
            if (!primary || contents.isEmpty()) {
                clearPendingClear();
                return true;
            }
            handleTankClearConfirmation(tankIndex);
            return true;
        }
        if (activeAction == NullShortcutController.Action.SELECT) {
            if (!contents.isEmpty()) {
                requestStorageAction(NullStorageAction.SELECT, tankIndex, tankIndex);
            }
            return true;
        }
        if (activeAction == NullShortcutController.Action.MERGE) {
            if (contents.isEmpty()) {
                pendingMergeTank = -1;
                return true;
            }
            if (pendingMergeTank < 0) {
                pendingMergeTank = tankIndex;
                return true;
            }
            int source = pendingMergeTank;
            pendingMergeTank = -1;
            if (source != tankIndex) {
                requestStorageAction(NullStorageAction.MERGE, source, tankIndex);
            }
            return true;
        }
        if (activeAction == NullShortcutController.Action.SWAP) {
            if (pendingSwapTank < 0) {
                pendingSwapTank = tankIndex;
                return true;
            }
            int source = pendingSwapTank;
            pendingSwapTank = -1;
            if (source != tankIndex) {
                requestStorageAction(NullStorageAction.SWAP, source, tankIndex);
            }
            return true;
        }
        return false;
    }

    private void handleTankClearConfirmation(int tankIndex) {
        TankContents contents = tankContents(tankIndex);
        if (contents.isEmpty()) {
            clearPendingClear();
            return;
        }
        pendingClearTank = tankIndex;
        pendingClearContents = contents;
        Component name = !contents.fluid().isEmpty() ? contents.fluid().getHoverName() : contents.chemical().getHoverName();
        clearConfirm.open(Component.translatable("dn.clear_confirm.tank_title"), Component.translatable("dn.clear_confirm.tank", contents.amount(), name));
    }

    private void requestStorageAction(NullStorageAction action, int sourceTank, int targetTank) {
        long nonce = nextStorageNonce++;
        pendingTankActions.put(nonce, new PendingTankAction(
                action,
                sourceTank,
                targetTank,
                tankContents(sourceTank),
                tankContents(targetTank)
        ));
        PacketDistributor.sendToServer(new DeepNullPayloads.StorageActionRequestPayload(
                menu.containerId,
                nonce,
                action.id(),
                NullSlotDomain.FLUID_STORAGE.id(),
                sourceTank,
                targetTank
        ));
    }

    @Override
    public void deepNullReforged$handleStorageActionResult(DeepNullPayloads.StorageActionResultPayload payload) {
        PendingTankAction pending = pendingTankActions.remove(payload.nonce());
        if (pending == null
                || payload.domainId() != NullSlotDomain.FLUID_STORAGE.id()
                || payload.actionId() != pending.action().id()
                || payload.sourceSlot() != pending.sourceTank()
                || payload.targetSlot() != pending.targetTank()
                || !payload.success()) {
            if (pending != null) {
                cancelPendingFor(pending.action());
            }
            return;
        }
        Rect2i sourceBounds = tankBounds(pending.sourceTank());
        Rect2i targetBounds = tankBounds(pending.targetTank());
        long startMs = System.currentTimeMillis();
        switch (pending.action()) {
            case SWAP -> {
                long duration = NullShortcutActionAnimations.tankSwapFlowDurationMs(
                        pending.sourceBefore().amount(),
                        pending.targetBefore().amount(),
                        menu.getDankInventory().getFluidCapacity()
                );
                tankAnimations.add(new TankVisualAnimation(
                        pending.action(), pending.sourceTank(), pending.targetTank(), pending.sourceBefore(), pending.targetBefore(),
                        tankContents(pending.sourceTank()), tankContents(pending.targetTank()), startMs, duration
                ));
            }
            case MERGE -> tankAnimations.add(new TankVisualAnimation(
                    pending.action(), pending.sourceTank(), pending.targetTank(), pending.sourceBefore(), pending.targetBefore(),
                    tankContents(pending.sourceTank()), tankContents(pending.targetTank()), startMs, NullShortcutActionAnimations.TANK_MERGE_MS
            ));
            case CLEAR -> {
                tankAnimations.add(new TankVisualAnimation(
                        pending.action(), pending.sourceTank(), pending.targetTank(), pending.sourceBefore(), pending.targetBefore(),
                        TankContents.EMPTY, TankContents.EMPTY, startMs, NullShortcutActionAnimations.DELETE_MS
                ));
                shortcutAnimations.startDelete(pending.targetTank(), ItemStack.EMPTY, targetBounds, pending.targetBefore().tint());
            }
            case SELECT -> shortcutAnimations.startSelectPixelPad(pending.targetTank(), targetBounds);
            case SORT, CYCLE_FORWARD, CYCLE_BACKWARD -> { }
        }
        cancelPendingFor(pending.action());
        if (pending.action() != NullStorageAction.SORT) {
            shortcutController.clearArmed(actionFor(pending.action()));
        }
    }

    private void renderSelectedTank(GuiGraphicsExtractor graphics) {
        int selected = menu.getDankInventory().getSelectedSlot();
        if (selected < 0 || selected >= tankWindows.size()) {
            return;
        }
        Rect2i bounds = tankBounds(selected);
        graphics.fillGradient(bounds.getX() - 1, bounds.getY() - 1, bounds.getX() + bounds.getWidth() + 1, bounds.getY() + bounds.getHeight() + 1, selectedPaletteColor(0x48), selectedPaletteColor(0x18));
        graphics.outline(bounds.getX() - 1, bounds.getY() - 1, bounds.getWidth() + 2, bounds.getHeight() + 2, selectedPaletteColor(0xFF));
    }

    private int selectedPaletteColor(int alpha) {
        int rgb = switch (menu.getTier()) {
            case REDSTONE -> 0xD44848;
            case LAPIS -> 0x4878D4;
            case IRON -> 0xD8DCE5;
            case GOLD -> 0xE7B623;
            case DIAMOND -> 0x42C8D8;
            case EMERALD -> 0x3ED47A;
            case CREATIVE -> 0xC767E8;
        };
        return (alpha << 24) | rgb;
    }

    private void renderTankActionContents(GuiGraphicsExtractor graphics) {
        long now = System.currentTimeMillis();
        for (TankVisualAnimation animation : tankAnimations) {
            long elapsed = Math.max(0L, now - animation.startMs());
            if (animation.action() == NullStorageAction.SWAP) {
                NullShortcutActionAnimations.TankSwapFlowFrame frame = NullShortcutActionAnimations.tankSwapFlowFrame(
                        animation.sourceBefore().amount(), animation.targetBefore().amount(), elapsed, animation.durationMs());
                if (frame.sourceDrainAmount() > 0L || frame.destinationDrainAmount() > 0L) {
                    renderTankSnapshot(graphics, animation.sourceTank(), animation.sourceBefore(), frame.sourceDrainAmount());
                    renderTankSnapshot(graphics, animation.targetTank(), animation.targetBefore(), frame.destinationDrainAmount());
                } else {
                    renderTankSnapshot(graphics, animation.sourceTank(), animation.targetBefore(), frame.destinationFillAmount());
                    renderTankSnapshot(graphics, animation.targetTank(), animation.sourceBefore(), frame.sourceFillAmount());
                }
            } else if (animation.action() == NullStorageAction.MERGE) {
                int sourceAmount = NullShortcutActionAnimations.tankMergeAmount(
                        saturatedInt(animation.sourceBefore().amount()), saturatedInt(animation.sourceAfter().amount()), elapsed);
                int targetAmount = NullShortcutActionAnimations.tankMergeAmount(
                        saturatedInt(animation.targetBefore().amount()), saturatedInt(animation.targetAfter().amount()), elapsed);
                renderTankSnapshot(graphics, animation.sourceTank(), animation.sourceBefore(), sourceAmount);
                renderTankSnapshot(graphics, animation.targetTank(), animation.targetAfter(), targetAmount);
            }
        }
        tankAnimations.removeIf(animation -> now - animation.startMs() >= animation.durationMs());
    }

    private void renderTankSnapshot(GuiGraphicsExtractor graphics, int tankIndex, TankContents contents, long amount) {
        if (amount <= 0L || contents.isEmpty() || tankIndex < 0 || tankIndex >= tankWindows.size()) {
            return;
        }
        int capacity = menu.getDankInventory().getFluidCapacity();
        if (!contents.fluid().isEmpty()) {
            renderFluidInTank(graphics, tankWindows.get(tankIndex), contents.fluid().copyWithAmount(saturatedInt(amount)), capacity);
        } else if (!contents.chemical().isEmpty()) {
            renderChemicalInTank(graphics, tankWindows.get(tankIndex), contents.chemical().copyWithAmount(amount), capacity);
        }
    }

    private boolean isTankSuppressed(int tankIndex) {
        long now = System.currentTimeMillis();
        for (TankVisualAnimation animation : tankAnimations) {
            if (animation.active(now) && (animation.sourceTank() == tankIndex || animation.targetTank() == tankIndex)) {
                return true;
            }
        }
        return false;
    }

    private TankContents tankContents(int tankIndex) {
        if (tankIndex < 0 || tankIndex >= menu.getStorageSlotCount()) {
            return TankContents.EMPTY;
        }
        return new TankContents(
                menu.getDankInventory().getFluidInSlot(tankIndex).copy(),
                menu.getDankInventory().getChemicalInSlot(tankIndex).copy()
        );
    }

    private Rect2i tankBounds(int tankIndex) {
        if (tankIndex < 0 || tankIndex >= tankWindows.size()) {
            return new Rect2i(0, 0, 1, 1);
        }
        Rect2i relative = tankWindows.get(tankIndex);
        return new Rect2i(leftPos + relative.getX(), topPos + relative.getY(), relative.getWidth(), relative.getHeight());
    }

    private boolean hasPendingAction(NullShortcutController.Action action) {
        return switch (action) {
            case SWAP -> pendingSwapTank >= 0;
            case MERGE -> pendingMergeTank >= 0;
            case CLEAR -> pendingClearTank >= 0;
            case SELECT, CYCLE -> false;
        };
    }

    private void cancelPendingExcept(NullShortcutController.Action action) {
        if (action != NullShortcutController.Action.SWAP) pendingSwapTank = -1;
        if (action != NullShortcutController.Action.MERGE) pendingMergeTank = -1;
        if (action != NullShortcutController.Action.CLEAR) clearPendingClear();
    }

    private void cancelPendingFor(NullStorageAction action) {
        switch (action) {
            case SWAP -> pendingSwapTank = -1;
            case MERGE -> pendingMergeTank = -1;
            case CLEAR -> clearPendingClear();
            default -> { }
        }
    }

    private void clearPendingClear() {
        clearConfirm.close();
        pendingClearTank = -1;
        pendingClearContents = TankContents.EMPTY;
    }

    private void cancelAllPendingActions() {
        pendingSwapTank = -1;
        pendingMergeTank = -1;
        clearPendingClear();
    }

    private static NullShortcutController.Action actionFor(NullStorageAction action) {
        return switch (action) {
            case SWAP -> NullShortcutController.Action.SWAP;
            case MERGE -> NullShortcutController.Action.MERGE;
            case CLEAR -> NullShortcutController.Action.CLEAR;
            case SELECT -> NullShortcutController.Action.SELECT;
            case CYCLE_FORWARD, CYCLE_BACKWARD -> NullShortcutController.Action.CYCLE;
            case SORT -> NullShortcutController.Action.SWAP;
        };
    }

    private static int saturatedInt(long value) {
        return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, value));
    }

    private void renderTankContents(GuiGraphicsExtractor graphics) {
        int capacity = menu.getDankInventory().getFluidCapacity();
        if (capacity <= 0) {
            return;
        }

        for (int slotIndex = 0; slotIndex < tankWindows.size() && slotIndex < menu.getStorageSlotCount(); slotIndex++) {
            if (isTankSuppressed(slotIndex)) {
                continue;
            }
            FluidStack fluidStack = menu.getDankInventory().getFluidInSlot(slotIndex);
            if (!fluidStack.isEmpty()) {
                renderFluidInTank(graphics, tankWindows.get(slotIndex), fluidStack, capacity);
                continue;
            }
            StoredChemical chemicalStack = menu.getDankInventory().getChemicalInSlot(slotIndex);
            if (!chemicalStack.isEmpty()) {
                renderChemicalInTank(graphics, tankWindows.get(slotIndex), chemicalStack, capacity);
            }
        }
    }

    private void renderFluidInTank(GuiGraphicsExtractor graphics, Rect2i tankWindow, FluidStack fluidStack, int capacity) {
        StoredFluidVisual visual = StoredFluidVisual.of(fluidStack);
        Rect2i fillWindow = visibleFillWindow(tankWindow);
        int tankWidth = fillWindow.getWidth();
        int tankHeight = fillWindow.getHeight();
        int fillHeight = Math.max(1, Math.round(tankHeight * Math.min(1.0F, fluidStack.getAmount() / (float) capacity)));
        int drawX = leftPos + fillWindow.getX();
        int drawY = topPos + fillWindow.getY() + (tankHeight - fillHeight);

        if (visual.sprite() == null) {
            graphics.fill(drawX, drawY, drawX + tankWidth, topPos + fillWindow.getY() + tankHeight, visual.tint());
            return;
        }
        for (int offsetY = 0; offsetY < fillHeight; offsetY += 16) {
            int drawHeight = Math.min(16, fillHeight - offsetY);
            graphics.blitSprite(GuiPipeline.TEXTURED, visual.sprite(), drawX, drawY + offsetY, tankWidth, drawHeight, visual.tint());
        }
    }

    private Rect2i visibleFillWindow(Rect2i tankWindow) {
        int insetX = theme.isLegacy() ? TANK_FILL_INSET_X : 1;
        int insetY = theme.isLegacy() ? TANK_FILL_INSET_Y : 1;
        int x = tankWindow.getX() + insetX;
        int y = tankWindow.getY() + insetY;
        int width = Math.max(1, tankWindow.getWidth() - (insetX * 2));
        int height = Math.max(1, tankWindow.getHeight() - (insetY * 2));
        return new Rect2i(x, y, width, height);
    }

    private void renderChemicalInTank(GuiGraphicsExtractor graphics, Rect2i tankWindow, StoredChemical chemicalStack, int capacity) {
        Rect2i fillWindow = visibleFillWindow(tankWindow);
        int tankWidth = fillWindow.getWidth();
        int tankHeight = fillWindow.getHeight();
        int fillHeight = Math.max(1, Math.round(tankHeight * Math.min(1.0F, chemicalStack.amount() / (float) capacity)));
        int drawX = leftPos + fillWindow.getX();
        int drawY = topPos + fillWindow.getY() + (tankHeight - fillHeight);

        TextureAtlasSprite sprite = MekanismClientCompat.getChemicalSprite(chemicalStack);
        if (sprite == null) {
            int tint = ensureOpaque(chemicalStack.tint());
            graphics.fill(drawX, drawY, drawX + tankWidth, topPos + fillWindow.getY() + tankHeight, tint == 0 ? 0xFFFFFFFF : tint);
            return;
        }

        int color = ensureOpaque(chemicalStack.tint());
        if (color == 0) {
            color = 0xFFFFFFFF;
        }
        for (int offsetY = 0; offsetY < fillHeight; offsetY += 16) {
            int drawHeight = Math.min(16, fillHeight - offsetY);
            graphics.blitSprite(GuiPipeline.TEXTURED, sprite, drawX, drawY + offsetY, tankWidth, drawHeight, color);
        }
    }

    private void renderTankTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int tankIndex = getTankIndexAt(mouseX, mouseY);
        if (tankIndex < 0 || tankIndex >= menu.getStorageSlotCount()) {
            return;
        }

        FluidStack fluidStack = menu.getDankInventory().getFluidInSlot(tankIndex);
        StoredChemical chemicalStack = menu.getDankInventory().getChemicalInSlot(tankIndex);
        if (fluidStack.isEmpty() && chemicalStack.isEmpty()) {
            graphics.setComponentTooltipForNextFrame(
                    font,
                    List.of(
                            Component.translatable("dn.empty.desc"),
                            Component.translatable("dn.capacity.desc").append(": ").append(Component.literal(fluidCapacityText())),
                            Component.translatable(chemicalTransferHintKey()),
                            Component.translatable("dn.shift_click_clear_tank.desc")
                    ),
                    mouseX,
                    mouseY
            );
            return;
        }

        graphics.setComponentTooltipForNextFrame(
                font,
                List.of(
                        fluidStack.isEmpty() ? chemicalStack.getHoverName() : fluidStack.getHoverName(),
                        Component.translatable("dn.amount.desc").append(": ").append(Component.literal(fluidAmountText(fluidStack, chemicalStack))),
                        Component.translatable("dn.capacity.desc").append(": ").append(Component.literal(fluidCapacityText())),
                        Component.translatable("dn.shift_click_clear_tank.desc")
                ),
                mouseX,
                mouseY
        );
    }

    private void renderSideButtons(GuiGraphicsExtractor graphics) {
        if (!theme.isLegacy()) {
            drawTab(graphics, railTop(), (x, y) -> theme.railTab(graphics, x, y, NullTheme.RailGlyph.INFO));
            drawTab(graphics, railTop() + 21, (x, y) -> theme.railTab(graphics, x, y, menu.getDankInventory().getTransferOutputMode().isLocked()
                    ? NullTheme.RailGlyph.LOCK_ON : NullTheme.RailGlyph.LOCK_OFF));
            drawTab(graphics, railTop() + 42, (x, y) -> theme.railTab(graphics, x, y, NullTheme.RailGlyph.UPGRADE));
            if (menu.hasUpgrade(DeepNullUpgradeType.STONE_GENERATOR)) {
                drawTab(graphics, railTop() + 63, (x, y) -> theme.railTab(graphics, x, y, NullTheme.RailGlyph.STONE_GENERATOR));
            }
            if (isDocked()) {
                drawTab(graphics, dockSidesButtonY(), (x, y) -> theme.railTab(graphics, x, y, NullTheme.RailGlyph.DOCK_SIDES));
                drawTab(graphics, dockAccessButtonY(), (x, y) -> theme.railTab(graphics, x, y, NullTheme.RailGlyph.DOCK_ACCESS));
            }
            drawTab(graphics, themeButtonY(), (x, y) -> ThemeSwitch.renderButton(graphics, theme, x, y));
            return;
        }
        if (isDocked()) {
            drawTab(graphics, dockSidesButtonY(), (x, y) -> NullTheme.legacyTab(graphics, DOCK_SIDES_BUTTON_TEXTURE, x, y, 0.0F, 0.0F,
                    NullTheme.LEGACY_RAIL_WIDTH, NullTheme.LEGACY_RAIL_HEIGHT, NullTheme.LEGACY_RAIL_WIDTH, NullTheme.LEGACY_RAIL_HEIGHT));
            drawTab(graphics, dockAccessButtonY(), (x, y) -> NullTheme.legacyTab(graphics, DOCK_ACCESS_BUTTON_TEXTURE, x, y, 0.0F, 0.0F,
                    NullTheme.LEGACY_RAIL_WIDTH, NullTheme.LEGACY_RAIL_HEIGHT, NullTheme.LEGACY_RAIL_WIDTH, NullTheme.LEGACY_RAIL_HEIGHT));
        }
        drawTab(graphics, themeButtonY(), (x, y) -> ThemeSwitch.renderButton(graphics, theme, x, y));
        drawTab(graphics, railTop(), (x, y) -> NullTheme.legacyTab(graphics, INFO_BUTTON_TEXTURE, x, y, TAB_BUTTON_U, INFO_BUTTON_V, TAB_BUTTON_WIDTH, TAB_BUTTON_HEIGHT, 256, 256));
        drawTab(graphics, railTop() + 21, (x, y) -> NullTheme.legacyTab(graphics,
                menu.getDankInventory().getTransferOutputMode().isLocked() ? LOCK_BUTTON_ON_TEXTURE : LOCK_BUTTON_OFF_TEXTURE,
                x, y, TAB_BUTTON_U, LOCK_BUTTON_V, TAB_BUTTON_WIDTH, TAB_BUTTON_HEIGHT, 256, 256));
        drawTab(graphics, railTop() + 42, (x, y) -> NullTheme.legacyTab(graphics, UPGRADE_BUTTON_TEXTURE, x, y, TAB_BUTTON_U, UPGRADE_BUTTON_V, TAB_BUTTON_WIDTH, TAB_BUTTON_HEIGHT, 256, 256));
        if (menu.hasUpgrade(DeepNullUpgradeType.STONE_GENERATOR)) {
            drawTab(graphics, railTop() + 63, (x, y) -> NullTheme.legacyTab(graphics, STONE_BUTTON_TEXTURE, x, y, TAB_BUTTON_U, STONE_BUTTON_V, TAB_BUTTON_WIDTH, TAB_BUTTON_HEIGHT, 256, 256));
        }
    }

    /** Draws one side tab; a tab in the left overflow column is mirrored about the panel's centre. */
    private void drawTab(GuiGraphicsExtractor graphics, int logicalY, TabDraw draw) {
        boolean left = isLeftTab(logicalY);
        NullTheme.setLeftTab(left);
        try {
            draw.draw(tabX(logicalY), tabY(logicalY));
        } finally {
            NullTheme.setLeftTab(false);
        }
    }

    @FunctionalInterface
    private interface TabDraw {
        void draw(int x, int y);
    }

    private void renderSideButtonTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (isWithinTab(mouseX, mouseY, themeButtonY())) {
            graphics.setTooltipForNextFrame(font, ThemeSwitch.tooltip(theme), mouseX, mouseY);
        } else if (isWithinTab(mouseX, mouseY, railTop())) {
            graphics.setTooltipForNextFrame(font, Component.translatable("dn.info.desc"), mouseX, mouseY);
        } else if (isWithinTab(mouseX, mouseY, railTop() + 21)) {
            graphics.setTooltipForNextFrame(font, transferLockLabel(), mouseX, mouseY);
        } else if (isWithinTab(mouseX, mouseY, railTop() + 42)) {
            graphics.setTooltipForNextFrame(font, Component.translatable("dn.upgrades_screen.desc"), mouseX, mouseY);
        } else if (menu.hasUpgrade(DeepNullUpgradeType.STONE_GENERATOR)
                && isWithinTab(mouseX, mouseY, railTop() + 63)) {
            graphics.setTooltipForNextFrame(font, Component.translatable("upgrade.stone_generator_upgrade.installed"), mouseX, mouseY);
        } else if (isDocked() && isWithinTab(mouseX, mouseY, dockSidesButtonY())) {
            graphics.setTooltipForNextFrame(font, Component.translatable("dn.dock_side.tab"), mouseX, mouseY);
        } else if (isDocked() && isWithinTab(mouseX, mouseY, dockAccessButtonY())) {
            graphics.setTooltipForNextFrame(font, Component.translatable("dn.dock_access.tab"), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        Rect2i area = getInfoPanelArea();
        if (scrollY != 0 && infoPanelOpen && isWithin(mouseX, mouseY, area.getX(), area.getY(), area.getWidth(), area.getHeight())) {
            infoScroll.wheel(scrollY);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private void renderInfoPanel(GuiGraphicsExtractor graphics) {
        Rect2i area = getInfoPanelArea();
        int panelX = area.getX();
        int panelWidth = area.getWidth();
        int panelY = topPos + 4;
        int tankIndex = getContextTankIndex();
        ThemedParts.sidePanel(graphics, theme, INFO_TAB_TEXTURE, panelX, panelY, panelWidth);
        InfoPanelScroll.fittedText(graphics, font, infoPanelTitle(), panelX + 14, panelY + 12, panelWidth - 22, theme.titleColor());
        infoTextScale = InfoPanelScroll.textScale(panelWidth, minecraft.getWindow().getGuiScale());
        try {
            infoScroll.draw(graphics, tankIndex, panelX + INFO_PANEL_PADDING, panelY + 30, panelX + panelWidth - INFO_PANEL_PADDING,
                    panelY + INFO_TAB_HEIGHT - INFO_PANEL_PADDING,
                    y -> renderInfoBody(graphics, tankIndex, panelX + InfoPanelScroll.textInset(panelWidth), y, panelWidth));
        } finally {
            infoTextScale = 1F;
        }
    }

    private int renderInfoBody(GuiGraphicsExtractor graphics, int tankIndex, int textX, int lineY, int panelWidth) {
        int textWidth = InfoPanelScroll.textWidth(panelWidth);
        FluidStack fluidStack = tankIndex >= 0 && tankIndex < menu.getStorageSlotCount()
                ? menu.getDankInventory().getFluidInSlot(tankIndex)
                : FluidStack.EMPTY;
        StoredChemical chemicalStack = tankIndex >= 0 && tankIndex < menu.getStorageSlotCount()
                ? menu.getDankInventory().getChemicalInSlot(tankIndex)
                : StoredChemical.EMPTY;

        if (fluidStack.isEmpty() && chemicalStack.isEmpty()) {
            lineY = drawWrapped(graphics, Component.translatable("dn.fluid_hover_for_details.desc"), textX, lineY, textWidth, theme.text(0xFFC9D0DB));
            lineY += 4;
            lineY = drawWrapped(graphics, Component.translatable("dn.left_click_select_tank.desc"), textX, lineY, textWidth, theme.text(0xFF99A5B5));
            lineY = drawWrapped(graphics, Component.translatable("dn.shift_click_clear_tank.desc"), textX, lineY, textWidth, theme.text(0xFF99A5B5));
            return drawWrapped(graphics, Component.translatable(chemicalTransferHintKey()), textX, lineY, textWidth, theme.text(0xFF99A5B5));
        }

        lineY = drawWrapped(graphics, fluidStack.isEmpty() ? chemicalStack.getHoverName() : fluidStack.getHoverName(), textX, lineY, textWidth, theme.text(0xFFFFFFFF));
        lineY += 4;
        lineY = drawWrapped(graphics, Component.translatable("dn.amount.desc").append(": ").append(Component.literal(fluidAmountText(fluidStack, chemicalStack))), textX, lineY, textWidth, theme.text(0xFFE8EDF5));
        lineY = drawWrapped(graphics, Component.translatable("dn.capacity.desc").append(": ").append(Component.literal(fluidCapacityText())), textX, lineY, textWidth, theme.text(0xFFE8EDF5));
        lineY += 4;
        lineY = drawWrapped(graphics, Component.translatable("dn.left_click_select_tank.desc"), textX, lineY, textWidth, theme.text(0xFF99A5B5));
        return drawWrapped(graphics, Component.translatable("dn.shift_click_clear_tank.desc"), textX, lineY, textWidth, theme.text(0xFF99A5B5));
    }

    private void renderStoneGeneratorPanel(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int panelX = infoPanelX();
        int panelY = topPos + 4;
        int textX = panelX + 14;
        int lineY = panelY + 12;

        ThemedParts.sidePanel(graphics, theme, INFO_TAB_TEXTURE, panelX, panelY, INFO_TAB_WIDTH);
        graphics.text(font, Component.translatable("dn.stone_generator.title"), textX, lineY, theme.titleColor(), false);
        int closeX = panelX + INFO_TAB_WIDTH - ThemedParts.closeSize(theme) - 8;
        ThemedParts.closeButton(graphics, theme, closeX, panelY + 11,
                isWithin(mouseX, mouseY, closeX, panelY + 11, ThemedParts.closeSize(theme), ThemedParts.closeSize(theme)));
        graphics.text(font, Component.translatable("dn.stone_generator_select.desc"), textX, panelY + STONE_PANEL_LABEL_Y, theme.text(0xFFC9D0DB), false);

        StoneGeneratorVariant selected = menu.getStoneGeneratorVariant();
        int startX = textX;
        int startY = panelY + STONE_GRID_START_Y;
        for (int index = 0; index < StoneGeneratorVariant.values().length; index++) {
            StoneGeneratorVariant variant = StoneGeneratorVariant.values()[index];
            int x = startX + (index % STONE_GRID_COLUMNS) * STONE_GRID_SPACING;
            int y = startY + (index / STONE_GRID_COLUMNS) * STONE_GRID_SPACING;
            graphics.item(variant.stack(), x, y);
            if (variant == selected) {
                graphics.outline(x - 1, y - 1, 18, 18, 0xFFE7F2FF);
            }
        }

        int detailY = startY + 54;
        drawWrapped(graphics, Component.translatable("dn.stone_generator_rate.desc", menu.getDankInventory().getStoneGenerationRate()), textX, detailY, INFO_PANEL_WIDTH - 24, theme.text(0xFFE8EDF5));
    }

    private Component infoPanelTitle() {
        return Component.translatable("item.deepnullreforged.damp_null_" + menu.getTier().ordinalId());
    }

    private int getContextTankIndex() {
        if (hoveredTankIndex >= 0 && hoveredTankIndex < menu.getStorageSlotCount()) {
            return hoveredTankIndex;
        }
        int selectedSlot = menu.getDankInventory().getSelectedSlot();
        return selectedSlot >= 0 && selectedSlot < menu.getStorageSlotCount() ? selectedSlot : -1;
    }

    private String fluidCapacityText() {
        int capacity = menu.getDankInventory().getFluidCapacity();
        return capacity == Integer.MAX_VALUE ? Component.translatable("dn.infinite.desc").getString() : capacity + " mB";
    }

    private String fluidAmountText(FluidStack fluidStack, StoredChemical chemicalStack) {
        return menu.getTier().creative()
                ? Component.translatable("dn.infinite.desc").getString()
                : (!fluidStack.isEmpty() ? fluidStack.getAmount() : chemicalStack.amount()) + " mB";
    }

    private String chemicalTransferHintKey() {
        return menu.hasUpgrade(DeepNullUpgradeType.GAS) && ModList.get().isLoaded("mekanism")
                ? "dn.chemical_transfer_only.desc"
                : "dn.fluid_empty_hint.desc";
    }

    private int infoButtonX() {
        return theme.railX(leftPos, imageWidth);
    }

    /** How far the rail reaches past the panel's right edge. */
    private int railReach() {
        return theme.isLegacy() ? TAB_BUTTON_WIDTH : infoButtonX() + theme.railWidth() + 1 - leftPos - imageWidth;
    }

    private int tabCount() {
        return 3 + (menu.hasUpgrade(DeepNullUpgradeType.STONE_GENERATOR) ? 1 : 0) + (isDocked() ? 2 : 0) + 1;
    }

    /** How many tabs fit along the panel's right edge; the rest go to a column on the left. */
    private int rightTabCount() {
        return Math.min(tabCount(), Math.max(1, (imageHeight - theme.railHeight()) / 21 + 1));
    }

    private int leftTabCount() {
        return tabCount() - rightTabCount();
    }

    private int columnTop(int tabs) {
        // Always centred on the screen's height, in every theme and GUI scale.
        return topPos + (imageHeight - ((tabs - 1) * 21 + theme.railHeight())) / 2;
    }

    /** Logical top of the tab list; tabX/tabY place each tab in the right or the left column. */
    private int railTop() {
        return columnTop(tabCount());
    }

    private int tabIndex(int logicalY) {
        return Math.floorDiv(logicalY - railTop(), 21);
    }

    private boolean isLeftTab(int logicalY) {
        return tabIndex(logicalY) >= rightTabCount();
    }

    private int tabX(int logicalY) {
        return isLeftTab(logicalY) ? 2 * leftPos + imageWidth - infoButtonX() - theme.railWidth() : infoButtonX();
    }

    private int tabY(int logicalY) {
        int index = tabIndex(logicalY);
        int right = rightTabCount();
        return index < right ? columnTop(right) + index * 21 : columnTop(tabCount() - right) + (index - right) * 21;
    }

    private boolean isWithinTab(double mouseX, double mouseY, int logicalY) {
        // An open side popup draws over any tab under it, so it takes those clicks and hovers too.
        Rect2i popup = getInfoPanelArea();
        if (popup != null && isWithin(mouseX, mouseY, popup.getX(), popup.getY(), popup.getWidth(), popup.getHeight())) {
            return false;
        }
        return isWithin(mouseX, mouseY, tabX(logicalY), tabY(logicalY), theme.railWidth(), theme.railHeight());
    }

    private int leftTabReach() {
        return leftTabCount() > 0 ? railReach() : 0;
    }

    private int themeButtonY() {
        return dockSidesButtonY() + (isDocked() ? 42 : 0);
    }

    /** The Dock Sides tab follows the Stone Generator tab, on docked DampNulls only. */
    private int dockSidesButtonY() {
        return railTop() + (menu.hasUpgrade(DeepNullUpgradeType.STONE_GENERATOR) ? 84 : 63);
    }

    private int dockAccessButtonY() {
        return dockSidesButtonY() + 21;
    }

    private boolean isDocked() {
        return menu.getDockPos() != null;
    }

    /** Makes room for an open side panel in a narrow window. */
    private void slideForSidePanel() {
        int target = SidePanelSlide.leftPos(width, imageWidth, getInfoPanelArea() != null, railReach(), leftTabReach(), NullShortcutController.LEFT_RAIL_WIDTH);
        int distance = target - leftPos;
        if (distance != 0) {
            leftPos = target;
            updateScreenPositions(); // moves the slot widgets
            SidePanelSlide.moveButtons(children(), distance);
        }
    }

    private int infoPanelX() {
        int rightSide = leftPos + imageWidth + railReach() + 4;
        if (rightSide + INFO_TAB_WIDTH <= width - 4) {
            return rightSide;
        }
        return Math.max(4, leftPos - INFO_TAB_WIDTH - railReach() - 4);
    }

    /** The column of side tabs on the screen's right edge. */
    public Rect2i getSideTabArea() {
        int right = rightTabCount();
        return new Rect2i(infoButtonX(), columnTop(right), theme.railWidth(), (right - 1) * 21 + theme.railHeight());
    }

    /** The column of tabs that didn't fit on the right, beside the panel's left edge; null when there is none. */
    public @org.jetbrains.annotations.Nullable Rect2i getLeftSideTabArea() {
        int left = leftTabCount();
        return left <= 0 ? null
                : new Rect2i(2 * leftPos + imageWidth - infoButtonX() - theme.railWidth(), columnTop(left), theme.railWidth(), (left - 1) * 21 + theme.railHeight());
    }

    /**
     * Tank rectangles for the vanilla themes: 18 px wide columns touching like slots, filling the same height as an
     * item grid of the tier's rows. Up to nine tanks make one row; more are split into equal rows.
     */
    private static List<Rect2i> themedTankWindows(DeepNullMenu menu) {
        var layout = menu.getLayout();
        int count = menu.getStorageSlotCount();
        int tankRows = Math.max(1, (count + 8) / 9);
        int areaHeight = layout.pitch() * menu.getTier().rows();
        int tankHeight = areaHeight / tankRows;
        ArrayList<Rect2i> windows = new ArrayList<>(count);
        for (int tank = 0; tank < count; tank++) {
            int x = layout.storageX() - 1 + (tank % 9) * layout.pitch();
            int y = layout.storageY() - 1 + (tank / 9) * tankHeight;
            windows.add(new Rect2i(x, y, layout.pitch(), tankHeight));
        }
        return List.copyOf(windows);
    }

    public Rect2i getInfoPanelArea() {
        if (!infoPanelOpen && !stonePanelOpen && !(dockSidesOpen && isDocked()) && !(dockAccessOpen && isDocked())) {
            return null;
        }
        if (infoPanelOpen) return InfoPanelScroll.bounds(width, leftPos, imageWidth, topPos + 4, INFO_TAB_WIDTH, INFO_TAB_HEIGHT, railReach());
        return new Rect2i(infoPanelX(), topPos + 4, INFO_TAB_WIDTH, INFO_TAB_HEIGHT);
    }

    public Rect2i getShortcutRailArea() {
        return shortcutController.railArea(leftPos, topPos, imageWidth, imageHeight, SHORTCUT_ACTIONS, getInfoPanelArea());
    }

    private @Nullable StoneGeneratorVariant stoneVariantAt(double mouseX, double mouseY) {
        int panelX = infoPanelX();
        int panelY = topPos + 4;
        int startX = panelX + 14;
        int startY = panelY + STONE_GRID_START_Y;
        for (int index = 0; index < StoneGeneratorVariant.values().length; index++) {
            int x = startX + (index % STONE_GRID_COLUMNS) * STONE_GRID_SPACING;
            int y = startY + (index / STONE_GRID_COLUMNS) * STONE_GRID_SPACING;
            if (isWithin(mouseX, mouseY, x, y, 16, 16)) {
                return StoneGeneratorVariant.values()[index];
            }
        }
        return null;
    }

    private int getTankIndexAt(double mouseX, double mouseY) {
        return tankHitboxes.indexAt(mouseX - leftPos, mouseY - topPos);
    }

    @Override
    protected void updateSlotWidgets() {
        List<net.minecraft.client.gui.components.inventory.SlotWidget> widgets = new ArrayList<>();
        for (net.minecraft.world.inventory.Slot slot : menu.slots) {
            widgets.add(slot instanceof DeepNullMenu.FluidStorageSlot
                    ? new TankSlotWidget(slot)
                    : new net.minecraft.client.gui.components.inventory.SlotWidget(slot, minecraft, imageWidth, leftPos, topPos,
                            net.minecraft.client.gui.components.inventory.SlotWidget.defaultTooltip(minecraft)) {
                        @Override
                        protected void extractTooltipForNextRenderPass(GuiGraphicsExtractor graphics) {
                            // The Clear prompt is modal: no slot tooltip is drawn over it.
                            if (!clearConfirm.isOpen()) {
                                super.extractTooltipForNextRenderPass(graphics);
                            }
                        }
                    });
        }
        setSlotWidgets(widgets);
    }

    /** A fluid slot answers for its whole tank window, so clicks anywhere on the tank reach it. */
    private final class TankSlotWidget extends net.minecraft.client.gui.components.inventory.SlotWidget {
        private TankSlotWidget(net.minecraft.world.inventory.Slot slot) {
            super(slot, DeepNullFluidScreen.this.minecraft, imageWidth, leftPos, topPos,
                    net.minecraft.client.gui.components.inventory.SlotWidget.defaultTooltip(DeepNullFluidScreen.this.minecraft));
        }

        @Override
        protected void extractTooltipForNextRenderPass(GuiGraphicsExtractor graphics) {
            if (!clearConfirm.isOpen()) {
                super.extractTooltipForNextRenderPass(graphics);
            }
        }

        @Override
        public boolean isMouseOver(double mouseX, double mouseY) {
            Rect2i tank = tankHitboxes.forSlot(slot().x, slot().y);
            if (tank == null) {
                return super.isMouseOver(mouseX, mouseY);
            }
            return isActive() && TankHitboxes.contains(tank, mouseX - leftPos, mouseY - topPos)
                    && DeepNullFluidScreen.this.minecraft.getLastInputType().isMouse();
        }
    }

    @Override
    protected boolean isHovering(int left, int top, int width, int height, double mouseX, double mouseY) {
        Rect2i tank = width == 16 && height == 16 ? tankHitboxes.forSlot(left, top) : null;
        return tank == null ? super.isHovering(left, top, width, height, mouseX, mouseY)
                : TankHitboxes.contains(tank, mouseX - leftPos, mouseY - topPos);
    }

    private List<Rect2i> resolveTankWindows(Identifier texture, int expectedCount) {
        List<Rect2i> detected = TANK_WINDOW_CACHE.computeIfAbsent(texture, this::detectTankWindows);
        if (detected.size() == expectedCount) {
            return detected;
        }

        DeepNullReforged.LOGGER.warn("Expected {} DampNull tank windows in {}, found {}", expectedCount, texture, detected.size());
        return fallbackTankWindows();
    }

    private List<Rect2i> detectTankWindows(Identifier texture) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) {
            return List.of();
        }

        Optional<Resource> resource = minecraft.getResourceManager().getResource(texture);
        if (resource.isEmpty()) {
            return List.of();
        }

        try (var stream = resource.get().open();
             NativeImage image = NativeImage.read(stream)) {
            return measureTankWindows(image);
        } catch (IOException exception) {
            DeepNullReforged.LOGGER.warn("Failed to detect DampNull tank windows from {}", texture, exception);
            return List.of();
        }
    }

    private List<Rect2i> measureTankWindows(NativeImage image) {
        int width = Math.min(image.getWidth(), TANK_SCAN_MAX_X);
        int height = Math.min(image.getHeight(), TANK_SCAN_MAX_Y);
        boolean[] visited = new boolean[width * height];
        List<Rect2i> windows = new ArrayList<>();

        for (int y = TANK_SCAN_MIN_Y; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int index = y * width + x;
                if (visited[index] || !isTankInterior(image.getPixel(x, y))) {
                    continue;
                }

                int minX = x;
                int maxX = x;
                int minY = y;
                int maxY = y;
                ArrayDeque<int[]> queue = new ArrayDeque<>();
                queue.add(new int[]{x, y});
                visited[index] = true;

                while (!queue.isEmpty()) {
                    int[] point = queue.removeFirst();
                    int currentX = point[0];
                    int currentY = point[1];
                    if (currentX < minX) minX = currentX;
                    if (currentX > maxX) maxX = currentX;
                    if (currentY < minY) minY = currentY;
                    if (currentY > maxY) maxY = currentY;

                    visitNeighbor(image, width, height, visited, queue, currentX + 1, currentY);
                    visitNeighbor(image, width, height, visited, queue, currentX - 1, currentY);
                    visitNeighbor(image, width, height, visited, queue, currentX, currentY + 1);
                    visitNeighbor(image, width, height, visited, queue, currentX, currentY - 1);
                }

                int boxWidth = maxX - minX + 1;
                int boxHeight = maxY - minY + 1;
                if (boxWidth >= TANK_MIN_WIDTH && boxWidth <= TANK_MAX_WIDTH && boxHeight >= TANK_MIN_HEIGHT) {
                    windows.add(new Rect2i(minX, minY, boxWidth, boxHeight));
                }
            }
        }

        windows.sort((left, right) -> {
            int yCompare = Integer.compare(left.getY(), right.getY());
            return yCompare != 0 ? yCompare : Integer.compare(left.getX(), right.getX());
        });
        return List.copyOf(windows);
    }

    private void visitNeighbor(
            NativeImage image,
            int width,
            int height,
            boolean[] visited,
            ArrayDeque<int[]> queue,
            int x,
            int y
    ) {
        if (x < 0 || x >= width || y < TANK_SCAN_MIN_Y || y >= height) {
            return;
        }
        int index = y * width + x;
        if (visited[index] || !isTankInterior(image.getPixel(x, y))) {
            return;
        }
        visited[index] = true;
        queue.addLast(new int[]{x, y});
    }

    private boolean isTankInterior(int pixel) {
        int alpha = ARGB.alpha(pixel);
        int red = ARGB.red(pixel);
        int green = ARGB.green(pixel);
        int blue = ARGB.blue(pixel);
        return alpha > 240 && Math.max(red, Math.max(green, blue)) <= TANK_INTERIOR_THRESHOLD;
    }

    private static int ensureOpaque(int tint) {
        return (tint >>> 24) == 0 ? tint | 0xFF000000 : tint;
    }


    private List<Rect2i> fallbackTankWindows() {
        ArrayList<Rect2i> fallback = new ArrayList<>(menu.getStorageSlotCount());
        for (int slotIndex = 0; slotIndex < menu.getStorageSlotCount(); slotIndex++) {
            int row = slotIndex / 9;
            int column = slotIndex % 9;
            int x = 9 + column * 21;
            int y = 19 + row * 21;
            fallback.add(new Rect2i(x, y, 16, 24));
        }
        return List.copyOf(fallback);
    }

    private int drawWrapped(GuiGraphicsExtractor graphics, Component component, int x, int y, int maxWidth, int color) {
        return InfoPanelScroll.drawWrapped(graphics, font, component, x, y, maxWidth, color, INFO_PANEL_LINE_HEIGHT, infoTextScale);
    }

    private Component transferLockLabel() {
        return ClientUiText.transferOutputModeMessage(true, menu.getDankInventory().getTransferOutputMode());
    }

    public TransferOutputMode toggleTransferOutputMode() {
        TransferOutputMode next = menu.getDankInventory().cycleTransferOutputMode();
        PacketDistributor.sendToServer(new DeepNullPayloads.MenuTransferModePayload(next.ordinal()));
        return next;
    }

    public TransferDirectionMode toggleTransferDirectionMode() {
        TransferDirectionMode next = menu.getDankInventory().cycleTransferDirectionMode();
        PacketDistributor.sendToServer(new DeepNullPayloads.MenuTransferDirectionPayload(next.ordinal()));
        return next;
    }

    @Override
    public void removed() {
        shortcutAnimations.clear();
        tankAnimations.clear();
        pendingTankActions.clear();
        cancelAllPendingActions();
        shortcutController.clearAll();
        super.removed();
    }

    private record PendingTankAction(
            NullStorageAction action,
            int sourceTank,
            int targetTank,
            TankContents sourceBefore,
            TankContents targetBefore
    ) {
    }

    private record TankVisualAnimation(
            NullStorageAction action,
            int sourceTank,
            int targetTank,
            TankContents sourceBefore,
            TankContents targetBefore,
            TankContents sourceAfter,
            TankContents targetAfter,
            long startMs,
            long durationMs
    ) {
        boolean active(long now) {
            return now - startMs < durationMs;
        }
    }

    private record TankContents(FluidStack fluid, StoredChemical chemical) {
        private static final TankContents EMPTY = new TankContents(FluidStack.EMPTY, StoredChemical.EMPTY);

        boolean isEmpty() {
            return fluid.isEmpty() && chemical.isEmpty();
        }

        long amount() {
            return !fluid.isEmpty() ? fluid.getAmount() : chemical.amount();
        }

        int tint() {
            if (!fluid.isEmpty()) {
                return StoredFluidVisual.of(fluid).tint();
            }
            return ensureOpaque(chemical.tint());
        }

        boolean matches(TankContents other) {
            if (other == null || fluid.isEmpty() != other.fluid.isEmpty() || chemical.isEmpty() != other.chemical.isEmpty()) {
                return false;
            }
            boolean sameFluid = fluid.isEmpty() || (fluid.getAmount() == other.fluid.getAmount()
                    && FluidStack.isSameFluidSameComponents(fluid, other.fluid));
            boolean sameChemical = chemical.isEmpty() || (chemical.amount() == other.chemical.amount()
                    && chemical.chemicalId().equals(other.chemical.chemicalId())
                    && chemical.iconPath().equals(other.chemical.iconPath())
                    && chemical.tint() == other.chemical.tint()
                    && chemical.translationKey().equals(other.chemical.translationKey())
                    && chemical.gaseous() == other.chemical.gaseous());
            return sameFluid && sameChemical;
        }
    }

    private static int imageHeightFor(DeepNullMenu menu) {
        return menu.getLayout().height(menu.getTier().rows());
    }

    private boolean isShiftDown() {
        return minecraft != null && minecraft.hasShiftDown();
    }

    private static boolean isWithin(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
