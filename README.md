# Cosmic Dungeon

Build a party in the Village, choose a class and enter a dungeon together. Developers can build encounters in a development world, save the layout and send parties into separate copies.

**[Read the 1.9.0 update notes](docs/releases/1.9.0.md)** · [Download the release](https://github.com/goui12/cosmic_dungeon/releases/tag/v1.9.0) · [Old Update Notes](docs/releases/old-update-notes/README.md)

The [1.9.4 Beta 1 installation guide](docs/releases/1.9.4-beta.1.md) covers the optional Cosmic Console and CosmicVideos clients. For this beta, install only Cosmic Dungeon and Cosmic Dungeon Minimap on the server.

## Install

Use **Minecraft 1.21.10**, **NeoForge 21.10.64** and **Java 21**. Close the game or stop the server before replacing its JARs. Keep only one copy of each mod in `mods`.

| Release file | Client | Dedicated server |
| --- | --- | --- |
| `cosmicdungeon-1.9.0.jar` | Required | Required |
| `CosmicDungeonMinimap-1.9.0.jar` | Required | Required |
| `cosmicdungeon-1.9.0-loading-screen.jar` | Optional [custom startup screen](docs/client/Menu_Branding_Assets.md) | Leave out |

Back up the world, player data and spawner presets together before upgrading. [Read the upgrade notes](docs/README.md#before-opening-an-older-world) for saved items and changes to mob counts. The optional CosmicVideos add-on ships separately.

## Find your way

- **Players** can start with the [player guide](docs/PLAYER_GUIDE.md). Press **H** in game to open Help.
- **Dungeon builders** can look up [commands](docs/commands/In_Game_Commands.md), [regions](docs/regions/Region_Protection_Guide.md) and [spawners](docs/Spawner_Commands_Features.md).
- **Server operators** can review [dungeon saves and resets](docs/DungeonLifecycle/Dungeon_Lifecycle_System.md) and [release and installation procedures](docs/CURSEFORGE_RELEASES.md).

[Browse all offline guides](docs/README.md) · [Known limitations](docs/Known_Bugs.md) · [Release history](CHANGELOG.md)

[Current batch list and open playtests](docs/ai/D1_REMAINING.md) · [Completed batches](docs/ai/D1_BATCH_HISTORY.md)

## Build from source

Run `./gradlew build` on Linux or macOS, or `.\gradlew.bat build` in Windows PowerShell. The core and loading helper are built under `build/libs`. The minimap is under `cosmicminimap/build/libs` and Cosmic Console is under `cosmicconsole/build/libs`. The [video packaging step](docs/CURSEFORGE_RELEASES.md#cosmicvideos-distribution) uses an external master. Select the files matching `mod_version` in [gradle.properties](gradle.properties). The repository also contains a historical JAR.

See the [architecture index](docs/ai/ARCHITECTURE_INDEX.md) for source locations and tests. This project uses Mojang's [official mappings](https://github.com/NeoForged/NeoForm/blob/main/Mojang.md) and [NeoForge](https://docs.neoforged.net/).
