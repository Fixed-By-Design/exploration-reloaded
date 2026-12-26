package com.akitain.explorationreloaded.flight;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;

/** Only the key press travels; the server checks it before anyone else sees the wings beat. */
public final class FlightClient {

    private FlightClient() {
    }

    public static void register() {
        FlightKeys.register();
        ClientTickEvents.END_CLIENT_TICK.register(FlightClient::tick);
    }

    private static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null || !player.isFallFlying()) {
            discardClicks(FlightKeys.BEAT_WINGS);
            discardClicks(FlightKeys.FOLD_WINGS);
            return;
        }

        while (FlightKeys.BEAT_WINGS.consumeClick()) {
            beatWings(player);
        }
        while (FlightKeys.FOLD_WINGS.consumeClick()) {
            ClientPlayNetworking.send(new FlightNetworking.FoldWingsPayload());
        }
    }

    /** Starts the beat at once instead of waiting for the server, which would make the wings feel slow. */
    private static void beatWings(LocalPlayer player) {
        Wingbeat wingbeat = (Wingbeat) player.elytraAnimationState;
        if (!ElytraFlight.canBeatWings(player) || wingbeat.explorationReloaded$isRecovering()) {
            return;
        }

        wingbeat.explorationReloaded$startWingbeat();
        player.playSound(SoundEvents.PHANTOM_FLAP, ElytraFlight.WINGBEAT_VOLUME, 1.0F);
        ClientPlayNetworking.send(new FlightNetworking.BeatWingsPayload());
    }

    /** Presses made on the ground would otherwise wait for the next glide, and fold the wings at takeoff. */
    private static void discardClicks(KeyMapping key) {
        while (key.consumeClick()) {
        }
    }
}
