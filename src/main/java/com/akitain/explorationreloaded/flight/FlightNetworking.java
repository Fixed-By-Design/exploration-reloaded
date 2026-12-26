package com.akitain.explorationreloaded.flight;

import com.akitain.explorationreloaded.ExplorationReloaded;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;

/**
 * The client tells the server it wants to beat its wings; the server decides whether it may. Nothing
 * about the wingbeat is trusted from the client beyond the intent to press the key.
 */
public final class FlightNetworking {

    public record BeatWingsPayload() implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<BeatWingsPayload> ID =
                new CustomPacketPayload.Type<>(ExplorationReloaded.id("beat_wings"));
        public static final StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, BeatWingsPayload> CODEC =
                StreamCodec.unit(new BeatWingsPayload());

        @Override
        public CustomPacketPayload.Type<BeatWingsPayload> type() {
            return ID;
        }
    }

    /** Folding the wings mid-flight lets you drop where you want instead of waiting for a wall. */
    public record FoldWingsPayload() implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<FoldWingsPayload> ID =
                new CustomPacketPayload.Type<>(ExplorationReloaded.id("fold_wings"));
        public static final StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, FoldWingsPayload> CODEC =
                StreamCodec.unit(new FoldWingsPayload());

        @Override
        public CustomPacketPayload.Type<FoldWingsPayload> type() {
            return ID;
        }
    }

    private FlightNetworking() {
    }

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(BeatWingsPayload.ID, BeatWingsPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(FoldWingsPayload.ID, FoldWingsPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(FoldWingsPayload.ID, (payload, context) -> {
            var player = context.player();
            if (player.isFallFlying()) {
                player.stopFallFlying();
            }
        });
        ServerPlayNetworking.registerGlobalReceiver(BeatWingsPayload.ID, (payload, context) -> {
            var player = context.player();
            if (player.level() instanceof ServerLevel level) {
                ElytraFlight.beatWings(level, player);
            }
        });
    }
}
