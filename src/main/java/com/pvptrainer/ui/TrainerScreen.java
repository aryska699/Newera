package com.pvptrainer.ui;

import com.pvptrainer.config.TrainerConfig;
import com.pvptrainer.input.KeyBindManager;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.function.Consumer;
import java.util.function.DoubleConsumer;

public final class TrainerScreen extends Screen {
    private enum Tab {
        AIM,
        TARGETS,
        TRIGGER,
        HUD
    }

    private enum BindTarget {
        NONE,
        AIM,
        TRIGGER
    }

    private final TrainerConfig config;
    private Tab activeTab = Tab.AIM;
    private BindTarget waitingBind = BindTarget.NONE;

    public TrainerScreen(TrainerConfig config) {
        super(Text.literal("PvP Trainer"));
        this.config = config;
    }

    @Override
    protected void init() {
        clearChildren();

        int panelW = 360;
        int panelH = 310;
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;

        int tabW = panelW / 4;
        addDrawableChild(ButtonWidget.builder(Text.literal("Aim"), b -> switchTab(Tab.AIM))
                .dimensions(left, top + 20, tabW, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Targets"), b -> switchTab(Tab.TARGETS))
                .dimensions(left + tabW, top + 20, tabW, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Trigger"), b -> switchTab(Tab.TRIGGER))
                .dimensions(left + tabW * 2, top + 20, tabW, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("HUD"), b -> switchTab(Tab.HUD))
                .dimensions(left + tabW * 3, top + 20, panelW - tabW * 3, 20).build());

        int y = top + 48;
        int x = left + 12;
        int w = panelW - 24;
        int halfW = w / 2 - 2;

        if (activeTab == Tab.AIM) {
            addDrawableChild(toggleBtn(x, y, halfW, "AimAssist", config.aimEnabled, v -> config.aimEnabled = v));
            addDrawableChild(bindBtn(x + halfW + 4, y, halfW, BindTarget.AIM, config.aimBindKey));
            y += 24;
            addDrawableChild(ButtonWidget.builder(Text.literal("Mode: " + config.aimMode.name()), b -> {
                config.aimMode = config.aimMode == TrainerConfig.AimMode.LEGIT
                        ? TrainerConfig.AimMode.FREE
                        : TrainerConfig.AimMode.LEGIT;
                b.setMessage(Text.literal("Mode: " + config.aimMode.name()));
                config.save();
            }).dimensions(x, y, w, 20).build());
            y += 24;
            addDrawableChild(slider(x, y, w, "Speed", 1.0, 90.0, config.aimSpeed, v -> config.aimSpeed = (float) v));
            y += 22;
            addDrawableChild(slider(x, y, w, "FOV", 10.0, 180.0, config.aimFov, v -> config.aimFov = (float) v));
            y += 22;
            addDrawableChild(slider(x, y, w, "Range", 1.0, 12.0, config.aimRange, v -> config.aimRange = v));
            y += 22;
            addDrawableChild(slider(x, y, w, "Smoothing", 0.05, 1.0, config.aimSmoothing, v -> config.aimSmoothing = (float) v));
            y += 22;
            addDrawableChild(toggleBtn(x, y, halfW, "Vertical", config.verticalAim, v -> config.verticalAim = v));
            addDrawableChild(slider(x + halfW + 4, y, halfW, "Jitter", 0.0, 5.0, config.jitter, v -> config.jitter = (float) v));
        } else if (activeTab == Tab.TARGETS) {
            addDrawableChild(toggleBtn(x, y, w, "Все (All)", config.targetAll, v -> config.targetAll = v));
            y += 24;
            addDrawableChild(toggleBtn(x, y, halfW, "Игроки", config.targetPlayers, v -> config.targetPlayers = v));
            addDrawableChild(toggleBtn(x + halfW + 4, y, halfW, "Голые (без брони)", config.targetNaked, v -> config.targetNaked = v));
            y += 24;
            addDrawableChild(toggleBtn(x, y, halfW, "Невидимые", config.targetInvisible, v -> config.targetInvisible = v));
            addDrawableChild(toggleBtn(x + halfW + 4, y, halfW, "Мобы", config.targetMobs, v -> config.targetMobs = v));
            y += 24;
            addDrawableChild(toggleBtn(x, y, w, "Животные", config.targetAnimals, v -> config.targetAnimals = v));
        } else if (activeTab == Tab.TRIGGER) {
            addDrawableChild(toggleBtn(x, y, halfW, "TriggerBot", config.triggerEnabled, v -> config.triggerEnabled = v));
            addDrawableChild(bindBtn(x + halfW + 4, y, halfW, BindTarget.TRIGGER, config.triggerBindKey));
            y += 24;
            addDrawableChild(slider(x, y, w, "Range", 1.5, 6.0, config.triggerRange, v -> config.triggerRange = v));
            y += 22;
            addDrawableChild(slider(x, y, w, "Cooldown", 0.2, 1.0, config.cooldownThreshold, v -> config.cooldownThreshold = (float) v));
            y += 22;
            addDrawableChild(slider(x, y, w, "Min Delay (ms)", 0.0, 200.0, config.triggerMinDelayMs, v -> config.triggerMinDelayMs = Math.round(v)));
            y += 22;
            addDrawableChild(slider(x, y, w, "Max Delay (ms)", 0.0, 300.0, config.triggerMaxDelayMs, v -> config.triggerMaxDelayMs = Math.round(v)));
            y += 24;
            addDrawableChild(toggleBtn(x, y, halfW, "Only Crits", config.critsOnly, v -> config.critsOnly = v));
            addDrawableChild(toggleBtn(x + halfW + 4, y, halfW, "Smart Crits", config.smartCrits, v -> config.smartCrits = v));
            y += 24;
            addDrawableChild(toggleBtn(x, y, halfW, "Keep Sprint", config.keepSprint, v -> config.keepSprint = v));
            addDrawableChild(toggleBtn(x + halfW + 4, y, halfW, "Combo Mode", config.comboMode, v -> config.comboMode = v));
        } else {
            addDrawableChild(toggleBtn(x, y, w, "Show HUD", config.showHud, v -> config.showHud = v));
        }
    }

    private void switchTab(Tab tab) {
        this.activeTab = tab;
        this.waitingBind = BindTarget.NONE;
        config.save();
        init();
    }

    private ButtonWidget bindBtn(int x, int y, int w, BindTarget target, int keyCode) {
        String label = waitingBind == target
                ? "Press key..."
                : "Bind: " + KeyBindManager.getKeyName(keyCode);
        return ButtonWidget.builder(Text.literal(label), b -> {
            waitingBind = (waitingBind == target) ? BindTarget.NONE : target;
            init();
        }).dimensions(x, y, w, 20).build();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (waitingBind != BindTarget.NONE) {
            int newKey = (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_DELETE)
                    ? GLFW.GLFW_KEY_UNKNOWN
                    : keyCode;
            if (waitingBind == BindTarget.AIM) {
                config.aimBindKey = newKey;
            } else if (waitingBind == BindTarget.TRIGGER) {
                config.triggerBindKey = newKey;
            }
            config.save();
            waitingBind = BindTarget.NONE;
            init();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private ButtonWidget toggleBtn(int x, int y, int w, String label, boolean initial, Consumer<Boolean> setter) {
        final boolean[] state = {initial};
        return ButtonWidget.builder(Text.literal(label + ": " + (state[0] ? "ON" : "OFF")), b -> {
            state[0] = !state[0];
            setter.accept(state[0]);
            config.save();
            b.setMessage(Text.literal(label + ": " + (state[0] ? "ON" : "OFF")));
        }).dimensions(x, y, w, 20).build();
    }

    private SliderWidget slider(int x, int y, int w, String label, double min, double max, double current, DoubleConsumer setter) {
        double norm = Math.max(0.0, Math.min(1.0, (current - min) / (max - min)));
        return new SliderWidget(x, y, w, 20, Text.literal(label + ": " + String.format("%.2f", current)), norm) {
            @Override
            protected void updateMessage() {
                double val = min + this.value * (max - min);
                setMessage(Text.literal(label + ": " + String.format("%.2f", val)));
            }

            @Override
            protected void applyValue() {
                double val = min + this.value * (max - min);
                setter.accept(val);
                config.save();
            }
        };
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int panelW = 360;
        int panelH = 310;
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;

        context.fill(0, 0, this.width, this.height, 0x88000000);
        context.fill(left, top, left + panelW, top + panelH, 0xF012151C);
        context.drawBorder(left, top, panelW, panelH, 0xFF3B4252);
        context.drawTextWithShadow(this.textRenderer, this.title, left + 12, top + 7, 0xFFE5E9F0);

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
} 
