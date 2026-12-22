package com.pvptrainer.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Entity.class)
public class EntityMixin {

    @ModifyExpressionValue(
            method = "fall",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;isOnGround()Z")
    )
    private boolean fixFallDistanceCalculation(boolean original) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && mc.player != null && ((Object) this) == (Object) mc.player) {
            return false;
        }
        return original;
    }
} 
