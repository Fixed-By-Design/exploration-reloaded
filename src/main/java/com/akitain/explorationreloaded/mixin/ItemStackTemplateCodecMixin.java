package com.akitain.explorationreloaded.mixin;

import com.akitain.explorationreloaded.flight.RetiredSmokestack;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.item.ItemStackTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Containers held as items, such as shulker boxes, store their contents through this codec.
@Mixin(ItemStackTemplate.class)
public class ItemStackTemplateCodecMixin {
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE", target = "Lcom/mojang/serialization/codecs/RecordCodecBuilder;mapCodec(Ljava/util/function/Function;)Lcom/mojang/serialization/MapCodec;"))
    private static MapCodec<ItemStackTemplate> erRetireSmokestack(MapCodec<ItemStackTemplate> codec) {
        return RetiredSmokestack.cleaning(codec);
    }
}
