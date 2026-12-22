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

        // Как в их коде: не бьём, если едим/используем предмет
        if (client.player.isUsingItem()) {
            return;
        }

        if (delayTicks > 0) {
            delayTicks--;
            return;
        }

        // Проверка оружия: меч, топор или молот
        ItemStack mainHand = client.player.getMainHandStack();
        if (!(mainHand.getItem() instanceof SwordItem
                || mainHand.getItem() instanceof AxeItem
                || mainHand.getItem() instanceof MaceItem)) {
            return;
        }

        // Цель строго под прицелом (crosshairTarget)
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

        // Проверка крита (autoCrit)
        if (!canAttack(client.player)) {
            return;
        }

        // Удар
        client.interactionManager.attackEntity(client.player, target);
        client.player.swingHand(Hand.MAIN_HAND);
        client.player.resetLastAttackedTicks();

        // Задержка 10 тиков (0.5 сек) + небольшой рандом (0..2 тика)
        delayTicks = 10 + ThreadLocalRandom.current().nextInt(3);
    }

    private static boolean canAttack(ClientPlayerEntity player) {
        boolean skipCritCheck = player.isGliding()
                || player.hasStatusEffect(StatusEffects.LEVITATION)
                || player.hasStatusEffect(StatusEffects.SLOW_FALLING)
                || player.getBlockPos() != null && player.world.getBlockState(player.getBlockPos()).isOf(net.minecraft.block.Blocks.POWDER_SNOW);

        float cooldownProgress = player.getAttackCooldownProgress(0.5f);
        float requiredCooldown = player.isOnGround() ? 1.0f : 0.9f;
        if (cooldownProgress < requiredCooldown) {
            return false;
        }

        boolean onGround = player.isOnGround();
        if (!player.getJumping() && onGround) {
            return true;
        }
        if (player.isSprinting()) {
            return true;
        }
        if (!skipCritCheck) {
            return !onGround && player.fallDistance > 0.0f;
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
