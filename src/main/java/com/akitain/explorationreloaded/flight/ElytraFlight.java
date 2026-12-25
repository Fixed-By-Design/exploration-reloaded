package com.akitain.explorationreloaded.flight;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Elytra come from the End and only beat their wings there, riding whatever keeps its islands afloat.
 * Everywhere else they are plain gliders, which keeps mountains, towers, rails and roads worth using.
 *
 * <p>This half runs on the server and decides whether a wingbeat is allowed. The velocity itself is applied
 * by {@code FlightPhysics} on the client, because the client simulates gliding and would eat any push sent
 * from here.
 */
public final class ElytraFlight {
    private static final int WINGBEAT_TICKS = 10;
    private static final int WINGBEAT_COOLDOWN_TICKS = 40;
    /** Keeps the key press that opens the wings from also spending the first wingbeat. */
    private static final int WINGBEAT_STARTUP_TICKS = 10;
    private static final int SMOKE_TRAIL_TICKS = 100;

    private ElytraFlight() {
    }

    public static void tick(ServerLevel level, ServerPlayer player) {
        FlightState.setWingbeatCooldown(player, FlightState.wingbeatCooldown(player) - 1);
        tickWingbeat(level, player);
        tickSmokeTrail(level, player);
    }

    public static boolean canBeatWingsIn(Level level) {
        return level.dimension() == Level.END;
    }

    /** Returns false when the wings cannot beat here or have not recovered yet. */
    public static boolean beatWings(ServerLevel level, ServerPlayer player) {
        if (!canBeatWingsIn(level) || !player.isFallFlying() || player.getFallFlyingTicks() <= WINGBEAT_STARTUP_TICKS) {
            return false;
        }
        if (FlightState.wingbeatCooldown(player) > 0) {
            return false;
        }

        FlightState.setWingbeatTicks(player, WINGBEAT_TICKS);
        FlightState.setWingbeatCooldown(player, WINGBEAT_COOLDOWN_TICKS);
        level.playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 0.4F, 1.6F);
        return true;
    }

    private static void tickWingbeat(ServerLevel level, ServerPlayer player) {
        int remaining = FlightState.wingbeatTicks(player);
        if (remaining <= 0) {
            return;
        }
        if (!player.isFallFlying() || !canBeatWingsIn(level)) {
            FlightState.setWingbeatTicks(player, 0);
            return;
        }

        FlightState.setWingbeatTicks(player, remaining - 1);
        Vec3 pos = player.position();
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.x, pos.y, pos.z, 4, 0.4, 0.1, 0.4, 0.02);
    }

    /** A rocket lit mid-glide does not push; it just streams smoke behind the player for a while. */
    private static void tickSmokeTrail(ServerLevel level, ServerPlayer player) {
        int remaining = FlightState.smokeTrailTicks(player);
        if (remaining <= 0) {
            return;
        }
        if (!player.isFallFlying()) {
            FlightState.setSmokeTrailTicks(player, 0);
            return;
        }

        FlightState.setSmokeTrailTicks(player, remaining - 1);
        if (player.tickCount % 3 == 0) {
            Vec3 pos = player.position().subtract(player.getLookAngle());
            level.sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, pos.x, pos.y, pos.z, 2, 0.1, 0.1, 0.1, 0.005);
        }
    }

    public static void startSmokeTrail(ServerPlayer player) {
        FlightState.setSmokeTrailTicks(player, SMOKE_TRAIL_TICKS);
    }
}
