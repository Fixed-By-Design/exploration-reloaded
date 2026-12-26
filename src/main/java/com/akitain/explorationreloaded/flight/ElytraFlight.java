package com.akitain.explorationreloaded.flight;

import com.akitain.explorationreloaded.ExplorationReloaded;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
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
    public static final int WINGBEAT_LENGTH_TICKS = 24;
    /** Clients start a beat before the server hears of it, so leave room for uneven latency between two beats. */
    private static final int WINGBEAT_COOLDOWN_TICKS = WINGBEAT_LENGTH_TICKS - 4;
    /** Keeps the key press that opens the wings from also spending the first wingbeat. */
    private static final int WINGBEAT_STARTUP_TICKS = 10;
    public static final float WINGBEAT_VOLUME = 0.8F;
    private static final double WING_REACH = 1.4;
    private static final Identifier NATIVE_SKIES = ExplorationReloaded.id("end/native_skies");
    private static final int SMOKE_TRAIL_TICKS = 100;

    private ElytraFlight() {
    }

    public static void tick(ServerLevel level, ServerPlayer player) {
        FlightState.setWingbeatCooldown(player, FlightState.wingbeatCooldown(player) - 1);
        tickSmokeTrail(level, player);
    }

    public static boolean canBeatWingsIn(Level level) {
        return level.dimension() == Level.END;
    }

    public static boolean isGlidingSteadily(Player player) {
        return player.isFallFlying() && player.getFallFlyingTicks() > WINGBEAT_STARTUP_TICKS;
    }

    /** Returns false when the wings cannot beat here or have not recovered yet. */
    public static boolean beatWings(ServerLevel level, ServerPlayer player) {
        if (!canBeatWingsIn(level) || !isGlidingSteadily(player) || FlightState.wingbeatCooldown(player) > 0) {
            return false;
        }

        FlightState.countWingbeat(player);
        FlightState.setWingbeatCooldown(player, WINGBEAT_COOLDOWN_TICKS);
        // The player already heard it: their client plays the sound as the beat starts.
        level.playSound(player, player.blockPosition(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, WINGBEAT_VOLUME, 1.0F);
        stirTheVoid(level, player);
        awardNativeSkies(level, player);
        return true;
    }

    /** Shows what the wings push against: the force that keeps the End's islands afloat. */
    private static void stirTheVoid(ServerLevel level, ServerPlayer player) {
        Vec3 side = Vec3.directionFromRotation(0.0F, player.getYRot() + 90.0F).scale(WING_REACH);
        for (Vec3 wing : new Vec3[]{player.position().add(side), player.position().subtract(side)}) {
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, wing.x, wing.y - 0.3, wing.z, 14, 0.35, 0.05, 0.35, 0.03);
        }
    }

    private static void awardNativeSkies(ServerLevel level, ServerPlayer player) {
        AdvancementHolder nativeSkies = level.getServer().getAdvancements().get(NATIVE_SKIES);
        if (nativeSkies != null) {
            player.getAdvancements().award(nativeSkies, "wingbeat");
        }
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
