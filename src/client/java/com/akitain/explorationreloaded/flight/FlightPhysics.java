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
 * <p>The server still checks every wingbeat before other players see it.
 */
public final class FlightPhysics {

    private static final double WINGBEAT_LIFT = 0.55;
    private static final double WINGBEAT_THRUST = 0.35;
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
        if (player == null || !player.isFallFlying() || client.isPaused()) {
            return;
        }

        applyWingbeat(player);
        applyCloudskipper(player);
    }

    /** Lifts the body and carries it forward a little, then leaves the glide to sink until the next beat. */
    private static void applyWingbeat(LocalPlayer player) {
        Wingbeat wingbeat = (Wingbeat) player.elytraAnimationState;
        double share = Wingbeat.pushShare(wingbeat.explorationReloaded$wingbeatPhase());
        if (share == 0.0 || !wingbeat.explorationReloaded$isCarried()) {
            return;
        }

        Vec3 look = player.getLookAngle();
        double lift = WINGBEAT_LIFT * look.horizontalDistance();
        // Climbing takes effort: the steeper the look, the less of the beat is left to move forward.
        double thrust = WINGBEAT_THRUST * (1.0 - Math.max(0.0, look.y));
        player.setDeltaMovement(player.getDeltaMovement()
                .add(look.scale(thrust * share))
                .add(0.0, lift * share, 0.0));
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
