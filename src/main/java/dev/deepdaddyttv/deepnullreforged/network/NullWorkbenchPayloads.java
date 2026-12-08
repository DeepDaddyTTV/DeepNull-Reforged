package dev.deepdaddyttv.deepnullreforged.network;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import dev.deepdaddyttv.deepnullreforged.integration.jei.NullWorkbenchTransferSupport;
import dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import dev.deepdaddyttv.deepnullreforged.network.compat.RegistryFriendlyByteBuf;
import dev.deepdaddyttv.deepnullreforged.network.compat.ByteBufCodecs;
import dev.deepdaddyttv.deepnullreforged.network.compat.StreamCodec;
import dev.deepdaddyttv.deepnullreforged.network.compat.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import dev.deepdaddyttv.deepnullreforged.network.compat.DeepNullNetwork;

public final class NullWorkbenchPayloads {
    private NullWorkbenchPayloads() {
    }

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> payloadType(String path) {
        return new CustomPacketPayload.Type<>(DeepNullReforged.id(path));
    }

    public static void register(DeepNullNetwork.Registrar registrar) {
        registrar.playToServer(ApplyStylePayload.TYPE, ApplyStylePayload.STREAM_CODEC, (payload, context) ->
                context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        handleApplyStyle(payload, player);
                    }
                }));
        registrar.playToServer(TransferRecipePayload.TYPE, TransferRecipePayload.STREAM_CODEC, (payload, context) ->
                context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        handleTransferRecipe(payload, player);
                    }
                }));
    }

    private static void handleApplyStyle(ApplyStylePayload payload, ServerPlayer player) {
        if (!(player.containerMenu instanceof NullWorkbenchMenu menu) || !menu.getBlockPos().equals(payload.blockPos())) {
            return;
        }
        if (payload.reset()) {
            menu.resetStyleColors(player);
        } else {
            menu.applyStyleColors(payload.frameColor(), payload.glassColor(), player);
        }
        menu.broadcastChanges();
    }

    private static void handleTransferRecipe(TransferRecipePayload payload, ServerPlayer player) {
        if (!(player.containerMenu instanceof NullWorkbenchMenu menu) || !menu.getBlockPos().equals(payload.blockPos())) {
            return;
        }
        var recipe = NullWorkbenchTransferSupport.findRecipe(payload.resultItemId());
        if (recipe == null) {
            return;
        }
        if (NullWorkbenchTransferSupport.executeTransfer(menu, player, recipe)) {
            menu.broadcastChanges();
        }
    }

    public record ApplyStylePayload(BlockPos blockPos, int frameColor, int glassColor, boolean reset) implements CustomPacketPayload {
        public static final Type<ApplyStylePayload> TYPE = payloadType("null_workbench_apply_style");
        public static final StreamCodec<RegistryFriendlyByteBuf, ApplyStylePayload> STREAM_CODEC =
                StreamCodec.composite(
                        dev.deepdaddyttv.deepnullreforged.network.compat.ByteBufCodecs.BLOCK_POS,
                        ApplyStylePayload::blockPos,
                        ByteBufCodecs.VAR_INT,
                        ApplyStylePayload::frameColor,
                        ByteBufCodecs.VAR_INT,
                        ApplyStylePayload::glassColor,
                        ByteBufCodecs.BOOL,
                        ApplyStylePayload::reset,
                        ApplyStylePayload::new
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record TransferRecipePayload(BlockPos blockPos, ResourceLocation resultItemId, boolean maxTransfer) implements CustomPacketPayload {
        public static final Type<TransferRecipePayload> TYPE = payloadType("null_workbench_transfer_recipe");
        public static final StreamCodec<RegistryFriendlyByteBuf, TransferRecipePayload> STREAM_CODEC =
                StreamCodec.composite(
                        dev.deepdaddyttv.deepnullreforged.network.compat.ByteBufCodecs.BLOCK_POS,
                        TransferRecipePayload::blockPos,
                        dev.deepdaddyttv.deepnullreforged.network.compat.ByteBufCodecs.RESOURCE_LOCATION,
                        TransferRecipePayload::resultItemId,
                        ByteBufCodecs.BOOL,
                        TransferRecipePayload::maxTransfer,
                        TransferRecipePayload::new
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
