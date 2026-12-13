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
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.ColorHandlerEvent;
import net.minecraftforge.client.ClientRegistry;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = DeepNullReforged.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    public static final KeyMapping NEXT_ITEM = new KeyMapping("key.next_item.desc", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), "key.categories." + DeepNullReforged.MODID);
    public static final KeyMapping PREVIOUS_ITEM = new KeyMapping("key.previous_item.desc", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), "key.categories." + DeepNullReforged.MODID);
    public static final KeyMapping OPEN_DEEP_NULL = new KeyMapping("key.open_deepnull.desc", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), "key.categories." + DeepNullReforged.MODID);
    public static final KeyMapping TOGGLE_TRANSFER_LOCK = new KeyMapping("key.toggle_transfer_lock.desc", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories." + DeepNullReforged.MODID);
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
    public static void registerScreens(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ModMenus.DEEP_NULL_MENU.get(), ClientModEvents::createDeepNullScreen);
            MenuScreens.register(ModMenus.NULL_WORKBENCH_MENU.get(), NullWorkbenchScreen::new);
        });
        NullPlacementPreview.install();
    }

    @SubscribeEvent
    public static void registerKeyMappings(FMLClientSetupEvent event) {
        ClientRegistry.registerKeyBinding(NEXT_ITEM);
        ClientRegistry.registerKeyBinding(PREVIOUS_ITEM);
        ClientRegistry.registerKeyBinding(OPEN_DEEP_NULL);
        ClientRegistry.registerKeyBinding(TOGGLE_TRANSFER_LOCK);
        ClientRegistry.registerKeyBinding(TOGGLE_TRANSFER_DIRECTION);
        ClientRegistry.registerKeyBinding(TOGGLE_SPONGE);
        ClientRegistry.registerKeyBinding(TOGGLE_HUD);
        ClientRegistry.registerKeyBinding(TOGGLE_AUTO_PICKUP);
        ClientRegistry.registerKeyBinding(TOGGLE_GLOBAL_AUTO_PICKUP);
        ClientRegistry.registerKeyBinding(TOGGLE_AUTO_FEEDING);
        ClientRegistry.registerKeyBinding(TOGGLE_AUTO_SMELTING);
        ClientRegistry.registerKeyBinding(CYCLE_STONE_GENERATOR);
        ClientRegistry.registerKeyBinding(GUI_PRIMARY_ACTION);
        ClientRegistry.registerKeyBinding(GUI_SECONDARY_ACTION);
        ClientRegistry.registerKeyBinding(GUI_TERTIARY_ACTION);
        ClientRegistry.registerKeyBinding(NULL_SHORTCUT_SWAP);
        ClientRegistry.registerKeyBinding(NULL_SHORTCUT_MERGE);
        ClientRegistry.registerKeyBinding(NULL_SHORTCUT_CLEAR);
        ClientRegistry.registerKeyBinding(NULL_SHORTCUT_SELECT);
        ClientRegistry.registerKeyBinding(NULL_SHORTCUT_CYCLE);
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
    public static void registerAdditionalModels(ModelRegistryEvent event) {
        DeepNullItemRendering.registerAdditionalModels(event);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.DEEP_NULL_DOCK.get(), DeepNullDockRenderer::new);
    }

    @SubscribeEvent
    public static void registerItemColors(ColorHandlerEvent.Item event) {
        event.getItemColors().register((stack, tintIndex) -> {
                    if (!(stack.getItem() instanceof DeepNullItem deepNullItem) || tintIndex < 0 || tintIndex > 1) {
                        return 0xFFFFFF;
                    }
                    DeepNullInventory.StyleRenderData style = DeepNullInventory.readStyleRenderData(
                            stack,
                            deepNullItem.tier(),
                            stack.getItem() instanceof DampNullItem
                    );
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
