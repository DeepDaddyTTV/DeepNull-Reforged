package dev.deepdaddyttv.deepnullreforged.compat;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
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
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * Drawing context over a PoseStack with the method names of the later vanilla GuiGraphics,
 * so the shared screen code draws the same way on 1.19.
 */
public class GuiGraphics extends GuiComponent {
    private final Minecraft minecraft;
    private final PoseStack pose;

    public GuiGraphics(PoseStack pose) {
        this.minecraft = Minecraft.getInstance();
        this.pose = pose;
    }

    public static GuiGraphics of(PoseStack pose) {
        return new GuiGraphics(pose);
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

    public void setColor(float red, float green, float blue, float alpha) {
        RenderSystem.setShaderColor(red, green, blue, alpha);
    }

    // ---- rectangles ----

    public void fill(int minX, int minY, int maxX, int maxY, int color) {
        GuiComponent.fill(pose, minX, minY, maxX, maxY, color);
    }

    public void fill(int minX, int minY, int maxX, int maxY, int z, int color) {
        pose.pushPose();
        pose.translate(0.0D, 0.0D, z);
        GuiComponent.fill(pose, minX, minY, maxX, maxY, color);
        pose.popPose();
    }

    public void fillGradient(int minX, int minY, int maxX, int maxY, int colorFrom, int colorTo) {
        fillGradient(pose, minX, minY, maxX, maxY, colorFrom, colorTo);
    }

    public void fillGradient(int minX, int minY, int maxX, int maxY, int z, int colorFrom, int colorTo) {
        fillGradient(pose, minX, minY, maxX, maxY, colorFrom, colorTo, z);
    }

    public void renderOutline(int x, int y, int width, int height, int color) {
        fill(x, y, x + width, y + 1, color);
        fill(x, y + height - 1, x + width, y + height, color);
        fill(x, y + 1, x + 1, y + height - 1, color);
        fill(x + width - 1, y + 1, x + width, y + height - 1, color);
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

    // ---- scissor ----

    public void enableScissor(int minX, int minY, int maxX, int maxY, boolean unused) {
        enableScissor(minX, minY, maxX, maxY);
    }

    /** GUI-space scissor; 1.18.2 has no GuiComponent helper, so scale to window pixels here. */
    public void enableScissor(int minX, int minY, int maxX, int maxY) {
        com.mojang.blaze3d.platform.Window window = net.minecraft.client.Minecraft.getInstance().getWindow();
        double scale = window.getGuiScale();
        int width = Math.max(0, maxX - minX);
        int height = Math.max(0, maxY - minY);
        RenderSystem.enableScissor((int) (minX * scale), (int) (window.getHeight() - maxY * scale),
                (int) (width * scale), (int) (height * scale));
    }

    public void disableScissor() {
        RenderSystem.disableScissor();
    }

    // ---- textures ----

    private static void bind(ResourceLocation texture) {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    /** 256x256 texture. */
    public void blit(ResourceLocation texture, int x, int y, int u, int v, int width, int height) {
        bind(texture);
        GuiComponent.blit(pose, x, y, 0, (float) u, (float) v, width, height, 256, 256);
    }

    public void blit(ResourceLocation texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight) {
        bind(texture);
        GuiComponent.blit(pose, x, y, u, v, width, height, textureWidth, textureHeight);
    }

    public void blit(ResourceLocation texture, int x, int y, int width, int height, float u, float v, int uWidth, int vHeight, int textureWidth, int textureHeight) {
        bind(texture);
        GuiComponent.blit(pose, x, y, width, height, u, v, uWidth, vHeight, textureWidth, textureHeight);
    }

    public void blit(ResourceLocation texture, int x, int y, int z, float u, float v, int width, int height, int textureWidth, int textureHeight) {
        bind(texture);
        GuiComponent.blit(pose, x, y, z, u, v, width, height, textureWidth, textureHeight);
    }

    public void blit(int x, int y, int z, int width, int height, TextureAtlasSprite sprite) {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, sprite.atlas().location());
        GuiComponent.blit(pose, x, y, z, width, height, sprite);
    }

    public void blit(int x, int y, int z, int width, int height, TextureAtlasSprite sprite, float red, float green, float blue, float alpha) {
        RenderSystem.setShaderColor(red, green, blue, alpha);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        blit(x, y, z, width, height, sprite);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    // ---- text ----

    public int drawString(Font font, @Nullable String text, int x, int y, int color) {
        return drawString(font, text, x, y, color, true);
    }

    public int drawString(Font font, @Nullable String text, int x, int y, int color, boolean shadow) {
        if (text == null) {
            return 0;
        }
        return shadow ? font.drawShadow(pose, text, x, y, color) : font.draw(pose, text, x, y, color);
    }

    public int drawString(Font font, Component text, int x, int y, int color) {
        return drawString(font, text, x, y, color, true);
    }

    public int drawString(Font font, Component text, int x, int y, int color, boolean shadow) {
        return shadow ? font.drawShadow(pose, text, x, y, color) : font.draw(pose, text, x, y, color);
    }

    public int drawString(Font font, FormattedCharSequence text, int x, int y, int color) {
        return drawString(font, text, x, y, color, true);
    }

    public int drawString(Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
        return shadow ? font.drawShadow(pose, text, x, y, color) : font.draw(pose, text, x, y, color);
    }

    public int drawString(Font font, String text, float x, float y, int color, boolean shadow) {
        return shadow ? font.drawShadow(pose, text, x, y, color) : font.draw(pose, text, x, y, color);
    }

    public int drawString(Font font, Component text, float x, float y, int color, boolean shadow) {
        return shadow ? font.drawShadow(pose, text, x, y, color) : font.draw(pose, text, x, y, color);
    }

    public void drawCenteredString(Font font, String text, int x, int y, int color) {
        font.drawShadow(pose, text, x - font.width(text) / 2.0F, y, color);
    }

    public void drawCenteredString(Font font, Component text, int x, int y, int color) {
        FormattedCharSequence sequence = text.getVisualOrderText();
        font.drawShadow(pose, sequence, x - font.width(sequence) / 2.0F, y, color);
    }

    public void drawWordWrap(Font font, Component text, int x, int y, int width, int color) {
        for (FormattedCharSequence line : font.split(text, width)) {
            font.draw(pose, line, x, y, color);
            y += font.lineHeight;
        }
    }

    // ---- items ----

    private void withPose(Runnable draw) {
        PoseStack modelView = RenderSystem.getModelViewStack();
        modelView.pushPose();
        modelView.mulPoseMatrix(pose.last().pose());
        RenderSystem.applyModelViewMatrix();
        try {
            draw.run();
        } finally {
            modelView.popPose();
            RenderSystem.applyModelViewMatrix();
        }
    }

    public void renderItem(ItemStack stack, int x, int y) {
        ItemRenderer renderer = minecraft.getItemRenderer();
        withPose(() -> renderer.renderAndDecorateItem(stack, x, y));
    }

    public void renderItem(ItemStack stack, int x, int y, int seed) {
        renderItem(stack, x, y);
    }

    public void renderFakeItem(ItemStack stack, int x, int y) {
        ItemRenderer renderer = minecraft.getItemRenderer();
        withPose(() -> renderer.renderAndDecorateFakeItem(stack, x, y));
    }

    public void renderItemDecorations(Font font, ItemStack stack, int x, int y) {
        renderItemDecorations(font, stack, x, y, null);
    }

    public void renderItemDecorations(Font font, ItemStack stack, int x, int y, @Nullable String countText) {
        ItemRenderer renderer = minecraft.getItemRenderer();
        withPose(() -> renderer.renderGuiItemDecorations(font, stack, x, y, countText));
    }

    // ---- tooltips ----

    private @Nullable Screen screen() {
        return minecraft.screen;
    }

    public void renderTooltip(Font font, ItemStack stack, int x, int y) {
        Screen screen = screen();
        if (screen != null) {
            screen.renderTooltip(pose, screen.getTooltipFromItem(stack), stack.getTooltipImage(), x, y, font, stack);
        }
    }

    public void renderTooltip(Font font, Component text, int x, int y) {
        Screen screen = screen();
        if (screen != null) {
            screen.renderTooltip(pose, List.of(text), Optional.empty(), x, y, font);
        }
    }

    public void renderTooltip(Font font, List<Component> lines, Optional<TooltipComponent> image, int x, int y) {
        Screen screen = screen();
        if (screen != null) {
            screen.renderTooltip(pose, lines, image, x, y, font);
        }
    }

    public void renderTooltip(Font font, List<? extends FormattedCharSequence> lines, int x, int y) {
        Screen screen = screen();
        if (screen != null) {
            screen.renderTooltip(pose, lines, x, y, font);
        }
    }

    public void renderComponentTooltip(Font font, List<Component> lines, int x, int y) {
        Screen screen = screen();
        if (screen != null) {
            screen.renderComponentTooltip(pose, lines, x, y, font);
        }
    }

    public void renderComponentTooltip(Font font, List<Component> lines, int x, int y, ItemStack stack) {
        Screen screen = screen();
        if (screen != null) {
            screen.renderComponentTooltip(pose, lines, x, y, font, stack);
        }
    }
}
