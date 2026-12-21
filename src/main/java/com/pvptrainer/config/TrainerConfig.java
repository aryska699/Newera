package com.pvptrainer.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class TrainerConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("pvptrainer.json");

    public enum AimMode {
        LEGIT,
        FREE
    }

    public boolean aimEnabled = false;
    public AimMode aimMode = AimMode.LEGIT;
    public float aimSpeed = 18.0f;
    public float aimFov = 65.0f;
    public double aimRange = 6.0;
    public float aimSmoothing = 0.35f;
    public boolean verticalAim = true;
    public float jitter = 0.6f;

    public boolean targetAll = false;
    public boolean targetPlayers = true;
    public boolean targetNaked = true;
    public boolean targetInvisible = false;
    public boolean targetMobs = true;
    public boolean targetAnimals = false;

    public boolean triggerEnabled = false;
    public double triggerRange = 3.2;
    public long triggerMinDelayMs = 35;
    public long triggerMaxDelayMs = 85;
    public float cooldownThreshold = 0.85f;
    public boolean critsOnly = false;
    public boolean smartCrits = true;
    public boolean keepSprint = true;
    public boolean comboMode = true;

    public int aimBindKey = GLFW.GLFW_KEY_R;
    public int triggerBindKey = GLFW.GLFW_KEY_V;

    public boolean showHud = true;

    public static TrainerConfig load() {
        if (!Files.exists(CONFIG_PATH)) {
            TrainerConfig cfg = new TrainerConfig();
            cfg.save();
            return cfg;
        }
        try {
            String json = Files.readString(CONFIG_PATH);
            TrainerConfig cfg = GSON.fromJson(json, TrainerConfig.class);
            return cfg != null ? cfg : new TrainerConfig();
        } catch (IOException e) {
            return new TrainerConfig();
        }
    }

    public void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(this));
        } catch (IOException ignored) {
        }
    }
} 
