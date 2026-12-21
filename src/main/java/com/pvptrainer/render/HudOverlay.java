package com.pvptrainer.render;

import com.pvptrainer.config.TrainerConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

public final class HudOverlay {
    private HudOverlay() {
    }

    public static void render(DrawContext context, RenderTickCounter tickCounter, TrainerConfig config) {
        if (!config.showHud) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) {
            return;
        }

        int x = 8;
        int y = 8;
        int width = 92;
        int height = 28;

        context.fill(x, y, x + width, y + height, 0xB0101216);
        context.drawBorder(x, y, width, height, 0xFF2E3440);

        String aimText = "AIM: " + (config.aimEnabled ? "ON" : "OFF");
        int aimColor = config.aimEnabled ? 0xFF4ADE80 : 0xFFF87171;
        context.drawTextWithShadow(client.textRenderer, aimText, x + 6, y + 4, aimColor);

        String trigText = "TRIGGER: " + (config.triggerEnabled ? "ON" : "OFF");
        int trigColor = config.triggerEnabled ? 0xFF38BDF8 : 0xFFF87171;
        context.drawTextWithShadow(client.textRenderer, trigText, x + 6, y + 15, trigColor);
    }
} 
