package dev.deepdaddyttv.deepnullreforged.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.client.render.DeepNullDockRenderer;
import dev.deepdaddyttv.deepnullreforged.client.render.DeepNullItemRendering;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlockEntities;
import dev.deepdaddyttv.deepnullreforged.registry.ModItems;
import dev.deepdaddyttv.deepnullreforged.registry.ModMenus;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = DeepNullReforged.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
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
    public static final KeyMapping GUI_PRIMARY_ACTION = new KeyMapping("key.gui_primary_action.desc", InputConstants.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_LEFT, "key.categories." + DeepNullReforged.MODID);
    public static final KeyMapping GUI_SECONDARY_ACTION = new KeyMapping("key.gui_secondary_action.desc", InputConstants.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_RIGHT, "key.categories." + DeepNullReforged.MODID);
    public static final KeyMapping GUI_TERTIARY_ACTION = new KeyMapping("key.gui_tertiary_action.desc", InputConstants.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_MIDDLE, "key.categories." + DeepNullReforged.MODID);
    public static final KeyMapping NULL_SHORTCUT_SWAP = new KeyMapping("key.null_shortcut_swap.desc", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_TAB, "key.categories." + DeepNullReforged.MODID);
    public static final KeyMapping NULL_SHORTCUT_MERGE = new KeyMapping("key.null_shortcut_merge.desc", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_GRAVE_ACCENT, "key.categories." + DeepNullReforged.MODID);
    public static final KeyMapping NULL_SHORTCUT_CLEAR = new KeyMapping("key.null_shortcut_clear.desc", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_DELETE, "key.categories." + DeepNullReforged.MODID);
    public static final KeyMapping NULL_SHORTCUT_SELECT = new KeyMapping("key.null_shortcut_select.desc", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, "key.categories." + DeepNullReforged.MODID);
    public static final KeyMapping NULL_SHORTCUT_CYCLE = new KeyMapping("key.null_shortcut_cycle_extract_limit.desc", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_CONTROL, "key.categories." + DeepNullReforged.MODID);

    private ClientModEvents() {
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        dev.deepdaddyttv.deepnullreforged.menu.NullLayout.setClientThemeSource(dev.deepdaddyttv.deepnullreforged.DeepNullConfig::getRenderedUiTheme);
        event.register(ModMenus.DEEP_NULL_MENU.get(), ClientModEvents::createDeepNullScreen);
        event.register(ModMenus.NULL_WORKBENCH_MENU.get(), NullWorkbenchScreen::new);
        event.register(ModMenus.NULL_CONTROLLER_MENU.get(), NullControllerScreen::new);
    }

    /** replaceBlocksWithLegacy: a built-in, always-on resource pack puts the original Dock and Workbench models back. */
    @SubscribeEvent
    public static void addLegacyBlocksPack(net.neoforged.neoforge.event.AddPackFindersEvent event) {
        if (event.getPackType() != net.minecraft.server.packs.PackType.CLIENT_RESOURCES
                || !dev.deepdaddyttv.deepnullreforged.DeepNullConfig.replaceBlocksWithLegacy()) {
            return;
        }
        event.addPackFinders(
                dev.deepdaddyttv.deepnullreforged.DeepNullReforged.id("resourcepacks/legacy_blocks"),
                net.minecraft.server.packs.PackType.CLIENT_RESOURCES,
                net.minecraft.network.chat.Component.literal("DeepNull Reforged: original Dock and Workbench"),
                net.minecraft.server.packs.repository.PackSource.BUILT_IN,
                true,
                net.minecraft.server.packs.repository.Pack.Position.TOP);
    }

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(NEXT_ITEM);
        event.register(PREVIOUS_ITEM);
        event.register(OPEN_DEEP_NULL);
        event.register(TOGGLE_TRANSFER_LOCK);
        event.register(TOGGLE_TRANSFER_DIRECTION);
        event.register(TOGGLE_SPONGE);
        event.register(TOGGLE_HUD);
        event.register(TOGGLE_AUTO_PICKUP);
        event.register(TOGGLE_GLOBAL_AUTO_PICKUP);
        event.register(TOGGLE_AUTO_FEEDING);
        event.register(TOGGLE_AUTO_SMELTING);
        event.register(CYCLE_STONE_GENERATOR);
        event.register(GUI_PRIMARY_ACTION);
        event.register(GUI_SECONDARY_ACTION);
        event.register(GUI_TERTIARY_ACTION);
        event.register(NULL_SHORTCUT_SWAP);
        event.register(NULL_SHORTCUT_MERGE);
        event.register(NULL_SHORTCUT_CLEAR);
        event.register(NULL_SHORTCUT_SELECT);
        event.register(NULL_SHORTCUT_CYCLE);
    }

    public static boolean isPrimaryGuiButton(int button) {
        return GUI_PRIMARY_ACTION.matchesMouse(button);
    }

    public static boolean isSecondaryGuiButton(int button) {
        return GUI_SECONDARY_ACTION.matchesMouse(button);
    }

    public static boolean isTertiaryGuiButton(int button) {
        return GUI_TERTIARY_ACTION.matchesMouse(button);
    }

    @SubscribeEvent
    public static void registerItemDecorations(net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent event) {
        DampNullBucketBadge.register(event);
    }

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        DeepNullItemRendering.registerClientExtensions(event);
        BlockBreakParticles.register(event);
    }

    @SubscribeEvent
    public static void registerAdditionalModels(ModelEvent.RegisterAdditional event) {
        DeepNullItemRendering.registerAdditionalModels(event);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.DEEP_NULL_DOCK.get(), DeepNullDockRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.NULL_CONTROLLER.get(), dev.deepdaddyttv.deepnullreforged.client.render.NullControllerRenderer::new);
    }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> {
                    if (!(stack.getItem() instanceof DeepNullItem deepNullItem) || tintIndex < 0 || tintIndex > 6) {
                        return 0xFFFFFF;
                    }
                    DeepNullInventory.StyleRenderData style = DeepNullInventory.readStyleRenderData(
                            stack,
                            deepNullItem.tier(),
                            stack.getItem() instanceof DampNullItem
                    );
                    // AE2 Null terminal screen layers, in AE2's default (Fluix) cable colours.
                    if (tintIndex == 3) {
                        return 0xFF1B2344;
                    }
                    if (tintIndex == 4) {
                        return 0xFF895CA8;
                    }
                    if (tintIndex == 5) {
                        return 0xFFD7BBEC;
                    }
                    // TerraNull grass, flowers' leaves and ferns: the plains grass colour, as on a grass block item.
                    if (tintIndex == 6) {
                        return 0xFF91BD59;
                    }
                    if (tintIndex == 2) {
                        return 0xFF000000 | (style.trimColor() & 0xFFFFFF);
                    }
                    if (!style.hasCustomStyle()) {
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
                ModItems.CREATIVE_DAMP_NULL.get());
    }

    private static AbstractContainerScreen<DeepNullMenu> createDeepNullScreen(DeepNullMenu menu, Inventory inventory, Component title) {
        return switch (menu.getViewMode()) {
            case MAIN -> new DeepNullScreen(menu, inventory, title);
            case FLUID -> new DeepNullFluidScreen(menu, inventory, title);
            case UPGRADES -> new DeepNullUpgradeScreen(menu, inventory, title);
            case FILTER, AUTO_SMELT_FILTER -> new DeepNullFilterScreen(menu, inventory, title);
        };
    }
}
