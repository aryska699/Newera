package com.pvptrainer.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Entity.class)
public class EntityMixin {

    @ModifyVariable(
            method = "fall",
            at = @At("HEAD"),
            ordinal = 0,
            argsOnly = true
    )
    private boolean fixFallDistanceCalculation(boolean onGround) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && mc.player != null && ((Object) this) == (Object) mc.player) {
            return false;
        }
        return onGround;
    }
} 
