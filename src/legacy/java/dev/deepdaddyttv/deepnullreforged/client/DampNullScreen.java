package dev.deepdaddyttv.deepnullreforged.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.NullStorageAction;
import dev.deepdaddyttv.deepnullreforged.menu.DampNullMenu;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullLayout;
import dev.deepdaddyttv.deepnullreforged.network.DampNullTankClickPacket;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullNetwork;
import dev.deepdaddyttv.deepnullreforged.network.HeldNullActionPacket;
import dev.deepdaddyttv.deepnullreforged.network.OpenMenuViewPacket;
import dev.deepdaddyttv.deepnullreforged.network.StorageActionPacket;
import dev.deepdaddyttv.deepnullreforged.network.StorageActionResultPacket;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.client.renderer.texture.NativeImage;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.PlayerContainer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IReorderingProcessor;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.fluids.FluidAttributes;
import net.minecraftforge.fluids.FluidStack;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The DampNull tank screen (main line): tanks read from the GUI texture, the selected tank, hover and Info details,
 * the Swap/Merge/Clear/Select rail with the Clear prompt, and the Info, transfer-lock and Upgrades tabs.
 */
public class DampNullScreen extends ContainerScreen<DampNullMenu> {
    private static final List<NullShortcutController.Action> SHORTCUT_ACTIONS = Arrays.asList(
            NullShortcutController.Action.SWAP,
            NullShortcutController.Action.MERGE,
            NullShortcutController.Action.CLEAR,
            NullShortcutController.Action.SELECT
    );
    private static final ResourceLocation INFO_BUTTON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_info_button.png");
    private static final ResourceLocation INFO_TAB_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_info_tab.png");
    private static final ResourceLocation LOCK_BUTTON_OFF_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_lock_button_off.png");
    private static final ResourceLocation LOCK_BUTTON_ON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_lock_button_on.png");
    private static final ResourceLocation UPGRADE_BUTTON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_upgrade_button.png");
    private static final int TAB_BUTTON_U = 98;
    private static final int INFO_BUTTON_V = 16;
    private static final int LOCK_BUTTON_V = 37;
    private static final int UPGRADE_BUTTON_V = 37;
    private static final int TAB_BUTTON_WIDTH = 13;
    private static final int TAB_BUTTON_HEIGHT = 19;
    private static final int INFO_BUTTON_Y = 38;
    private static final int LOCK_BUTTON_Y = 59;
    private static final int UPGRADE_BUTTON_Y = 80;
    private static final int INFO_TAB_U = 105;
    private static final int INFO_TAB_V = 6;
    private static final int INFO_TAB_WIDTH = 146;
    private static final int INFO_TAB_HEIGHT = 170;
    private static final int INFO_PANEL_PADDING = 6;
    private static final int INFO_PANEL_LINE_HEIGHT = 10;
    private static final int INFO_NARROW_WIDTH = 112;
    private static final int TANK_SCAN_MAX_X = 220;
    private static final int TANK_SCAN_MIN_Y = 10;
    private static final int TANK_SCAN_MAX_Y = 180;
    private static final int TANK_INTERIOR_THRESHOLD = 35;
    private static final int TANK_MIN_WIDTH = 10;
    private static final int TANK_MAX_WIDTH = 18;
    private static final int TANK_MIN_HEIGHT = 18;
    private static final int TANK_FILL_INSET_X = 1;
    private static final int TANK_FILL_INSET_Y = 2;
    private static final Map<ResourceLocation, List<int[]>> TANK_WINDOW_CACHE = new ConcurrentHashMap<>();

    private final ResourceLocation texture;
    private final ResourceLocation tankOverlayTexture;
    private final NullShortcutController shortcutController = new NullShortcutController(TAB_BUTTON_WIDTH - 1);
    private final NullShortcutActionAnimations shortcutAnimations = new NullShortcutActionAnimations();
    private final ClearConfirmPrompt clearConfirm = new ClearConfirmPrompt();
    private final Map<Long, int[]> pendingActions = new HashMap<>();
    private List<int[]> tankWindows;
    private boolean infoPanelOpen;
    private float infoTextScale = 1.0F;
    private int hoveredTank = -1;
    private long nextStorageNonce = 1L;
    private int pendingSwapTank = -1;
    private int pendingMergeTank = -1;
    private int pendingClearTank = -1;
    private FluidStack pendingClearContents = FluidStack.EMPTY;

    public DampNullScreen(DampNullMenu menu, PlayerInventory inventory, ITextComponent title) {
        super(menu, inventory, title);
        DeepNullTier tier = menu.getTier();
        this.texture = DeepNullReforged.id("textures/gui/dampnullscreen" + tier.id() + ".png");
        this.tankOverlayTexture = DeepNullReforged.id("textures/gui/dampnullscreen" + tier.id() + "_tank.png");
        this.imageWidth = DeepNullLayout.WIDTH;
        this.imageHeight = DeepNullLayout.height(tier.rows());
        this.inventoryLabelX = 7;
        this.inventoryLabelY = this.imageHeight - 103;
        this.titleLabelX = 7;
        this.titleLabelY = 6;
    }

    // ---- Tanks ----

    private List<int[]> tankWindows() {
        if (tankWindows == null || tankWindows.size() != menu.tankCount() && menu.tankCount() > 0) {
            List<int[]> detected = TANK_WINDOW_CACHE.computeIfAbsent(texture, DampNullScreen::detectTankWindows);
            tankWindows = detected.size() >= menu.tankCount() ? detected : fallbackTankWindows(menu.tankCount());
        }
        return tankWindows;
    }

    private int visibleTankCount() {
        return Math.min(menu.tankCount(), tankWindows().size());
    }

    private int[] tankBounds(int tank) {
        int[] relative = tankWindows().get(tank);
        return new int[]{leftPos + relative[0], topPos + relative[1], relative[2], relative[3]};
    }

    private int tankAt(double mouseX, double mouseY) {
        for (int tank = 0; tank < visibleTankCount(); tank++) {
            if (isWithin(tankBounds(tank), mouseX, mouseY)) return tank;
        }
        return -1;
    }

    private static List<int[]> detectTankWindows(ResourceLocation texture) {
        try (InputStream stream = net.minecraft.client.Minecraft.getInstance().getResourceManager().getResource(texture).getInputStream();
             NativeImage image = NativeImage.read(stream)) {
            return measureTankWindows(image);
        } catch (IOException | RuntimeException exception) {
            org.apache.logging.log4j.LogManager.getLogger().warn("Failed to detect DampNull tank windows from {}", texture, exception);
            return Collections.emptyList();
        }
    }

    /** Tank interiors are the near-black regions of the GUI texture, sorted by row then column (main line). */
    private static List<int[]> measureTankWindows(NativeImage image) {
        int width = Math.min(image.getWidth(), TANK_SCAN_MAX_X);
        int height = Math.min(image.getHeight(), TANK_SCAN_MAX_Y);
        boolean[] visited = new boolean[width * height];
        List<int[]> windows = new ArrayList<>();
        for (int y = TANK_SCAN_MIN_Y; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (visited[y * width + x] || !isTankInterior(image.getPixelRGBA(x, y))) continue;
                int minX = x, maxX = x, minY = y, maxY = y;
                ArrayDeque<int[]> queue = new ArrayDeque<>();
                queue.add(new int[]{x, y});
                visited[y * width + x] = true;
                while (!queue.isEmpty()) {
                    int[] point = queue.removeFirst();
                    minX = Math.min(minX, point[0]);
                    maxX = Math.max(maxX, point[0]);
                    minY = Math.min(minY, point[1]);
                    maxY = Math.max(maxY, point[1]);
                    int[][] neighbours = {{point[0] + 1, point[1]}, {point[0] - 1, point[1]}, {point[0], point[1] + 1}, {point[0], point[1] - 1}};
                    for (int[] next : neighbours) {
                        if (next[0] < 0 || next[0] >= width || next[1] < TANK_SCAN_MIN_Y || next[1] >= height) continue;
                        int index = next[1] * width + next[0];
                        if (visited[index] || !isTankInterior(image.getPixelRGBA(next[0], next[1]))) continue;
                        visited[index] = true;
                        queue.addLast(next);
                    }
                }
                int boxWidth = maxX - minX + 1;
                int boxHeight = maxY - minY + 1;
                if (boxWidth >= TANK_MIN_WIDTH && boxWidth <= TANK_MAX_WIDTH && boxHeight >= TANK_MIN_HEIGHT) {
                    windows.add(new int[]{minX, minY, boxWidth, boxHeight});
                }
            }
        }
        windows.sort((left, right) -> left[1] != right[1] ? Integer.compare(left[1], right[1]) : Integer.compare(left[0], right[0]));
        return Collections.unmodifiableList(windows);
    }

    private static boolean isTankInterior(int pixel) {
        int alpha = (pixel >>> 24) & 0xFF;
        int first = (pixel >> 16) & 0xFF;
        int second = (pixel >> 8) & 0xFF;
        int third = pixel & 0xFF;
        return alpha > 240 && Math.max(first, Math.max(second, third)) <= TANK_INTERIOR_THRESHOLD;
    }

    private static List<int[]> fallbackTankWindows(int count) {
        List<int[]> fallback = new ArrayList<>(count);
        for (int tank = 0; tank < count; tank++) {
            fallback.add(new int[]{9 + (tank % 9) * 21, 19 + (tank / 9) * 21, 16, 18});
        }
        return fallback;
    }

    // ---- Rendering ----

    @Override
    public void render(MatrixStack matrix, int mouseX, int mouseY, float partialTicks) {
        renderBackground(matrix);
        shortcutController.setAvoid(infoPanelOpen ? infoPanelBounds() : null);
        super.render(matrix, mouseX, mouseY, partialTicks);
        matrix.pushPose();
        matrix.translate(0.0D, 0.0D, NullShortcutActionAnimations.COVER_Z);
        shortcutAnimations.render(matrix, font);
        matrix.popPose();
        if (infoPanelOpen) renderInfoPanel(matrix);
        shortcutController.render(matrix, font, mouseX, mouseY, leftPos, topPos, imageWidth, imageHeight, SHORTCUT_ACTIONS, this::hasPendingAction);
        renderPendingMarkers(matrix);
        if (clearConfirm.isOpen()) {
            clearConfirm.layout(font, leftPos, topPos, imageWidth, imageHeight);
            clearConfirm.render(matrix, font, mouseX, mouseY);
            return;
        }
        ITextComponent railTooltip = shortcutController.tooltipAt(mouseX, mouseY, SHORTCUT_ACTIONS);
        boolean emptyCursor = minecraft.player.inventory.getCarried().isEmpty();
        if (railTooltip != null) {
            renderComponentTooltip(matrix, TooltipWrap.wrap(Collections.singletonList(railTooltip)), mouseX, mouseY);
        } else if (emptyCursor && isWithin(tabBounds(INFO_BUTTON_Y), mouseX, mouseY)) {
            renderTooltip(matrix, new TranslationTextComponent("dn.info.desc"), mouseX, mouseY);
        } else if (emptyCursor && isWithin(tabBounds(LOCK_BUTTON_Y), mouseX, mouseY)) {
            renderTooltip(matrix, ClientTransferModes.outputMessage(menu.owner(), menu.outputMode()), mouseX, mouseY);
        } else if (emptyCursor && isWithin(tabBounds(UPGRADE_BUTTON_Y), mouseX, mouseY)) {
            renderTooltip(matrix, new TranslationTextComponent("dn.upgrades_screen.desc"), mouseX, mouseY);
        } else if (infoPanelOpen && isWithin(infoPanelBounds(), mouseX, mouseY)) {
            return;
        } else if (hoveredTank >= 0 && emptyCursor) {
            renderComponentTooltip(matrix, TooltipWrap.wrap(tankTooltip(hoveredTank)), mouseX, mouseY);
        } else {
            renderTooltip(matrix, mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(MatrixStack matrix, float partialTicks, int mouseX, int mouseY) {
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        minecraft.getTextureManager().bind(texture);
        blit(matrix, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        TitleBarDecoration.coverForTitle(matrix, texture, leftPos, topPos, TitleBarDecoration.STANDARD_X, titleLabelX,
                Math.min(font.width(title), titleRoom()));
        renderSelectedTank(matrix);
        renderTankContents(matrix);
        RenderSystem.enableBlend();
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        minecraft.getTextureManager().bind(tankOverlayTexture);
        blit(matrix, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        hoveredTank = tankAt(mouseX, mouseY);
        if (hoveredTank >= 0) {
            int[] bounds = tankBounds(hoveredTank);
            fill(matrix, bounds[0], bounds[1], bounds[0] + bounds[2], bounds[1] + bounds[3], 0x40FFFFFF);
        }
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        int x = tabX();
        minecraft.getTextureManager().bind(INFO_BUTTON_TEXTURE);
        blit(matrix, x, topPos + INFO_BUTTON_Y, TAB_BUTTON_U, INFO_BUTTON_V, TAB_BUTTON_WIDTH, TAB_BUTTON_HEIGHT);
        minecraft.getTextureManager().bind(menu.outputMode().isLocked() ? LOCK_BUTTON_ON_TEXTURE : LOCK_BUTTON_OFF_TEXTURE);
        blit(matrix, x, topPos + LOCK_BUTTON_Y, TAB_BUTTON_U, LOCK_BUTTON_V, TAB_BUTTON_WIDTH, TAB_BUTTON_HEIGHT);
        minecraft.getTextureManager().bind(UPGRADE_BUTTON_TEXTURE);
        blit(matrix, x, topPos + UPGRADE_BUTTON_Y, TAB_BUTTON_U, UPGRADE_BUTTON_V, TAB_BUTTON_WIDTH, TAB_BUTTON_HEIGHT);
    }

    @Override
    protected void renderLabels(MatrixStack matrix, int mouseX, int mouseY) {
        int room = titleRoom();
        int titleWidth = font.width(title);
        if (titleWidth > room) {
            float scale = Math.max(0.5F, room / (float) titleWidth);
            matrix.pushPose();
            matrix.translate(titleLabelX, titleLabelY + (font.lineHeight * (1.0F - scale)) / 2.0F, 0.0F);
            matrix.scale(scale, scale, 1.0F);
            font.draw(matrix, title, 0, 0, 0xFFFFFF);
            matrix.popPose();
        } else {
            font.draw(matrix, title, titleLabelX, titleLabelY, 0xFFFFFF);
        }
        font.draw(matrix, inventory.getDisplayName(), inventoryLabelX, inventoryLabelY, 0xFFFFFF);
    }

    private int titleRoom() {
        return shortcutController.titleWidthClearOfRail(leftPos, topPos, imageWidth, imageHeight, SHORTCUT_ACTIONS.size(),
                titleLabelX, titleLabelY, font.lineHeight);
    }

    private void renderSelectedTank(MatrixStack matrix) {
        int selected = menu.selectedTank();
        if (selected < 0 || selected >= visibleTankCount()) return;
        int[] b = tankBounds(selected);
        fillGradient(matrix, b[0] - 1, b[1] - 1, b[0] + b[2] + 1, b[1] + b[3] + 1, selectedColor(0x48), selectedColor(0x18));
        NullShortcutController.outline(matrix, b[0] - 1, b[1] - 1, b[2] + 2, b[3] + 2, selectedColor(0xFF));
    }

    private int selectedColor(int alpha) {
        int[] palette = {0xD44848, 0x4878D4, 0xD8DCE5, 0xE7B623, 0x42C8D8, 0x3ED47A, 0xC767E8};
        int id = menu.getTier().id();
        return (alpha << 24) | palette[Math.max(0, Math.min(palette.length - 1, id))];
    }

    private void renderTankContents(MatrixStack matrix) {
        int capacity = menu.capacity();
        if (capacity <= 0) return;
        for (int tank = 0; tank < visibleTankCount(); tank++) {
            FluidStack fluid = menu.tank(tank);
            if (!fluid.isEmpty()) renderFluid(matrix, tankWindows().get(tank), fluid, capacity);
            else if (!menu.gasId(tank).isEmpty()) renderGas(matrix, tankWindows().get(tank), menu.gasId(tank), menu.gasAmount(tank), capacity);
        }
    }

    // Mekanism gas (Chemical Upgrade): drawn like a fluid with the gas's own texture and tint.
    private void renderGas(MatrixStack matrix, int[] window, String gas, long amount, int capacity) {
        ResourceLocation icon = dev.deepdaddyttv.deepnullreforged.integration.mekanism.MekanismSupport.gasIcon(gas);
        if (icon == null) return;
        TextureAtlasSprite sprite = minecraft.getTextureAtlas(PlayerContainer.BLOCK_ATLAS).apply(icon);
        int color = dev.deepdaddyttv.deepnullreforged.integration.mekanism.MekanismSupport.gasTint(gas);
        int x = leftPos + window[0] + TANK_FILL_INSET_X;
        int width = Math.max(1, window[2] - TANK_FILL_INSET_X * 2);
        int height = Math.max(1, window[3] - TANK_FILL_INSET_Y * 2);
        float fraction = menu.getTier().creative() ? 1.0F : Math.min(1.0F, amount / (float) capacity);
        int fillHeight = Math.max(1, Math.round(height * fraction));
        int y = topPos + window[1] + TANK_FILL_INSET_Y + (height - fillHeight);
        minecraft.getTextureManager().bind(PlayerContainer.BLOCK_ATLAS);
        RenderSystem.enableBlend();
        RenderSystem.color4f(((color >> 16) & 0xFF) / 255.0F, ((color >> 8) & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, 1.0F);
        for (int offset = 0; offset < fillHeight; offset += 16) {
            blit(matrix, x, y + offset, getBlitOffset(), width, Math.min(16, fillHeight - offset), sprite);
        }
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void renderFluid(MatrixStack matrix, int[] window, FluidStack fluid, int capacity) {
        FluidAttributes attributes = fluid.getFluid().getAttributes();
        ResourceLocation still = attributes.getStillTexture(fluid);
        if (still == null) return;
        TextureAtlasSprite sprite = minecraft.getTextureAtlas(PlayerContainer.BLOCK_ATLAS).apply(still);
        int color = attributes.getColor(fluid);
        int x = leftPos + window[0] + TANK_FILL_INSET_X;
        int width = Math.max(1, window[2] - TANK_FILL_INSET_X * 2);
        int height = Math.max(1, window[3] - TANK_FILL_INSET_Y * 2);
        float fraction = menu.getTier().creative() ? 1.0F : Math.min(1.0F, fluid.getAmount() / (float) capacity);
        int fillHeight = Math.max(1, Math.round(height * fraction));
        int y = topPos + window[1] + TANK_FILL_INSET_Y + (height - fillHeight);
        minecraft.getTextureManager().bind(PlayerContainer.BLOCK_ATLAS);
        RenderSystem.enableBlend();
        RenderSystem.color4f(((color >> 16) & 0xFF) / 255.0F, ((color >> 8) & 0xFF) / 255.0F, (color & 0xFF) / 255.0F,
                ((color >>> 24) == 0 ? 255 : (color >>> 24)) / 255.0F);
        for (int offset = 0; offset < fillHeight; offset += 16) {
            blit(matrix, x, y + offset, getBlitOffset(), width, Math.min(16, fillHeight - offset), sprite);
        }
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private List<ITextComponent> tankTooltip(int tank) {
        FluidStack fluid = menu.tank(tank);
        List<ITextComponent> lines = new ArrayList<>();
        String gas = menu.gasId(tank);
        if (fluid.isEmpty() && !gas.isEmpty()) {
            lines.add(dev.deepdaddyttv.deepnullreforged.integration.mekanism.MekanismSupport.gasName(gas));
            lines.add(new TranslationTextComponent("dn.amount.desc").append(": ").append(menu.getTier().creative()
                    ? new TranslationTextComponent("dn.infinite.desc") : new StringTextComponent(menu.gasAmount(tank) + " mB")));
            lines.add(new TranslationTextComponent("dn.capacity.desc").append(": ").append(capacityText()));
        } else if (fluid.isEmpty()) {
            lines.add(new TranslationTextComponent("dn.empty.desc"));
            lines.add(new TranslationTextComponent("dn.capacity.desc").append(": ").append(capacityText()));
            lines.add(new TranslationTextComponent("dn.fluid_empty_hint.desc"));
        } else {
            lines.add(fluid.getDisplayName());
            lines.add(new TranslationTextComponent("dn.amount.desc").append(": ").append(amountText(fluid)));
            lines.add(new TranslationTextComponent("dn.capacity.desc").append(": ").append(capacityText()));
        }
        lines.add(new TranslationTextComponent("dn.shift_click_clear_tank.desc"));
        return lines;
    }

    private ITextComponent capacityText() {
        int capacity = menu.capacity();
        return capacity == Integer.MAX_VALUE || menu.getTier().creative()
                ? new TranslationTextComponent("dn.infinite.desc") : new StringTextComponent(capacity + " mB");
    }

    private ITextComponent amountText(FluidStack fluid) {
        return menu.getTier().creative() ? new TranslationTextComponent("dn.infinite.desc") : new StringTextComponent(fluid.getAmount() + " mB");
    }

    private void renderPendingMarkers(MatrixStack matrix) {
        matrix.pushPose();
        matrix.translate(0.0D, 0.0D, 310.0D);
        markPending(matrix, pendingSwapTank, NullShortcutController.Action.SWAP.color());
        markPending(matrix, pendingMergeTank, NullShortcutController.Action.MERGE.color());
        markPending(matrix, pendingClearTank, NullShortcutController.Action.CLEAR.color());
        matrix.popPose();
    }

    private void markPending(MatrixStack matrix, int tank, int color) {
        if (tank < 0 || tank >= visibleTankCount()) return;
        int[] b = tankBounds(tank);
        NullShortcutController.outline(matrix, b[0] - 1, b[1] - 1, b[2] + 2, b[3] + 2, color);
    }

    // ---- Info panel ----

    private int[] infoPanelBounds() {
        int rightX = leftPos + imageWidth + TAB_BUTTON_WIDTH + 4;
        int rightSpace = width - 4 - rightX;
        int leftEnd = leftPos - 4;
        int top = topPos + 4;
        if (rightSpace >= INFO_TAB_WIDTH) return new int[]{rightX, top, INFO_TAB_WIDTH, INFO_TAB_HEIGHT};
        if (leftEnd - 4 < rightSpace) return new int[]{rightX, top, Math.max(1, rightSpace), INFO_TAB_HEIGHT};
        int available = Math.max(1, Math.min(INFO_TAB_WIDTH, leftEnd - 4));
        return new int[]{Math.max(0, leftEnd - available), top, available, INFO_TAB_HEIGHT};
    }

    private void renderInfoPanel(MatrixStack matrix) {
        int[] area = infoPanelBounds();
        int panelX = area[0];
        int panelY = area[1];
        int panelWidth = area[2];
        matrix.pushPose();
        matrix.translate(0.0D, 0.0D, 350.0D);
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        minecraft.getTextureManager().bind(INFO_TAB_TEXTURE);
        blit(matrix, panelX, panelY, panelWidth, INFO_TAB_HEIGHT, INFO_TAB_U, INFO_TAB_V, INFO_TAB_WIDTH, INFO_TAB_HEIGHT, 256, 256);
        drawFitted(matrix, new TranslationTextComponent("item.deepnullreforged.damp_null_" + menu.getTier().id()),
                panelX + 14, panelY + 12, panelWidth - 22);
        boolean narrow = panelWidth < INFO_NARROW_WIDTH;
        double guiScale = minecraft.getWindow().getGuiScale();
        infoTextScale = narrow && guiScale > 1 ? (float) Math.max(0.5D, (guiScale - 1.0D) / guiScale) : 1.0F;
        int textX = panelX + (narrow ? 8 : 14);
        int textWidth = Math.max(1, panelWidth - (narrow ? 8 : 14) - (narrow ? 8 : 10));
        int lineY = panelY + 30;
        int tank = hoveredTank >= 0 ? hoveredTank : menu.selectedTank() >= 0 && menu.selectedTank() < visibleTankCount() ? menu.selectedTank() : -1;
        FluidStack fluid = menu.tank(tank);
        if (fluid.isEmpty()) {
            lineY = drawWrapped(matrix, new TranslationTextComponent("dn.fluid_hover_for_details.desc"), textX, lineY, textWidth, 0xC9D0DB);
            lineY += 4;
            lineY = drawWrapped(matrix, new TranslationTextComponent("dn.left_click_select_tank.desc"), textX, lineY, textWidth, 0x99A5B5);
            lineY = drawWrapped(matrix, new TranslationTextComponent("dn.shift_click_clear_tank.desc"), textX, lineY, textWidth, 0x99A5B5);
            drawWrapped(matrix, new TranslationTextComponent("dn.fluid_empty_hint.desc"), textX, lineY, textWidth, 0x99A5B5);
        } else {
            lineY = drawWrapped(matrix, fluid.getDisplayName(), textX, lineY, textWidth, 0xFFFFFF);
            lineY += 4;
            lineY = drawWrapped(matrix, new TranslationTextComponent("dn.amount.desc").append(": ").append(amountText(fluid)), textX, lineY, textWidth, 0xE8EDF5);
            lineY = drawWrapped(matrix, new TranslationTextComponent("dn.capacity.desc").append(": ").append(capacityText()), textX, lineY, textWidth, 0xE8EDF5);
            lineY += 4;
            lineY = drawWrapped(matrix, new TranslationTextComponent("dn.left_click_select_tank.desc"), textX, lineY, textWidth, 0x99A5B5);
            drawWrapped(matrix, new TranslationTextComponent("dn.shift_click_clear_tank.desc"), textX, lineY, textWidth, 0x99A5B5);
        }
        infoTextScale = 1.0F;
        matrix.popPose();
    }

    private int drawWrapped(MatrixStack matrix, ITextComponent text, int x, int y, int maxWidth, int color) {
        float scale = infoTextScale;
        int longest = 0;
        for (String word : text.getString().split("\\s+")) longest = Math.max(longest, font.width(word));
        if (longest > 0 && longest * (double) scale > maxWidth) scale = Math.max(0.25F, (float) (Math.max(1, maxWidth) / (double) longest) - 1.0E-4F);
        int wrapWidth = Math.max(1, (int) Math.floor(maxWidth / (double) scale + 1.0E-4));
        List<IReorderingProcessor> lines = font.split(text, wrapWidth);
        matrix.pushPose();
        matrix.translate(x, y, 0.0F);
        matrix.scale(scale, scale, 1.0F);
        for (int index = 0; index < lines.size(); index++) font.draw(matrix, lines.get(index), 0, index * INFO_PANEL_LINE_HEIGHT, color);
        matrix.popPose();
        return y + (int) Math.ceil(lines.size() * INFO_PANEL_LINE_HEIGHT * (double) scale - 1.0E-4);
    }

    private void drawFitted(MatrixStack matrix, ITextComponent text, int x, int y, int maxWidth) {
        int textWidth = font.width(text);
        if (textWidth <= maxWidth) {
            font.draw(matrix, text, x, y, 0xFFFFFF);
            return;
        }
        float scale = Math.max(0.5F, maxWidth / (float) textWidth);
        matrix.pushPose();
        matrix.translate(x, y, 0.0F);
        matrix.scale(scale, scale, 1.0F);
        font.draw(matrix, text, 0, 0, 0xFFFFFF);
        matrix.popPose();
    }

    // ---- Input ----

    private int tabX() {
        return leftPos + imageWidth - 1;
    }

    /** Areas JEI keeps its item list out of: the side tabs, the open Info panel and the shortcut rail (main line). */
    public List<net.minecraft.client.renderer.Rectangle2d> getJeiExclusionAreas() {
        List<net.minecraft.client.renderer.Rectangle2d> areas = new ArrayList<>();
        areas.add(new net.minecraft.client.renderer.Rectangle2d(tabX(), topPos + INFO_BUTTON_Y, TAB_BUTTON_WIDTH,
                UPGRADE_BUTTON_Y + TAB_BUTTON_HEIGHT - INFO_BUTTON_Y));
        if (infoPanelOpen) {
            int[] panel = infoPanelBounds();
            areas.add(new net.minecraft.client.renderer.Rectangle2d(panel[0], panel[1], panel[2], panel[3]));
        }
        int[] rail = shortcutController.drawnRailArea(SHORTCUT_ACTIONS);
        if (rail != null) areas.add(new net.minecraft.client.renderer.Rectangle2d(rail[0], rail[1], rail[2], rail[3]));
        return areas;
    }

    private int[] tabBounds(int y) {
        return new int[]{tabX(), topPos + y, TAB_BUTTON_WIDTH, TAB_BUTTON_HEIGHT};
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
        return super.hasClickedOutside(mouseX, mouseY, left, top, button)
                && !isWithin(tabBounds(INFO_BUTTON_Y), mouseX, mouseY)
                && !isWithin(tabBounds(LOCK_BUTTON_Y), mouseX, mouseY)
                && !isWithin(tabBounds(UPGRADE_BUTTON_Y), mouseX, mouseY)
                && !(infoPanelOpen && isWithin(infoPanelBounds(), mouseX, mouseY))
                && !shortcutController.isOverRail(mouseX, mouseY, SHORTCUT_ACTIONS);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (clearConfirm.isOpen()) {
            ClearConfirmPrompt.Click click = clearConfirm.click(mouseX, mouseY);
            if (click == ClearConfirmPrompt.Click.CONFIRM) confirmPendingClear();
            else if (click == ClearConfirmPrompt.Click.CANCEL) clearPendingClear();
            return true;
        }
        NullShortcutController.Action chip = shortcutController.handleClick(mouseX, mouseY, button, SHORTCUT_ACTIONS);
        if (chip != null) {
            if (shortcutController.isArmed(chip)) cancelPendingExcept(chip);
            else cancelAllPendingActions();
            return true;
        }
        if (shortcutController.consumedLastClick()) return true;
        int tank = tankAt(mouseX, mouseY);
        if (pendingClearTank >= 0 && tank != pendingClearTank) clearPendingClear();
        boolean emptyCursor = minecraft.player.inventory.getCarried().isEmpty();
        if (button == 0 && isWithin(tabBounds(INFO_BUTTON_Y), mouseX, mouseY)) {
            cancelAllPendingActions();
            infoPanelOpen = !infoPanelOpen;
            return true;
        }
        if (button == 0 && isWithin(tabBounds(LOCK_BUTTON_Y), mouseX, mouseY)) {
            cancelAllPendingActions();
            cycleOutputMode();
            return true;
        }
        if (button == 0 && isWithin(tabBounds(UPGRADE_BUTTON_Y), mouseX, mouseY)) {
            cancelAllPendingActions();
            if (emptyCursor) DeepNullNetwork.CHANNEL.sendToServer(new OpenMenuViewPacket(OpenMenuViewPacket.UPGRADES));
            return true;
        }
        if (infoPanelOpen && isWithin(infoPanelBounds(), mouseX, mouseY)) return true;
        if (tank >= 0) {
            if (!emptyCursor) {
                if (button == 0 || button == 1) DeepNullNetwork.CHANNEL.sendToServer(new DampNullTankClickPacket(menu.containerId, tank));
                return true;
            }
            if (button == 0 && hasShiftDown()) {
                openClearPrompt(tank);
                return true;
            }
            if (handleShortcutTankClick(tank, button)) return true;
            if (button == 0) {
                requestStorageAction(NullStorageAction.SELECT, tank, tank);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean handleShortcutTankClick(int tank, int button) {
        if (button != 0 && button != 1) return false;
        FluidStack contents = menu.tank(tank);
        NullShortcutController.Action active = shortcutController.activeAction(SHORTCUT_ACTIONS);
        if (active == NullShortcutController.Action.CLEAR) {
            if (button != 0 || contents.isEmpty()) clearPendingClear();
            else openClearPrompt(tank);
            return true;
        }
        if (active == NullShortcutController.Action.SELECT) {
            if (!contents.isEmpty()) requestStorageAction(NullStorageAction.SELECT, tank, tank);
            return true;
        }
        if (active == NullShortcutController.Action.MERGE) {
            if (contents.isEmpty()) {
                pendingMergeTank = -1;
            } else if (pendingMergeTank < 0) {
                pendingMergeTank = tank;
            } else {
                int source = pendingMergeTank;
                pendingMergeTank = -1;
                if (source != tank) requestStorageAction(NullStorageAction.MERGE, source, tank);
            }
            return true;
        }
        if (active == NullShortcutController.Action.SWAP) {
            if (pendingSwapTank < 0) {
                pendingSwapTank = tank;
            } else {
                int source = pendingSwapTank;
                pendingSwapTank = -1;
                if (source != tank) requestStorageAction(NullStorageAction.SWAP, source, tank);
            }
            return true;
        }
        return false;
    }

    private void openClearPrompt(int tank) {
        FluidStack contents = menu.tank(tank);
        if (contents.isEmpty()) {
            clearPendingClear();
            return;
        }
        pendingClearTank = tank;
        pendingClearContents = contents.copy();
        clearConfirm.open(new TranslationTextComponent("dn.clear_confirm.tank_title"),
                new TranslationTextComponent("dn.clear_confirm.tank", contents.getAmount(), contents.getDisplayName()));
    }

    private void confirmPendingClear() {
        int tank = pendingClearTank;
        clearConfirm.close();
        if (tank >= 0 && menu.tank(tank).isFluidStackIdentical(pendingClearContents)) {
            requestStorageAction(NullStorageAction.CLEAR, tank, tank);
        } else {
            clearPendingClear();
        }
    }

    private void clearPendingClear() {
        clearConfirm.close();
        pendingClearTank = -1;
        pendingClearContents = FluidStack.EMPTY;
    }

    private void cancelPendingExcept(NullShortcutController.Action action) {
        if (action != NullShortcutController.Action.SWAP) pendingSwapTank = -1;
        if (action != NullShortcutController.Action.MERGE) pendingMergeTank = -1;
        if (action != NullShortcutController.Action.CLEAR) clearPendingClear();
    }

    private void cancelAllPendingActions() {
        pendingSwapTank = -1;
        pendingMergeTank = -1;
        clearPendingClear();
    }

    private boolean hasPendingAction(NullShortcutController.Action action) {
        switch (action) {
            case SWAP: return pendingSwapTank >= 0;
            case MERGE: return pendingMergeTank >= 0;
            case CLEAR: return pendingClearTank >= 0;
            default: return false;
        }
    }

    private void requestStorageAction(NullStorageAction action, int source, int target) {
        long nonce = nextStorageNonce++;
        pendingActions.put(nonce, new int[]{action.id(), source, target});
        DeepNullNetwork.CHANNEL.sendToServer(new StorageActionPacket(menu.containerId, nonce, action.id(), source, target));
    }

    public void handleStorageActionResult(StorageActionResultPacket payload) {
        if (payload.containerId != menu.containerId) return;
        int[] pending = pendingActions.remove(payload.nonce);
        if (pending == null) return;
        NullStorageAction action = NullStorageAction.byId(pending[0]);
        if (action == NullStorageAction.SWAP) pendingSwapTank = -1;
        if (action == NullStorageAction.MERGE) pendingMergeTank = -1;
        if (action == NullStorageAction.CLEAR) clearPendingClear();
        if (!payload.success || action == null) return;
        if (action == NullStorageAction.SELECT) {
            menu.setSelectedTankLocally(pending[2]);
            int[] b = tankBounds(Math.min(pending[2], visibleTankCount() - 1));
            shortcutAnimations.startSelect(pending[2], b[0], b[1]);
        }
        NullShortcutController.Action rail = action == NullStorageAction.SWAP ? NullShortcutController.Action.SWAP
                : action == NullStorageAction.MERGE ? NullShortcutController.Action.MERGE
                : action == NullStorageAction.CLEAR ? NullShortcutController.Action.CLEAR : NullShortcutController.Action.SELECT;
        shortcutController.clearArmed(rail);
    }

    private void cycleOutputMode() {
        dev.deepdaddyttv.deepnullreforged.inventory.TransferOutputMode next = menu.outputMode().cycle();
        menu.setOutputModeLocally(next);
        dev.deepdaddyttv.deepnullreforged.inventory.NullTransfers.setOutputMode(menu.owner(), next);
        DeepNullNetwork.CHANNEL.sendToServer(new HeldNullActionPacket(HeldNullActionPacket.OPEN_MENU_SLOT,
                HeldNullActionPacket.Action.TRANSFER_MODE, next.ordinal()));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (clearConfirm.isOpen()) {
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) confirmPendingClear();
            else if (keyCode == GLFW.GLFW_KEY_ESCAPE) clearPendingClear();
            return true;
        }
        if (shortcutController.handleEscape(keyCode)) {
            cancelAllPendingActions();
            return true;
        }
        if (shortcutController.handleKeyPressed(keyCode, scanCode, SHORTCUT_ACTIONS) != null) return true;
        if (ClientKeys.TOGGLE_TRANSFER_LOCK.matches(keyCode, scanCode)) {
            cycleOutputMode();
            minecraft.player.displayClientMessage(ClientTransferModes.outputMessage(menu.owner(), menu.outputMode()), false);
            return true;
        }
        if (ClientKeys.TOGGLE_TRANSFER_DIRECTION.matches(keyCode, scanCode)) {
            minecraft.player.displayClientMessage(ClientTransferModes.cycleDirection(menu.owner(), HeldNullActionPacket.OPEN_MENU_SLOT), false);
            return true;
        }
        if (ClientKeys.OPEN_DEEP_NULL.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        shortcutController.handleKeyReleased(keyCode, scanCode, SHORTCUT_ACTIONS);
        if (shortcutController.shouldCancelPendingOnRelease(NullShortcutController.Action.SWAP)) pendingSwapTank = -1;
        if (shortcutController.shouldCancelPendingOnRelease(NullShortcutController.Action.MERGE)) pendingMergeTank = -1;
        if (shortcutController.shouldCancelPendingOnRelease(NullShortcutController.Action.CLEAR) && !clearConfirm.isOpen()) clearPendingClear();
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public void tick() {
        super.tick();
        // A tank that changed under an open Clear prompt cancels it, so the prompt never clears something else.
        if (pendingClearTank >= 0 && !menu.tank(pendingClearTank).isFluidStackIdentical(pendingClearContents)) clearPendingClear();
    }

    @Override
    public void removed() {
        shortcutAnimations.clear();
        pendingActions.clear();
        cancelAllPendingActions();
        shortcutController.clearAll();
        super.removed();
    }

    private static boolean isWithin(int[] bounds, double mouseX, double mouseY) {
        return mouseX >= bounds[0] && mouseX < bounds[0] + bounds[2] && mouseY >= bounds[1] && mouseY < bounds[1] + bounds[3];
    }
}
