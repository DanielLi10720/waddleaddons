package com.waddle.waddleaddons.feature.dragons;

import net.minecraft.util.math.Box;

/**
 * Trimmed port of NoammAddons WitherDragonEnum — only what the arrow counter
 * needs: spawn region, priority order, per-attempt mutable state, and the
 * skipKillTime window (in SERVER TICKS) that gates counting. Coordinates copied
 * verbatim from NoammAddons 1.2.0 (M7 boss room).
 */
public enum WitherDragon {
    // name      xMin  xMax  zMin  zMax    box(minX,minY,minZ, maxX,maxY,maxZ)            skipKill colorCode
    RED    (24.0, 30.0, 56.0, 62.0,  new Box(14.5,13.0,45.5, 39.5,28.0,70.5),  50, 'c'),
    ORANGE (82.0, 88.0, 53.0, 59.0,  new Box(72.0, 8.0,47.0, 102.0,28.0,77.0), 62, '6'),
    GREEN  (23.0, 29.0, 91.0, 97.0,  new Box(7.0,  8.0,80.0, 37.0,28.0,110.0), 52, 'a'),
    BLUE   (82.0, 88.0, 91.0, 97.0,  new Box(71.5,16.0,82.5, 96.5,26.0,107.5), 47, 'b'),
    PURPLE (53.0, 59.0, 122.0,128.0, new Box(45.5,13.0,113.5,68.5,23.0,136.5), 38, '5'),
    NONE   (0.0,  0.0,  0.0,  0.0,   new Box(0,0,0,0,0,0),                      0,  'f');

    public final double xMin, xMax, zMin, zMax;
    public final Box box;
    public final long skipKillTime;
    public final char colorCode;

    public DragonState state = DragonState.DEAD;
    public Integer entityId = null;
    public long spawnedTime = 0;
    public int arrowsHit = 0;

    WitherDragon(double xMin, double xMax, double zMin, double zMax,
                 Box box, long skipKillTime, char colorCode) {
        this.xMin = xMin; this.xMax = xMax; this.zMin = zMin; this.zMax = zMax;
        this.box = box; this.skipKillTime = skipKillTime; this.colorCode = colorCode;
    }

    public boolean particleInRange(double x, double z) {
        return x >= xMin && x <= xMax && z >= zMin && z <= zMax;
    }

    public boolean xzInBox(double x, double z) {
        return x >= box.minX && x <= box.maxX && z >= box.minZ && z <= box.maxZ;
    }

    public void setAlive(int id, long now) {
        state = DragonState.ALIVE;
        entityId = id;
        spawnedTime = now;
        arrowsHit = 0;
    }

    public void setDead() {
        state = DragonState.DEAD;
        entityId = null;
    }

    public static void resetAll() {
        for (WitherDragon d : values()) {
            d.state = DragonState.DEAD;
            d.entityId = null;
            d.spawnedTime = 0;
            d.arrowsHit = 0;
        }
    }

    public enum DragonState { SPAWNING, ALIVE, DEAD }
}