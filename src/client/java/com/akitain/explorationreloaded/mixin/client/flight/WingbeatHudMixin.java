package com.akitain.explorationreloaded.mixin.client.flight;

import com.akitain.explorationreloaded.flight.ElytraFlight;
import com.akitain.explorationreloaded.flight.Wingbeat;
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

/** The wings need a moment between beats, so a dot under the crosshair, or under the player in third person, fades until they have recovered. */
@Mixin(Gui.class)
public class WingbeatHudMixin {
    private static final Identifier WINGBEAT_SPRITE =
            Identifier.fromNamespaceAndPath("exploration-reloaded", "hud/wingbeat");
    private static final int SPRITE_SIZE = 8;
    private static final int CROSSHAIR_OFFSET = 16;
    /** Far enough down to clear the player's own body. */
    private static final int THIRD_PERSON_OFFSET = 34;
    private static final int READY_TINT = 0xFFFFFFFF;
    private static final int RECOVERING_TINT = 0x60FFFFFF;

    // Not with the crosshair: vanilla skips it in third person.
    @Inject(method = "extractHotbarAndDecorations", at = @At("HEAD"))
    private void erExtractWingbeat(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player == null || !player.isFallFlying() || !ElytraFlight.canBeatWingsIn(player.level())) {
            return;
        }

        int x = (graphics.guiWidth() - SPRITE_SIZE) / 2;
        int offset = client.options.getCameraType().isFirstPerson() ? CROSSHAIR_OFFSET : THIRD_PERSON_OFFSET;
        int y = graphics.guiHeight() / 2 + offset;
        int tint = ((Wingbeat) player.elytraAnimationState).explorationReloaded$isRecovering() ? RECOVERING_TINT : READY_TINT;
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, WINGBEAT_SPRITE, x, y, SPRITE_SIZE, SPRITE_SIZE, tint);
    }
}
