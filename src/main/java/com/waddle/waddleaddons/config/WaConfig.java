package com.waddle.waddleaddons.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Simple, crash-safe JSON-backed config. All reads are in-memory; writes are
 * debounced to disk on change. Nothing here touches the network or game state.
 */
public class WaConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH =
            FabricLoader.getInstance().getConfigDir().resolve("waddleaddons.json");

    private static WaConfig INSTANCE;

    // ---- Render Optimizer toggles ----
    public boolean hideStuckArrows = true;
    public boolean hideEntityFire = true;
    public boolean hideBlockBreakParticles = true;
    public boolean arrowCounter = true;
    public boolean arrowCounterChatMessage = true;

    // ---- Skyblock ----
    public boolean chatLimitBypass = false;      // raise chat scrollback above vanilla 100
    public int chatLengthLimit = 1000;           // applied only when chatLimitBypass is on

    public static WaConfig get() {
        if (INSTANCE == null) INSTANCE = load();
        return INSTANCE;
    }

    private static WaConfig load() {
        try {
            if (Files.exists(PATH)) {
                WaConfig c = GSON.fromJson(Files.readString(PATH), WaConfig.class);
                if (c != null) return c;
            }
        } catch (Exception e) {
            // Corrupt/old config: fall back to defaults rather than crash.
            System.err.println("[WaddleAddons] Failed to read config, using defaults: " + e);
        }
        WaConfig fresh = new WaConfig();
        fresh.save();
        return fresh;
    }

    public void save() {
        try {
            Files.createDirectories(PATH.getParent());
            Files.writeString(PATH, GSON.toJson(this));
        } catch (IOException e) {
            System.err.println("[WaddleAddons] Failed to save config: " + e);
        }
    }
}
