package com.akitain.explorationreloaded.mixin.client.flight;

import com.akitain.explorationreloaded.flight.ElytraFlight;
import com.akitain.explorationreloaded.flight.FlightState;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The wings need a moment between beats, so a ring under the crosshair dims until they have recovered. */
@Mixin(Gui.class)
public class WingbeatHudMixin {
    private static final Identifier WINGBEAT_SPRITE =
            Identifier.fromNamespaceAndPath("exploration-reloaded", "hud/wingbeat");
    private static final int SPRITE_SIZE = 8;
    private static final int CROSSHAIR_OFFSET = 16;
    private static final int READY_TINT = 0xFFFFFFFF;
    private static final int RECOVERING_TINT = 0x50000000;

    @Inject(method = "extractCrosshair", at = @At("TAIL"))
    private void erExtractWingbeat(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !player.isFallFlying() || !ElytraFlight.canBeatWingsIn(player.level())) {
            return;
        }

        int x = (graphics.guiWidth() - SPRITE_SIZE) / 2;
        int y = graphics.guiHeight() / 2 + CROSSHAIR_OFFSET;
        int tint = FlightState.areWingsRecovering(player) ? RECOVERING_TINT : READY_TINT;
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, WINGBEAT_SPRITE, x, y, SPRITE_SIZE, SPRITE_SIZE, tint);
    }
}
