package com.pvptrainer.module;

import com.pvptrainer.config.TrainerConfig;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MaceItem;
import net.minecraft.item.SwordItem;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

import java.util.concurrent.ThreadLocalRandom;

public final class TriggerBotModule {
    private static int delayTicks = 0;

    private TriggerBotModule() {
    }

    public static void tick(MinecraftClient client, TrainerConfig config) {
        if (client.currentScreen != null) {
            return;
        }
        if (!config.triggerEnabled) {
            return;
        }
        if (client.player == null || client.world == null || client.interactionManager == null) {
            return;
        }

        if (client.player.isUsingItem()) {
            return;
        }

        if (delayTicks > 0) {
            delayTicks--;
            return;
        }

        ItemStack mainHand = client.player.getMainHandStack();
        if (!(mainHand.getItem() instanceof SwordItem
                || mainHand.getItem() instanceof AxeItem
                || mainHand.getItem() instanceof MaceItem)) {
            return;
        }

        HitResult hit = client.crosshairTarget;
        if (!(hit instanceof EntityHitResult entityHit)) {
            return;
        }

        Entity target = entityHit.getEntity();
        if (!(target instanceof LivingEntity living)) {
            return;
        }
        if (!isValidTarget(client.player, living, config)) {
            return;
        }

        if (!canAttack(client.player, config)) {
            return;
        }

        client.interactionManager.attackEntity(client.player, target);
        client.player.swingHand(Hand.MAIN_HAND);
        client.player.resetLastAttackedTicks();

        delayTicks = 2 + ThreadLocalRandom.current().nextInt(3);
    }

    private static boolean canAttack(ClientPlayerEntity player, TrainerConfig config) {
        boolean skipCritCheck = player.isGliding()
                || player.hasStatusEffect(StatusEffects.LEVITATION)
                || player.hasStatusEffect(StatusEffects.SLOW_FALLING)
                || player.getWorld().getBlockState(player.getBlockPos()).isOf(Blocks.POWDER_SNOW);

        float cooldownProgress = player.getAttackCooldownProgress(0.5f);
        float requiredCooldown = player.isOnGround() ? 1.0f : 0.9f;
        if (cooldownProgress < requiredCooldown) {
            return false;
        }

        boolean onGround = player.isOnGround();

        if (config.smartCrits) {
            if (onGround) {
                return false;
            }
            if (player.getVelocity().y >= 0.0) {
                return false;
            }
            if (!skipCritCheck && player.fallDistance <= 0.5f) {
                return false;
            }
            return true;
        }

        if (config.critsOnly) {
            if (onGround) {
                return false;
            }
            if (!skipCritCheck && player.fallDistance <= 0.0f) {
                return false;
            }
            return true;
        }

        // Обычный режим без критов
        if (onGround) {
            return true;
        }
        if (player.isSprinting()) {
            return true;
        }
        if (!skipCritCheck) {
            return player.fallDistance > 0.0f;
        }
        return true;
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
} 
