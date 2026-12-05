# Simple Storage Remastered v6.0.0 - Patch Notes

## Highlights
* **Renamed, new mod id:** Obscura's Simple Storage is now **Simple Storage Remastered**, a Tom's Simple Storage fork. The mod id is now `simple_storage_remastered` (it was `obscuras_storage` in v5.x and `toms_storage` up to v4.x). Worlds, configs, Inventory Link channels, Inventory Configurator filters and key bindings from either old id are converted automatically. Datapacks, KubeJS scripts and resource packs that use an old namespace must be changed (see "Updating to v6.0.0").
* **Major version: the Basic Inventory Hopper can no longer be crafted.** Its recipe is removed and it is gone from the creative tab and from JEI, REI and EMI. The block itself stays: hoppers already placed in a world keep working, and `/give` and `/setblock` still work. The new Extractor and the Exporter do its jobs.
* **Machines are never network storage.** Furnaces, smokers, blast furnaces, brewing stands and hoppers are no longer connected by the Inventory Connector, so terminals don't take fuel or ingredients out of them and the network doesn't put items into them. Only the Exporter and the Extractor work with machines.
* **Workshop Terminal:** a Crafting Terminal with room for an anvil, smithing table, stonecutter, grindstone, enchanting table and ender chest. Each one you put in adds a mode tab.
* **Fluids and liquid XP:** the new Fluid Connector joins fluid tanks into the network, and terminals get a Fluids tab. XP can be put into and taken out of the network with two buttons.
* **Extractor:** a reverse Exporter that pulls matching items from the block in front into the storage, like a hopper.
* **Exporter Keep N:** a new amount mode that keeps the target stocked with N matching items.
* **Open Parties and Claims (Fabric 1.21.1 and NeoForge 1.21.1):** Inventory Link channels can be Private, Party or Public, and claims are respected when you bind a Wireless Terminal.
* All of this is in all four builds, except the Open Parties and Claims support, which is only in the 1.21.1 builds.

## New
* **Workshop Terminal.** Crafted from a Crafting Terminal, a diamond and two iron ingots. It works like a Crafting Terminal and has a fixed upgrade slot each for an anvil, smithing table, stonecutter, grindstone, enchanting table and ender chest. Put the vanilla block in its slot and a tab for that mode appears; the Crafting tab is always there. The modes work like the vanilla blocks: the anvil with rename field, level cost and the vanilla "Too Expensive!" rule, smithing, stonecutter, and the grindstone (its XP goes to the player). Work items go back to you when you switch modes or close the terminal. Upgrades are saved with the block and drop when it is broken.
* **Enchanting in the Workshop Terminal and Compressed Bookshelf.** The enchanting mode has a bookshelf slot; only the shelves in that slot count, up to 15 (level 30, like vanilla). A 2x2 of bookshelves crafts a **Compressed Bookshelf**, which counts as 1 bookshelf and can also go into that slot.
* **Ender chest mode.** The Workshop Terminal opens your own ender chest (27 slots); shift-click moves items between it and the network.
* **Fluid Connector.** Connects all touching fluid tanks into one, like the Inventory Connector does for inventories (Inventory Trims connect the gaps, Fluid Connectors on the same cables join). Machines can pump fluids and liquid XP into it. Recipe: planks, a comparator, two buckets, a diamond and an ender pearl.
* **Fluids tab.** Terminals on a network with a Fluid Connector get Items and Fluids side tabs. The Fluids tab lists every fluid with its amount (B and mB). Click a fluid with an empty bucket to fill it, or with a full one to empty it into the network.
* **XP deposit and withdraw.** In the Fluids tab, two buttons in the left column move XP between you and the network: click for 1 level, right-click for 10 levels, shift-click for all. Liquid XP is any fluid in the tag `c:experience`, at 20 mB per XP point. The tooltip shows how much XP is stored.
* **Extractor.** Pulls matching items from the block in front into the storage, like a hopper. The back plugs into a cable, connector or inventory; the front faces the inventory or machine to empty, seen from the touching side (under a furnace it takes only the output). It has the Exporter's filter (up to 9 items or filter items, an empty filter moves nothing), Exact and Amount buttons, and a redstone signal stops it. It never inserts into a machine on its own network. Recipe: redstone, a hopper, redstone over planks, an Inventory Cable and planks.
* **Exporter: Keep N.** A new amount mode fills the target up to N matching items (1 to 9999, default 64), at most one stack per operation, then waits.
* **Machines are not storage.** New block tag `#simple_storage_remastered:not_storage` with `minecraft:furnace`, `minecraft:smoker`, `minecraft:blast_furnace`, `minecraft:brewing_stand`, `minecraft:hopper`, and (if installed) the Mob Grindworks Absorption Hopper and the Omni Hopper. New config option `notStorageBlocks` (empty by default) adds more block ids. The Inventory Connector and the Fluid Connector never connect these blocks, and the Network Doctor reports them as "machine, not storage".
* **Open Parties and Claims (Fabric 1.21.1 and NeoForge 1.21.1, optional).** The visibility button of an Inventory Link channel now cycles Private, Party and Public (shift-click goes back). A Party channel can be used by the owner's Open Parties and Claims party. Party is skipped when the server has no Open Parties and Claims. Binding a Wireless or Advanced Wireless Terminal to a terminal in a claim you may not use is refused ("This block is in a claim you may not use"), and so is opening a bound terminal there.

## Fixes
* **Furnace fuel flickering between two Exporters.** Two Exporters feeding two furnaces from the same network could pass the coal from one furnace's fuel slot to the other for ever, because the network counted the furnaces as storage. Machines are no longer storage (see above), and the Exporter, Ejector and Disposal never take from a machine that is a member of their source network, also one reached through an Inventory Cable Connector or Inventory Proxy.

## Changes
* **Basic Inventory Hopper:** no recipe, no creative tab entry, hidden in JEI, REI and EMI. Placed hoppers keep working.
* An Inventory Cable Connector or Inventory Proxy that faces a machine still connects it on purpose, so terminals and players can use that machine.

## Compatibility
* Minecraft, loader and optional mod requirements are the same as v5.1.4. Open Parties and Claims is an optional integration on Fabric 1.21.1 and NeoForge 1.21.1; it is not bundled.
* A new config option, `notStorageBlocks`, is added with an empty default.
* Machines that a v5 network used as storage (for example a furnace next to a chest on an Inventory Connector) drop out of the network after the update. Put an Inventory Cable Connector or an Exporter on them if you want to keep using them.
* Inventory Link channels: a Party channel is saved so that an older version reads it as Private. Public and Private channels load unchanged.
* Basic Inventory Hoppers in the world are kept. Without a recipe you can't craft new ones in survival.

## Updating to v6.0.0 (new mod id)
* **Converted automatically** when the game starts or the world loads, from `obscuras_storage` (v5.x) and from `toms_storage` (v4.x of this fork, and Tom's Simple Storage on 1.21.1): blocks, items and their data in chunks, inventories and block entities, Inventory Configurator filters (also the 1.20.1 filter file `<world>/data/obscuras_storage_block_filters.dat` or `toms_storage_block_filters.dat`), Inventory Link channels (`<world>/data/obscuras_storage_rc.dat` or `toms_storage_rc.dat`), the config files and key bindings. If files of both old ids exist, the newer `obscuras_storage` one wins. Old files are kept, renamed to `.migrated`.
* **New file names:** Fabric `config/simple_storage_remastered.json`; NeoForge 1.21.1 and Forge 1.20.1 `simple_storage_remastered-common.toml` and `simple_storage_remastered-server.toml` (the TOML keys are unchanged). Inventory Link channels are saved in `<world>/data/simple_storage_remastered_rc.dat`.
* **Not converted:** datapacks, KubeJS scripts and resource packs that use the `obscuras_storage` or `toms_storage` namespace (tags such as `obscuras_storage:not_storage`, recipes, loot tables, textures, lang) must use `simple_storage_remastered`. Recipe-book and advancement progress for this mod's recipes and advancements starts over. Jade's on/off toggles for this mod go back to their defaults. A `blockedMods` entry `obscuras_storage` no longer matches this mod's blocks; change it to `simple_storage_remastered` (`blockedBlocks` entries with an old block id keep working). Network Doctor exports already written stay in `<world>/obscuras_storage/doctor`; new ones go to `<world>/simple_storage_remastered/doctor`.
* **Blocks from Tom's Simple Storage for 1.20.1** (ids `toms_storage:ts.*`) are not converted. Empty those blocks before you switch.
* **Don't install the old and the new jar together.** Fabric refuses to start with a duplicate mod error; Forge and NeoForge stop at startup with a package conflict. No world is touched in either case.
* Back up your world before the update, as always.

## Development
* Version bumped to v6.0.0 on all four builds. Jar names are now `simple_storage_remastered-<loader>-mc<version>-v6.0.0.jar`. The Fabric builds declare `provides: obscuras_storage`.
* Open Parties and Claims is a compile-only dependency (0.31.6) on the 1.21.1 builds; nothing of it is in the jars.
* `ShulkerDockContainer.clear()` is renamed `clearDock()`, so the mod can be remapped with Yarn (it clashed with `Clearable.clearContent`).
* New GameTests for not_storage, the furnace flicker, Keep N, the Extractor, fluids and XP, Open Parties and Claims without the mod, and the Workshop Terminal; new JUnit tests for channel visibility and the XP math.

