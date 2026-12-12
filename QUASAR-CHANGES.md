# Quasar MC changes to Sound Physics Remastered

Fork of [henkelmax/sound-physics-remastered](https://github.com/henkelmax/sound-physics-remastered) (GPL-3.0-only, so this fork stays GPL and open source as its own jar; its code never goes into Quasium).
Our work lives on `quasar/26.3`, based on upstream `26.3` at `3d10807` (1.5.4+26.3). Only the NeoForge jar is built in CI.

## 2026-12-08 — World copy missing during Immersive Portals level swaps
- Symptom: `latest.log` spammed ~10×/s with "Can not return client level proxy, client level clone has not been cached" plus `NullPointerException` in `SoundPhysics.evaluateEnvironment`; those sounds played without effects.
- Cause: SPR keeps a thread-safe copy of the world per `ClientLevel` and the sound thread reads it from `Minecraft#level`. Immersive Portals briefly swaps `Minecraft#level` to other dimensions' levels, which never get a copy.
- Fix (`LevelAccessUtils`): fall back to the copy of the player's own level (or the last one made for it); the warning is logged at most once per 10 s.
- Fix (`SoundPhysics.evaluateEnvironment`): if there is still no copy, play the sound normally instead of throwing.
- Version: `1.5.4-quasar.1+26.3`. CI: `.github/workflows/build.yml`.

## Planned
- Jukebox: one combined filter with Quasium's old-speaker filter; Quasium stops touching filters when SPR is installed.
- Create trains/contraptions: sound follows moving sources, Doppler, muffling by moving walls (reference: Sound Physics Aeronautics, GPL).
- LittleTiles partial blocks; our voice chat.

## 26.4 port (2026-12-12, branch `quasar/26.4`)
- NeoForge 26.4.0.21-beta, Cloth Config 26.4.162, Simple Voice Chat 2.6.27+26.4 (dev runtime only); Fabric/Forge
  modules dropped from the build (common still compiles with Loom).
- Block sounds are data-driven `BlockSoundSet` keys in 26.4: the per-sound-type reflectivity/occlusion config is keyed
  by `ResourceKey<BlockSoundSet>`; the name table is generated from `BlockSoundSets` (key path in upper case, so old
  config names such as `WOOD`/`DEEPSLATE_BRICKS` still match). `AMETHYST` -> `AMETHYST_BLOCK`; twisting vines use the
  weeping vines set.
- `CrashReportUtil.formatLocation`; goat horn variants via `Holder.unwrapKey()`.
