package dev.deepdaddyttv.deepnullreforged.block;

import net.minecraft.util.IStringSerializable;

/** The Null Workbench is two blocks wide: the main half holds the machine, the extension is the display end. */
public enum NullWorkbenchPart implements IStringSerializable {
    MAIN("main"),
    EXTENSION("extension");

    private final String name;

    NullWorkbenchPart(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    @Override
    public String toString() {
        return name;
    }
}
