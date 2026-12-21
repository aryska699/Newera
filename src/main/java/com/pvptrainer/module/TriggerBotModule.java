package com.pvptrainer.module;

import com.pvptrainer.config.TrainerConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

import java.util.concurrent.ThreadLocalRandom;

public final class TriggerBotModule {
    private static long lastAttackTimeMs = 0L;
    private static long currentRequiredDelayMs = 0L;
    private static boolean hasAttackedInFall = false;

    private TriggerBotModule() {
    }

    public static void tick(MinecraftClient client, TrainerConfig config) {
        ClientPlayerEntity player = client.player;
        if (player == null) {
            hasAttackedInFall = false;
            return;
        }

        if (player.isOnGround()) {
            hasAttackedInFall = false;
        }

        if (!config.triggerEnabled || client.currentScreen != null) {
            return;
        }
        if (client.interactionManager == null) {
            return;
        }

        HitResult hit = client.crosshairTarget;
        if (!(hit instanceof EntityHitResult entityHit)) {
            return;
        }

        Entity target = entityHit.getEntity();
        if (!(target instanceof LivingEntity living) || !living.isAlive() || target.isSpectator()) {
            return;
        }

        double maxDistSq = config.triggerRange * config.triggerRange;
        if (player.squaredDistanceTo(target) > maxDistSq) {
            return;
        }

        if (player.getAttackCooldownProgress(0.5f) < config.cooldownThreshold) {
            return;
        }

        if (config.critsOnly && !isCritReady(player)) {
            return;
        }

        if (config.smartCrits && (!isSmartCritReady(player) || hasAttackedInFall)) {
            return;
        }

        long now = System.currentTimeMillis();
        long requiredDelay = lastAttackTimeMs == 0L ? 0L : currentRequiredDelayMs;
        if (now - lastAttackTimeMs < requiredDelay) {
            return;
        }

        client.interactionManager.attackEntity(player, target);
        player.resetLastAttackedTicks();
        player.swingHand(Hand.MAIN_HAND);

        lastAttackTimeMs = now;
        currentRequiredDelayMs = Math.max(0L, config.triggerDelayMs) + ThreadLocalRandom.current().nextInt(0, 16);

        if (config.smartCrits || !player.isOnGround()) {
            hasAttackedInFall = true;
        }
    }

    private static boolean isCritReady(ClientPlayerEntity player) {
        return player.fallDistance > 0.0f
                && !player.isOnGround()
                && !player.isClimbing()
                && !player.isTouchingWater()
                && !player.hasStatusEffect(StatusEffects.BLINDNESS)
                && !player.hasVehicle();
    }

    private static boolean isSmartCritReady(ClientPlayerEntity player) {
        return player.getVelocity().y < 0.0
                && !player.isOnGround()
                && !player.isClimbing()
                && !player.isTouchingWater()
                && !player.hasStatusEffect(StatusEffects.BLINDNESS)
                && !player.hasVehicle();
    }
} 
