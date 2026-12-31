## Simple Storage Remastered
*Formerly Obscura's Simple Storage. A fork of Tom's Simple Storage.*  
A vanilla-style, heavily optimized Minecraft storage mod. Connect the chests, barrels and other inventories you already have into one network and reach all of it from a single terminal. No power, no channels, no storage cells.  
Developed and maintained by **Navrelis**. Mod id: `simple_storage_remastered`.

This branch is the Minecraft **1.20.1** version, for Fabric and Forge (the Forge jar also loads on NeoForge 1.20.1).

### New in 7.2.0
* A new "Dark mode" client option (`darkMode`, default off) gives the mod's screens dark GUIs.
* Fixed: enchanting and stonecutter clicks in the Workshop Terminal did nothing on dedicated servers.

### Folder layout
| Path | Content |
| --- | --- |
| `common/` | Code and assets shared by both loaders (not built on its own) |
| `fabric/` | Fabric Gradle build |
| `forge/` | Forge Gradle build |
| `gradle/shared.properties` | Mod id, version and Minecraft version of both builds |
| `build-all.ps1` | Builds both loaders |

### Building
You need **JDK 17** or newer (Java 21 works) for the Gradle wrapper (set `JAVA_HOME` or put it on `PATH`). The first build needs network access to fetch dependencies.

Each loader folder is its own Gradle project. Run these inside it (`gradlew.bat` on Windows, `./gradlew` elsewhere):

| Folder | Build (with JUnit tests) | GameTests |
| --- | --- | --- |
| `fabric` | `gradlew.bat build` | `gradlew.bat runGametest` |
| `forge` | `gradlew.bat build` | `gradlew.bat runGameTestServer`, and `gradlew.bat -PneoForge runGameTestServer` for NeoForge 1.20.1 |

To build both in one go, run this with PowerShell 7 from the repository root:

```
pwsh build-all.ps1
```

The jars are written to `fabric/build/libs/` and `forge/build/libs/` (ignore the `-sources` jar). GameTests are not part of the release jars. `gradlew.bat runClient` starts a dev client.

### License
MIT, see [LICENSE](LICENSE).
