package com.akitain.explorationreloaded.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Objects;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.AbstractChestedHorse;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.equine.Mule;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;

@Mixin(AbstractChestedHorse.class)
public abstract class AbstractDonkeyEntityMixin extends AbstractHorse {
    @Unique
    private static final int CHEST_ROWS = 3;
    @Unique
    private static final int MULE_CHEST_COLUMNS = 3;
    @Unique
    private static final int VANILLA_CHEST_COLUMNS = 5;

    @Unique
    private int exploration$chestColumns = MULE_CHEST_COLUMNS;

    protected AbstractDonkeyEntityMixin(EntityType<? extends AbstractHorse> entityType, Level world) {
        super(entityType, world);
    }

    @Inject(method = "getInventoryColumns", at = @At("HEAD"), cancellable = true)
    private void reduceMuleInventoryColumns(CallbackInfoReturnable<Integer> cir) {
        if ((AbstractChestedHorse) (Object) this instanceof Mule mule) {
            cir.setReturnValue(mule.hasChest() ? this.exploration$chestColumns : 0);
        }
    }

    // Mules packed before the mod, or before the smaller chest, keep their vanilla size until the extra slots are emptied.
    @Inject(method = "readAdditionalSaveData", at = @At("HEAD"))
    private void keepOversizedMuleChest(ValueInput input, CallbackInfo ci) {
        boolean overflows = input.listOrEmpty("Items", ItemStackWithSlot.CODEC).stream()
                .anyMatch(item -> item.slot() >= MULE_CHEST_COLUMNS * CHEST_ROWS);
        this.exploration$chestColumns = overflows ? VANILLA_CHEST_COLUMNS : MULE_CHEST_COLUMNS;
    }

    @Inject(method = "randomizeAttributes", at = @At("TAIL"))
    private void randomiseDonkeyAttributes(RandomSource random, CallbackInfo ci) {
        AbstractChestedHorse donkey = (AbstractChestedHorse) (Object) this;
        AttributeInstance jumpStrength = Objects.requireNonNull(donkey.getAttribute(Attributes.JUMP_STRENGTH));
        jumpStrength.setBaseValue(generateJumpStrength(random::nextDouble));

        AttributeInstance movementSpeed = Objects.requireNonNull(donkey.getAttribute(Attributes.MOVEMENT_SPEED));
        movementSpeed.setBaseValue(generateSpeed(random::nextDouble));
    }
}
