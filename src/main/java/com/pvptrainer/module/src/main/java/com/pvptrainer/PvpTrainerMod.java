package com.pvptrainer;

import com.pvptrainer.config.TrainerConfig;
import com.pvptrainer.input.KeyBindManager;
import com.pvptrainer.module.AimAssistModule;
import com.pvptrainer.module.TriggerBotModule;
import com.pvptrainer.render.HudOverlay;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

public final class PvpTrainerMod implements ClientModInitializer {
    private static TrainerConfig config;

    @Override
    public void onInitializeClient() {
        config = TrainerConfig.load();
        KeyBindManager.register(config);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            KeyBindManager.handleClientTick(client, config);
            AimAssistModule.tick(client, config);
            TriggerBotModule.tick(client, config);
        });

        HudRenderCallback.EVENT.register((context, tickCounter) ->
                HudOverlay.render(context, tickCounter, config));
    }
} 
