package com.pvptrainer.module;

import com.pvptrainer.config.TrainerConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

import java.util.Comparator;
import java.util.concurrent.ThreadLocalRandom;

public final class TriggerBotModule {
    private static long lastAttackTimeMs = 0L;
    private static long currentRequiredDelayMs = 0L;

    private TriggerBotModule() {
    }

    public static void tick(MinecraftClient client, TrainerConfig config) {
        ClientPlayerEntity player = client.player;
        if (player == null) {
            return;
        }

        if (!config.triggerEnabled || client.currentScreen != null) {
            return;
        }
        if (client.interactionManager == null) {
            return;
        }

        Entity target = findTarget(client, player, config);
        if (target == null) {
            return;
        }

        if (player.squaredDistanceTo(target) > config.triggerRange * config.triggerRange) {
            return;
        }

        if (player.getAttackCooldownProgress(0.5f) < config.cooldownThreshold) {
            return;
        }

        if (config.critsOnly && !isCritReady(player)) {
            return;
        }

        if (config.smartCrits && !isSmartCritReady(player)) {
            return;
        }

        long now = System.currentTimeMillis();
        long requiredDelay = lastAttackTimeMs == 0L ? 0L : currentRequiredDelayMs;
        if (now - lastAttackTimeMs < requiredDelay) {
            return;
        }

        if (!config.keepSprint) {
            player.setSprinting(false);
        }

        client.interactionManager.attackEntity(player, target);
        player.resetLastAttackedTicks();
        player.swingHand(Hand.MAIN_HAND);

        lastAttackTimeMs = now;

        long min = Math.min(config.triggerMinDelayMs, config.triggerMaxDelayMs);
        long max = Math.max(config.triggerMinDelayMs, config.triggerMaxDelayMs);
        long randomDelay = ThreadLocalRandom.current().nextLong(min, max + 1);

        if (config.comboMode) {
            randomDelay = Math.max(min, randomDelay - 10);
        }

        currentRequiredDelayMs = randomDelay;
    }

    private static Entity findTarget(MinecraftClient client, ClientPlayerEntity player, TrainerConfig config) {
        HitResult hit = client.crosshairTarget;
        if (hit instanceof EntityHitResult entityHit) {
            Entity crosshairEntity = entityHit.getEntity();
            if (crosshairEntity instanceof LivingEntity living && isValidTarget(player, living, config)) {
                return living;
            }
        }

        if (client.world == null) {
            return null;
        }

        return client.world.getOtherEntities(player, player.getBoundingBox().expand(config.triggerRange), entity -> {
                    if (!(entity instanceof LivingEntity living)) {
                        return false;
                    }
                    if (!isValidTarget(player, living, config)) {
                        return false;
                    }
                    return player.squaredDistanceTo(entity) <= config.triggerRange * config.triggerRange;
                }).stream()
                .map(e -> (LivingEntity) e)
                .min(Comparator.comparingDouble(e -> player.squaredDistanceTo(e)))
                .orElse(null);
    }

    private static boolean isValidTarget(ClientPlayerEntity player, LivingEntity living, TrainerConfig config) {
        if (living == player || !living.isAlive() || living.isSpectator()) {
            return false;
        }
        if (living.isInvisible() && !config.targetInvisible) {
            return false;
        }
        if (living instanceof PlayerEntity p) {
            boolean naked = isNaked(p);
            return naked ? config.targetNaked : config.targetPlayers;
        }
        if (living instanceof AnimalEntity) {
            return config.targetAnimals;
        }
        if (living instanceof MobEntity) {
            return config.targetMobs;
        }
        return false;
    }

    private static boolean isNaked(PlayerEntity player) {
        for (ItemStack armor : player.getArmorItems()) {
            if (armor != null && !armor.isEmpty()) {
                return false;
            }
        }
        return true;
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
        return player.fallDistance > 0.5f
                && player.getVelocity().y < 0.0
                && !player.isOnGround()
                && !player.isClimbing()
                && !player.isTouchingWater()
                && !player.hasStatusEffect(StatusEffects.BLINDNESS)
                && !player.hasVehicle();
    }
} 
