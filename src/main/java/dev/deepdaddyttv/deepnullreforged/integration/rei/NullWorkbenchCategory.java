package dev.deepdaddyttv.deepnullreforged.integration.rei;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;

/** REI's page of Null Workbench recipes, laid out like the JEI page. */
final class NullWorkbenchCategory implements DisplayCategory<NullWorkbenchDisplay> {
    private static final Identifier BACKGROUND_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_crafting_gui.png");
    private static final Identifier PROGRESS_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_crafting_gui_bar_progress.png");
    private static final int WIDTH = 160;
    private static final int HEIGHT = 80;
    private static final int PROGRESS_WIDTH = 133;
    private static final int PROGRESS_MILLIS = 3600;

    @Override
    public CategoryIdentifier<? extends NullWorkbenchDisplay> getCategoryIdentifier() {
        return NullWorkbenchDisplay.CATEGORY;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("container.deepnullreforged.null_workbench");
    }

    @Override
    public Renderer getIcon() {
        return EntryStacks.of(ModBlocks.NULL_WORKBENCH.get());
    }

    @Override
    public int getDisplayWidth(NullWorkbenchDisplay display) {
        return WIDTH;
    }

    @Override
    public int getDisplayHeight() {
        return HEIGHT;
    }

    @Override
    public List<Widget> setupDisplay(NullWorkbenchDisplay display, Rectangle bounds) {
        int x = bounds.getCenterX() - (WIDTH / 2);
        int y = bounds.getCenterY() - (HEIGHT / 2);
        List<Widget> widgets = new ArrayList<>();
        widgets.add(Widgets.createTexturedWidget(BACKGROUND_TEXTURE, x, y, 40, 48, WIDTH, HEIGHT));
        widgets.add(Widgets.createDrawableWidget((graphics, mouseX, mouseY, partialTick) -> {
            int filled = (int) (PROGRESS_WIDTH * (Util.getMillis() % PROGRESS_MILLIS) / PROGRESS_MILLIS);
            graphics.blit(RenderPipelines.GUI_TEXTURED, PROGRESS_TEXTURE, x + 21, y + 45, 61.0F, 93.0F, filled, 26, 256, 256);
        }));
        for (int i = 0; i < display.getInputEntries().size(); i++) {
            widgets.add(Widgets.createSlot(new Point(x + 15 + (i * 21), y + 25)).entries(display.getInputEntries().get(i)).markInput());
        }
        widgets.add(Widgets.createSlot(new Point(x + 141, y + 25)).entries(display.getOutputEntries().getFirst()).markOutput());
        return widgets;
    }
}
