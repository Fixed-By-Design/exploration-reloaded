package com.akitain.explorationreloaded.flight;

/**
 * One beat of the wings, counted in ticks. The push and the animation both read
 * this phase, so the body rises exactly while the wings come down.
 */
public interface Wingbeat {
    int RAISE_TICKS = 2;
    /** Share of the push given by each tick of the downstroke: it swells, then fades. */
    double[] DOWNSTROKE = {0.25, 0.35, 0.25, 0.15};
    /** The wings settle back into the glide exactly when they may beat again, so their pose shows the timing. */
    int LENGTH = ElytraFlight.WINGBEAT_LENGTH_TICKS;

    int explorationReloaded$wingbeatPhase();

    boolean explorationReloaded$isRecovering();

    /** False for the flutter seen outside the End, where the wings find nothing to push against. */
    boolean explorationReloaded$isCarried();

    void explorationReloaded$startWingbeat(boolean carried);

    static double pushShare(int phase) {
        int stroke = phase - RAISE_TICKS;
        return stroke >= 0 && stroke < DOWNSTROKE.length ? DOWNSTROKE[stroke] : 0.0;
    }

    /** From -1 with the wings fully lowered to 1 fully raised. */
    static float wingHeight(float phase) {
        int lowered = RAISE_TICKS + DOWNSTROKE.length;
        if (phase <= 0 || phase >= LENGTH) {
            return 0.0F;
        }
        if (phase < RAISE_TICKS) {
            return ease(phase / RAISE_TICKS);
        }
        if (phase < lowered) {
            return 1.0F - 2.0F * ease((phase - RAISE_TICKS) / DOWNSTROKE.length);
        }
        return ease((phase - lowered) / (LENGTH - lowered)) - 1.0F;
    }

    private static float ease(float progress) {
        return progress * progress * (3.0F - 2.0F * progress);
    }
}
