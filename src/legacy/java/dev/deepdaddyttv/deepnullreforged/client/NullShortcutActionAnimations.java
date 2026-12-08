package dev.deepdaddyttv.deepnullreforged.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Feedback for storage shortcut actions: select pulse, swap arc, merge wind-up, clear burst, cycle nudge (main line). */
final class NullShortcutActionAnimations {
    static final long SELECT_MS = 400L;
    static final long SWAP_MS = 250L;
    static final long MERGE_WINDUP_MS = 250L;
    static final long MERGE_TRAVEL_MS = 180L;
    static final long DELETE_MS = 520L;
    static final long CYCLE_TWEEN_MS = 180L;
    static final long CYCLE_RETURN_MS = 180L;
    static final int DELETE_FRAGMENT_COUNT = 28;
    static final float SELECT_PEAK_SCALE = 1.5F;
    static final float MERGE_WINDUP_PEAK_SCALE = 1.75F;
    /** Animated items draw above the slot covers, which sit above the mode markers. */
    static final float COVER_Z = 320.0F;
    private static final float ITEM_Z = 330.0F;

    private static final int SELECT_OUTLINE = 0xFFE8F6FF;
    private static final int SELECT_FILL = 0x2450E2E2;
    private static final int SWAP_OUTLINE = 0xFFE6D47B;
    private static final int MERGE_OUTLINE = 0xFFB9F07A;
    private static final int DELETE_OUTLINE = 0xFFFF9F7A;
    private static final int DELETE_MASK = 0xAA050505;

    private final List<Animation> animations = new ArrayList<>();

    void startSelect(int slot, int x, int y) {
        animations.add(new Animation(Kind.SELECT, slot, -1, ItemStack.EMPTY, ItemStack.EMPTY, x, y, x, y, false));
    }

    void startSwap(int source, int destination, ItemStack sourceStack, ItemStack destinationStack, int sx, int sy, int dx, int dy) {
        animations.add(new Animation(Kind.SWAP, source, destination, sourceStack.copy(), destinationStack.copy(), sx, sy, dx, dy, false));
    }

    void startMerge(int source, int destination, ItemStack sourceStack, ItemStack destinationStack, int sx, int sy, int dx, int dy) {
        animations.add(new Animation(Kind.MERGE, source, destination, sourceStack.copy(), destinationStack.copy(), sx, sy, dx, dy, false));
    }

    void startDelete(int slot, ItemStack stack, int x, int y) {
        Animation animation = new Animation(Kind.DELETE, slot, -1, stack.copy(), ItemStack.EMPTY, x, y, x, y, false);
        animation.fragments = deleteFragments(x, y, stack.getItem().hashCode());
        animations.add(animation);
    }

    void startCycle(int slot, ItemStack stack, int x, int y, boolean forward) {
        animations.add(new Animation(Kind.CYCLE, slot, -1, stack.copy(), ItemStack.EMPTY, x, y, x, y, forward));
    }

    /** Slots whose real item is hidden while an animation draws a moving copy. */
    boolean suppressesItemSlot(int slot) {
        long now = System.currentTimeMillis();
        for (Animation animation : animations) {
            if (animation.kind != Kind.SELECT && animation.active(now)
                    && (animation.sourceIndex == slot || animation.destinationIndex == slot)) {
                return true;
            }
        }
        return false;
    }

    void clear() {
        animations.clear();
    }

    void render(MatrixStack matrix, FontRenderer font) {
        long now = System.currentTimeMillis();
        ItemRenderer items = Minecraft.getInstance().getItemRenderer();
        for (Iterator<Animation> iterator = animations.iterator(); iterator.hasNext(); ) {
            Animation animation = iterator.next();
            if (!animation.active(now)) {
                iterator.remove();
                continue;
            }
            long elapsed = now - animation.startMs;
            matrix.pushPose();
            matrix.translate(0.0D, 0.0D, ITEM_Z);
            switch (animation.kind) {
                case SELECT: {
                    float progress = clamp01(elapsed / (float) SELECT_MS);
                    float scale = 1.0F + (SELECT_PEAK_SCALE - 1.0F) * (float) Math.sin(Math.PI * easeInOut(progress));
                    int size = Math.round(16 * scale);
                    int x = Math.round(animation.sx + 8 - size / 2.0F);
                    int y = Math.round(animation.sy + 8 - size / 2.0F);
                    AbstractGui.fill(matrix, x, y, x + size, y + size, SELECT_FILL);
                    NullShortcutController.outline(matrix, x, y, size, size, SELECT_OUTLINE);
                    break;
                }
                case SWAP: {
                    NullShortcutController.outline(matrix, animation.sx, animation.sy, 16, 16, SWAP_OUTLINE);
                    NullShortcutController.outline(matrix, animation.dx, animation.dy, 16, 16, SWAP_OUTLINE);
                    float progress = easeInOut(clamp01(elapsed / (float) SWAP_MS));
                    float arc = (float) Math.sin(Math.PI * progress);
                    float[] perpendicular = perpendicular(animation);
                    float distance = distance(animation);
                    float offset = Math.max(8.0F, Math.min(24.0F, distance * 0.22F)) * arc;
                    renderItem(items, font, animation.source, lerp(animation.sx, animation.dx, progress) + 8 + perpendicular[0] * offset,
                            lerp(animation.sy, animation.dy, progress) + 8 + perpendicular[1] * offset, 1.0F + 0.25F * arc);
                    renderItem(items, font, animation.destination, lerp(animation.dx, animation.sx, progress) + 8 - perpendicular[0] * offset,
                            lerp(animation.dy, animation.sy, progress) + 8 - perpendicular[1] * offset, 1.0F + 0.25F * arc);
                    break;
                }
                case MERGE: {
                    NullShortcutController.outline(matrix, animation.dx, animation.dy, 16, 16, MERGE_OUTLINE);
                    renderItem(items, font, animation.destination, animation.dx + 8, animation.dy + 8, 1.0F);
                    if (elapsed <= MERGE_WINDUP_MS) {
                        float progress = clamp01(elapsed / (float) MERGE_WINDUP_MS);
                        float shake = (float) Math.sin(progress * Math.PI * 8.0F) * 1.5F * (1.0F - progress * 0.25F);
                        float scale = 1.0F + (MERGE_WINDUP_PEAK_SCALE - 1.0F) * (float) Math.sin(Math.PI * progress);
                        renderItem(items, font, animation.source, animation.sx + 8 + shake, animation.sy + 8, scale);
                    } else {
                        float progress = easeInOut(clamp01((elapsed - MERGE_WINDUP_MS) / (float) MERGE_TRAVEL_MS));
                        if (progress < 1.0F) {
                            float sx = animation.sx + 8;
                            float sy = animation.sy + 8;
                            float dx = animation.dx + 8;
                            float dy = animation.dy + 8;
                            renderItem(items, font, animation.source, quadratic(sx, (sx + dx) / 2.0F, dx, progress),
                                    quadratic(sy, Math.min(sy, dy) - 32.0F, dy, progress), 1.0F);
                        }
                    }
                    break;
                }
                case DELETE: {
                    float progress = clamp01(elapsed / (float) DELETE_MS);
                    AbstractGui.fill(matrix, animation.sx, animation.sy, animation.sx + 16, animation.sy + 16,
                            withAlpha(DELETE_MASK, Math.round((1.0F - progress) * 170.0F)));
                    NullShortcutController.outline(matrix, animation.sx, animation.sy, 16, 16, DELETE_OUTLINE);
                    float eased = 1.0F - (1.0F - progress) * (1.0F - progress);
                    for (float[] fragment : animation.fragments) {
                        int x = Math.round(fragment[0] + fragment[2] * eased);
                        int y = Math.round(fragment[1] + fragment[3] * eased + progress * progress * 24.0F);
                        int size = (int) fragment[4];
                        AbstractGui.fill(matrix, x, y, x + size, y + size, withAlpha((int) fragment[5], Math.round((1.0F - progress) * 255.0F)));
                    }
                    break;
                }
                case CYCLE: {
                    float offset;
                    if (elapsed <= CYCLE_TWEEN_MS) {
                        offset = (animation.forward ? -1.0F : 1.0F) * 5.0F * (float) Math.sin(Math.PI * clamp01(elapsed / (float) CYCLE_TWEEN_MS));
                    } else {
                        offset = (animation.forward ? 1.0F : -1.0F) * 2.0F
                                * (float) Math.sin(Math.PI * clamp01((elapsed - CYCLE_TWEEN_MS) / (float) CYCLE_RETURN_MS));
                    }
                    renderItem(items, font, animation.source, animation.sx + 8, animation.sy + 8 + offset, 1.0F);
                    break;
                }
                default:
                    break;
            }
            matrix.popPose();
        }
    }

    private static void renderItem(ItemRenderer items, FontRenderer font, ItemStack stack, float centerX, float centerY, float scale) {
        if (stack.isEmpty()) return;
        ItemStack single = stack.copy();
        single.setCount(1);
        RenderSystem.pushMatrix();
        RenderSystem.translatef(centerX, centerY, ITEM_Z);
        RenderSystem.scalef(scale, scale, 1.0F);
        float previous = items.blitOffset;
        items.blitOffset = 0.0F;
        items.renderAndDecorateItem(single, -8, -8);
        items.blitOffset = previous;
        RenderSystem.popMatrix();
    }

    private static List<float[]> deleteFragments(int x, int y, int seedColor) {
        int[] palette = {opaque(seedColor), opaque(seedColor ^ 0x00282828), 0xFFFFFFFF};
        Random random = new Random((long) seedColor * 31L + Arrays.hashCode(palette) * 17L + 0x6D657267654CL);
        List<float[]> fragments = new ArrayList<>(DELETE_FRAGMENT_COUNT);
        for (int index = 0; index < DELETE_FRAGMENT_COUNT; index++) {
            float angle = (float) (random.nextFloat() * Math.PI * 2.0D);
            float speed = 10.0F + random.nextFloat() * 24.0F;
            fragments.add(new float[]{x + random.nextFloat() * 16, y + random.nextFloat() * 16,
                    (float) Math.cos(angle) * speed, (float) Math.sin(angle) * speed - 10.0F,
                    1 + random.nextInt(3), palette[random.nextInt(palette.length)]});
        }
        return fragments;
    }

    private static float[] perpendicular(Animation animation) {
        float dx = animation.dx - animation.sx;
        float dy = animation.dy - animation.sy;
        float length = distance(animation);
        return length <= 0.001F ? new float[]{0.0F, -1.0F} : new float[]{-dy / length, dx / length};
    }

    private static float distance(Animation animation) {
        float dx = animation.dx - animation.sx;
        float dy = animation.dy - animation.sy;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    private static float easeInOut(float value) { float t = clamp01(value); return t * t * (3.0F - 2.0F * t); }
    private static float clamp01(float value) { return Math.max(0.0F, Math.min(1.0F, value)); }
    private static float lerp(float from, float to, float progress) { return from + (to - from) * progress; }
    private static float quadratic(float start, float control, float end, float progress) { float inverse = 1.0F - progress; return inverse * inverse * start + 2.0F * inverse * progress * control + progress * progress * end; }
    private static int opaque(int color) { return (color >>> 24) == 0 ? color | 0xFF000000 : color; }
    private static int withAlpha(int color, int alpha) { return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0xFFFFFF); }

    private enum Kind { SELECT, SWAP, MERGE, DELETE, CYCLE }

    private static final class Animation {
        final Kind kind;
        final int sourceIndex;
        final int destinationIndex;
        final ItemStack source;
        final ItemStack destination;
        final int sx;
        final int sy;
        final int dx;
        final int dy;
        final boolean forward;
        final long startMs = System.currentTimeMillis();
        List<float[]> fragments = new ArrayList<>();

        Animation(Kind kind, int sourceIndex, int destinationIndex, ItemStack source, ItemStack destination,
                  int sx, int sy, int dx, int dy, boolean forward) {
            this.kind = kind;
            this.sourceIndex = sourceIndex;
            this.destinationIndex = destinationIndex;
            this.source = source;
            this.destination = destination;
            this.sx = sx;
            this.sy = sy;
            this.dx = dx;
            this.dy = dy;
            this.forward = forward;
        }

        boolean active(long now) {
            long elapsed = now - startMs;
            switch (kind) {
                case SELECT: return elapsed < SELECT_MS;
                case SWAP: return elapsed < SWAP_MS;
                case MERGE: return elapsed < MERGE_WINDUP_MS + MERGE_TRAVEL_MS;
                case DELETE: return elapsed < DELETE_MS;
                default: return elapsed < CYCLE_TWEEN_MS + CYCLE_RETURN_MS;
            }
        }
    }
}
