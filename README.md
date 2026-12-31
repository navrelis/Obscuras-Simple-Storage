## Simple Storage Remastered
*Formerly Obscura's Simple Storage. A fork of Tom's Simple Storage.*  
A vanilla-style, heavily optimized Minecraft storage mod. Connect the chests, barrels and other inventories you already have into one network and reach all of it from a single terminal. No power, no channels, no storage cells.  
Developed and maintained by **Navrelis**. Mod id: `simple_storage_remastered`.

This branch is the Minecraft **26.4** version, for Fabric, NeoForge and Forge.

### New in 7.2.0
* A new "Dark mode" client option (`darkMode`, default off) gives the mod's screens dark GUIs.
* Enchanting clicks doing nothing on servers is fixed in the 1.19.2 and 1.20.1 builds; this version was not affected.
* Fixed: the `classicGui` option had no effect on NeoForge and Forge.

### Folder layout
| Path | Content |
| --- | --- |
| `common/` | Code and assets shared by all loaders (not built on its own) |
| `fabric/` | Fabric Gradle build |
| `neoforge/` | NeoForge Gradle build |
| `forge/` | Forge Gradle build |
| `gradle/shared.properties` | Mod id, version and Minecraft version of all builds |
| `build-all.ps1` | Builds all three loaders |

### Building
You need **JDK 25** for the Gradle wrapper (set `JAVA_HOME` or put it on `PATH`). The first build needs network access to fetch dependencies. If `JAVA_HOME` is older, `build-all.ps1` uses a JDK 25 that Gradle has already downloaded (`~/.gradle/jdks`).

Each loader folder is its own Gradle project. Run these inside it (`gradlew.bat` on Windows, `./gradlew` elsewhere):

| Folder | Build (with JUnit tests) | GameTests |
| --- | --- | --- |
| `fabric` | `gradlew.bat build` | `gradlew.bat runGametest` |
| `neoforge` | `gradlew.bat build` | `gradlew.bat runGameTestServer` |
| `forge` | `gradlew.bat build` | `gradlew.bat runGametestGameTestServer` |

To build all three in one go, run this with PowerShell 7 from the repository root:

```
pwsh build-all.ps1
```

The jars are written to `fabric/build/libs/`, `neoforge/build/libs/` and `forge/build/libs/` (ignore the `-sources` jar). GameTests are not part of the release jars. `gradlew.bat runClient` starts a dev client.

### License
MIT, see [LICENSE](LICENSE).
