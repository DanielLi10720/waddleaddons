package com.waddle.waddleaddons.feature.dragons;

import net.minecraft.client.MinecraftClient;

/**
 * "Are we in M7 phase 5 (dragons)?" — cached so packet handlers don't re-run
 * the scoreboard lookup on every packet. Recomputed at most once per ~10 ticks.
 */
public final class F7Phase {
    private F7Phase() {}

    private static boolean cached = false;
    private static long lastCheck = -1;

    public static boolean inDragonsPhase() {
        long now = System.currentTimeMillis();
        if (now - lastCheck < 500) return cached;  // recompute at most twice a second
        lastCheck = now;
        cached = compute();
        return cached;
    }

    private static boolean compute() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return false;
        return mc.player.getY() <= 46;
    }
}