# Obscura's Simple Storage v5.1.2

A crash fix release for **all four builds**. No new features. Worlds, configs and key bindings load unchanged.

| Minecraft | Loader | File |
|---|---|---|
| 1.21.1 | Fabric | `obscuras_simple_storage-fabric-mc1.21.1-v5.1.2.jar` |
| 1.21.1 | NeoForge | `obscuras_simple_storage-neoforge-mc1.21.1-v5.1.2.jar` |
| 1.20.1 | Fabric | `obscuras_simple_storage-fabric-mc1.20.1-v5.1.2.jar` |
| 1.20.1 | Forge, also NeoForge 1.20.1 | `obscuras_simple_storage-forge-mc1.20.1-v5.1.2.jar` |

## Fixed

- **Crash when clicking a glow item frame.** On a server or in singleplayer, clicking a glow item frame could crash the game while Frame Labels were on (the default), also with no other mod installed. The crash log shows `java.lang.IllegalStateException: Entry was removed` in `FrameLabels`. This is fixed on all four builds. v5.1.0 and v5.1.1 have this bug, so please update.

## Updating from 5.1.1 or 5.1.0

- Nothing to migrate. Replace the jar and make a backup first, as always.

## Notes

- Same requirements as v5.1.1.
- The full list of changes is in `CHANGELOG.md` in the [source repository](https://github.com/navrelis/Obscuras-Simple-Storage).
