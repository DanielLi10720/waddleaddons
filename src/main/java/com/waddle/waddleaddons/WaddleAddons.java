package com.waddle.waddleaddons;

import com.mojang.brigadier.CommandDispatcher;
import com.waddle.waddleaddons.config.WaConfig;
import com.waddle.waddleaddons.feature.dragons.DragonArrowCounter;
import com.waddle.waddleaddons.gui.WaConfigScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;

public class WaddleAddons implements ClientModInitializer {
    public static final String MOD_ID = "waddleaddons";
    private static boolean openConfigQueued = false;
    private static boolean hadWorld = false;

    @Override
    public void onInitializeClient() {
        WaConfig.get();

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> register(dispatcher));

        // Only used for: detecting world load/unload (reset dragon state) and
        // opening the config screen on the main thread. The arrow counter's
        // CLOCK is server-tick based (PingTickMixin), not this client tick.
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean hasWorld = client.world != null;
            if (hasWorld != hadWorld) {
                DragonArrowCounter.onWorldChange();
                hadWorld = hasWorld;
            }

            // Poll for priority-dragon death each client tick (ticksSinceDeath > 0).
            if (hasWorld) DragonArrowCounter.tickCheck();

            if (openConfigQueued) {
                openConfigQueued = false;
                client.setScreen(new WaConfigScreen(null));
            }
        });
    }

    private void register(CommandDispatcher<FabricClientCommandSource> d) {
        d.register(ClientCommandManager.literal("waddleaddons")
                .executes(ctx -> { openConfigQueued = true; return 1; }));
        d.register(ClientCommandManager.literal("wa")
                .executes(ctx -> { openConfigQueued = true; return 1; }));
    }

    public static MinecraftClient mc() {
        return MinecraftClient.getInstance();
    }
}