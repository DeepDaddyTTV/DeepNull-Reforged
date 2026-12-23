package dev.deepdaddyttv.deepnullreforged.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.client.render.DeepNullDockRenderer;
import dev.deepdaddyttv.deepnullreforged.client.render.DeepNullItemModel;
import dev.deepdaddyttv.deepnullreforged.client.render.DeepNullSelectedItemModel;
import dev.deepdaddyttv.deepnullreforged.client.render.NullWorkbenchRenderer;
import dev.deepdaddyttv.deepnullreforged.client.render.StyleableNullItemModel;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlockEntities;
import dev.deepdaddyttv.deepnullreforged.registry.ModEntityTypes;
import dev.deepdaddyttv.deepnullreforged.registry.ModItems;
import dev.deepdaddyttv.deepnullreforged.registry.ModMenus;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.neoforged.bus.api.IEventBus;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.item.ItemModel;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.function.Consumer;

public final class ClientModEvents {
    private static final KeyMapping.Category KEY_CATEGORY = new KeyMapping.Category(Identifier.fromNamespaceAndPath(DeepNullReforged.MODID, "general"));
    private static final @SuppressWarnings("rawtypes") Class ITEM_COLOR_EVENT_CLASS = loadItemColorEventClass();
    private static final Method ITEM_COLOR_REGISTER_METHOD = findItemColorRegisterMethod();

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
    public static final KeyMapping NULL_SHORTCUT_SWAP = new KeyMapping("key.null_shortcut_swap.desc", InputConstants.Type.KEYBOARD, InputConstants.KEY_TAB, KEY_CATEGORY);
    public static final KeyMapping NULL_SHORTCUT_MERGE = new KeyMapping("key.null_shortcut_merge.desc", InputConstants.Type.KEYBOARD, InputConstants.KEY_GRAVE, KEY_CATEGORY);
    public static final KeyMapping NULL_SHORTCUT_CLEAR = new KeyMapping("key.null_shortcut_clear.desc", InputConstants.Type.KEYBOARD, InputConstants.KEY_DELETE, KEY_CATEGORY);
    public static final KeyMapping NULL_SHORTCUT_SELECT = new KeyMapping("key.null_shortcut_select.desc", InputConstants.Type.KEYBOARD, InputConstants.KEY_LALT, KEY_CATEGORY);
    public static final KeyMapping NULL_SHORTCUT_CYCLE = new KeyMapping("key.null_shortcut_cycle_extract_limit.desc", InputConstants.Type.KEYBOARD, InputConstants.KEY_LCONTROL, KEY_CATEGORY);

    private ClientModEvents() {
    }

    public static void register(IEventBus modEventBus) {
        dev.deepdaddyttv.deepnullreforged.menu.NullLayout.setClientThemeSource(dev.deepdaddyttv.deepnullreforged.DeepNullConfig::getRenderedUiTheme);
        ClientRegistrations.register(modEventBus);
        modEventBus.addListener(ClientModEvents::registerKeyMappings);
        modEventBus.addListener(ClientModEvents::addLegacyBlocksPack);
        modEventBus.addListener(BlockBreakParticles::register);
        modEventBus.addListener(DampNullBucketBadge::register);
        modEventBus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) ->
                event.enqueueWork(dev.deepdaddyttv.deepnullreforged.client.render.NullControllerRenderer::registerShaderPackPrograms));
        registerItemColorListener(modEventBus);
    }

    /** replaceBlocksWithLegacy: a built-in, always-on resource pack puts the original Dock and Workbench models back. */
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

    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.registerCategory(KEY_CATEGORY);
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
        event.register(NULL_SHORTCUT_SWAP);
        event.register(NULL_SHORTCUT_MERGE);
        event.register(NULL_SHORTCUT_CLEAR);
        event.register(NULL_SHORTCUT_SELECT);
        event.register(NULL_SHORTCUT_CYCLE);
    }

    /** The menu-click button for a screen mouse button: Minecraft 26.3 numbers mouse buttons from 1 (left), menus from 0. */
    public static int containerClickButton(int mouseButton) {
        return switch (mouseButton) {
            case InputConstants.MOUSE_BUTTON_LEFT -> 0;
            case InputConstants.MOUSE_BUTTON_RIGHT -> 1;
            default -> mouseButton;
        };
    }

    // The Null screens read the mouse buttons directly. As key mappings on mouse 1-3 they showed up in Key Binds as
    // conflicts with vanilla attack, use and pick block.
    public static boolean isPrimaryGuiButton(int button) {
        return button == InputConstants.MOUSE_BUTTON_LEFT;
    }

    public static boolean isSecondaryGuiButton(int button) {
        return button == InputConstants.MOUSE_BUTTON_RIGHT;
    }

    public static boolean isTertiaryGuiButton(int button) {
        return button == InputConstants.MOUSE_BUTTON_MIDDLE;
    }

    /** Kept apart so the registries are only touched when the client registers, not when key helpers load. */
    private static final class ClientRegistrations {
        // Minecraft 26.4 keeps menu screens, item model types and block entity renderers in client registries.
        private static final DeferredRegister<MenuScreens.ScreenConstructor<?, ?>> MENU_SCREENS =
                DeferredRegister.create(ClientRegistries.MENU_SCREEN, DeepNullReforged.MODID);
        private static final DeferredRegister<com.mojang.serialization.MapCodec<? extends ItemModel.Unbaked>> ITEM_MODEL_TYPES =
                DeferredRegister.create(ClientRegistries.ITEM_MODEL_TYPE, DeepNullReforged.MODID);
        private static final DeferredRegister<BlockEntityRendererProvider<?, ?>> BLOCK_ENTITY_RENDERERS =
                DeferredRegister.create(ClientRegistries.BLOCK_ENTITY_RENDERER, DeepNullReforged.MODID);
        private static final DeferredRegister<EntityRendererProvider<?>> ENTITY_RENDERERS =
                DeferredRegister.create(ClientRegistries.ENTITY_RENDERER, DeepNullReforged.MODID);

        static {
            MENU_SCREENS.register(ModMenus.DEEP_NULL_MENU.getId().getPath(),
                    () -> (MenuScreens.ScreenConstructor<DeepNullMenu, AbstractContainerScreen<DeepNullMenu>>) ClientModEvents::createDeepNullScreen);
            MENU_SCREENS.register(ModMenus.NULL_WORKBENCH_MENU.getId().getPath(),
                    () -> (MenuScreens.ScreenConstructor<dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu, NullWorkbenchScreen>) NullWorkbenchScreen::new);
            MENU_SCREENS.register(ModMenus.NULL_CONTROLLER_MENU.getId().getPath(),
                    () -> (MenuScreens.ScreenConstructor<dev.deepdaddyttv.deepnullreforged.controller.ControllerMenu, NullControllerScreen>) NullControllerScreen::new);
            ITEM_MODEL_TYPES.register("selected_item", () -> DeepNullSelectedItemModel.Unbaked.MAP_CODEC);
            ITEM_MODEL_TYPES.register("deep_null", () -> DeepNullItemModel.Unbaked.MAP_CODEC);
            ITEM_MODEL_TYPES.register("styleable_null", () -> StyleableNullItemModel.Unbaked.MAP_CODEC);
            BLOCK_ENTITY_RENDERERS.register(ModBlockEntities.DEEP_NULL_DOCK.getId().getPath(),
                    () -> {
                        BlockEntityRendererProvider<?, ?> provider = (BlockEntityRendererProvider<dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity, DeepNullDockRenderer.RenderState>) DeepNullDockRenderer::new;
                        return provider;
                    });
            BLOCK_ENTITY_RENDERERS.register(ModBlockEntities.NULL_WORKBENCH.getId().getPath(),
                    () -> {
                        BlockEntityRendererProvider<?, ?> provider = (BlockEntityRendererProvider<dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity, NullWorkbenchRenderer.RenderState>) NullWorkbenchRenderer::new;
                        return provider;
                    });
            BLOCK_ENTITY_RENDERERS.register(ModBlockEntities.NULL_CONTROLLER.getId().getPath(),
                    () -> {
                        BlockEntityRendererProvider<?, ?> provider = (BlockEntityRendererProvider<dev.deepdaddyttv.deepnullreforged.controller.NullControllerBlockEntity, dev.deepdaddyttv.deepnullreforged.client.render.NullControllerRenderer.RenderState>) dev.deepdaddyttv.deepnullreforged.client.render.NullControllerRenderer::new;
                        return provider;
                    });
            ENTITY_RENDERERS.register(ModEntityTypes.DAMP_NULL_BALLOON.getId().getPath(),
                    () -> (EntityRendererProvider<dev.deepdaddyttv.deepnullreforged.entity.DampNullBalloon>) ThrownItemRenderer::new);
        }

        static void register(IEventBus modEventBus) {
            MENU_SCREENS.register(modEventBus);
            ITEM_MODEL_TYPES.register(modEventBus);
            BLOCK_ENTITY_RENDERERS.register(modEventBus);
            ENTITY_RENDERERS.register(modEventBus);
        }
    }

    private static AbstractContainerScreen<DeepNullMenu> createDeepNullScreen(DeepNullMenu menu, Inventory inventory, Component title) {
        return switch (menu.getViewMode()) {
            case MAIN -> new DeepNullScreen(menu, inventory, title);
            case FLUID -> new DeepNullFluidScreen(menu, inventory, title);
            case UPGRADES -> new DeepNullUpgradeScreen(menu, inventory, title);
            case FILTER, AUTO_SMELT_FILTER -> new DeepNullFilterScreen(menu, inventory, title);
        };
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void registerItemColorListener(IEventBus modEventBus) {
        if (ITEM_COLOR_EVENT_CLASS != null) {
            modEventBus.addListener(ITEM_COLOR_EVENT_CLASS, (Consumer) ClientModEvents::registerItemColorsReflective);
        }
    }

    private static void registerItemColorsReflective(Object event) {
        if (ITEM_COLOR_REGISTER_METHOD == null) {
            return;
        }
        try {
            ITEM_COLOR_REGISTER_METHOD.invoke(event, createItemColorProxy(), deepNullColorItems());
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Unable to register DeepNull item colors", exception);
        }
    }

    private static int deepNullTint(ItemStack stack, int tintIndex) {
        if (!(stack.getItem() instanceof DeepNullItem deepNullItem) || tintIndex < 0 || tintIndex > 1) {
            return 0xFFFFFF;
        }
        DeepNullInventory.StyleRenderData style = DeepNullInventory.readStyleRenderData(
                stack,
                deepNullItem.tier(),
                stack.getItem() instanceof DampNullItem
        );
        if (!style.hasColorOverrides()) {
            return 0xFFFFFFFF;
        }
        int rgb = tintIndex == 0 ? style.frameColor() : style.glassColor();
        return 0xFF000000 | (rgb & 0xFFFFFF);
    }

    private static ItemLike[] deepNullColorItems() {
        return new ItemLike[]{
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
        };
    }

    @SuppressWarnings("rawtypes")
    private static Class loadItemColorEventClass() {
        try {
            return Class.forName("net.neoforged.neoforge.client.event.RegisterColorHandlersEvent$Item");
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }

    private static Method findItemColorRegisterMethod() {
        if (ITEM_COLOR_EVENT_CLASS == null) {
            return null;
        }
        for (Method method : ITEM_COLOR_EVENT_CLASS.getMethods()) {
            if ("register".equals(method.getName()) && method.getParameterCount() == 2) {
                return method;
            }
        }
        return null;
    }

    private static Object createItemColorProxy() {
        Class<?> itemColorType = ITEM_COLOR_REGISTER_METHOD.getParameterTypes()[0];
        return Proxy.newProxyInstance(itemColorType.getClassLoader(), new Class<?>[]{itemColorType}, (proxy, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "toString" -> "DeepNullItemColorProxy";
                    default -> null;
                };
            }
            return deepNullTint((ItemStack) args[0], (int) args[1]);
        });
    }
}
