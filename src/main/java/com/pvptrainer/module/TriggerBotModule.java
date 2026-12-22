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

public final class TriggerBotModule {
    private static int delayTicks = 0;

    private TriggerBotModule() {
    }

    public static void tick(MinecraftClient client, TrainerConfig config) {
        if (client.currentScreen != null) return;
        if (!config.triggerEnabled) return;
        if (client.player == null || client.world == null || client.interactionManager == null) return;
        if (client.player.isUsingItem()) return;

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
        if (!(hit instanceof EntityHitResult entityHit)) return;

        Entity target = entityHit.getEntity();
        if (!(target instanceof LivingEntity living)) return;
        if (!isValidTarget(client.player, living, config)) return;

        if (!autoCrit(client)) return;

        client.interactionManager.attackEntity(client.player, target);
        client.player.swingHand(Hand.MAIN_HAND);
        client.player.resetLastAttackedTicks();

        delayTicks = 10;
    }

    private static boolean autoCrit(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        boolean skipCritCheck = player.isGliding()
                || player.hasStatusEffect(StatusEffects.LEVITATION)
                || player.hasStatusEffect(StatusEffects.SLOW_FALLING)
                || player.getWorld().getBlockState(player.getBlockPos()).isOf(Blocks.POWDER_SNOW);

        float cooldownProgress = player.getAttackCooldownProgress(0.5f);
        float required = player.isOnGround() ? 1.0f : 0.9f;
        if (cooldownProgress < required) return false;

        // На земле — обычный удар (не крит), разрешаем всегда
        if (player.isOnGround()) {
            return true;
        }

        // В воздухе: спринт-удар перебивает крит — не бьём
        if (player.isSprinting()) {
            return false;
        }

        if (skipCritCheck) {
            return true;
        }

        // Крит только при падении
        return player.fallDistance > 0.0f;
    }

    private static boolean isValidTarget(ClientPlayerEntity player, LivingEntity living, TrainerConfig config) {
        if (living == player || !living.isAlive() || living.isSpectator()) return false;
        if (living.isInvisible() && !config.targetInvisible) return false;
        if (living instanceof PlayerEntity p) {
            boolean naked = isNaked(p);
            return naked ? config.targetNaked : config.targetPlayers;
        }
        if (living instanceof AnimalEntity) return config.targetAnimals;
        if (living instanceof MobEntity) return config.targetMobs;
        return false;
    }

    private static boolean isNaked(PlayerEntity player) {
        for (ItemStack armor : player.getArmorItems()) {
            if (armor != null && !armor.isEmpty()) return false;
        }
        return true;
    }
} 
