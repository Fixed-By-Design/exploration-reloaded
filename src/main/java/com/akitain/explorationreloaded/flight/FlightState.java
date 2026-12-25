package com.akitain.explorationreloaded.flight;

import com.akitain.explorationreloaded.ExplorationReloaded;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.player.Player;

/** Per-player flight timers. All of them are short-lived enough to be rebuilt from scratch on load. */
public final class FlightState {
    public static final AttachmentType<Integer> SMOKE_TRAIL_TICKS = AttachmentRegistry.<Integer>builder()
            .initializer(() -> 0)
            .buildAndRegister(ExplorationReloaded.id("smoke_trail_ticks"));

    public static final AttachmentType<Integer> WINGBEAT_COOLDOWN = AttachmentRegistry.<Integer>builder()
            .initializer(() -> 0)
            .buildAndRegister(ExplorationReloaded.id("wingbeat_cooldown"));

    /** Synced because the client, which owns glide physics, turns these ticks into speed. */
    public static final AttachmentType<Integer> WINGBEAT_TICKS = AttachmentRegistry.<Integer>builder()
            .syncWith(ByteBufCodecs.VAR_INT.cast(), AttachmentSyncPredicate.targetOnly())
            .initializer(() -> 0)
            .buildAndRegister(ExplorationReloaded.id("wingbeat_ticks"));

    /** Mirrors the cooldown for the HUD, without sending a packet for every tick of it. */
    public static final AttachmentType<Boolean> WINGS_RECOVERING = AttachmentRegistry.<Boolean>builder()
            .syncWith(ByteBufCodecs.BOOL.cast(), AttachmentSyncPredicate.targetOnly())
            .initializer(() -> false)
            .buildAndRegister(ExplorationReloaded.id("wings_recovering"));

    private FlightState() {
    }

    public static void register() {
    }

    public static int smokeTrailTicks(Player player) {
        return player.getAttachedOrElse(SMOKE_TRAIL_TICKS, 0);
    }

    public static void setSmokeTrailTicks(Player player, int ticks) {
        player.setAttached(SMOKE_TRAIL_TICKS, Math.max(0, ticks));
    }

    public static int wingbeatCooldown(Player player) {
        return player.getAttachedOrElse(WINGBEAT_COOLDOWN, 0);
    }

    public static void setWingbeatCooldown(Player player, int ticks) {
        int cooldown = Math.max(0, ticks);
        player.setAttached(WINGBEAT_COOLDOWN, cooldown);
        if (areWingsRecovering(player) != cooldown > 0) {
            player.setAttached(WINGS_RECOVERING, cooldown > 0);
        }
    }

    public static boolean areWingsRecovering(Player player) {
        return player.getAttachedOrElse(WINGS_RECOVERING, false);
    }

    public static int wingbeatTicks(Player player) {
        return player.getAttachedOrElse(WINGBEAT_TICKS, 0);
    }

    public static void setWingbeatTicks(Player player, int ticks) {
        player.setAttached(WINGBEAT_TICKS, Math.max(0, ticks));
    }
}
