package dev.deepdaddyttv.deepnullreforged.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.List;

/**
 * Draws with the newer screen-drawing calls the 4.4.0 screens are written against, on top of 1.21.1's
 * {@link GuiGraphics}. Layers ({@link #nextStratum()}) become depth steps, and tooltips are held until
 * {@link #finish()} draws them on top.
 */
public final class GuiGraphicsExtractor {
    private static final float STRATUM_DEPTH = 400.0F;
    private final GuiGraphics graphics;
    private final Pose pose;
    private float strata;
    private @Nullable Runnable tooltip;

    public GuiGraphicsExtractor(GuiGraphics graphics) {
        this.graphics = graphics;
        this.pose = new Pose(graphics);
    }

    public GuiGraphics raw() {
        return graphics;
    }

    public Pose pose() {
        return pose;
    }

    /** Everything drawn after this sits above everything drawn before it. */
    public void nextStratum() {
        graphics.flush();
        graphics.pose().translate(0.0F, 0.0F, STRATUM_DEPTH);
        strata += STRATUM_DEPTH;
    }

    /** Draws a held tooltip and undoes the layer steps. Call once at the end of the frame. */
    public void finish() {
        graphics.flush();
        if (strata != 0.0F) {
            graphics.pose().translate(0.0F, 0.0F, -strata);
            strata = 0.0F;
        }
        if (tooltip != null) {
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, 0.0F, 2000.0F);
            tooltip.run();
            graphics.pose().popPose();
            tooltip = null;
        }
    }

    public int guiWidth() {
        return graphics.guiWidth();
    }

    public int guiHeight() {
        return graphics.guiHeight();
    }

    public void fill(int x1, int y1, int x2, int y2, int color) {
        graphics.fill(x1, y1, x2, y2, color);
    }

    public void fillGradient(int x1, int y1, int x2, int y2, int from, int to) {
        graphics.fillGradient(x1, y1, x2, y2, from, to);
    }

    public void outline(int x, int y, int width, int height, int color) {
        graphics.renderOutline(x, y, width, height, color);
    }

    public void hLine(int x1, int x2, int y, int color) {
        graphics.hLine(x1, x2, y, color);
    }

    public void vLine(int x, int y1, int y2, int color) {
        graphics.vLine(x, y1, y2, color);
    }

    public void enableScissor(int x1, int y1, int x2, int y2) {
        graphics.enableScissor(x1, y1, x2, y2);
    }

    public void disableScissor() {
        graphics.disableScissor();
    }

    public void text(Font font, Component text, int x, int y, int color, boolean shadow) {
        graphics.drawString(font, text, x, y, color, shadow);
    }

    public void text(Font font, Component text, int x, int y, int color) {
        graphics.drawString(font, text, x, y, color);
    }

    public void text(Font font, String text, int x, int y, int color, boolean shadow) {
        graphics.drawString(font, text, x, y, color, shadow);
    }

    public void text(Font font, String text, int x, int y, int color) {
        graphics.drawString(font, text, x, y, color);
    }

    public void text(Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
        graphics.drawString(font, text, x, y, color, shadow);
    }

    public void text(Font font, FormattedCharSequence text, int x, int y, int color) {
        graphics.drawString(font, text, x, y, color);
    }

    public void centeredText(Font font, Component text, int x, int y, int color) {
        graphics.drawCenteredString(font, text, x, y, color);
    }

    public void item(ItemStack stack, int x, int y) {
        graphics.renderItem(stack, x, y);
        drawLaterOnTop();
    }

    public void fakeItem(ItemStack stack, int x, int y) {
        graphics.renderFakeItem(stack, x, y);
        drawLaterOnTop();
    }

    // Items are drawn with depth; the screens expect whatever they draw next (counts, outlines, shading) to sit on top.
    private void drawLaterOnTop() {
        graphics.flush();
        com.mojang.blaze3d.systems.RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, net.minecraft.client.Minecraft.ON_OSX);
    }

    public void itemDecorations(Font font, ItemStack stack, int x, int y) {
        graphics.renderItemDecorations(font, stack, x, y);
    }

    public void itemDecorations(Font font, ItemStack stack, int x, int y, @Nullable String text) {
        graphics.renderItemDecorations(font, stack, x, y, text);
    }

    public void blit(RenderPipelines pipeline, ResourceLocation texture, int x, int y, float u, float v, int width, int height,
            int textureWidth, int textureHeight) {
        graphics.blit(texture, x, y, u, v, width, height, textureWidth, textureHeight);
    }

    public void blit(RenderPipelines pipeline, ResourceLocation texture, int x, int y, float u, float v, int width, int height,
            int textureWidth, int textureHeight, int color) {
        withColor(color, () -> graphics.blit(texture, x, y, u, v, width, height, textureWidth, textureHeight));
    }

    public void blit(RenderPipelines pipeline, ResourceLocation texture, int x, int y, float u, float v, int width, int height,
            int regionWidth, int regionHeight, int textureWidth, int textureHeight) {
        graphics.blit(texture, x, y, width, height, u, v, regionWidth, regionHeight, textureWidth, textureHeight);
    }

    public void blit(RenderPipelines pipeline, ResourceLocation texture, int x, int y, float u, float v, int width, int height,
            int regionWidth, int regionHeight, int textureWidth, int textureHeight, int color) {
        withColor(color, () -> graphics.blit(texture, x, y, width, height, u, v, regionWidth, regionHeight, textureWidth, textureHeight));
    }

    /** Draws {@code texture} stretched over x0..x1, y0..y1 with the given texture coordinates (0..1). */
    public void blit(ResourceLocation texture, int x0, int y0, int x1, int y1, float u0, float u1, float v0, float v1) {
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.enableBlend();
        Matrix4f matrix = graphics.pose().last().pose();
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.addVertex(matrix, x0, y0, 0).setUv(u0, v0);
        buffer.addVertex(matrix, x0, y1, 0).setUv(u0, v1);
        buffer.addVertex(matrix, x1, y1, 0).setUv(u1, v1);
        buffer.addVertex(matrix, x1, y0, 0).setUv(u1, v0);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.disableBlend();
    }

    public void blitSprite(RenderPipelines pipeline, ResourceLocation sprite, int x, int y, int width, int height) {
        graphics.blitSprite(sprite, x, y, width, height);
    }

    public void blitSprite(RenderPipelines pipeline, ResourceLocation sprite, int x, int y, int width, int height, int color) {
        withColor(color, () -> graphics.blitSprite(sprite, x, y, width, height));
    }

    public void blitSprite(RenderPipelines pipeline, net.minecraft.client.renderer.texture.TextureAtlasSprite sprite, int x, int y,
                           int width, int height, int color) {
        graphics.blit(x, y, 0, width, height, sprite, ((color >> 16) & 0xFF) / 255.0F, ((color >> 8) & 0xFF) / 255.0F,
                (color & 0xFF) / 255.0F, ((color >>> 24) & 0xFF) / 255.0F);
    }

    public void setTooltipForNextFrame(Font font, List<Component> lines, java.util.Optional<net.minecraft.world.inventory.tooltip.TooltipComponent> image,
                                       ItemStack stack, int x, int y) {
        tooltip = () -> graphics.renderTooltip(font, lines, image, stack, x, y);
    }

    private void withColor(int argb, Runnable draw) {
        graphics.flush();
        RenderSystem.enableBlend();
        graphics.setColor(((argb >> 16) & 0xFF) / 255.0F, ((argb >> 8) & 0xFF) / 255.0F, (argb & 0xFF) / 255.0F, ((argb >>> 24) & 0xFF) / 255.0F);
        draw.run();
        graphics.flush();
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    public void setTooltipForNextFrame(Font font, Component text, int x, int y) {
        tooltip = () -> graphics.renderTooltip(font, text, x, y);
    }

    public void setTooltipForNextFrame(Font font, List<FormattedCharSequence> lines, int x, int y) {
        tooltip = () -> graphics.renderTooltip(font, lines, x, y);
    }

    public void setTooltipForNextFrame(Font font, ItemStack stack, int x, int y) {
        tooltip = () -> graphics.renderTooltip(font, stack, x, y);
    }

    public void setComponentTooltipForNextFrame(Font font, List<Component> lines, int x, int y) {
        tooltip = () -> graphics.renderComponentTooltip(font, lines, x, y);
    }

    public boolean hasTooltip() {
        return tooltip != null;
    }

    /** The 2D pose calls of the newer API, on 1.21.1's pose stack. */
    public static final class Pose {
        private final GuiGraphics graphics;

        private Pose(GuiGraphics graphics) {
            this.graphics = graphics;
        }

        public void pushMatrix() {
            graphics.pose().pushPose();
        }

        public void popMatrix() {
            graphics.pose().popPose();
        }

        public void translate(float x, float y) {
            graphics.pose().translate(x, y, 0.0F);
        }

        public void scale(float x, float y) {
            graphics.pose().scale(x, y, 1.0F);
        }
    }
}
