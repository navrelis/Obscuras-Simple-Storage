# Obscura's Simple Storage v5.1.4

A fix for the **1.20.1 builds** (Fabric and Forge). The 1.21.1 builds have no change and are only renumbered. Worlds, configs and key bindings load unchanged.

| Minecraft | Loader | File |
|---|---|---|
| 1.21.1 | Fabric | `obscuras_simple_storage-fabric-mc1.21.1-v5.1.4.jar` |
| 1.21.1 | NeoForge | `obscuras_simple_storage-neoforge-mc1.21.1-v5.1.4.jar` |
| 1.20.1 | Fabric | `obscuras_simple_storage-fabric-mc1.20.1-v5.1.4.jar` |
| 1.20.1 | Forge, also NeoForge 1.20.1 | `obscuras_simple_storage-forge-mc1.20.1-v5.1.4.jar` |

## Fixed

- **Shared storage over a named Inventory Cable Connector (Fabric 1.20.1, Forge 1.20.1).** A base that reaches shared storage over an Inventory Cable Connector with a channel name no longer needs its own Inventory Connector. Its terminals and Level Emitters, and also Inventory Hoppers, the Inventory Interface and filter blocks, now read the linked storage, like on 1.21.1. Before, the terminal stayed empty and the Level Emitter stayed off.
- **Known limit:** such a base only reads the linked networks. Its own chests are not offered to the channel (1.21.1 does that). Place an Inventory Connector in the base if other bases should see its chests.

## Updating from 5.1.3 or 5.1.2

- Nothing to migrate. Replace the jar and make a backup first, as always.
- Fabric 1.21.1 and NeoForge 1.21.1: nothing changes in the game, updating is optional.

## Notes

- Same requirements as v5.1.3 (1.21.1) and v5.1.2 (1.20.1).
- The full list of changes is in `CHANGELOG.md` in the [source repository](https://github.com/navrelis/Obscuras-Simple-Storage).
