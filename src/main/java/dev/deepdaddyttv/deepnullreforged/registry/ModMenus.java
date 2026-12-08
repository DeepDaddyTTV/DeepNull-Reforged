package dev.deepdaddyttv.deepnullreforged.registry;

import net.minecraft.core.Registry;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu;
import dev.deepdaddyttv.deepnullreforged.compat.ExtendedMenus;
import dev.deepdaddyttv.deepnullreforged.compat.network.ByteBufCodecs;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(net.minecraft.core.registries.Registries.MENU, DeepNullReforged.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<DeepNullMenu>> DEEP_NULL_MENU = MENUS.register(
            "deep_null",
            () -> ExtendedMenus.type(DeepNullMenu::new, DeepNullMenu.OpenData.STREAM_CODEC)
    );

    public static final DeferredHolder<MenuType<?>, MenuType<NullWorkbenchMenu>> NULL_WORKBENCH_MENU = MENUS.register(
            "null_workbench",
            () -> ExtendedMenus.type(NullWorkbenchMenu::new, ByteBufCodecs.BLOCK_POS)
    );

    private ModMenus() {
    }

    public static void register() {
        MENUS.register();
    }
}
