# Simple Storage Remastered v6.0.0

**Renamed, new mod id:** Obscura's Simple Storage is now **Simple Storage Remastered**, a Tom's Simple Storage fork. The mod id is now `simple_storage_remastered`. Worlds, configs, Inventory Link channels, filters and key bindings from `obscuras_storage` (v5.x) and `toms_storage` (v4.x) are converted automatically. Datapacks, KubeJS scripts and resource packs using an old namespace must be changed (see "Updating from 5.1.x").

A feature release for **all four builds**: the Workshop Terminal, fluids and liquid XP, the Extractor, Exporter Keep N, and machines that are no longer network storage. Open Parties and Claims support is only in the 1.21.1 builds. It is a major version because the **Basic Inventory Hopper can no longer be crafted** (placed ones keep working).

| Minecraft | Loader | File |
|---|---|---|
| 1.21.1 | Fabric | `simple_storage_remastered-fabric-mc1.21.1-v6.0.0.jar` |
| 1.21.1 | NeoForge | `simple_storage_remastered-neoforge-mc1.21.1-v6.0.0.jar` |
| 1.20.1 | Fabric | `simple_storage_remastered-fabric-mc1.20.1-v6.0.0.jar` |
| 1.20.1 | Forge, also NeoForge 1.20.1 | `simple_storage_remastered-forge-mc1.20.1-v6.0.0.jar` |

## New

- **Workshop Terminal.** A Crafting Terminal (crafted from one, a diamond and two iron ingots) with a fixed slot each for an anvil, smithing table, stonecutter, grindstone, enchanting table and ender chest. Every block you put in adds a mode tab; Crafting is always there. The modes follow the vanilla rules (anvil cost and "Too Expensive!", grindstone XP to you). The ender chest mode opens your own ender chest; shift-click moves items between it and the network.
- **Compressed Bookshelf.** A 2x2 of bookshelves. The enchanting mode has a bookshelf slot that counts up to 15 shelves (level 30, like vanilla); a Compressed Bookshelf counts as 1.
- **Fluid Connector.** Connects all touching fluid tanks into one, like the Inventory Connector does for inventories. Machines can pump fluids and liquid XP into it.
- **Fluids tab.** Terminals on a network with a Fluid Connector get Items and Fluids tabs. Click a fluid with an empty bucket to fill it, with a full one to empty it.
- **XP deposit and withdraw.** Two buttons in the Fluids tab: click for 1 level, right-click for 10, shift-click for all. Liquid XP is any fluid in `c:experience`, 20 mB per XP point.
- **Extractor.** Pulls matching items from the block in front into the storage, like a hopper. It uses the side it touches: under a furnace it takes only the output. Filter, Exact and Amount like the Exporter; a redstone signal stops it.
- **Exporter: Keep N.** Fills the target up to N matching items (1 to 9999, default 64), then waits.
- **Open Parties and Claims (Fabric 1.21.1, NeoForge 1.21.1, optional).** Inventory Link channels can be Private, Party or Public. Binding or opening a Wireless Terminal for a terminal in a claim you may not use is refused.

## Changed

- **Machines are never network storage.** Furnaces, smokers, blast furnaces, brewing stands and hoppers (and, if installed, the Mob Grindworks Absorption Hopper and the Omni Hopper) are no longer connected by the Inventory Connector. Block tag `simple_storage_remastered:not_storage`, config option `notStorageBlocks` for more. Only the Exporter and the Extractor work with machines; an Inventory Cable Connector or Inventory Proxy facing a machine still connects it on purpose.
- **Basic Inventory Hopper:** no recipe, not in the creative tab, hidden in JEI, REI and EMI. The block stays, so placed hoppers keep working.

## Fixed

- **Coal flickering between furnaces.** Two Exporters feeding two furnaces from the same network passed the coal back and forth between the fuel slots. Fixed by the change above; the Exporter, Ejector and Disposal also never take from a machine in their source network.

## Updating from 5.1.x

- Make a backup first, then replace the jar. **Remove the old jar:** with both installed the game does not start (Fabric reports a duplicate mod, Forge and NeoForge a package conflict).
- Converted automatically from `obscuras_storage` and `toms_storage`: blocks, items, Inventory Configurator filters, Inventory Link channels, config files and key bindings. Old files are kept as `.migrated`. New config names: `config/simple_storage_remastered.json` (Fabric), `simple_storage_remastered-common.toml` and `-server.toml` (NeoForge, Forge).
- Not converted: datapacks, KubeJS scripts and resource packs using `obscuras_storage` or `toms_storage` ids (for example the tag `obscuras_storage:not_storage`), recipe-book and advancement progress for this mod, Jade's toggles for this mod, and a `blockedMods` entry `obscuras_storage` (change it to `simple_storage_remastered`).
- Blocks placed with Tom's Simple Storage for 1.20.1 (`ts.*` ids) are not converted.
- Machines that your network used as storage (a furnace next to a connected chest) drop out of the network. Use an Exporter, an Extractor or an Inventory Cable Connector for them.
- You can't craft new Basic Inventory Hoppers. Use the Extractor or the Exporter instead.

## Notes

- Same requirements as v5.1.4. Open Parties and Claims is optional and not bundled.
- The full list of changes is in `CHANGELOG.md` in the [source repository](https://github.com/navrelis/Obscuras-Simple-Storage).
