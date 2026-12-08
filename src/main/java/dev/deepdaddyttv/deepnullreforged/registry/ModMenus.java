package dev.deepdaddyttv.deepnullreforged.registry;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, DeepNullReforged.MODID);

    public static final RegistryObject<MenuType<DeepNullMenu>> DEEP_NULL_MENU = MENUS.register(
            "deep_null",
            () -> net.minecraftforge.common.extensions.IForgeMenuType.create(DeepNullMenu::new)
    );

    public static final RegistryObject<MenuType<NullWorkbenchMenu>> NULL_WORKBENCH_MENU = MENUS.register(
            "null_workbench",
            () -> net.minecraftforge.common.extensions.IForgeMenuType.create((containerId, inventory, buf) -> new NullWorkbenchMenu(containerId, inventory, buf.readBlockPos()))
    );

    private ModMenus() {
    }
}
