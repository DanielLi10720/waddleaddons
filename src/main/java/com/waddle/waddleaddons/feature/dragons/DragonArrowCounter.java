package com.waddle.waddleaddons.feature.dragons;

import com.waddle.waddleaddons.config.WaConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.network.packet.s2c.play.EntitySpawnS2CPacket;
import net.minecraft.network.packet.s2c.play.ParticleS2CPacket;
import net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;

public final class DragonArrowCounter {
    private DragonArrowCounter() {}

    private static WitherDragon priority = WitherDragon.NONE;
    private static long serverTime = 0;
    private static boolean priorityFromChat = false;

    private static boolean enabled() { return WaConfig.get().arrowCounter; }

    public static void onServerTick() {
        if (!enabled()) return;
        serverTime++;
        if (priority != WitherDragon.NONE && priority.state == WitherDragon.DragonState.ALIVE) {
            if (serverTime - priority.spawnedTime >= 90) report(priority);
        }
    }

    public static void onWorldChange() {
        priority = WitherDragon.NONE;
        priorityFromChat = false;
        serverTime = 0;
        WitherDragon.resetAll();
    }

    public static void tickCheck() {
        if (!enabled()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;
        for (WitherDragon d : WitherDragon.values()) {
            if (d == WitherDragon.NONE) continue;
            if (d.state != WitherDragon.DragonState.ALIVE) continue;
            if (d.entityId == null) continue;
            Entity e = mc.world.getEntityById(d.entityId);
            if (!(e instanceof EnderDragonEntity dragon) || dragon.ticksSinceDeath > 0) {
                report(d);
            }
        }
    }

    public static void handleChat(String msg) {
        if (!enabled() || msg == null) return;
        int idx = msg.indexOf("is your priority dragon");
        if (idx < 0) return;

        String before = msg.substring(0, idx);
        WitherDragon found = WitherDragon.NONE;
        int bestPos = -1;
        for (WitherDragon d : WitherDragon.values()) {
            if (d == WitherDragon.NONE) continue;
            int p = before.lastIndexOf(cap(d.name()));
            if (p > bestPos) { bestPos = p; found = d; }
        }
        if (found != WitherDragon.NONE) {
            priority = found;
            priorityFromChat = true;
        }
    }

    public static void handleParticle(ParticleS2CPacket packet) {
        if (!enabled()) return;
        if (packet.getParameters().getType() != ParticleTypes.FLAME) return;
        if (packet.getX() % 1 != 0.0) return;
        if (packet.getZ() % 1 != 0.0) return;
        if (packet.getY() != 19.0 && packet.getY() != 27.0) return;
        if (packet.getCount() != 20) return;
        if (packet.getSpeed() != 0f) return;
        if (!packet.isImportant()) return;
        if (packet.getOffsetX() != 2f) return;
        if (packet.getOffsetY() != 3f) return;
        if (packet.getOffsetZ() != 2f) return;

        boolean newlySpawning = false;
        List<WitherDragon> spawning = new ArrayList<>();
        for (WitherDragon d : WitherDragon.values()) {
            if (d == WitherDragon.NONE) continue;
            if (d.state == WitherDragon.DragonState.SPAWNING) { spawning.add(d); continue; }
            if (d.state == WitherDragon.DragonState.DEAD && d.particleInRange(packet.getX(), packet.getZ())) {
                d.state = WitherDragon.DragonState.SPAWNING;
                spawning.add(d);
                newlySpawning = true;
            }
        }
        if (newlySpawning && !priorityFromChat) {
            priority = findPriority(spawning);
        }
    }

    public static void handleEntitySpawn(EntitySpawnS2CPacket packet) {
        if (!enabled()) return;
        if (packet.getEntityType() != EntityType.ENDER_DRAGON) return;
        double x = packet.getX(), z = packet.getZ();
        int id = packet.getEntityId();
        for (WitherDragon d : WitherDragon.values()) {
            if (d == WitherDragon.NONE) continue;
            if (d.state == WitherDragon.DragonState.SPAWNING && d.xzInBox(x, z)) {
                d.setAlive(id, serverTime);
                break;
            }
        }
    }

    public static void handleSound(PlaySoundS2CPacket packet) {
        if (!enabled()) return;
        if (packet.getSound().value() != SoundEvents.ENTITY_ARROW_HIT_PLAYER) return;
        if (packet.getCategory() != SoundCategory.NEUTRAL) return;
        if (packet.getVolume() != 1f) return;
        if (priority == WitherDragon.NONE) return;
        if (priority.state != WitherDragon.DragonState.ALIVE) return;
        priority.arrowsHit++;
    }

    private static void report(WitherDragon d) {
        boolean wasPriority = (d == priority);
        int arrows = d.arrowsHit;
        d.setDead();
        if (wasPriority) {
            priority = WitherDragon.NONE;
            priorityFromChat = false;
        }

        if (wasPriority && WaConfig.get().arrowCounterChatMessage) {
            MinecraftClient mc = MinecraftClient.getInstance();
            mc.execute(() -> {
                if (mc.player != null) {
                    mc.inGameHud.getChatHud().addMessage(Text.literal(
                            Formatting.GRAY + "[WA] " + color(d) + cap(d.name())
                                    + Formatting.WHITE + " Arrows: " + Formatting.GOLD + arrows));
                }
            });
        }
    }

    private static Formatting color(WitherDragon d) {
        return switch (d) {
            case RED -> Formatting.RED;
            case ORANGE -> Formatting.GOLD;
            case GREEN -> Formatting.GREEN;
            case BLUE -> Formatting.AQUA;
            case PURPLE -> Formatting.DARK_PURPLE;
            default -> Formatting.WHITE;
        };
    }

    private static String cap(String s) {
        return s.charAt(0) + s.substring(1).toLowerCase();
    }

    private static WitherDragon findPriority(List<WitherDragon> spawning) {
        WitherDragon[] order = {
                WitherDragon.RED, WitherDragon.ORANGE, WitherDragon.BLUE,
                WitherDragon.PURPLE, WitherDragon.GREEN
        };
        for (WitherDragon o : order) if (spawning.contains(o)) return o;
        return WitherDragon.NONE;
    }
}