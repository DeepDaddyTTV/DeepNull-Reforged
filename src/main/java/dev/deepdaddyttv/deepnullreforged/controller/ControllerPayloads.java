package dev.deepdaddyttv.deepnullreforged.controller;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenuOpener;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import dev.deepdaddyttv.deepnullreforged.compat.network.event.RegisterPayloadHandlersEvent;

import java.util.List;

/** Network messages for the controller screen. */
public final class ControllerPayloads {
    public enum Action { LINK, UNLINK, PRIORITY, EXTRACT, RENAME, RESCAN, OPEN, ACCESS, OUTLINE, CARD_TAKE, CARD_TAKE_ALL, CARD_MOVE }

    public static final int MAX_PRIORITY = 999;

    private ControllerPayloads() {
    }

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> payloadType(String path) {
        return new CustomPacketPayload.Type<>(DeepNullReforged.id(path));
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToClient(ControllerListPayload.TYPE, ControllerListPayload.STREAM_CODEC, (payload, context) ->
                context.enqueueWork(() -> {
                    if (ClientAccess.containerMenu() instanceof ControllerMenu menu && menu.containerId == payload.containerId()) {
                        menu.accept(payload.members(), payload.range(), payload.accessMode(), payload.owner(), payload.outline());
                    }
                }));
        registrar.playToClient(ControllerCardPayload.TYPE, ControllerCardPayload.STREAM_CODEC, (payload, context) ->
                context.enqueueWork(() -> {
                    if (ClientAccess.containerMenu() instanceof ControllerMenu menu && menu.containerId == payload.containerId()) {
                        menu.acceptCard(payload.entries());
                    }
                }));
        registrar.playToServer(ControllerActionPayload.TYPE, ControllerActionPayload.STREAM_CODEC, (payload, context) ->
                context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        handleAction(payload, player);
                    }
                }));
        registrar.playToServer(ControllerBackPayload.TYPE, ControllerBackPayload.STREAM_CODEC, (payload, context) ->
                context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        handleBack(player);
                    }
                }));
    }

    /** Runs one screen action. Returns false when the player's open menu isn't this controller's. */
    public static boolean handleAction(ControllerActionPayload payload, ServerPlayer player) {
        if (!(player.containerMenu instanceof ControllerMenu menu) || menu.containerId != payload.containerId()
                || menu.getController() == null || !menu.stillValid(player)) {
            return false;
        }
        NullControllerBlockEntity controller = menu.getController();
        net.minecraft.core.GlobalPos pos = payload.dock();
        Action action = Action.values()[Math.floorMod(payload.action(), Action.values().length)];
        switch (action) {
            case LINK -> {
                NullControllerBlockEntity.LinkResult result = controller.link(pos);
                if (result == NullControllerBlockEntity.LinkResult.LINKED) {
                    dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.fire(player, dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.CONTROLLER_LINK);
                }
                if (result != NullControllerBlockEntity.LinkResult.LINKED) {
                    player.sendSystemMessage(Component.translatable("message.deepnullreforged.controller.link."
                            + result.name().toLowerCase(java.util.Locale.ROOT)), true);
                }
            }
            case UNLINK -> controller.unlink(pos);
            case PRIORITY -> controller.setPriority(pos, Math.max(-MAX_PRIORITY, Math.min(MAX_PRIORITY, payload.value())));
            case EXTRACT -> controller.setMayExtract(pos, payload.value() != 0);
            case RENAME -> controller.renameNull(pos, payload.text().strip());
            case RESCAN -> controller.scan();
            case OPEN -> {
                var member = controller.member(pos);
                DeepNullDockBlockEntity dock = controller.dockAt(pos);
                if (member.isPresent() && controller.stateOf(member.get()) == NullControllerBlockEntity.MemberState.ACTIVE && dock != null) {
                    DeepNullMenuOpener.openDockViaController(player, dock, controller.getBlockPos());
                    return true;
                }
            }
            case OUTLINE -> controller.setShowOutline(!controller.showsOutline());
            case CARD_TAKE, CARD_TAKE_ALL, CARD_MOVE -> handleCard(action, controller, player, pos, payload.value(), payload.text());
            case ACCESS -> {
                if (player.getUUID().equals(controller.getOwner())) {
                    var modes = NullControllerBlockEntity.AccessMode.values();
                    controller.setAccessMode(modes[(controller.getAccessMode().ordinal() + 1) % modes.length]);
                }
            }
        }
        menu.sendList(true);
        return true;
    }

    private static void handleCard(Action action, NullControllerBlockEntity controller, ServerPlayer player, net.minecraft.core.GlobalPos pos, int value, String text) {
        switch (action) {
            case CARD_TAKE -> ControllerCards.take(player, controller, value, "fill".equals(text));
            case CARD_TAKE_ALL -> ControllerCards.takeAll(player, controller);
            case CARD_MOVE -> {
                if (ControllerCards.moveInto(controller, pos) == 0) {
                    player.sendSystemMessage(Component.translatable("message.deepnullreforged.controller.card.nothing_moved"), true);
                }
            }
            default -> {
            }
        }
    }

    /** From a Null opened through the controller, goes back to the controller screen. */
    public static void handleBack(ServerPlayer player) {
        if (player.containerMenu instanceof DeepNullMenu menu && menu.getControllerPos() != null
                && player.level().getBlockEntity(menu.getControllerPos()) instanceof NullControllerBlockEntity controller
                && controller.canUse(player.getUUID())
                && player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(controller.getBlockPos())) <= 64.0D) {
            ControllerMenu.open(player, controller);
        }
    }

    public record ControllerListPayload(int containerId, List<ControllerMemberView> members, int range, int accessMode, boolean owner,
                                        boolean outline)
            implements CustomPacketPayload {
        public static final Type<ControllerListPayload> TYPE = payloadType("controller_list");
        public static final StreamCodec<RegistryFriendlyByteBuf, ControllerListPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, ControllerListPayload::containerId,
                ControllerMemberView.LIST_CODEC, ControllerListPayload::members,
                ByteBufCodecs.VAR_INT, ControllerListPayload::range,
                ByteBufCodecs.VAR_INT, ControllerListPayload::accessMode,
                ByteBufCodecs.BOOL, ControllerListPayload::owner,
                ByteBufCodecs.BOOL, ControllerListPayload::outline,
                ControllerListPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ControllerActionPayload(int containerId, int action, net.minecraft.core.GlobalPos dock, int value, String text) implements CustomPacketPayload {
        /** Longest text the packet carries: the anvil's name limit, which the rename box also uses. */
        public static final int MAX_TEXT = 50;
        public static final Type<ControllerActionPayload> TYPE = payloadType("controller_action");
        public static final StreamCodec<RegistryFriendlyByteBuf, ControllerActionPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, ControllerActionPayload::containerId,
                ByteBufCodecs.VAR_INT, ControllerActionPayload::action,
                net.minecraft.core.GlobalPos.STREAM_CODEC, ControllerActionPayload::dock,
                ByteBufCodecs.VAR_INT, ControllerActionPayload::value,
                ByteBufCodecs.stringUtf8(MAX_TEXT), ControllerActionPayload::text,
                ControllerActionPayload::new);

        public ControllerActionPayload(int containerId, Action action, net.minecraft.core.GlobalPos dock, int value, String text) {
            this(containerId, action.ordinal(), dock, value, text);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** The Card slot's channel contents, for the Card view. */
    public record ControllerCardPayload(int containerId, List<ControllerCards.Entry> entries) implements CustomPacketPayload {
        public static final Type<ControllerCardPayload> TYPE = payloadType("controller_card");
        private static final StreamCodec<RegistryFriendlyByteBuf, ControllerCards.Entry> ENTRY_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, ControllerCards.Entry::slot,
                net.minecraft.world.item.ItemStack.STREAM_CODEC, ControllerCards.Entry::item,
                ByteBufCodecs.VAR_INT, ControllerCards.Entry::count,
                ControllerCards.Entry::new);
        public static final StreamCodec<RegistryFriendlyByteBuf, ControllerCardPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, ControllerCardPayload::containerId,
                ENTRY_CODEC.apply(ByteBufCodecs.list(512)), ControllerCardPayload::entries,
                ControllerCardPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ControllerBackPayload() implements CustomPacketPayload {
        public static final Type<ControllerBackPayload> TYPE = payloadType("controller_back");
        public static final StreamCodec<RegistryFriendlyByteBuf, ControllerBackPayload> STREAM_CODEC = StreamCodec.unit(new ControllerBackPayload());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Kept in its own class so dedicated servers never load client classes. */
    private static final class ClientAccess {
        static net.minecraft.world.inventory.AbstractContainerMenu containerMenu() {
            var player = net.minecraft.client.Minecraft.getInstance().player;
            return player == null ? null : player.containerMenu;
        }
    }
}
