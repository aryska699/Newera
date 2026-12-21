package com.pvptrainer.input;

import com.pvptrainer.config.TrainerConfig;
import com.pvptrainer.ui.TrainerScreen;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class KeyBindManager {
    private static KeyBinding openMenuKey;
    private static boolean aimKeyWasDown = false;
    private static boolean triggerKeyWasDown = false;

    private KeyBindManager() {
    }

    public static void register(TrainerConfig config) {
        String category = "key.categories.pvptrainer";

        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.pvptrainer.open_menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                category
        ));
    }

    public static void handleClientTick(MinecraftClient client, TrainerConfig config) {
        if (openMenuKey.wasPressed()) {
            if (client.currentScreen == null && client.player != null) {
                client.setScreen(new TrainerScreen(config));
            }
        }

        if (client.currentScreen != null || client.getWindow() == null) {
            aimKeyWasDown = false;
            triggerKeyWasDown = false;
            return;
        }

        long handle = client.getWindow().getHandle();

        if (config.aimBindKey != GLFW.GLFW_KEY_UNKNOWN) {
            boolean down = GLFW.glfwGetKey(handle, config.aimBindKey) == GLFW.GLFW_PRESS;
            if (down && !aimKeyWasDown) {
                config.aimEnabled = !config.aimEnabled;
                config.save();
            }
            aimKeyWasDown = down;
        }

        if (config.triggerBindKey != GLFW.GLFW_KEY_UNKNOWN) {
            boolean down = GLFW.glfwGetKey(handle, config.triggerBindKey) == GLFW.GLFW_PRESS;
            if (down && !triggerKeyWasDown) {
                config.triggerEnabled = !config.triggerEnabled;
                config.save();
            }
            triggerKeyWasDown = down;
        }
    }

    public static String getKeyName(int keyCode) {
        if (keyCode == GLFW.GLFW_KEY_UNKNOWN || keyCode <= 0) {
            return "NONE";
        }
        String name = GLFW.glfwGetKeyName(keyCode, 0);
        if (name != null && !name.isBlank()) {
            return name.toUpperCase();
        }
        return switch (keyCode) {
            case GLFW.GLFW_KEY_SPACE -> "SPACE";
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "LSHIFT";
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "RSHIFT";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "LCTRL";
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> "RCTRL";
            case GLFW.GLFW_KEY_LEFT_ALT -> "LALT";
            case GLFW.GLFW_KEY_RIGHT_ALT -> "RALT";
            case GLFW.GLFW_KEY_TAB -> "TAB";
            case GLFW.GLFW_KEY_CAPS_LOCK -> "CAPS";
            case GLFW.GLFW_KEY_ENTER -> "ENTER";
            case GLFW.GLFW_KEY_BACKSPACE -> "BACK";
            default -> "KEY_" + keyCode;
        };
    }
} 
