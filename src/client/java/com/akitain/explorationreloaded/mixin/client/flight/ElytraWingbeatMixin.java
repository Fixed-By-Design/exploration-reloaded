package com.akitain.explorationreloaded.mixin.client.flight;

import com.akitain.explorationreloaded.flight.FlightState;
import com.akitain.explorationreloaded.flight.Wingbeat;
import net.minecraft.world.entity.ElytraAnimationState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ElytraAnimationState.class)
public class ElytraWingbeatMixin implements Wingbeat {
    /** How far the wings swing above and below the glide pose, in radians. */
    @Unique
    private static final float SWING = 0.75F;
    @Unique
    private static final float FLUTTER_SWING = 0.2F;

    @Shadow
    @Final
    private LivingEntity entity;

    @Unique
    private int explorationReloaded$beats = -1;
    @Unique
    private int explorationReloaded$phase = Wingbeat.LENGTH;
    /** Outlives the phase, so folding the wings does not skip the recovery. */
    @Unique
    private int explorationReloaded$recovery;
    @Unique
    private boolean explorationReloaded$carried;

    @Inject(method = "tick", at = @At("TAIL"))
    private void erAdvanceWingbeat(CallbackInfo ci) {
        if (!(this.entity instanceof Player player)) {
            return;
        }

        if (this.explorationReloaded$recovery > 0) {
            this.explorationReloaded$recovery--;
        }
        int beats = FlightState.wingbeats(player);
        // The local player's own beats start on the key press, before the server confirms them.
        boolean started = !player.isLocalPlayer() && this.explorationReloaded$beats >= 0 && beats != this.explorationReloaded$beats;
        this.explorationReloaded$beats = beats;
        if (!player.isFallFlying()) {
            this.explorationReloaded$phase = Wingbeat.LENGTH;
        } else if (started) {
            explorationReloaded$startWingbeat(true);
        } else if (this.explorationReloaded$phase < Wingbeat.LENGTH) {
            this.explorationReloaded$phase++;
        }
    }

    // For someone lying flat in the air, this axis is the one that lifts and lowers the wings.
    @Inject(method = "getRotX", at = @At("RETURN"), cancellable = true)
    private void erSwingWings(float partialTicks, CallbackInfoReturnable<Float> cir) {
        if (this.explorationReloaded$phase < Wingbeat.LENGTH) {
            cir.setReturnValue(cir.getReturnValueF() + (this.explorationReloaded$carried ? SWING : FLUTTER_SWING) * Wingbeat.wingHeight(this.explorationReloaded$phase + partialTicks));
        }
    }

    @Override
    public int explorationReloaded$wingbeatPhase() {
        return this.explorationReloaded$phase;
    }

    @Override
    public boolean explorationReloaded$isRecovering() {
        return this.explorationReloaded$recovery > 0;
    }

    @Override
    public boolean explorationReloaded$isCarried() {
        return this.explorationReloaded$carried;
    }

    @Override
    public void explorationReloaded$startWingbeat(boolean carried) {
        this.explorationReloaded$carried = carried;
        this.explorationReloaded$phase = 0;
        this.explorationReloaded$recovery = Wingbeat.LENGTH;
    }
}
