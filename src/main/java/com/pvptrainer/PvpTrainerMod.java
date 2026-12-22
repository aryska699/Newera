package com.pvptrainer;

import com.pvptrainer.config.TrainerConfig;
import com.pvptrainer.input.KeyBindManager;
import com.pvptrainer.module.AimAssistModule;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public final class PvpTrainerMod implements ClientModInitializer {
    private static TrainerConfig config;

    @Override
    public void onInitializeClient() {
        config = TrainerConfig.load();
        KeyBindManager.register(config);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            KeyBindManager.handleClientTick(client, config);
            AimAssistModule.tick(client, config);
        });
    }
} 
