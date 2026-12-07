# Simple Storage Remastered v6.0.1

A small fix release for **all four builds**: terminal tab and button placement, Highlight for tanks, and enchanting with network XP.

| Minecraft | Loader | File |
|---|---|---|
| 1.21.1 | Fabric | `simple_storage_remastered-fabric-mc1.21.1-v6.0.1.jar` |
| 1.21.1 | NeoForge | `simple_storage_remastered-neoforge-mc1.21.1-v6.0.1.jar` |
| 1.20.1 | Fabric | `simple_storage_remastered-fabric-mc1.20.1-v6.0.1.jar` |
| 1.20.1 | Forge, also NeoForge 1.20.1 | `simple_storage_remastered-forge-mc1.20.1-v6.0.1.jar` |

## Fixed

- **Tabs over the scrollbar.** In the Crafting and Workshop Terminal the Items and Fluids tabs no longer cover the scrollbar.
- **XP buttons.** Deposit and Withdraw XP now stay in one column with the other buttons on the left.
- **Bookshelf counter.** In the Workshop's enchanting mode the shelf count is no longer cut off by the offers; hover it for n/15.
- **Highlight** now also outlines fluid-only storages: tanks holding fluids or XP.

## Changed

- **Side tabs can be restyled.** The Items/Fluids tabs are drawn from textures (`widget/side_tab*` sprites on 1.21.1, `gui/side_tab*.png` on 1.20.1), so resource packs can restyle them.
- **Workshop enchanting pays with network XP first.** If XP is stored in the network, an enchantment offer takes that XP first and your own XP only for the rest. An offer can be taken when your level reaches its requirement, or when your XP plus the network's reaches that level; the total must cover the price (going down 1, 2 or 3 levels from the required level). Lapis is unchanged and creative pays nothing.

## Notes

- Same requirements as v6.0.0. Safe to replace the v6.0.0 jar.
- The full list of changes is in `CHANGELOG.md` in the [source repository](https://github.com/navrelis/Obscuras-Simple-Storage).
