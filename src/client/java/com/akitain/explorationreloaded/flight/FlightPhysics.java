package com.akitain.explorationreloaded.flight;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Glide physics runs here, on the client, because the client owns elytra movement: it recomputes its
 * velocity from the glide model every tick and reports the result. Pushing from the server means every
 * impulse is half eaten before it lands, which is why upstream applies all of this locally too.
 *
 * <p>The server still decides whether a wingbeat is allowed and how long it lasts.
 */
public final class FlightPhysics {

    private static final double CLOUD_LAYER = 100.0;
    private static final double CLOUDSKIPPER_CEILING = 230.0;
    private static final double GLIDE_DRAG = 0.99;
    private static final double MAX_DRAG_RECOVERY = 0.6;

    private FlightPhysics() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(FlightPhysics::tick);
    }

    private static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null || !player.isFallFlying()) {
            return;
        }

        applyWingbeat(player);
        applyCloudskipper(player);
    }

    /** Steers towards the look vector rather than simply adding speed, so a wingbeat redirects the glide. */
    private static void applyWingbeat(LocalPlayer player) {
        if (FlightState.wingbeatTicks(player) <= 0) {
            return;
        }
        Vec3 look = player.getLookAngle();
        Vec3 velocity = player.getDeltaMovement();
        player.setDeltaMovement(velocity.add(
                look.x * 0.1 + (look.x * 1.5 - velocity.x) * 0.5,
                look.y * 0.1 + (look.y * 1.5 - velocity.y) * 0.5,
                look.z * 0.1 + (look.z * 1.5 - velocity.z) * 0.5));
    }

    /** Gives back part of the drag instead of adding thrust, so it lengthens a glide rather than speeding it. */
    private static void applyCloudskipper(LocalPlayer player) {
        int enchantLevel = FlightEnchantments.cloudskipperLevel(player);
        if (enchantLevel <= 0) {
            return;
        }

        double y = player.getY();
        if (y < CLOUD_LAYER) {
            return;
        }
        double altitude = y >= CLOUDSKIPPER_CEILING ? 1.0 : 0.00006 * Math.pow(y - CLOUD_LAYER, 2);
        double factor = Math.min(altitude, 1.0) * MAX_DRAG_RECOVERY * (enchantLevel / 3.0);
        double recovered = factor * (1.0 / GLIDE_DRAG - 1.0);

        Vec3 velocity = player.getDeltaMovement();
        player.setDeltaMovement(velocity.add(velocity.x * recovered, 0.0, velocity.z * recovered));
    }

}
