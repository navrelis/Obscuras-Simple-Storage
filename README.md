## Simple Storage Remastered
*Formerly Obscura's Simple Storage. A fork of Tom's Simple Storage.*  
A vanilla-style, heavily optimized Minecraft storage mod for Fabric, NeoForge and Forge. Connect the chests, barrels and other inventories you already have into one network and reach all of it from a single terminal. No power, no channels, no storage cells.  
Developed and maintained by **Navrelis**. Mod id: `simple_storage_remastered` (was `obscuras_storage` in v5.x and `toms_storage` up to v4.x).

### Supported versions
| Minecraft | Loader | Jar |
| --- | --- | --- |
| 1.19.2 | Fabric | `simple_storage_remastered-fabric-1.19.2-7.2.0.jar` |
| 1.19.2 | Forge | `simple_storage_remastered-forge-1.19.2-7.2.0.jar` |
| 1.20.1 | Fabric | `simple_storage_remastered-fabric-1.20.1-7.2.0.jar` |
| 1.20.1 | Forge (also runs on NeoForge 1.20.1) | `simple_storage_remastered-forge-1.20.1-7.2.0.jar` |
| 1.21.1 | Fabric | `simple_storage_remastered-fabric-1.21.1-7.2.0.jar` |
| 1.21.1 | NeoForge | `simple_storage_remastered-neoforge-1.21.1-7.2.0.jar` |
| 1.21.1 | Forge | `simple_storage_remastered-forge-1.21.1-7.2.0.jar` |
| 1.21.11 | Fabric | `simple_storage_remastered-fabric-1.21.11-7.2.0.jar` |
| 1.21.11 | NeoForge | `simple_storage_remastered-neoforge-1.21.11-7.2.0.jar` |
| 1.21.11 | Forge | `simple_storage_remastered-forge-1.21.11-7.2.0.jar` |
| 26.3 | Fabric | `simple_storage_remastered-fabric-26.3-7.2.0.jar` |
| 26.3 | NeoForge | `simple_storage_remastered-neoforge-26.3-7.2.0.jar` |
| 26.3 | Forge | `simple_storage_remastered-forge-26.3-7.2.0.jar` |
| 26.4 | Fabric | `simple_storage_remastered-fabric-26.4-7.2.0.jar` |
| 26.4 | NeoForge | `simple_storage_remastered-neoforge-26.4-7.2.0.jar` |
| 26.4 | Forge | `simple_storage_remastered-forge-26.4-7.2.0.jar` |

All builds have the same blocks, items and recipes. The differences are in the optional integrations, and Forge has no in-game config screen. The server and the clients must run the same version.

### New in v7.2
- **Dark mode**: a new client option `darkMode` (off by default) gives the mod's screens dark GUIs, without a game restart.
- **v7.2.0** fixes enchanting clicks in the Workshop Terminal on dedicated servers (1.19.2 and 1.20.1), enchanting offers with two players (all versions), and the `classicGui` option (26.4 NeoForge and Forge).

### New in v7.1
- **Fluids in the terminal grid**, next to the items, with a Fluids only button.
- **Pin items** to the top of the grid.
- **Armor slots** in the terminals, and an accessory button with Accessories or Trinkets.
- **v7.1.2** fixes the Inventory Cable on 1.21.11, 26.3 and 26.4. On 1.19.2, 1.20.1 and 1.21.1 it has no changes.

### New in v7.0.0
- **More Minecraft versions**: 1.19.2, 1.21.11, 26.3 and 26.4 are supported, next to 1.21.1 and 1.20.1.
- **Forge for 1.21.1**, next to Fabric and NeoForge.
- **1.20.1 has caught up** with 1.21.1.
- **Fixes** for double chests of other mods and, on 1.21.1 and newer, for cable networks and the Inventory Interface.

See [CHANGELOG.md](CHANGELOG.md) for details.

### New in v6.0.0
- **New mod id** `simple_storage_remastered`. Worlds, configs, Inventory Link channels, Inventory Configurator filters and key bindings from `obscuras_storage` and `toms_storage` are converted automatically (old files kept as `.migrated`). Not converted: datapacks, KubeJS scripts and resource packs using an old namespace, recipe-book and advancement progress, Jade toggles, a `blockedMods` entry `obscuras_storage`, and blocks from Tom's Simple Storage 1.20.1 (`ts.*` ids). Don't install the old and the new jar together. See [CHANGELOG.md](CHANGELOG.md).
- **Workshop Terminal**: a Crafting Terminal with a slot each for an anvil, smithing table, stonecutter, grindstone, enchanting table and ender chest. Every block you put in adds a mode tab.
- **Compressed Bookshelf**: a 2x2 of bookshelves. It counts as 1 bookshelf in the Workshop Terminal's bookshelf slot (up to 15, level 30 like vanilla).
- **Fluid Connector** and a **Fluids tab** in the terminal: see your tanks, fill and empty buckets, and put XP into the network or take it out (liquid XP from the `c:experience` tag, 20 mB per point).
- **Extractor**: pulls matching items from the inventory or machine in front into the storage, like a hopper (under a furnace it takes only the output).
- **Exporter Keep N**: keeps the target stocked with N matching items.
- **Machines are never storage**: furnaces, smokers, blast furnaces, brewing stands and hoppers are no longer part of the network (block tag `simple_storage_remastered:not_storage`, config `notStorageBlocks`). This fixes coal flickering between furnaces fed by Exporters.
- **Open Parties and Claims**: Inventory Link channels can be Private, Party or Public, and claims are checked when you bind a Wireless Terminal.
- **The Basic Inventory Hopper can no longer be crafted.** Placed ones keep working.

### New in v5.1.0
- **Ejector**: takes matching items out of the storage and drops them in front of it, like a dropper. Needs redstone, with a Continuous and a Pulse mode.
- **Disposal**: takes matching items out of the storage and destroys them for good. It starts paused and counts what it destroyed.
- **Exporter**: moves matching items from the storage into the chest, barrel, Shulker Dock or other inventory in front of it.
- The three **filter blocks** plug into a cable, an Inventory Connector, an Inventory Interface or a single inventory, and use a 3x3 ghost filter (the Item Filter, Tag Item Filter, Condition Filter and Polymorphic Item Filter work in a slot too).
- **Highlight Connected Inventories**: a button in every terminal and the key H outline every inventory of a network through walls for 10 seconds.
- **Updating from 4.x:** the mod id changed to `obscuras_storage` in v5.0.0 (it was `toms_storage`). Worlds, configs and key bindings are migrated automatically, but datapacks, scripts and resource packs that still use the old id must be changed. See [CHANGELOG.md](CHANGELOG.md) for the details and known limits, and for everything that came with v5.0.0.
### Performance and reliability
The mod is built to stay cheap on multiplayer servers, in singleplayer worlds and in huge builds with 1000+ containers:
- **Inventory Hopper**: about 93% less idle tick cost
- **Cable Network**: per-network invalidation instead of global, dirty flag gating on rebuilds
- **Slot Scanning**: O(S) iterator-based scanning
- **Filter System**: hash-based O(1) lookups
- **Terminal Sync**: only changed items are sent, immediate first sync, search debounce
- **GUI Rendering**: no per-frame allocations
- **Memory and Thread Safety**: no leaks from world state or stale caches, volatile fields and concurrent maps where needed
- **Zero compiler warnings**
- **Tested**: JUnit tests plus in-world GameTests on a headless server for every loader

### Features
- Storage & Crafting Terminal
- Workshop Terminal (anvil, smithing table, stonecutter, grindstone, enchanting table, ender chest) and Compressed Bookshelf
- Inventory Connector
- Open Crate
- Wireless Terminal
- Inventory Cable and Cable Connector, Inventory Trim, Inventory Proxy and Inventory Interface
- Inventory Configurator with Item, Tag, Polymorphic and Condition Filters
- Inventory Hopper with Pulse and Keep Stock modes (the Basic Inventory Hopper is no longer craftable)
- Ejector, Disposal, Exporter (with Keep N) and Extractor (filter blocks)
- Fluid Connector, fluids in the terminal grid and liquid XP
- Filing Cabinet
- Shulker Dock
- Frame Labels (glow item frames as chest labels)
- Tidy button
- Level Emitter with analog mode, and comparator output on storage blocks
- Inventory Link (works without a beacon), with Private, Party and Public channels
- Machines (furnaces, brewing stands, hoppers and others) are never network storage
- Item Locator and Highlight Connected Inventories
- Builder's Reach (pick-block from storage, Restock)
- Network Doctor for server admins and modpack developers

### Requirements
| Minecraft | Java | Fabric | NeoForge | Forge |
| --- | --- | --- | --- | --- |
| 1.19.2 | 17 | Loader 0.7.4+ | - | 43.5+ |
| 1.20.1 | 17 | Loader 0.7.4+ | - | 47.1+, or NeoForge 1.20.1 (47.1.x) |
| 1.21.1 | 21 | Loader 0.7.4+ | 21.1.x | 52.1.2+ |
| 1.21.11 | 21 | Loader 0.16.9+ | 21.11.x | 61.2.1+ |
| 26.3 | 25 | Loader 0.20.1+ | for 26.3 | 66.1.11+ |
| 26.4 | 25 | Loader 0.20.1+ | for 26.4 (beta) | 67.0.4+ |

Loaders: [Fabric](https://fabricmc.net/use), [NeoForge](https://neoforged.net), [Forge](https://files.minecraftforge.net). Fabric also needs [Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api).

### Optional integrations
None of these is required or bundled.

F = Fabric, N = NeoForge, Fo = Forge, – = not supported.

| Mod | 1.19.2 | 1.20.1 | 1.21.1 | 1.21.11 | 26.3 | 26.4 | What it adds |
|---|---|---|---|---|---|---|---|
| JEI | F, Fo | F, Fo | F, N, Fo | F, N | F, N | F, N | Recipe transfer, search sync |
| REI | F, Fo | F, Fo | F, N | F, N | F, N | – | Recipe transfer, search sync |
| EMI | F, Fo | F, Fo | F, N | – | – | – | Recipe transfer, search sync |
| Jade | F, Fo | F, Fo | F, N | F, N | F, N | F, N | Info on connectors, configurators, hoppers and filter blocks |
| Polymorph | F, Fo | F, Fo | F, N, Fo | – | – | – | Recipe choice in the Crafting Terminal |
| Trinkets | F | F | F | F (Trinkets Updated) | F (Trinkets Updated) | F (Trinkets Updated) | Wireless Terminal in an accessory slot |
| Curios | Fo | Fo | N | N | N | N | Wireless Terminal in an accessory slot |
| Mod Menu | F | F | F | F | F | F | Config screen in the mod list |
| Open Parties and Claims | F, Fo | F, Fo | F, N, Fo | F, N, Fo | F, N, Fo | – | Party channels, claim checks |
| Crafting Tweaks | F, Fo | F, Fo | F, N, Fo | F, N, Fo | F, N | F, N | Rotate, balance and clear in the crafting grid |
| Vivecraft | F, Fo | F, Fo | F, N, Fo | F, N, Fo | F, N, Fo | – | Terminal outline follows the controller |

Polymorph on Fabric 1.20.1: use a current Fabric Loader (tested with 0.20.1). With Loader 0.16.14 and older, Polymorph itself crashes at start, also without this mod.

Forge 1.21.11 and 26.3: Open Parties and Claims 0.34.1 itself crashes at the first world start (it cannot write its own `openpartiesandclaims-server.toml`). Seen on Windows with Forge Config API Port. On 1.21.11 it worked with its config file put in `defaultconfigs` beforehand; this was not tried on 26.3.

NeoForge 26.4: Jade 26.4.1 itself crashes (`NoClassDefFoundError: BossEventProgress`).

Trinkets (Fabric) and Curios (NeoForge, Forge) let you carry a Wireless Terminal in an accessory slot, where those mods are supported. Open Parties and Claims adds Party channels to the Inventory Link and claim checks for Wireless Terminals.

### Repository layout
`main` holds this README, [CHANGELOG.md](CHANGELOG.md), the license, the banner and `.gitignore`, no code. The code lives in one branch per Minecraft version:

- [`mc/1.19.2`](https://github.com/navrelis/Obscuras-Simple-Storage/tree/mc/1.19.2)
- [`mc/1.20.1`](https://github.com/navrelis/Obscuras-Simple-Storage/tree/mc/1.20.1)
- [`mc/1.21.1`](https://github.com/navrelis/Obscuras-Simple-Storage/tree/mc/1.21.1)
- [`mc/1.21.11`](https://github.com/navrelis/Obscuras-Simple-Storage/tree/mc/1.21.11)
- [`mc/26.3`](https://github.com/navrelis/Obscuras-Simple-Storage/tree/mc/26.3)
- [`mc/26.4`](https://github.com/navrelis/Obscuras-Simple-Storage/tree/mc/26.4)

A version branch holds `common/` (mod logic and assets shared by the loaders) and one complete Gradle project per loader (`fabric/`, `neoforge/` or `forge/`), which compiles `common/` in.

### Building
Clone the branch of the Minecraft version you want:

```
git clone -b mc/<version> https://github.com/navrelis/Obscuras-Simple-Storage.git
```

The JDK for the Gradle wrapper depends on the branch:

| Branch | JDK |
| --- | --- |
| `mc/1.19.2` | 21 (the mod targets Java 17) |
| `mc/1.20.1` | 17 or newer |
| `mc/1.21.1`, `mc/1.21.11` | 21 |
| `mc/26.3`, `mc/26.4` | 25 |

The README of the branch explains how to build, test and run it.

### License
MIT, see [LICENSE](LICENSE).

### Credits
- **Navrelis**: development, performance work, new features, bug fixes
