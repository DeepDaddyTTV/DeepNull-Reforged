package dev.deepdaddyttv.deepnullreforged.client.compat;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;

/**
 * Minecraft 1.19.2 has no GuiGraphics. This wraps a PoseStack and offers the subset of the
 * 1.20+ GuiGraphics API that DeepNull's screens use, so the screen code stays close to the
 * newer lines.
 */
public final class GuiGraphics {
    private final Minecraft minecraft;
    private final PoseStack pose;

    private GuiGraphics(Minecraft minecraft, PoseStack pose) {
        this.minecraft = minecraft;
        this.pose = pose;
    }

    public static GuiGraphics of(PoseStack pose) {
        return new GuiGraphics(Minecraft.getInstance(), pose);
    }

    public PoseStack pose() {
        return pose;
    }

    public int guiWidth() {
        return minecraft.getWindow().getGuiScaledWidth();
    }

    public int guiHeight() {
        return minecraft.getWindow().getGuiScaledHeight();
    }

    public void flush() {
    }

    public void fill(int minX, int minY, int maxX, int maxY, int color) {
        GuiComponent.fill(pose, minX, minY, maxX, maxY, color);
    }

    public void fillGradient(int minX, int minY, int maxX, int maxY, int colorFrom, int colorTo) {
        Gradient.draw(pose, minX, minY, maxX, maxY, colorFrom, colorTo);
    }

    public void hLine(int minX, int maxX, int y, int color) {
        if (maxX < minX) {
            int swap = minX;
            minX = maxX;
            maxX = swap;
        }
        fill(minX, y, maxX + 1, y + 1, color);
    }

    public void vLine(int x, int minY, int maxY, int color) {
        if (maxY < minY) {
            int swap = minY;
            minY = maxY;
            maxY = swap;
        }
        fill(x, minY + 1, x + 1, maxY, color);
    }

    public void renderOutline(int x, int y, int width, int height, int color) {
        fill(x, y, x + width, y + 1, color);
        fill(x, y + height - 1, x + width, y + height, color);
        fill(x, y + 1, x + 1, y + height - 1, color);
        fill(x + width - 1, y + 1, x + width, y + height - 1, color);
    }

    public void enableScissor(int minX, int minY, int maxX, int maxY) {
        Window window = minecraft.getWindow();
        double scale = window.getGuiScale();
        int x = (int) (minX * scale);
        int y = (int) (window.getHeight() - maxY * scale);
        int width = (int) (Math.max(0, maxX - minX) * scale);
        int height = (int) (Math.max(0, maxY - minY) * scale);
        RenderSystem.enableScissor(x, y, width, height);
    }

    public void disableScissor() {
        RenderSystem.disableScissor();
    }

    public void setColor(float red, float green, float blue, float alpha) {
        RenderSystem.setShaderColor(red, green, blue, alpha);
    }

    // Text

    public int drawString(Font font, Component text, int x, int y, int color) {
        return drawString(font, text, x, y, color, true);
    }

    public int drawString(Font font, Component text, int x, int y, int color, boolean shadow) {
        return shadow ? font.drawShadow(pose, text, x, y, color) : font.draw(pose, text, x, y, color);
    }

    public int drawString(Font font, String text, int x, int y, int color) {
        return drawString(font, text, x, y, color, true);
    }

    public int drawString(Font font, String text, int x, int y, int color, boolean shadow) {
        if (text == null) {
            return 0;
        }
        return shadow ? font.drawShadow(pose, text, x, y, color) : font.draw(pose, text, x, y, color);
    }

    public int drawString(Font font, String text, float x, float y, int color, boolean shadow) {
        if (text == null) {
            return 0;
        }
        return shadow ? font.drawShadow(pose, text, x, y, color) : font.draw(pose, text, x, y, color);
    }

    public int drawString(Font font, FormattedCharSequence text, int x, int y, int color) {
        return drawString(font, text, x, y, color, true);
    }

    public int drawString(Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
        return shadow ? font.drawShadow(pose, text, x, y, color) : font.draw(pose, text, x, y, color);
    }

    public int drawString(Font font, FormattedCharSequence text, float x, float y, int color, boolean shadow) {
        return shadow ? font.drawShadow(pose, text, x, y, color) : font.draw(pose, text, x, y, color);
    }

    public void drawCenteredString(Font font, Component text, int x, int y, int color) {
        GuiComponent.drawCenteredString(pose, font, text, x, y, color);
    }

    public void drawCenteredString(Font font, String text, int x, int y, int color) {
        GuiComponent.drawCenteredString(pose, font, text, x, y, color);
    }

    // Textures

    public void blit(ResourceLocation texture, int x, int y, int u, int v, int width, int height) {
        blit(texture, x, y, (float) u, (float) v, width, height, 256, 256);
    }

    public void blit(ResourceLocation texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight) {
        bind(texture);
        GuiComponent.blit(pose, x, y, u, v, width, height, textureWidth, textureHeight);
    }

    public void blit(ResourceLocation texture, int x, int y, int u, int v, int width, int height, int textureWidth, int textureHeight) {
        blit(texture, x, y, (float) u, (float) v, width, height, textureWidth, textureHeight);
    }

    public void blit(ResourceLocation texture, int x, int y, int width, int height, float u, float v, int regionWidth, int regionHeight, int textureWidth, int textureHeight) {
        bind(texture);
        GuiComponent.blit(pose, x, y, width, height, u, v, regionWidth, regionHeight, textureWidth, textureHeight);
    }

    public void blit(int x, int y, int z, int width, int height, TextureAtlasSprite sprite) {
        bind(sprite.atlas().location());
        GuiComponent.blit(pose, x, y, z, width, height, sprite);
    }

    public void blit(int x, int y, int z, int width, int height, TextureAtlasSprite sprite, float red, float green, float blue, float alpha) {
        RenderSystem.setShaderColor(red, green, blue, alpha);
        blit(x, y, z, width, height, sprite);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void bind(ResourceLocation texture) {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    // Items

    public void renderItem(ItemStack stack, int x, int y) {
        if (stack.isEmpty()) {
            return;
        }
        withPose(() -> itemRenderer().renderAndDecorateItem(stack, x, y));
    }

    public void renderFakeItem(ItemStack stack, int x, int y) {
        if (stack.isEmpty()) {
            return;
        }
        withPose(() -> itemRenderer().renderAndDecorateFakeItem(stack, x, y));
    }

    public void renderItemDecorations(Font font, ItemStack stack, int x, int y) {
        renderItemDecorations(font, stack, x, y, null);
    }

    public void renderItemDecorations(Font font, ItemStack stack, int x, int y, String text) {
        if (stack.isEmpty()) {
            return;
        }
        withPose(() -> itemRenderer().renderGuiItemDecorations(font, stack, x, y, text));
    }

    private ItemRenderer itemRenderer() {
        return minecraft.getItemRenderer();
    }

    /** 1.19.2 item GUI rendering reads the model-view stack, so apply our pose to it. */
    private void withPose(Runnable action) {
        PoseStack modelView = RenderSystem.getModelViewStack();
        modelView.pushPose();
        modelView.mulPoseMatrix(pose.last().pose());
        RenderSystem.applyModelViewMatrix();
        try {
            action.run();
        } finally {
            modelView.popPose();
            RenderSystem.applyModelViewMatrix();
        }
    }

    // Tooltips

    public void renderTooltip(Font font, ItemStack stack, int mouseX, int mouseY) {
        Screen screen = screen();
        if (screen != null) {
            screen.renderTooltip(pose, screen.getTooltipFromItem(stack), stack.getTooltipImage(), mouseX, mouseY);
        }
    }

    public void renderTooltip(Font font, Component text, int mouseX, int mouseY) {
        Screen screen = screen();
        if (screen != null) {
            screen.renderTooltip(pose, text, mouseX, mouseY);
        }
    }

    public void renderTooltip(Font font, List<Component> lines, Optional<TooltipComponent> image, int mouseX, int mouseY) {
        Screen screen = screen();
        if (screen != null) {
            screen.renderTooltip(pose, lines, image, mouseX, mouseY);
        }
    }

    public void renderComponentTooltip(Font font, List<Component> lines, int mouseX, int mouseY) {
        Screen screen = screen();
        if (screen != null) {
            screen.renderComponentTooltip(pose, lines, mouseX, mouseY);
        }
    }

    public void renderTooltip(Font font, List<? extends FormattedCharSequence> lines, int mouseX, int mouseY) {
        Screen screen = screen();
        if (screen != null) {
            screen.renderTooltip(pose, lines, mouseX, mouseY);
        }
    }

    private Screen screen() {
        return minecraft.screen;
    }

    /** Exposes GuiComponent's protected gradient fill. */
    private static final class Gradient extends GuiComponent {
        static void draw(PoseStack pose, int minX, int minY, int maxX, int maxY, int colorFrom, int colorTo) {
            fillGradient(pose, minX, minY, maxX, maxY, colorFrom, colorTo, 0);
        }
    }
}
