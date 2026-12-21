package com.pvptrainer.module;

import com.pvptrainer.config.TrainerConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.Comparator;
import java.util.concurrent.ThreadLocalRandom;

public final class AimAssistModule {

    private AimAssistModule() {
    }

    public static void tick(MinecraftClient client, TrainerConfig config) {
        if (!config.aimEnabled || client.currentScreen != null) {
            return;
        }
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null) {
            return;
        }

        final double tickDelta = 0.05;

        Vec3d eyePos = player.getEyePos();
        Entity target = findBestTarget(client, player, eyePos, config);
        if (target == null) {
            return;
        }

        Vec3d aimPoint = target.getBoundingBox().getCenter();
        if (!config.verticalAim) {
            aimPoint = new Vec3d(aimPoint.x, eyePos.y, aimPoint.z);
        }

        Vec3d delta = aimPoint.subtract(eyePos);
        double horizDist = Math.hypot(delta.x, delta.z);
        if (horizDist < 1.0e-5) {
            return;
        }

        float targetYaw = (float) (Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0);
        float targetPitch = (float) (-Math.toDegrees(Math.atan2(delta.y, horizDist)));

        float yawDiff = MathHelper.wrapDegrees(targetYaw - player.getYaw());
        float pitchDiff = MathHelper.wrapDegrees(targetPitch - player.getPitch());

        if (config.aimMode == TrainerConfig.AimMode.FREE) {
            applySmoothedRotation(player, yawDiff, pitchDiff, config.aimSmoothing, config.aimSpeed,
                    config.verticalAim, config.jitter, tickDelta);
        } else {
            boolean activeIntent = client.options.attackKey.isPressed() || client.options.useKey.isPressed();
            if (!activeIntent && Math.abs(yawDiff) > config.aimFov * 0.45f) {
                return;
            }
            float legitSmooth = activeIntent ? config.aimSmoothing : config.aimSmoothing * 0.45f;
            float legitSpeed = activeIntent ? config.aimSpeed : config.aimSpeed * 0.5f;
            applySmoothedRotation(player, yawDiff, pitchDiff, legitSmooth, legitSpeed,
                    config.verticalAim, config.jitter * 0.5f, tickDelta);
        }
    }

    private static void applySmoothedRotation(
            ClientPlayerEntity player,
            float yawDiff,
            float pitchDiff,
            float smoothing,
            float maxSpeedDegPerTick,
            boolean verticalAim,
            float jitter,
            double tickDelta
    ) {
        double rate = Math.max(0.5, smoothing * 20.0);
        float factor = (float) (1.0 - Math.exp(-rate * tickDelta));
        float maxStep = (float) (maxSpeedDegPerTick * (tickDelta / 0.05));

        float stepYaw = MathHelper.clamp(yawDiff * factor, -maxStep, maxStep);
        float stepPitch = verticalAim
                ? MathHelper.clamp(pitchDiff * factor, -maxStep, maxStep)
                : 0.0f;

        ThreadLocalRandom rng = ThreadLocalRandom.current();
        float jYaw = jitter > 0.0f ? (float) rng.nextGaussian() * jitter * 0.2f : 0.0f;
        float jPitch = (verticalAim && jitter > 0.0f) ? (float) rng.nextGaussian() * jitter * 0.2f : 0.0f;

        float nextYaw = player.getYaw() + stepYaw + jYaw;
        float nextPitch = MathHelper.clamp(player.getPitch() + stepPitch + jPitch, -90.0f, 90.0f);

        player.setYaw(nextYaw);
        player.setPitch(nextPitch);
    }

    private static Entity findBestTarget(
            MinecraftClient client,
            ClientPlayerEntity player,
            Vec3d eyePos,
            TrainerConfig config
    ) {
        double maxDistSq = config.aimRange * config.aimRange;

        return client.world.getOtherEntities(player, player.getBoundingBox().expand(config.aimRange), entity -> {
                    if (!(entity instanceof LivingEntity living) || !living.isAlive() || entity.isSpectator()) {
                        return false;
                    }
                    if (!matchesTargetFilter(living, config)) {
                        return false;
                    }
                    if (player.squaredDistanceTo(entity) > maxDistSq) {
                        return false;
                    }
                    if (!player.canSee(entity)) {
                        return false;
                    }
                    double fov = angleToEntityDeg(player, eyePos, entity.getBoundingBox().getCenter());
                    return fov <= config.aimFov * 0.5;
                }).stream()
                .min(Comparator.comparingDouble(e -> angleToEntityDeg(player, eyePos, e.getBoundingBox().getCenter())))
                .orElse(null);
    }

    private static boolean matchesTargetFilter(LivingEntity entity, TrainerConfig config) {
        if (config.targetAll) {
            return true;
        }
        if (entity.isInvisible() && !config.targetInvisible) {
            return false;
        }
        if (entity instanceof PlayerEntity p) {
            boolean naked = isNaked(p);
            if (naked) {
                return config.targetNaked;
            }
            return config.targetPlayers;
        }
        if (entity instanceof AnimalEntity) {
            return config.targetAnimals;
        }
        if (entity instanceof MobEntity) {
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

    private static double angleToEntityDeg(ClientPlayerEntity player, Vec3d eyePos, Vec3d targetPos) {
        Vec3d dir = targetPos.subtract(eyePos).normalize();
        Vec3d look = player.getRotationVec(1.0f).normalize();
        double dot = MathHelper.clamp(look.dotProduct(dir), -1.0, 1.0);
        return Math.toDegrees(Math.acos(dot));
    }
} 
