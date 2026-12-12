# Cosmic Dungeon Architecture Index

Use this index to locate code for the [current release](../releases/1.9.0.md). For instructions, start in the [offline guides](../README.md). Tests listed below are examples. Consult each reader or codec before changing saved data.

## Project Baseline

| Item | Source-confirmed value |
| --- | --- |
| Minecraft / NeoForge / Java | 1.21.10 / 21.10.64 / Java 21 |
| Mod ID / current version | `cosmicdungeon` / [1.9.0](../../gradle.properties) |
| Main source | `src/main/java/net/goui/cosmicdungeon` |
| Runtime resources | `src/main/resources` |
| Client/server generated resources | `src/generated/resources_client` / `src/generated/resources_server` |
| Build / GameTests | Use `./gradlew build` locally. The [Integration Gate](../../.github/workflows/build.yml) runs clean builds and `runGameTestServer` for full checks. Preserve the tracked historical JAR locally. |
| Server and client datagen | `./gradlew runServerData` followed by `./gradlew runClientData` |

## Modules and distribution

| Source | Contents | Where it runs |
| --- | --- | --- |
| [Core](../../src/main/java/net/goui/cosmicdungeon) | Common gameplay, client screens, server checks and saved data | Client and server |
| [Minimap](../../cosmicminimap/src/main) | Discovery, notes, party positions and rendering | Client and server with the matching core |
| [Early loading](../../src/earlyLoading) | Startup provider and theme | Optional client helper |
| [Videos](../../cosmicvideos/src/main) | Intro playback | Separate optional client add-on |

## Core Entry Points

| Entry | Exact path | Responsibility |
| --- | --- | --- |
| Mod bootstrap | `src/main/java/net/goui/cosmicdungeon/CosmicDungeonMod.java` | Mod lifecycle, NeoForge event subscriptions, command registration, all central registrations, network registration, reload listener, client bootstrap gate. |
| Client bootstrap | `src/main/java/net/goui/cosmicdungeon/client/CosmicDungeonClient.java` | Client renderers, models, overlays, keybinds, particles, menu screens, and config-screen integration. |
| Command registration | `src/main/java/net/goui/cosmicdungeon/CosmicDungeonMod.java` | Calls each command class from `onRegisterCommands`. |
| Network bootstrap | `src/main/java/net/goui/cosmicdungeon/network/ModNetwork.java` | Registers payload handlers through NeoForge’s payload registrar. |
| Client network dispatch | `src/main/java/net/goui/cosmicdungeon/client/ModNetworkClient.java` and `src/main/java/net/goui/cosmicdungeon/network/ClientNetworkDispatch.java` | Client payload endpoint/dispatch support. |
| Menus/screens | `src/main/java/net/goui/cosmicdungeon/menu/ModMenus.java` and `src/main/java/net/goui/cosmicdungeon/client/CosmicDungeonClient.java` | Deferred menu registration and client screen binding. |
| Datagen bootstrap | `src/main/java/net/goui/cosmicdungeon/datagen/DataGenerators.java` | Datagen providers. |

## Exclusive Integration Hotspots

| Hotspot | Paths / subsystem | Why high risk | Tests / validation | Related documentation |
| --- | --- | --- | --- | --- |
| Registries | `block/ModBlocks.java`, `block/entity/ModBlockEntities.java`, `entity/ModEntities.java`, `item/ModItems.java`, `menu/ModMenus.java`, `particle/ModParticleTypes.java`, `sound/ModSounds.java`, `component/ModDataComponents.java`, `item/ModCreativeModeTabs.java`, `effect/ModMobEffects.java` | Registry IDs and central initialization are compatibility surfaces. | `./gradlew clean build`; datagen when applicable. | `docs/README.md` |
| Mod entry | `CosmicDungeonMod.java` | Central lifecycle, event, and registration coordination. | Build; `runGameTestServer`. | `docs/README.md` |
| Network | `network/ModNetwork.java`, `client/ModNetworkClient.java`, `network/payload`, `network/handler` | Codec, direction, and server validation must agree. | `TradeFinalizationGameTests.java`; manual multiplayer QA. | `docs/Trading/Trading_Guide.md` |
| Menus/help | `menu/ModMenus.java`, `client/screen/HelpMenuContent.java` | Menu IDs and navigation content are centralized. | Build; manual GUI QA. | `docs/Help_Menu.md` |
| Persistence/migration | `block/entity/CosmicSpawnerBlockEntity.java`, `block/entity/CosmicSpawnerPreset.java`, all `*Data.java` SavedData classes | Live-world and serialized compatibility. | `SpawnerMigrationGameTests` and `RetiredStackGameTests`. | `docs/Spawners/Spawner_Systems.md`, `docs/DungeonLifecycle/Dungeon_Lifecycle_System.md` |
| Transactions | `economy/CurrencyService.java`, `vendor/VendorService.java`, `trade/TradeFinalizationService.java`, `playerclass/dragoon/repair` | Currency/inventory transfers require server-side atomicity. | `TradeFinalizationGameTests.java`. | `docs/Economy/Economy_and_Currency.md`, `docs/Trading/Trading_Guide.md`, `docs/Classes/Dragoon_Repair_System.md` |
| Dungeon/reset | `dungeon/DungeonLifecycleService.java`, `dungeon/DungeonWorldSnapshotService.java`, `dungeon/PendingDungeonRecoveryData.java` | World restoration and recovery affect player/world state. | `DungeonInstanceGameTests` and `DungeonSnapshotFilesTest`. | `docs/DungeonLifecycle/Dungeon_Lifecycle_System.md` |
| Travel/access/class | `rift`, `potion/CompanionshipTeleportService.java`, `auth/AccessPolicy.java`, `playerclass` | Authorization and safe destination handling are gameplay/security boundaries. | Build; manual dedicated-server QA. | `docs/Rifts/Rift_System_Guide.md`, `docs/Classes/Class_Restrictions_and_Inventory.md` |
| Release assembly | `docs/releases/<version>.md` and `docs/releases/fragments/` | The publisher reads the exact version from the tag. | Review notes, package metadata and links. | [Workflow](../CURSEFORGE_RELEASES.md) · [Old Update Notes](../releases/old-update-notes/README.md) |

The planner may add verified paths after reviewing this index; it must declare ownership before editing any hotspot.

## Subsystem Map

### Access Policy
- **Purpose/packages:** rank and permission enforcement in `auth`; key classes `AccessPolicy`, `Authority`, `RankStore`, and `RankEnforcementEvents`.
- **Initialization/client/network/persistence:** referenced by server handlers and commands; review `PasswordStore` and `RankStore` before changing either format.
- **Tests/docs/dependencies/hotspots:** `DeveloperViewGameTests` and `RegionRulesTest`, [region guide](../regions/Region_Protection_Guide.md); depends on commands, rifts, vendors, and network; hotspot is travel/access enforcement.

### Classes and class-attuned equipment
- **Purpose/packages:** class identity, restrictions, extra inventory, and class items in `playerclass/api`, `playerclass/dragoon`, `playerclass/metalmancer`, `playerclass/ore`, `playerclass/pyroclast`, and `playerclass/theurgist`.
- **Key/init:** `ClassData`, `ClassNbtUtil`, `DungeoneerClassService`, `ClassItemRestrictionEvents`, `ClassNet`; client screens/overlays include `ExtraInventoryScreen` and `HotbarOverlay`.
- **Persistence/network/tests/docs:** player persistent NBT root `cosmicdungeon` with `class_id` and `extra`; `ClassPayloads`/`ClassNet`; `ClassItemOwnershipTest` and `ClassSkillPayloadsTest`, [class guide](../Classes/Help_Menu_Classes.md); hotspot is class enforcement and serialized player data.

### Achievements and advancements
- **Purpose/packages:** achievement counters and advancement grants in `achievement` and `advancement`.
- **Key/init:** `CosmicAdvancementUtil`, `AchievementCounterData`, `BindingIdolAchievements`; event registrations are inspected through the mod/event infrastructure.
- **Persistence/network/tests/docs:** `AchievementCounterData` and plant-flag data are persisted candidates; see `D1RoomAchievementChecks`; `docs/Achievements/Achievements_and_Advancements.md`; hotspot is persistence when formats change.

### Currency, vendors, and player trading
- **Purpose/packages:** currency in `economy`; vendor profiles/purchases in `vendor`; player trade session/finalization in `trade`.
- **Key/init:** `CurrencyService`, `VendorProfileManager`, `VendorService`, `TradeFinalizationService`, `TradeEvents`; vendor reload listener is registered by `CosmicDungeonMod`.
- **Client/network/persistence/tests/docs:** `VendorScreen`, `TradeScreen`; `VendorPayloads`, `TradePayloads`; SavedData classes `PlayerCurrencyData`, `VendorPurchaseLimitData`, `TradeSessionData`; `TradeFinalizationGameTests.java`; docs `docs/Economy/Economy_and_Currency.md`, `docs/Vendor.md`, `docs/Trading/Trading_Guide.md`; transaction and network hotspots.

### Dragoon Repair Affinity
- **Purpose/packages:** repair UI and transaction logic under `playerclass/dragoon/repair`.
- **Client/network/persistence/tests/docs:** `client/screen/DragoonRepairScreen.java`, `network/DragoonRepairPayloads.java`; see `DragoonAnvilGameTests` for personal anvil coverage; docs `docs/Classes/Dragoon_Repair_Affinity.md` and `docs/Classes/Dragoon_Repair_System.md`; transaction hotspot.

### Cosmic Mob Spawners
- **Purpose/packages:** block/entity, presets, spawn defaults, rendering, and commands in `block/custom`, `block/entity`, `client`, and `command`.
- **Key/init:** `CosmicMobSpawnerBlock`, `CosmicSpawnerBlockEntity`, `CosmicSpawnerPreset`, `ModBlocks`, `ModBlockEntities`; client renderer is registered in `CosmicDungeonClient`.
- See [save compatibility](#persistence-and-compatibility-matrix), [spawner commands](../Spawner_Commands_Features.md) and [spawner behavior](../Spawners/Spawner_Systems.md). `SpawnerMigrationGameTests` covers legacy reads. `SpawnerOwnerGameTests` covers copied tags and per-block edits.

### Dungeon lifecycle, snapshots, doors, rifts, factions, and progression
- **Purpose/packages:** `dungeon` manages run lifecycle, snapshots and recovery; `door` manages locks and passage; `rift` manages destinations; `faction` and `progression` store player state.
- **Key/init:** `DungeonLifecycleService`, `DungeonWorldSnapshotService`, `DoorLockHandler`, `RiftRegistryData`, `SafeTeleportUtil`, `FactionService`, `ProgressionService`.
- **Persistence/tests/docs:** SavedData classes are catalogued below; see `DungeonSnapshotFilesTest` and `RiftDestinationGameTests`; docs in `docs/DungeonLifecycle`, `docs/Doors`, `docs/Rifts`, `docs/Progression`, and `docs/Factions`; reset, migration, and travel hotspots.

### Help menu, settings, networking, and datagen
- **Purpose/packages:** UI under `client/screen` and `client/screen/settings`; payloads in `network`; datagen under `datagen`.
- **Key/init:** `HelpMenuContent`, `HelpMenuScreen`, `CosmicDungeonOptionsIntegration`, `ModNetwork`, and `DataGenerators`.
- **Tests/docs/dependencies:** see `D1HelpNavigationChecks`, `ClassGuideNavigationTest` and `ClassResourcePayloadsTest`; `docs/Help_Menu.md`; Help content, network registration, and generated-resource hotspots.

## Persistence and Compatibility Matrix

| System | Storage / identifier | Version / older support | Migration location | Risk / tests |
| --- | --- | --- | --- | --- |
| Cosmic spawner block entity | Block-entity NBT `CosmicSpawnerDataVersion` | 154, with older records handled on read | `CosmicSpawnerBlockEntity.java` load path | Check existing data on a disposable world copy. |
| Spawner preset | NBT `presetVersion` | 6, with preset file format 4 | `CosmicSpawnerPreset.java` | Check existing data on a disposable world copy. |
| Spawner intrinsic drops | NBT `version`, `rules` | 3, including legacy drop rules | `CosmicSpawnerEntityIntrinsicDropData.java` | Check existing data on a disposable world copy. |
| Spawner occupants | `cosmicdungeon_spawner_occupants_v1` and `cosmicdungeon_dev_boss_groups_v1` | Per dimension | `SpawnerOccupants.java` and boss group tracking | Test unloading, restarts and template copies. |
| Regions | `cosmicdungeon_regions` | Existing region parents and flag maps | `region` package | `RegionRulesTest`, `RegionBoundsTest` and `RegionWallsTest` |
| Rift registry | SavedData `cosmicdungeon_rifts_v2`; legacy `cosmicdungeon_rifts` | v2 ID; legacy file detected | `RiftRegistryData.java` | Check existing data on a disposable world copy. |
| Dungeon run registry/progress/recovery | SavedData `cosmicdungeon_dungeon_runs`, `cosmicdungeon_dungeon_progress_v1`, `cosmicdungeon_pending_dungeon_recovery` | Version fields not found | Respective `dungeon/*Data.java` | Check existing data on a disposable world copy. |
| Doors | SavedData `DoorLockData` / `DoorPassageData` storage names | Version fields not found | Respective data classes | Check existing data on a disposable world copy. |
| Currency/vendor/progression/factions | SavedData IDs ending `_v1` | v1 IDs; older support not found | Respective data classes | Check existing data on a disposable world copy. |
| Player classes | Player persistent NBT `cosmicdungeon`, `class_id`, `extra` | No explicit version field found | `ClassNbtUtil.java`, clone events | Check existing data on a disposable world copy. |

## Network and Menu Matrix

[ModNetwork](../../src/main/java/net/goui/cosmicdungeon/network/ModNetwork.java) registers core protocol `47`. Match client and server builds. Review the codec, sender, server validation and screen or menu cleanup together.

| Family | Registration / direction | Server validation | Menu/screen / cleanup | Hotspot |
| --- | --- | --- | --- | --- |
| Class | `ClassPayloads.java` via `ModNetwork.java`; bidirectional | `ClassNet.java` | Extra inventory / client screens; lifecycle code must be reviewed per change | Network, class persistence |
| Rift | `RiftPayloads.java`; C2S/S2C | `ModNetwork.java` checks player, developer authority, distance, and data | `RiftConfigScreen.java`; no cleanup inventory found | Network, travel/access |
| Vendor/trade | `VendorPayloads.java`, `TradePayloads.java` | Services/handlers must be inspected per payload | `VendorScreen.java`, `TradeScreen.java`; `TradeSessionData` | Network, transaction |
| Repair/teleport | `DragoonRepairPayloads.java`, `CompanionshipTeleportPayloads.java` | `ModNetwork.java` dispatch/service paths | Repair/companionship screens; no cleanup inventory found | Network, transaction/travel |
| Region/spawner/RF/shake | payload and handler classes under `network` | Region server handler and `ModNetwork` paths | overlays/keybinds; no unified cleanup registry found | Network, spawner |

## Registration Matrix

| Registration | Exact file | Initialization path |
| --- | --- | --- |
| Items / creative tabs | `item/ModItems.java`, `item/ModCreativeModeTabs.java` | `CosmicDungeonMod` constructor |
| Blocks / block entities | `block/ModBlocks.java`, `block/entity/ModBlockEntities.java` | `CosmicDungeonMod` constructor |
| Entities / effects | `entity/ModEntities.java`, `effect/ModMobEffects.java` | `CosmicDungeonMod` constructor |
| Menus | `menu/ModMenus.java` | `CosmicDungeonMod`; screens in `CosmicDungeonClient` |
| Particles / sounds | `particle/ModParticleTypes.java`, `sound/ModSounds.java` | `CosmicDungeonMod` constructor |
| Data components | `component/ModDataComponents.java` | `CosmicDungeonMod` constructor |

## Automated Test Inventory

- [Core tests](../../src/test/java/net/goui/cosmicdungeon) cover configuration, codecs, class skills, saved data, transactions, menus and layout. [Minimap tests](../../cosmicminimap/src/test) cover map behavior.
- [Loading helper tests](../../src/loadingTest) cover the client startup artifact. The [video module](../../cosmicvideos/src/test) has separate packaging checks.
- Native tests include `DungeonInstanceGameTests`, `TradeFinalizationGameTests`, `SpawnerMigrationGameTests` and `PartyPositionGameTests`. See the [release audit](tasks/CD19_AUDIT.md) for coverage and manual checks.
- `python -B -m unittest discover -s scripts/tests` checks release tooling and checkpoint decisions. The CI workflow also checks paired deployment recovery.

## Documentation Map

- [Players](../PLAYER_GUIDE.md) · [Class guides](../Classes/Help_Menu_Classes.md) · [Developer references](../README.md#build-a-dungeon)
- [Commands](../commands/In_Game_Commands.md) · [Regions](../regions/Region_Protection_Guide.md) · [Known limitations](../Known_Bugs.md)
- [Release notes](../releases/README.md) · [Project history](../releases/old-update-notes/README.md)

## Planner Guidance

- Independent read-only audits and isolated client rendering/model changes may commonly run in parallel.
- Never share a wave for registry, `CosmicDungeonMod`, `ModNetwork`, `ModMenus`, Help content, persistence/migration, transactions, dungeon reset, travel/access, or release-assembly hotspots.
- Run client/server datagen for changes to datagen-managed models, item definitions, blockstates, tags, recipes, loot tables, or advancements.
- Run GameTests for changes covered by existing GameTests; add targeted tests for server-side transaction or migration changes where practical.
- Require migration review for every SavedData, NBT, preset, serialized schema, registry ID, or storage-version change.
- Require manual Minecraft QA for UI/rendering, multiplayer/networking, commands, vendor/trade/inventory behavior, rifts/teleportation, dungeon reset/recovery, and live-world migration behavior.

## Audit Limitations

- Static inspection cannot prove runtime registration order, dedicated-server classloading, packet safety, atomic transactions, complete lifecycle cleanup, or live-world migration success.
- Several persisted formats use codecs or implementation details not exhaustively enumerated here; consult the referenced class before changing any format.

## D1 implementation addendum (2026-09-16)

See [D1 implementation](D1_IMPLEMENTATION_20260916.md)
for the original configuration, lifecycle, recovery and migration design.
D1 common code lives under dungeon/d1, playerclass/d1, economy and npc/inn; existing transaction
services remain integration points. Source TODO register: dungeon/d1/package-info.java.
src/test now has offline objective, config, persistence and reward checks; their success
does not replace the still-pending licensed multiplayer acceptance.
