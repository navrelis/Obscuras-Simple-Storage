# Simple Storage Remastered – Tom's Simple Storage Fork

**Connect the chests, barrels and other inventories you already have into one network and reach all of it from a single terminal. No power, no channels, no storage cells.**

[![BisectHosting Game Server](https://media.forgecdn.net/attachments/2340/970/spec_nytheria_promobanner-png.png)](https://www.bisecthosting.com/OBCR)

Simple Storage Remastered is a vanilla-style storage mod and a maintained fork of [Tom's Simple Storage](https://www.curseforge.com/minecraft/mc-mods/toms-storage-fabric) by tom5454 (formerly Obscura's Simple Storage). Your items stay in normal containers; the mod gives you one searchable list, crafting and workstations at the terminal, wireless access, filters, item and fluid transport and a few redstone tools. Worlds from Tom's Simple Storage and from Obscura's Simple Storage are converted automatically when you load them (see the FAQ). Available for Fabric and NeoForge on Minecraft 1.21.1, and for Fabric and Forge on Minecraft 1.20.1.

![A small storage room: a wall of chests and barrels, an Inventory Connector with a Storage Terminal and a Crafting Terminal, a cable run to a second group, a Filing Cabinet and an Open Crate.](https://media.forgecdn.net/attachments/1995/985/hero_storage_room-png.png)
*A small storage room: a wall of chests and barrels, an Inventory Connector with a Storage Terminal and a Crafting Terminal, a cable run to a second group, a Filing Cabinet and an Open Crate.*

---

## Getting started

1. Place a few chests and barrels next to each other.
2. Place an **Inventory Connector** touching them. Every inventory that touches the connector, or touches another connected inventory, joins the network (up to 16 blocks away by default). **Inventory Trim** bridges gaps.
3. Place a **Storage Terminal** on the connector (or on any connected inventory) and right-click it.

![Step 1: a few chests and barrels.](https://media.forgecdn.net/attachments/1995/989/quickstart_1-png.png)
![Step 2: the Inventory Connector joins the chests.](https://media.forgecdn.net/attachments/1995/990/quickstart_2-png.png)
![Step 3: a Storage Terminal on the network.](https://media.forgecdn.net/attachments/1995/991/quickstart_3-png.png)

For inventories further away, run **Inventory Cable** from the connector and attach each inventory with an **Inventory Cable Connector**. All recipes are shown in JEI, REI and EMI.

![Every block and item of the mod.](https://media.forgecdn.net/attachments/1995/987/items_grid-png.png)

---

## Store and find

- **Storage Terminal.** Every item in every connected inventory in one list. Take a stack with a click, put the carried stack back with a click anywhere in the list, hold Space and click outside the list to put your whole main inventory in (the hotbar is kept).
- **Search.** `iron ore` matches both words, `iron | gold` either side, `@create` by mod, `#logs` by tag, `$sharpness` by item data. The search can be synced with JEI, REI or EMI. Right-click the search bar to clear it.
- **Sorting** by amount, name, mod, rarity, registry id, durability or item group, in either direction. Three control schemes: vanilla-like, AE-like and Refined Storage-like.
- **Statistics.** Hover the top-right corner of the terminal for slots used, free slots and unique items.
- **Item Locator.** Hold **Alt** and left-click an item in the terminal: every inventory holding it is outlined through walls for 10 seconds.
- **Highlight Connected Inventories.** A button in every terminal, or the **H** key while looking at a terminal, cable or connector: every inventory of that network is outlined in green for 10 seconds.
- **Tidy button.** One click defragments the network over a few seconds: partial stacks are merged and stray items move to the chest that holds the most of them (or a labelled or filtered chest). Nothing is dropped or voided, and filters and priorities are respected.
- **Frame Labels.** Put a glow item frame with an item on a network chest: that chest takes only that item, and takes it first. A filter item in the frame works as that filter.
- **Filing Cabinet.** Holds up to 512 unstackable items (tools, armor, enchanted books) in one block.
- **Shulker Dock.** Holds one shulker box; the network, hoppers and comparators see its 27 slots. The window shows the box's colour.
- **Open Crate.** Turns the space in front of it into an inventory: items put in drop as item entities, and items lying there can be pulled out.

![The Storage Terminal: the statistics tooltip (top right), the beacon icon and the side buttons.](https://media.forgecdn.net/attachments/1995/980/gui_storage_terminal-png.png)
![Searching "iron": the result list and the Item Locator hint on an item.](https://media.forgecdn.net/attachments/1995/982/gui_terminal_search_locate-png.png)
![Every chest holding iron ingots is outlined, even behind a wall.](https://media.forgecdn.net/attachments/1995/988/locator_scene-png.png)
![The Tidy Storage button with its tooltip.](https://media.forgecdn.net/attachments/1995/983/gui_tidy_hover-png.png)
![A sorting wall: six barrels, four labelled with glow item frames (iron, redstone, wheat, diamond).](https://media.forgecdn.net/attachments/1995/971/frames_plain-png.png)
![The dock shows the colour of the docked box: all 16 dyes.](https://media.forgecdn.net/attachments/1995/959/dock_colours-png.png)

---

## Craft and work

- **Crafting Terminal.** A Storage Terminal with a 3x3 crafting grid and the recipe book. Missing ingredients are taken from storage. Recipe transfer works from JEI, REI and EMI.
- **Workshop Terminal.** A Crafting Terminal with a fixed slot each for an **anvil, smithing table, stonecutter, grindstone, enchanting table and ender chest**. Every block you put in adds a mode tab; the Crafting tab is always there. The modes follow the vanilla rules:
  - **Anvil:** rename field, level cost and the vanilla "Too Expensive!" limit.
  - **Smithing table** and **stonecutter.**
  - **Grindstone:** the XP goes to you.
  - **Enchanting table:** has its own bookshelf slot. Only the shelves in that slot count, up to 15 (level 30, like vanilla).
  - **Ender chest:** opens your own ender chest; shift-click moves items between it and the network.
- **Compressed Bookshelf.** Crafted from four bookshelves. It counts as one bookshelf in the Workshop Terminal's bookshelf slot.

![The Crafting Terminal screen with the recipe book button and the side buttons, including the Tidy broom at the bottom.](https://media.forgecdn.net/attachments/1995/974/gui_crafting_terminal-png.png)

---

## Move items

Four wooden filter blocks work on a whole network (plugged into an Inventory Cable, Inventory Connector or Inventory Interface) or on a single inventory. Each has a 3x3 ghost filter: drag items in from JEI, REI or EMI, or put an Item, Tag, Polymorphic or Condition Filter in a slot. An empty filter does nothing.

| Block | What it does | Redstone |
|---|---|---|
| **Exporter** | Moves matching items from storage into the chest, barrel, Shulker Dock or machine in front of it. **Keep N** fills the target up to N items (1 to 9999, default 64), then waits. | A signal stops it |
| **Extractor** | Pulls matching items from the inventory or machine in front into storage, like a hopper. It uses the side it touches: under a furnace it takes only the output. | A signal stops it |
| **Ejector** | Drops matching items in front of it, like a dropper. Continuous or one batch per redstone pulse. | Works only while powered |
| **Disposal** | Destroys matching items for good. Starts paused and counts what it destroyed. | A signal stops it |

![The Ejector screen: the 3x3 ghost filter, and the Exact, Mode and Amount buttons on the left.](https://media.forgecdn.net/attachments/2029/259/gui_ejector-png.png)
![The Disposal screen: warning, status, total and the three most destroyed items. The numbers are an example. Buttons on the left: Exact, Pause / Start, Reset.](https://media.forgecdn.net/attachments/2029/260/gui_disposal-png.png)
![The Exporter screen: the 3x3 ghost filter, and the Exact and Amount buttons on the left.](https://media.forgecdn.net/attachments/2029/261/gui_exporter-png.png)

**Filters and the Inventory Configurator.** Right-click any inventory (this mod's, vanilla or modded) with the **Inventory Configurator** to set a filter, a priority, the side the network uses, Skip, and Keep last item. Left-click an Inventory Connector to see which blocks are connected.

- **Item Filter:** a list of items, as allow or deny list, with or without matching item data.
- **Tag Item Filter:** a list of item tags.
- **Polymorphic Item Filter:** only accepts items already in that inventory.
- **Condition Filter:** nine traits (damaged, enchanted, renamed, stackable, food, fuel, smeltable, block, has contents), each Ignore, Required or Excluded.

![The Inventory Configurator screen.](https://media.forgecdn.net/attachments/1995/973/gui_configurator-png.png)
![Left-click on a connector: the connected blocks are outlined and a one-line network summary appears in chat.](https://media.forgecdn.net/attachments/1995/958/configurator_outlines-png.png)
![The Condition Filter: green = Required, red = Excluded, with a tooltip for the Block trait.](https://media.forgecdn.net/attachments/1995/972/gui_condition_filter-png.png)

**Other blocks.**
- **Inventory Interface:** lets hoppers, pipes and other mods insert into and extract from the whole network.
- **Inventory Proxy:** extends the face of the block it points at, so you can reach an inventory from another side.
- **Level Emitter:** a redstone signal when the stored amount of an item is above or below a number, as On/Off or as an analog signal (0 to 15).
- **Comparator output:** comparators read the fill level of the Inventory Connector (the whole network), Inventory Interface, Filing Cabinet, Open Crate and Shulker Dock.
- **Paint Kit:** copy the look of a full block onto the Framed Inventory Cable, the framed cable connector, Inventory Trim or Inventory Proxy.

![The Level Emitter screen in On/Off mode.](https://media.forgecdn.net/attachments/1995/979/gui_level_emitter_onoff-png.png)
![Comparators reading a Filing Cabinet, a Shulker Dock and an Inventory Connector, each powering a lamp.](https://media.forgecdn.net/attachments/1995/957/comparator_scene-png.png)

**Machines are never storage.** Furnaces, smokers, blast furnaces, brewing stands and hoppers are not connected by the Inventory Connector, so terminals don't take fuel or ingredients out of them. Feed and empty them with the Exporter and the Extractor. Modpacks can add more blocks with the block tag `simple_storage_remastered:not_storage` or the config option `notStorageBlocks`.

---

## Fluids and XP

- **Fluid Connector.** Joins all touching fluid tanks into one, like the Inventory Connector does for inventories. Machines can pump fluids and liquid XP into it.
- **Fluids tab.** Terminals on a network with a Fluid Connector get an Items and a Fluids tab. Click a fluid with an empty bucket to fill it, or with a full bucket to empty it into the network.
- **XP deposit and withdraw.** Two buttons in the Fluids tab: click for 1 level, right-click for 10, shift-click for all. Liquid XP is any fluid in the tag `c:experience`, at 20 mB per XP point.

---

## Wireless and linking

- **Wireless Terminal.** Opens a terminal up to 32 blocks away. Sneak + right-click a terminal to bind it.
- **Advanced Wireless Terminal.** Opens its bound terminal from up to 128 blocks away, with a key (default **B**). Made in a smithing table with a netherite upgrade. Fits a Trinkets or Curios slot.
- **Beacons.** A beacon near the terminal extends the Advanced Wireless Terminal: level 1 or higher for the whole dimension, level 3 or higher for every dimension.
- **Builder's Reach.** Middle-click a block you don't carry and a stack of it comes out of your storage. **Restock** keeps the block stack in your hand topped up (Advanced Wireless Terminal, key unbound by default).
- **Inventory Link.** Connects two networks through a named channel, with no cables in between: up to 4096 blocks in the same dimension without beacons, or any distance and across dimensions with beacons on both ends.

![Wireless ranges and the beacon rules.](https://media.forgecdn.net/attachments/1996/21/wireless_beacon_ranges-png.png)
![The Inventory Link screen: channel name, create / delete / public toggles and the channel list with owner tooltip.](https://media.forgecdn.net/attachments/1995/975/gui_inventory_link-png.png)

---

## Multiplayer

- The server's settings (ranges, beacon levels, feature switches) are sent to players when they join. Server owners can switch off Builder's Reach, Restock, the Item Locator, Frame Labels, Tidy (or limit it to operators) and the Inventory Link in the config.
- **Open Parties and Claims (1.21.1).** Inventory Link channels can be Private, Party or Public; a Party channel is shared with the owner's party. Binding or opening a Wireless Terminal for a terminal in a claim you may not use is refused.
- **Network Doctor** for server admins and modpack developers: `/simple_storage_remastered doctor` shows which storage networks cost server time and why a block does or does not join a network, and can export the data as JSON and CSV.

![The Network Doctor's top list.](https://media.forgecdn.net/attachments/1995/966/doctor_top-png.png)

---

## Performance

The mod is built to stay cheap on servers and in large builds:

- Terminals only send the items that changed; an open terminal on an unchanged network does almost no work.
- Connectors rescan when something changes, not on a timer, and a redstone toggle next to a cable no longer invalidates every cable network in the dimension.
- Filters are looked up by position, and filter blocks stay idle until the storage, the target or the filter changes.
- Unit tests and in-world GameTests run on a headless server for every loader before a release.

---

## Compatibility

| Mod | Fabric 1.21.1 | NeoForge 1.21.1 | Fabric 1.20.1 | Forge 1.20.1 | What it adds |
|---|---|---|---|---|---|
| JEI, REI, EMI | yes | yes | yes | yes | Recipe transfer into the Crafting Terminal, search sync |
| Jade | yes | yes | – | – | Info on connectors, configurators, hoppers and filter blocks |
| Polymorph | yes | yes | – | – | Recipe choice in the Crafting Terminal |
| Trinkets | yes | – | yes | – | Wireless Terminal in an accessory slot |
| Curios | – | yes | – | yes | Wireless Terminal in an accessory slot |
| Mod Menu | yes | – | yes | – | Config screen in the mod list |
| Open Parties and Claims | yes | yes | – | – | Party channels, claim checks |

None of these is required or bundled. Any inventory from another mod can join a network. On Fabric with Sodium, painted blocks render without Indium.

---

## Supported versions

| Minecraft | Loader | Also needs |
|---|---|---|
| 1.21.1 | Fabric | Fabric API |
| 1.21.1 | NeoForge | – |
| 1.20.1 | Fabric | Fabric API |
| 1.20.1 | Forge (the same file runs on NeoForge 1.20.1) | – |

All four builds have the same features, except the Open Parties and Claims support (1.21.1 only). The mod is needed on the server and on every client, in the same version. What changed in each version is in the file changelogs.

---

## FAQ

**Can I switch from Tom's Simple Storage or Obscura's Simple Storage?**
Yes. Back up your world, remove the old jar, add this one and load the world. The mod id is now `simple_storage_remastered`; blocks, items, Inventory Configurator filters, Inventory Link channels, config files and key bindings from `obscuras_storage` and `toms_storage` are converted automatically, and the old files are kept as `.migrated`. Don't install the old and the new jar together: the game won't start.

Not converted: datapacks, KubeJS scripts and resource packs that use the old namespace (they need `simple_storage_remastered`), recipe-book and advancement progress for this mod, Jade's toggles for this mod, and a `blockedMods` config entry `obscuras_storage`. Blocks placed with Tom's Simple Storage for 1.20.1 (`ts.*` ids) don't carry over either; empty them before you switch.

**Why can't I craft the Basic Inventory Hopper any more?**
The Extractor and the Exporter do its jobs with a filter screen and Keep N. Basic Inventory Hoppers already placed in a world keep working.

**My furnace (or brewing stand, or hopper) left the network.**
Machines are never storage, so the network doesn't take fuel or ingredients out of them. Use an Exporter to feed a machine and an Extractor to empty it. An Inventory Cable Connector or Inventory Proxy facing a machine still connects it on purpose.

**How is it different from Applied Energistics 2 or Refined Storage?**
No power, no channels, no storage cells and no autocrafting. Your items stay in ordinary containers. If you remove the mod, they are still there (except items in a Filing Cabinet and filters in the Inventory Configurator).

**Can I use it in my modpack?**
Yes, it is MIT licensed.

**Where do I report bugs or ask for help?**
[Join my Discord](https://discord.com/invite/eHCdUJkUQg). Please include your Minecraft version, loader and the file name you use.

---

## Credits & License

Simple Storage Remastered is developed and maintained by **Navrelis** and licensed under the **MIT License**.

All credit for the original concept and foundation goes to **tom5454**, the author of [Tom's Simple Storage](https://www.curseforge.com/minecraft/mc-mods/toms-storage-fabric).

**Textures:** a special thank you to **[Luna](https://www.curseforge.com/members/luna)** for giving me explicit permission to use her vanilla-style textures in this fork. Please check out and support her original work: [Re-Imagine-Tom-Simple-Storage](https://www.curseforge.com/minecraft/texture-packs/re-imagine-tom-simple-storage)

![Proof of permission](https://media.forgecdn.net/attachments/description/1475987/description_5a4c16ec-de88-4108-8f79-f3c38a7528e0.png)

**Links**
- Source code: [github.com/navrelis/Obscuras-Simple-Storage](https://github.com/navrelis/Obscuras-Simple-Storage)
- Bug reports and help: [Join my Discord](https://discord.com/invite/eHCdUJkUQg)
