package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.client.theme.NullTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * The Fuzzy panel's tag box (design "C"): an empty box lists the slot item's own tags, typing searches every
 * item tag in the game with the item's own tags first (gold). Arrows or the wheel move the highlight, Tab copies it
 * into the box, Enter or a click sets it, and Enter on an empty box clears the tag.
 */
final class FuzzyTagBox {
    static final int BOX_HEIGHT = 13;
    static final int ROW_HEIGHT = 10;
    static final int VISIBLE_ROWS = 4;
    static final int LIST_HEIGHT = VISIBLE_ROWS * ROW_HEIGHT + 2;
    private static final int OWN_TAG_COLOR = 0xFFF2C94C;
    /** Every theme draws the box dark (Vanilla and Legacy use a black box), so its text is white. */
    private static final int BOX_TEXT_COLOR = 0xFFFFFFFF;

    private final Font font;
    private final EditBox box;
    private final Consumer<String> onSet;
    private List<String> ownTags = List.of();
    private String currentTag = "";
    private List<String> suggestions = List.of();
    private int highlight = -1;
    private int scroll;
    private String lastQuery;

    FuzzyTagBox(Font font, int width, Consumer<String> onSet) {
        this.font = font;
        this.onSet = onSet;
        this.box = new EditBox(font, 0, 0, width - 6, BOX_HEIGHT - 4, Component.translatable("dn.fuzzy.tag.box"));
        box.setMaxLength(dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads.MenuFuzzyPayload.MAX_TAG);
        box.setBordered(false);
        box.setHint(Component.translatable("dn.fuzzy.tag.hint"));
        // This EditBox has no filter hook, so whitespace is stripped after each edit instead.
        box.setResponder(value -> {
            if (value.chars().anyMatch(Character::isWhitespace)) {
                box.setValue(value.replaceAll("\\s", ""));
            }
        });
    }

    EditBox editBox() {
        return box;
    }

    boolean isFocused() {
        return box.isFocused();
    }

    void setFocused(boolean focused) {
        box.setFocused(focused);
    }

    /** Shows the slot's state; the box text follows the saved tag unless the player is typing. */
    void sync(List<String> ownTags, String currentTag, boolean slotChanged) {
        boolean changed = slotChanged || !this.currentTag.equals(currentTag) || !this.ownTags.equals(ownTags);
        this.ownTags = ownTags;
        this.currentTag = currentTag;
        if (changed) {
            lastQuery = null;
            if (slotChanged) {
                box.setFocused(false);
            }
            if (slotChanged || !box.isFocused()) {
                box.setValue(currentTag);
                box.moveCursorToStart(false);
            }
        }
        refresh();
    }

    private String query() {
        String value = box.getValue().strip();
        return value.startsWith("#") ? value.substring(1) : value;
    }

    private void refresh() {
        String query = query().toLowerCase(Locale.ROOT);
        if (query.equals(lastQuery)) {
            return;
        }
        lastQuery = query;
        // The saved tag in the box counts as "not searching yet": show this item's tags so the others are a click away.
        if (query.isEmpty() || query.equals(currentTag)) {
            suggestions = ownTags;
        } else {
            LinkedHashSet<String> found = new LinkedHashSet<>();
            for (String tag : ownTags) {
                if (tag.contains(query)) {
                    found.add(tag);
                }
            }
            List<String> others = new ArrayList<>();
            List<String> otherContains = new ArrayList<>();
            var level = Minecraft.getInstance().level;
            if (level != null) {
                level.registryAccess().lookupOrThrow(Registries.ITEM).listTagIds().forEach(key -> {
                    String id = key.location().toString();
                    if (found.contains(id)) {
                        return;
                    }
                    if (id.startsWith(query) || key.location().getPath().startsWith(query)) {
                        others.add(id);
                    } else if (id.contains(query)) {
                        otherContains.add(id);
                    }
                });
            }
            others.sort(null);
            otherContains.sort(null);
            found.addAll(others);
            found.addAll(otherContains);
            suggestions = List.copyOf(found);
        }
        int current = suggestions.indexOf(currentTag);
        highlight = query.isEmpty() || query.equals(currentTag) ? current : (suggestions.isEmpty() ? -1 : 0);
        scroll = 0;
        keepHighlightVisible();
    }

    private void keepHighlightVisible() {
        if (highlight >= 0) {
            if (highlight < scroll) {
                scroll = highlight;
            } else if (highlight >= scroll + VISIBLE_ROWS) {
                scroll = highlight - VISIBLE_ROWS + 1;
            }
        }
        scroll = Math.max(0, Math.min(scroll, Math.max(0, suggestions.size() - VISIBLE_ROWS)));
    }

    void render(GuiGraphicsExtractor graphics, NullTheme theme, int x, int y, int width, int mouseX, int mouseY, float partialTick) {
        refresh();
        frame(graphics, theme, x, y, width, BOX_HEIGHT, box.isFocused());
        box.setX(x + 3);
        box.setY(y + 3);
        box.setTextColor(BOX_TEXT_COLOR);
        graphics.nextStratum();
        box.extractRenderState(graphics, mouseX, mouseY, partialTick);

        int listY = y + BOX_HEIGHT + 1;
        frame(graphics, theme, x, listY, width, LIST_HEIGHT, false);
        if (suggestions.isEmpty()) {
            String empty = Component.translatable(ownTags.isEmpty() && query().isEmpty() ? "dn.fuzzy.tag.no_tags" : "dn.fuzzy.tag.no_match").getString();
            graphics.text(font, font.plainSubstrByWidth(empty, width - 6), x + 3, listY + 2, BOX_TEXT_COLOR, false);
            return;
        }
        boolean scrollbar = suggestions.size() > VISIBLE_ROWS;
        int textWidth = width - 6 - (scrollbar ? 3 : 0);
        for (int row = 0; row < VISIBLE_ROWS && scroll + row < suggestions.size(); row++) {
            int index = scroll + row;
            String tag = suggestions.get(index);
            int rowY = listY + 1 + row * ROW_HEIGHT;
            if (index == highlight) {
                graphics.fill(x + 1, rowY, x + width - 1 - (scrollbar ? 3 : 0), rowY + ROW_HEIGHT, 0xFF3E8E57);
            } else if (isWithin(mouseX, mouseY, x, rowY, width, ROW_HEIGHT)) {
                graphics.fill(x + 1, rowY, x + width - 1 - (scrollbar ? 3 : 0), rowY + ROW_HEIGHT, 0x30FFFFFF);
            }
            String label = "#" + tag;
            if (font.width(label) > textWidth) {
                label = font.plainSubstrByWidth(label, textWidth - font.width("…")) + "…";
            }
            graphics.text(font, label, x + 3, rowY + 1, ownTags.contains(tag) ? OWN_TAG_COLOR : BOX_TEXT_COLOR, false);
        }
        if (scrollbar) {
            int trackH = LIST_HEIGHT - 2;
            int thumbH = Math.max(6, trackH * VISIBLE_ROWS / suggestions.size());
            int thumbY = listY + 1 + (trackH - thumbH) * scroll / Math.max(1, suggestions.size() - VISIBLE_ROWS);
            graphics.fill(x + width - 3, thumbY, x + width - 1, thumbY + thumbH, 0xFFA0A0A0);
        }
    }

    /** The row's full tag as a tooltip when it had to be cut. */
    String hoveredTag(int x, int y, int width, int mouseX, int mouseY) {
        int index = rowAt(x, y, width, mouseX, mouseY);
        return index < 0 ? null : suggestions.get(index);
    }

    private int rowAt(int x, int y, int width, double mouseX, double mouseY) {
        int listY = y + BOX_HEIGHT + 2;
        if (!isWithin(mouseX, mouseY, x, listY, width, VISIBLE_ROWS * ROW_HEIGHT)) {
            return -1;
        }
        int index = scroll + (int) ((mouseY - listY) / ROW_HEIGHT);
        return index < suggestions.size() ? index : -1;
    }

    private static void frame(GuiGraphicsExtractor graphics, NullTheme theme, int x, int y, int width, int height, boolean focused) {
        if (theme.isLegacy()) {
            graphics.fill(x, y, x + width, y + height, 0xFF000000);
            graphics.outline(x, y, width, height, 0xFF5A5A5A);
        } else {
            theme.well(graphics, x, y, width, height);
            if (theme.theme() == dev.deepdaddyttv.deepnullreforged.UiTheme.VANILLA) {
                // The light vanilla well is too pale for white and gold text: use vanilla's own black text box.
                graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFF000000);
            }
        }
        if (focused) {
            graphics.outline(x, y, width, height, 0xFFFFFFFF);
        }
    }

    boolean click(int x, int y, int width, double mouseX, double mouseY) {
        if (isWithin(mouseX, mouseY, x, y, width, BOX_HEIGHT)) {
            box.setFocused(true);
            box.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(mouseX, mouseY, new net.minecraft.client.input.MouseButtonInfo(0, 0)), false);
            return true;
        }
        int index = rowAt(x, y, width, mouseX, mouseY);
        if (index >= 0) {
            set(suggestions.get(index));
            return true;
        }
        box.setFocused(false);
        return isWithin(mouseX, mouseY, x, y, width, BOX_HEIGHT + 1 + LIST_HEIGHT);
    }

    boolean scroll(int x, int y, int width, double mouseX, double mouseY, double amount) {
        if (!isWithin(mouseX, mouseY, x, y + BOX_HEIGHT + 1, width, LIST_HEIGHT) || suggestions.size() <= VISIBLE_ROWS) {
            return false;
        }
        scroll -= (int) Math.signum(amount);
        scroll = Math.max(0, Math.min(scroll, suggestions.size() - VISIBLE_ROWS));
        return true;
    }

    /** Keys while the box has focus. Returns true when used; Escape is left to the screen. */
    boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (key == InputConstants.KEY_DOWN || key == InputConstants.KEY_UP) {
            if (!suggestions.isEmpty()) {
                highlight = Math.floorMod(highlight + (key == InputConstants.KEY_DOWN ? 1 : -1), suggestions.size());
                keepHighlightVisible();
            }
            return true;
        }
        if (key == InputConstants.KEY_TAB) {
            if (highlight >= 0 && highlight < suggestions.size()) {
                box.setValue(suggestions.get(highlight));
                box.moveCursorToEnd(false);
            }
            return true;
        }
        if (event.isConfirmation()) {
            String typed = query();
            if (typed.isEmpty()) {
                set("");
            } else if (highlight >= 0 && highlight < suggestions.size()) {
                set(suggestions.get(highlight));
            } else if (isKnownTag(typed)) {
                set(typed);
            }
            return true;
        }
        if (event.isEscape()) {
            box.setValue(currentTag);
            box.setFocused(false);
            return true;
        }
        box.keyPressed(event);
        return true;
    }

    /** Only a tag the game knows can be set by typing it out; a typo or stray keys set nothing. */
    private static boolean isKnownTag(String typed) {
        var id = net.minecraft.resources.Identifier.tryParse(typed);
        var level = Minecraft.getInstance().level;
        return id != null && level != null && level.registryAccess().lookupOrThrow(Registries.ITEM)
                .get(net.minecraft.tags.TagKey.create(Registries.ITEM, id)).isPresent();
    }

    boolean charTyped(CharacterEvent event) {
        return box.charTyped(event);
    }

    private void set(String tag) {
        currentTag = tag;
        box.setValue(tag);
        box.moveCursorToStart(false);
        box.setFocused(false);
        lastQuery = null;
        onSet.accept(tag);
    }

    private static boolean isWithin(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
