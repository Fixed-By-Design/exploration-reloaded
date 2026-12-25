package com.akitain.explorationreloaded.flight;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** Only the keypress travels; whether anything happens is the server's call. */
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
            ClientPlayNetworking.send(new FlightNetworking.BeatWingsPayload());
        }
        while (FlightKeys.FOLD_WINGS.consumeClick()) {
            ClientPlayNetworking.send(new FlightNetworking.FoldWingsPayload());
        }
    }

    /** Presses made on the ground would otherwise wait for the next glide, and fold the wings at takeoff. */
    private static void discardClicks(KeyMapping key) {
        while (key.consumeClick()) {
        }
    }
}
