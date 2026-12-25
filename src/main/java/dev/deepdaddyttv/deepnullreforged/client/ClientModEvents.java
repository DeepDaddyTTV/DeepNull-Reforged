package dev.deepdaddyttv.deepnullreforged.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.client.render.DeepNullDockRenderer;
import dev.deepdaddyttv.deepnullreforged.client.render.DeepNullItemRendering;
import dev.deepdaddyttv.deepnullreforged.client.render.StyleableNullRendering;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlockEntities;
import dev.deepdaddyttv.deepnullreforged.registry.ModEntityTypes;
import dev.deepdaddyttv.deepnullreforged.registry.ModItems;
import dev.deepdaddyttv.deepnullreforged.registry.ModMenus;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.lwjgl.glfw.GLFW;

public final class ClientModEvents {
    public static final KeyMapping NEXT_ITEM = new KeyMapping("key.next_item.desc", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), "key.categories." + DeepNullReforged.MODID);
    public static final KeyMapping PREVIOUS_ITEM = new KeyMapping("key.previous_item.desc", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), "key.categories." + DeepNullReforged.MODID);
    public static final KeyMapping OPEN_DEEP_NULL = new KeyMapping("key.open_deepnull.desc", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), "key.categories." + DeepNullReforged.MODID);
    public static final KeyMapping TOGGLE_TRANSFER_LOCK = new KeyMapping("key.toggle_transfer_lock.desc", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), "key.categories." + DeepNullReforged.MODID);
    public static final KeyMapping TOGGLE_TRANSFER_DIRECTION = new KeyMapping("key.toggle_transfer_direction.desc", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), "key.categories." + DeepNullReforged.MODID);
    public static final KeyMapping TOGGLE_SPONGE = new KeyMapping("key.toggle_sponge.desc", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), "key.categories." + DeepNullReforged.MODID);
    public static final KeyMapping TOGGLE_HUD = new KeyMapping("key.toggle_hud.desc", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), "key.categories." + DeepNullReforged.MODID);
    public static final KeyMapping TOGGLE_AUTO_PICKUP = new KeyMapping("key.toggle_auto_pickup.desc", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), "key.categories." + DeepNullReforged.MODID);
    public static final KeyMapping TOGGLE_GLOBAL_AUTO_PICKUP = new KeyMapping("key.toggle_global_auto_pickup.desc", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), "key.categories." + DeepNullReforged.MODID);
    public static final KeyMapping TOGGLE_AUTO_FEEDING = new KeyMapping("key.toggle_auto_feeding.desc", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), "key.categories." + DeepNullReforged.MODID);
    public static final KeyMapping TOGGLE_AUTO_SMELTING = new KeyMapping("key.toggle_auto_smelting.desc", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), "key.categories." + DeepNullReforged.MODID);
    public static final KeyMapping CYCLE_STONE_GENERATOR = new KeyMapping("key.cycle_stone_generator.desc", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), "key.categories." + DeepNullReforged.MODID);
    private static boolean initialized;
    public static final KeyMapping NULL_SHORTCUT_SWAP = new KeyMapping("key.null_shortcut_swap.desc", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_TAB, "key.categories." + DeepNullReforged.MODID);
    public static final KeyMapping NULL_SHORTCUT_MERGE = new KeyMapping("key.null_shortcut_merge.desc", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_GRAVE_ACCENT, "key.categories." + DeepNullReforged.MODID);
    public static final KeyMapping NULL_SHORTCUT_CLEAR = new KeyMapping("key.null_shortcut_clear.desc", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_DELETE, "key.categories." + DeepNullReforged.MODID);
    public static final KeyMapping NULL_SHORTCUT_SELECT = new KeyMapping("key.null_shortcut_select.desc", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, "key.categories." + DeepNullReforged.MODID);
    public static final KeyMapping NULL_SHORTCUT_CYCLE = new KeyMapping("key.null_shortcut_cycle_extract_limit.desc", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_CONTROL, "key.categories." + DeepNullReforged.MODID);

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
        StyleableNullRendering.initialize();
        addLegacyBlocksPack();
        // The block models ask for the translucent layer (render_type), which only NeoForge reads from the JSON.
        net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlocks(
                net.minecraft.client.renderer.RenderType.translucent(),
                dev.deepdaddyttv.deepnullreforged.registry.ModBlocks.DEEP_NULL_DOCK.get(),
                dev.deepdaddyttv.deepnullreforged.registry.ModBlocks.NULL_WORKBENCH.get(),
                dev.deepdaddyttv.deepnullreforged.registry.ModBlocks.NULL_CONTROLLER.get());

        MenuScreens.register(ModMenus.DEEP_NULL_MENU.get(), ClientModEvents::createDeepNullScreen);
        MenuScreens.register(ModMenus.NULL_WORKBENCH_MENU.get(), NullWorkbenchScreen::new);
        MenuScreens.register(ModMenus.NULL_CONTROLLER_MENU.get(), NullControllerScreen::new);

        KeyBindingHelper.registerKeyBinding(NEXT_ITEM);
        KeyBindingHelper.registerKeyBinding(PREVIOUS_ITEM);
        KeyBindingHelper.registerKeyBinding(OPEN_DEEP_NULL);
        KeyBindingHelper.registerKeyBinding(TOGGLE_TRANSFER_LOCK);
        KeyBindingHelper.registerKeyBinding(TOGGLE_TRANSFER_DIRECTION);
        KeyBindingHelper.registerKeyBinding(TOGGLE_SPONGE);
        KeyBindingHelper.registerKeyBinding(TOGGLE_HUD);
        KeyBindingHelper.registerKeyBinding(TOGGLE_AUTO_PICKUP);
        KeyBindingHelper.registerKeyBinding(TOGGLE_GLOBAL_AUTO_PICKUP);
        KeyBindingHelper.registerKeyBinding(TOGGLE_AUTO_FEEDING);
        KeyBindingHelper.registerKeyBinding(TOGGLE_AUTO_SMELTING);
        KeyBindingHelper.registerKeyBinding(CYCLE_STONE_GENERATOR);
        KeyBindingHelper.registerKeyBinding(NULL_SHORTCUT_SWAP);
        KeyBindingHelper.registerKeyBinding(NULL_SHORTCUT_MERGE);
        KeyBindingHelper.registerKeyBinding(NULL_SHORTCUT_CLEAR);
        KeyBindingHelper.registerKeyBinding(NULL_SHORTCUT_SELECT);
        KeyBindingHelper.registerKeyBinding(NULL_SHORTCUT_CYCLE);

        BlockEntityRendererRegistry.register(ModBlockEntities.DEEP_NULL_DOCK.get(), DeepNullDockRenderer::new);
        BlockEntityRendererRegistry.register(ModBlockEntities.NULL_WORKBENCH.get(), dev.deepdaddyttv.deepnullreforged.client.render.NullWorkbenchRenderer::new);

        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(ModEntityTypes.DAMP_NULL_BALLOON.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);

        ColorProviderRegistry.ITEM.register((stack, tintIndex) -> {
                    if (!(stack.getItem() instanceof DeepNullItem deepNullItem) || tintIndex < 0 || tintIndex > 6) {
                        return 0xFFFFFF;
                    }
                    // AENull terminal screen layers, in AE2's default (Fluix) cable colours.
                    if (tintIndex == 3) {
                        return 0xFF1B2344;
                    }
                    if (tintIndex == 4) {
                        return 0xFF895CA8;
                    }
                    if (tintIndex == 5) {
                        return 0xFFD7BBEC;
                    }
                    DeepNullInventory.StyleRenderData style = DeepNullInventory.readStyleRenderData(
                            stack,
                            deepNullItem.tier(),
                            stack.getItem() instanceof DampNullItem
                    );
                    // TerraNull grass, flowers' leaves and ferns: the plains grass colour, as on a grass block item.
                    if (tintIndex == 6) {
                        return 0xFF91BD59;
                    }
                    if (tintIndex == 2) {
                        return 0xFF000000 | (style.trimColor() & 0xFFFFFF);
                    }
                    if (!style.hasCustomStyle() && dev.deepdaddyttv.deepnullreforged.client.render.DeepNullItemRendering.hasTierModels(style.styleVariant())) {
                        return 0xFFFFFFFF;
                    }
                    if (!style.hasColorOverrides() && !style.styleVariant().available()) {
                        // Shown as a plain Null, whose model has the tier colours baked in.
                        return 0xFFFFFFFF;
                    }
                    int rgb = tintIndex == 0 ? style.frameColor() : style.glassColor();
                    return 0xFF000000 | (rgb & 0xFFFFFF);
                },
                ModItems.REDSTONE_DEEP_NULL.get(),
                ModItems.LAPIS_DEEP_NULL.get(),
                ModItems.IRON_DEEP_NULL.get(),
                ModItems.GOLD_DEEP_NULL.get(),
                ModItems.DIAMOND_DEEP_NULL.get(),
                ModItems.EMERALD_DEEP_NULL.get(),
                ModItems.CREATIVE_DEEP_NULL.get(),
                ModItems.REDSTONE_DAMP_NULL.get(),
                ModItems.LAPIS_DAMP_NULL.get(),
                ModItems.IRON_DAMP_NULL.get(),
                ModItems.GOLD_DAMP_NULL.get(),
                ModItems.DIAMOND_DAMP_NULL.get(),
                ModItems.EMERALD_DAMP_NULL.get(),
                ModItems.CREATIVE_DAMP_NULL.get()
        );
        BlockEntityRendererRegistry.register(ModBlockEntities.NULL_CONTROLLER.get(), dev.deepdaddyttv.deepnullreforged.client.render.NullControllerRenderer::new);
    }

    private static AbstractContainerScreen<DeepNullMenu> createDeepNullScreen(DeepNullMenu menu, Inventory inventory, Component title) {
        return switch (menu.getViewMode()) {
            case MAIN -> new DeepNullScreen(menu, inventory, title);
            case FLUID -> new DeepNullFluidScreen(menu, inventory, title);
            case UPGRADES -> new DeepNullUpgradeScreen(menu, inventory, title);
            case FILTER, AUTO_SMELT_FILTER -> new DeepNullFilterScreen(menu, inventory, title);
        };
    }

    public static boolean isPrimaryGuiButton(int button) {
        return button == GLFW.GLFW_MOUSE_BUTTON_LEFT;
    }

    public static boolean isSecondaryGuiButton(int button) {
        return button == GLFW.GLFW_MOUSE_BUTTON_RIGHT;
    }

    public static boolean isTertiaryGuiButton(int button) {
        return button == GLFW.GLFW_MOUSE_BUTTON_MIDDLE;
    }
}
