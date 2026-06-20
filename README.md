# WaddleAddons

Personal Hypixel SkyBlock QOL mod. Fabric 1.21.11. Command: `/wa` (alias `/waddleaddons`).

## Current features — Render Optimizer
- Hide stuck arrows on players/entities
- Hide entity fire overlay (incl. self)
- Hide block break particles

All three are **client-side cosmetic cancels only** — no packets, no game-state
edits. This is the same technique legit perf/QOL mods use and is ban-safe.

## Config
- In-game: `/wa` opens the custom panel
- Or via ModMenu → WaddleAddons → Config
- Stored at `config/waddleaddons.json`

## Build
```
./gradlew build
```
Output jar: `build/libs/waddleaddons-0.1.0.jar`

## ⚠️ Before first build — verify mappings
1.21.11 is recent; confirm the exact builds at https://fabricmc.net/develop and
update `gradle.properties`. Also verify these Yarn names against your build, as
mappings shift between patches:
- `StuckArrowsFeatureRenderer#render`
- `Entity#doesRenderOnFire`
- `ParticleManager#addBlockBreakParticles`

If a name differs, the mixin (with `require = 0`) will silently no-op rather than
crash — but the feature won't work until the target matches. Check the refmap /
run log for "did not find target".
