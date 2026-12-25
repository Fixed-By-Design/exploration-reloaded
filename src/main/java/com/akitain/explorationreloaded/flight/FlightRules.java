package com.akitain.explorationreloaded.flight;

import com.akitain.explorationreloaded.ExplorationReloaded;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;

public final class FlightRules {

    /** Off by default: rockets light up a glide without pushing it. */
    public static GameRule<Boolean> FIREWORK_BOOSTS_FLIGHT;

    private FlightRules() {
    }

    public static void register() {
        FIREWORK_BOOSTS_FLIGHT = GameRuleBuilder.forBoolean(false)
                .category(GameRuleCategory.PLAYER)
                .buildAndRegister(ExplorationReloaded.id("firework_boosts_flight"));
    }
}
