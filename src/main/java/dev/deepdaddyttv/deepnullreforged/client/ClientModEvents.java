package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.registry.ModEntityTypes;
import com.mojang.blaze3d.platform.InputConstants;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.client.render.DeepNullDockRenderer;
import dev.deepdaddyttv.deepnullreforged.client.render.DeepNullItemRendering;
import dev.deepdaddyttv.deepnullreforged.client.render.NullWorkbenchRenderer;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlockEntities;
import dev.deepdaddyttv.deepnullreforged.registry.ModItems;
import dev.deepdaddyttv.deepnullreforged.registry.ModMenus;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class ClientModEvents {
    private static final KeyMapping.Category KEY_CATEGORY = KeyMapping.Category.register(DeepNullReforged.id("keybindings"));
    public static final KeyMapping NEXT_ITEM = new KeyMapping("key.next_item.desc", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), KEY_CATEGORY);
    public static final KeyMapping PREVIOUS_ITEM = new KeyMapping("key.previous_item.desc", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), KEY_CATEGORY);
    public static final KeyMapping OPEN_DEEP_NULL = new KeyMapping("key.open_deepnull.desc", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), KEY_CATEGORY);
    public static final KeyMapping TOGGLE_TRANSFER_LOCK = new KeyMapping("key.toggle_transfer_lock.desc", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), KEY_CATEGORY);
    public static final KeyMapping TOGGLE_TRANSFER_DIRECTION = new KeyMapping("key.toggle_transfer_direction.desc", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), KEY_CATEGORY);
    public static final KeyMapping TOGGLE_SPONGE = new KeyMapping("key.toggle_sponge.desc", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), KEY_CATEGORY);
    public static final KeyMapping TOGGLE_HUD = new KeyMapping("key.toggle_hud.desc", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), KEY_CATEGORY);
    public static final KeyMapping TOGGLE_AUTO_PICKUP = new KeyMapping("key.toggle_auto_pickup.desc", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), KEY_CATEGORY);
    public static final KeyMapping TOGGLE_GLOBAL_AUTO_PICKUP = new KeyMapping("key.toggle_global_auto_pickup.desc", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), KEY_CATEGORY);
    public static final KeyMapping TOGGLE_AUTO_FEEDING = new KeyMapping("key.toggle_auto_feeding.desc", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), KEY_CATEGORY);
    public static final KeyMapping TOGGLE_AUTO_SMELTING = new KeyMapping("key.toggle_auto_smelting.desc", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), KEY_CATEGORY);
    public static final KeyMapping CYCLE_STONE_GENERATOR = new KeyMapping("key.cycle_stone_generator.desc", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), KEY_CATEGORY);
    private static boolean initialized;
    public static final KeyMapping NULL_SHORTCUT_SWAP = new KeyMapping("key.null_shortcut_swap.desc", InputConstants.Type.KEYBOARD, InputConstants.KEY_TAB, KEY_CATEGORY);
    public static final KeyMapping NULL_SHORTCUT_MERGE = new KeyMapping("key.null_shortcut_merge.desc", InputConstants.Type.KEYBOARD, InputConstants.KEY_GRAVE, KEY_CATEGORY);
    public static final KeyMapping NULL_SHORTCUT_CLEAR = new KeyMapping("key.null_shortcut_clear.desc", InputConstants.Type.KEYBOARD, InputConstants.KEY_DELETE, KEY_CATEGORY);
    public static final KeyMapping NULL_SHORTCUT_SELECT = new KeyMapping("key.null_shortcut_select.desc", InputConstants.Type.KEYBOARD, InputConstants.KEY_LALT, KEY_CATEGORY);
    public static final KeyMapping NULL_SHORTCUT_CYCLE = new KeyMapping("key.null_shortcut_cycle_extract_limit.desc", InputConstants.Type.KEYBOARD, InputConstants.KEY_LCONTROL, KEY_CATEGORY);

    private ClientModEvents() {
    }

    /** replaceBlocksWithLegacy: a built-in, always-on resource pack puts the original Dock and Workbench models back. */
    private static void addLegacyBlocksPack() {
        if (!dev.deepdaddyttv.deepnullreforged.DeepNullConfig.replaceBlocksWithLegacy()) {
            return;
        }
        net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(dev.deepdaddyttv.deepnullreforged.DeepNullReforged.MODID).ifPresent(container ->
                net.fabricmc.fabric.api.resource.ResourceManagerHelper.registerBuiltinResourcePack(
                        dev.deepdaddyttv.deepnullreforged.DeepNullReforged.id("legacy_blocks"),
                        container,
                        net.minecraft.network.chat.Component.literal("DeepNull Reforged: original Dock and Workbench"),
                        net.fabricmc.fabric.api.resource.ResourcePackActivationType.ALWAYS_ENABLED));
    }

    public static void initialize() {
        if (initialized) {
            return;
        }
        initialized = true;

        dev.deepdaddyttv.deepnullreforged.menu.NullLayout.setClientThemeSource(dev.deepdaddyttv.deepnullreforged.DeepNullConfig::getRenderedUiTheme);
        DeepNullItemRendering.initialize();
        addLegacyBlocksPack();

        // Minecraft 26.4 keeps menu screens and block entity renderers in client registries.
        MenuScreens.ScreenConstructor<DeepNullMenu, AbstractContainerScreen<DeepNullMenu>> deepNullScreen = ClientModEvents::createDeepNullScreen;
        MenuScreens.ScreenConstructor<dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu, NullWorkbenchScreen> workbenchScreen = NullWorkbenchScreen::new;
        Registry.register(BuiltInClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(ModMenus.DEEP_NULL_MENU.get()), deepNullScreen);
        Registry.register(BuiltInClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(ModMenus.NULL_WORKBENCH_MENU.get()), workbenchScreen);
        MenuScreens.ScreenConstructor<dev.deepdaddyttv.deepnullreforged.controller.ControllerMenu, NullControllerScreen> controllerScreen = NullControllerScreen::new;
        Registry.register(BuiltInClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(ModMenus.NULL_CONTROLLER_MENU.get()), controllerScreen);

        KeyMappingHelper.registerKeyMapping(NEXT_ITEM);
        KeyMappingHelper.registerKeyMapping(PREVIOUS_ITEM);
        KeyMappingHelper.registerKeyMapping(OPEN_DEEP_NULL);
        KeyMappingHelper.registerKeyMapping(TOGGLE_TRANSFER_LOCK);
        KeyMappingHelper.registerKeyMapping(TOGGLE_TRANSFER_DIRECTION);
        KeyMappingHelper.registerKeyMapping(TOGGLE_SPONGE);
        KeyMappingHelper.registerKeyMapping(TOGGLE_HUD);
        KeyMappingHelper.registerKeyMapping(TOGGLE_AUTO_PICKUP);
        KeyMappingHelper.registerKeyMapping(TOGGLE_GLOBAL_AUTO_PICKUP);
        KeyMappingHelper.registerKeyMapping(TOGGLE_AUTO_FEEDING);
        KeyMappingHelper.registerKeyMapping(TOGGLE_AUTO_SMELTING);
        KeyMappingHelper.registerKeyMapping(CYCLE_STONE_GENERATOR);
        KeyMappingHelper.registerKeyMapping(NULL_SHORTCUT_SWAP);
        KeyMappingHelper.registerKeyMapping(NULL_SHORTCUT_MERGE);
        KeyMappingHelper.registerKeyMapping(NULL_SHORTCUT_CLEAR);
        KeyMappingHelper.registerKeyMapping(NULL_SHORTCUT_SELECT);
        KeyMappingHelper.registerKeyMapping(NULL_SHORTCUT_CYCLE);

        BlockEntityRendererProvider<dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity, DeepNullDockRenderer.RenderState> dockRenderer = DeepNullDockRenderer::new;
        BlockEntityRendererProvider<dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity, NullWorkbenchRenderer.RenderState> workbenchRenderer = NullWorkbenchRenderer::new;
        Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(ModBlockEntities.DEEP_NULL_DOCK.get()), dockRenderer);
        Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(ModBlockEntities.NULL_WORKBENCH.get()), workbenchRenderer);
        BlockEntityRendererProvider<dev.deepdaddyttv.deepnullreforged.controller.NullControllerBlockEntity, dev.deepdaddyttv.deepnullreforged.client.render.NullControllerRenderer.RenderState> controllerRenderer = dev.deepdaddyttv.deepnullreforged.client.render.NullControllerRenderer::new;
        Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(ModBlockEntities.NULL_CONTROLLER.get()), controllerRenderer);
        dev.deepdaddyttv.deepnullreforged.client.render.NullControllerRenderer.registerShaderPackPrograms();
        net.minecraft.client.renderer.entity.EntityRendererProvider<dev.deepdaddyttv.deepnullreforged.entity.DampNullBalloon> balloonRenderer = net.minecraft.client.renderer.entity.ThrownItemRenderer::new;
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, DeepNullReforged.id("damp_null_balloon"), balloonRenderer);
    }

    private static AbstractContainerScreen<DeepNullMenu> createDeepNullScreen(DeepNullMenu menu, Inventory inventory, Component title) {
        return switch (menu.getViewMode()) {
            case MAIN -> new DeepNullScreen(menu, inventory, title);
            case FLUID -> new DeepNullFluidScreen(menu, inventory, title);
            case UPGRADES -> new DeepNullUpgradeScreen(menu, inventory, title);
            case FILTER, AUTO_SMELT_FILTER -> new DeepNullFilterScreen(menu, inventory, title);
        };
    }

    // Screens check mouse buttons directly. Registering them as key mappings on mouse 1-3 clashes with
    // vanilla attack, use and pick block in Controls (#23).
    /** The menu-click button for a screen mouse button: Minecraft 26.3 numbers mouse buttons from 1 (left), menus from 0. */
    public static int containerClickButton(int mouseButton) {
        return switch (mouseButton) {
            case InputConstants.MOUSE_BUTTON_LEFT -> 0;
            case InputConstants.MOUSE_BUTTON_RIGHT -> 1;
            default -> mouseButton;
        };
    }

    public static boolean isPrimaryGuiButton(int button) {
        return button == InputConstants.MOUSE_BUTTON_LEFT;
    }

    public static boolean isSecondaryGuiButton(int button) {
        return button == InputConstants.MOUSE_BUTTON_RIGHT;
    }

    public static boolean isTertiaryGuiButton(int button) {
        return button == InputConstants.MOUSE_BUTTON_MIDDLE;
    }

}
