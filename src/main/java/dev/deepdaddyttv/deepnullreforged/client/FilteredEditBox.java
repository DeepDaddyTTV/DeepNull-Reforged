package dev.deepdaddyttv.deepnullreforged.client;

import java.util.function.Predicate;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringUtil;

/**
 * Edit box that rejects typed or set text failing a filter. NeoForge 26.1 patched this into EditBox;
 * 26.2 dropped it, so the same checks live here: a set value must pass, and so must each typed insertion.
 */
public class FilteredEditBox extends EditBox {
    private Predicate<String> filter = value -> true;

    public FilteredEditBox(Font font, int x, int y, int width, int height, Component message) {
        super(font, x, y, width, height, message);
    }

    public void setFilter(Predicate<String> filter) {
        this.filter = filter;
    }

    @Override
    public void setValue(String value) {
        if (filter.test(value)) {
            super.setValue(value);
        }
    }

    @Override
    public void insertText(String input) {
        if (filter.test(StringUtil.filterText(input))) {
            super.insertText(input);
        }
    }
}
