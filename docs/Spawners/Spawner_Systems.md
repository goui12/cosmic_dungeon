# Spawner Systems (Developer) — 1.9

## Cosmic spawner runtime model

Spawner behavior is driven by `cosmic_mob_spawner` block entities and optional presets.

- Base entity type can be changed by command.
- Presets can define equipment by slot.
- New spawners start with an empty item drop table.
- Delay commands use a requested tick target to derive the configured min/max range; the HUD shows that stable range only.
- Each cap counts living mobs belonging to this block. Zero is unlimited. Nearby wild mobs and neighboring blocks have no effect.
- Boss mode sets and locks the cap at one. Turning it off leaves one editable. In a development world the original group must die or despawn before another can appear. Dismounting or unloading a chunk does not release the group.
- A successful boss spawn consumes the block only in an active physical dungeon. Developer test bosses are excluded when snapshot entities enter an instance. The development world, archived files and hand-placed enemies stay intact.
- Every mob spawned by a Cosmic Mob Spawner receives a stable `cosmic_spawner_<x>_<y>_<z>` entity tag at spawn time, even when the spawner uses only a base entity and has no preset, boss flag, or mob cap. This server-side marker is used by [Dungeon Group Split](../DungeonLifecycle/Dungeon_Group_Split.md) and per-spawner mob counting.

## Authoring workflow

1. Place `cosmic_mob_spawner`.
2. Look at spawner within command range.
3. Set entity baseline.
4. Configure equipment, enchants, and drop chances. Developer **Shift + right-click** copies exact held equipment; ordinary right-click permits bow/crossbow use. Skeleton main-hand bows use native ranged AI and survive preset save/load.
5. Open **Spawning** to set the delay, living mob cap, and **Mob scale**. For a half-size wither skeleton, choose the wither skeleton and enter `0.5`. **Flags** holds the boss one-shot toggle.
6. Validate with info and drop summaries.
7. Visit the required development-world chunks to let old spawners upgrade, then explicitly `/world save dungeon_1` (or the matching dungeon) before testing a new snapshot.

## Mob size

`/spawner scale 0.5` applies a half-size multiplier to future root mobs, including weighted choices. The editor accepts factors from 0.0625 to 4. The default of 1 uses the entity’s authored size. Each new mob receives the modifier before the spawner tests its hitbox against blocks. Existing mobs and passengers keep their sizes. Spawned mobs retain the modifier when their chunk reloads.

The optional `CosmicMobScale` block field defaults to 1 when absent. Existing placed and unloaded blocks need no conversion or replacement. Full format-4 presets transfer the setting and clear a previous override when the source uses the default. Partial format-1 through format-3 files preserve the target size unless they supply `mobScale`. Older mod builds ignore the optional spawner setting. Already-spawned mobs retain their native scale modifier.

## Command subset

- `/spawner help`
- `/spawner set <entity_type>`
- `/spawner name set <name>` / `clear` — the configured mob name is shown near the top of `/spawner info` as `Mob Name`.
- `/spawner boss [true|false]`
- `/spawner cap <amount>`
- `/spawner equip <slot> fromhand`
- `/spawner equip clear <slot>|all`
- `/spawner enchant ...`
- `/spawner drop <slot> <0..1>`
- `/spawner drops`
- `/spawner showlabels [true|false]` — toggles the executing developer's personal, server-authorized bottom-right summary HUD while looking at a Cosmic Mob Spawner
- `/spawner delay <ticks>`
- `/spawner info`
- `/spawner reset`

## Runtime mob tagging and 1.5.0 compatibility

Cosmic Mob Spawner tagging is applied to the pending vanilla `SpawnData` during server ticks, not by adding required saved fields to the block entity. Existing 1.5.0 spawners therefore keep their configured base entity, optional preset, boss one-shot flag, mob cap, delays, spawn ranges, and player ranges when opened in 1.5.1. No manual conversion is required for spawners that were placed and configured before this update.

The marker prefix is intentionally shared with [Dungeon Group Split](../DungeonLifecycle/Dungeon_Group_Split.md), so base-entity-only spawners created with `/spawner set <entity_type>` and later cleared with `/spawner reset` do not bypass dungeon kill payouts once they spawn new mobs.


## Item drops and Wither visibility

In **Drops and preset files → Drop table**, add an item and set its chance and count. **Equipment → Add drop** copies the exact armor stack from that slot into an editable row. Each row rolls independently. A mob's ordinary loot, equipped items and special drops are suppressed. An empty table gives no items. XP orbs, Trace, and naturally spawned mobs keep their current behavior.

The entity carries its spawner's rules, including an empty table, across saves and after a one-shot spawner disappears. Older tagged entities without a saved rule list can recover it from their source block if its chunk is loaded.

Wither spawners check the line from an eligible in-range player's eyes to the center of the spawner. A wall or closed solid door delays the attempt. Opening the path allows a later attempt even if the player is facing away. Creative and spectator players cannot trigger it. Other mob types retain their ordinary activation conditions.

## Legacy compatibility and development-world migration

Existing 1.5.0 Cosmic Spawners are treated as legacy data when
`CosmicSpawnerDataVersion` is missing. Compatibility loading preserves entity IDs,
presets, boss progress, caps, vanilla delays/ranges, current and weighted
`SpawnData`, components and unknown fields. Reading or saving an owned runtime
instance does not upgrade it: an absent version key stays absent, and an old
version stays old.

Migration happens only when a spawner's chunk naturally loads in the development
main overworld or a registered dungeon template dimension without run ownership.
The block/preset versions advance there, authentic individual upgrade messages
remain, and the chunk is marked for the normal world save. No chunks are forced;
previously unloaded spawners migrate when those development chunks are visited.
Fixed and generated instance worlds never perform this migration.

Untouched supported presets retain their original payload through repeated
load/save cycles, including opaque equipment/components and unknown rule fields,
even after development migration advances the version marker. Legacy
`SpawnerPreset/intrinsicDrops` float entries still provide compatible count-1
final-chance rules for gameplay and display. Merely saving no longer rewrites them
into normalized rows. Explicit rule edits write the current rule representation
and its compatibility mirror; other edits preserve unrelated authored fields.
Future preset schemas remain opaque.

The developer must visit/upgrade or edit the required development chunks and then
explicitly type `/world save dungeon_1` (or the matching dungeon). Neither migration
nor adventure startup saves or overwrites a snapshot automatically. An instance
loaded from an old snapshot stays compatible and produces a bounded actionable
developer notice; resave the development template to update future instances.

Named JSON preset files under `<server_root>/cosmicdungeon/spawner_presets/` retain
designer values. Formats1-3 remain compatible inputs; reads do not rewrite files.
Only an explicit file save writes current format4. Applying old preset data to a
block preserves its authored fields and follows the same world-context boundary.

## Edge behavior

- Non-spawner targets are rejected.
- Missing block entities are rejected.
- Preset auto-creation occurs on first mutating command if absent.

## Phase 6 Cosmic Spawner Intrinsic Drop Counts

Each saved drop row has a stable ID, an item, a count, a chance and optional exact stack components. The current block data version is 154, the preset schema is 6, and named file format 4 still carries typed block-entity data. Earlier presets recover authored drop rows and identifiable, positive, explicitly configured equipment chances. Unknown fields survive. Older builds cannot interpret schema 6 presets. Keep the pre-upgrade world and named presets for rollback.

## Phase 7 Cosmic Spawner Spawn Defaults

Cosmic Mob Spawners now apply a small server-side spawn-default pass only to mobs carrying that spawner's `cosmic_spawner_<x>_<y>_<z>` marker. Vanilla Wardens spawned by Cosmic Spawners receive a 1200-tick `minecraft:dig_cooldown` brain memory so they do not immediately dig after spawning.

Vanilla `minecraft:slime` and `minecraft:magma_cube` spawned by Cosmic Spawners are raised to the max standard size 4 using the entity API so health and dimensions refresh correctly. Larger entities are not shrunk, and naturally spawned mobs are unaffected.

This phase does not change Cosmic Spawner block-entity storage, preset JSON/NBT storage, intrinsic drop rule storage, rift/RD data, door/key data, access policy, class, teleportation, or dungeon reset data. The only new marker is per spawned entity: `cosmicdungeon:spawner_spawn_defaults_applied_version`, used to avoid reapplying the defaults forever.

## Client Cosmic Dungeon Settings and Spawner HUD preferences

Cosmic Dungeon now exposes a client-side **Cosmic Dungeon Settings** screen from the standard Minecraft **Options** screen and from **Mods → Cosmic Dungeon → Config** when the mod-list config button is available. The screen currently contains a **Cosmic Spawner HUD** subsection for local display preferences.

The Cosmic Spawner HUD field toggles are client display preferences only. They decide which already-authorized HUD rows a client wants to draw; they do not grant access to the HUD. The server-authoritative `/spawner showlabels [true|false]` state is per-player and developer-only, so one developer enabling labels does not enable them for other developers, and non-developers cannot reveal spawner labels by changing their local config.

The default HUD preserves the existing four-line summary:

- Mob Type: on
- Mob Name: on
- Cap: on
- Delay: on


`/spawner showlabels` without an argument toggles only the executing developer. `/spawner showlabels true` and `/spawner showlabels false` explicitly set that same personal preference. The preference is held in memory for the current server session and synced to that player on login; if the player is no longer a developer, the server sends `false` and clears the effective HUD state.

The HUD now builds its bottom-right preview from the enabled field list only, so disabling a row collapses the layout without leaving gaps. If every field is disabled, an authorized developer sees no preview instead of an empty panel. The panel width follows the widest rendered content up to `spawnerHud.maxWidth`, and text rows wrap within that cap so wrapped rows increase the box height correctly. The Delay row intentionally shows the stable configured min/max range only, not the live countdown, because the client block entity is not synced for every server-side timer decrement. The Spawn Count row likewise shows the configured count only; temporary server-side boss/cap limiting is applied without syncing or saving that transient value.

Available toggle fields are Mob Type, Mob Name, Coordinates, Boss One-Shot, Boss Spawned, Cap, Delay, Spawn Count, Required Player Range, Max Nearby Entities, Preset Present, and Equipment. Additional optional fields default off until a designer enables them locally: coordinates, boss one-shot, boss spawned, spawn count, required player range, max nearby entities, preset present, and equipment. The subsection also includes local HUD layout preferences for maximum width and equipment mode, while the existing bottom-right default position, opacity, horizontal offset, vertical offset, background color, and border color behavior continue to work.

Equipment can render in compact icon mode or compact text mode. Icon mode uses the configured preset `ItemStack`s for non-empty main-hand, off-hand, head, chest, legs, and feet slots, preserving item display data such as names/components and enchantment glint through normal GUI item rendering; the icon row wraps when it reaches the HUD max width and intentionally has no hover tooltip. Text mode renders a compact summary such as `Equipment: MH bow, Head iron_helmet`. When equipment is enabled but there is no preset or no configured equipment, the HUD shows `Equipment: none`.

Intrinsic loot tables and intrinsic drop rules are intentionally excluded from this bottom-right HUD because they are too complex for a compact preview. Use [`/spawner info`](../Spawner_Commands_Features.md#spawner-info) and the spawner command documentation for loot-table and intrinsic-drop details.

This HUD/showlabels work reads existing synchronized Cosmic Spawner block-entity and preset data only: Mob Type, Mob Name, Coordinates, Boss One-Shot, Boss Spawned, Cap, Delay, Spawn Count, Required Player Range, Max Nearby Entities, Preset Present, and Equipment are all displayed from configured/static client-synced block-entity, block-position, or preset state rather than unsynced live server counters. `Boss Spawned` is the persisted one-shot completion flag, not a live nearby-mob count. It does not change Cosmic Spawner block-entity saved-data keys, Cosmic Spawner preset file structures, or the 1.5.0 to 1.5.1 data migration path; no spawner storage migration is required.

Saved-data audit for the HUD/showlabels work confirmed the existing storage contracts are unchanged: placed block entities still load/save `CosmicSpawnerDataVersion`, `SpawnerEntityId`, nested `SpawnerPreset`, `BossOneShot`, `BossHasSpawned`, `SpawnerMobCap`, and vanilla `BaseSpawner` fields such as `Delay`, `MinSpawnDelay`, `MaxSpawnDelay`, `SpawnCount`, `MaxNearbyEntities`, `RequiredPlayerRange`, and `SpawnRange`. Presets still load/save `presetVersion`, `entityType`, `customName`, `illagerCaptainVariant`, `eq_<slot>`, `drop_<slot>`, `intrinsicDropRules`, and the legacy `intrinsicDrops` compatibility mirror, while preset JSON files still use the existing `formatVersion`, `entityTypeId`, boss/cap/delay fields, and optional `spawnerPresetNbt`. Per-player showlabels state remains in-memory/session display authorization, and `spawnerHud.*` field choices remain local client config rather than world or preset data.

Related docs: [`/spawner showlabels`](../Spawner_Commands_Features.md#spawner-showlabels) and the [1.5.1 release notes](../releases/Update_1.5.1.md#cosmic-dungeon-settings-and-spawner-hud-preferences).


## Fixed placement and independent activation (2026-10-03)

Equipment hand interaction, spawner authoring commands and preset keybinds require the
server's Developer rank; operator level alone does not grant that rank.

Spawns try top, N, W, S, E, NE, NW, SW, SE, with centered feet positions and fixed one-block
offsets. Actual mob/passenger bounds must clear blocks, the world border and loaded
chunks. Entity overlap is allowed. All blocked positions produce a red outline and red
developer HUD warning; clearing space resumes spawning, with retries every ten ticks.
The Spawn Range display/toggle is removed. Legacy SpawnRange and authored absolute Pos
NBT stay serialized but no longer control these fixed positions. There is no preset or
placed-spawner format migration and no requirement to replace old blocks.

Each new mob waits independently until it detects a visible survival/adventure player
within eight blocks or takes direct damage from a living attacker. Checks run every ten
ticks; old fighting mobs' target alerts do not wake reinforcements. Goal and brain AI
share the gate. Optional per-mob activation metadata survives reload. Naturally spawned
mobs are unaffected. An idle mob and a fighting mob each occupy a slot. An ordinary
passenger group must fit the available cap before admission. Each boss group occupies
one slot until its last member is gone. A cap of zero disables both count limits.
The old MaxNearbyEntities value stays in saved data for compatibility.

Each dimension records ordinary occupants in `cosmicdungeon_spawner_occupants_v1`.
A mob keeps its slot when it wanders out of sight, unloads or survives a restart.
Death and despawn release it. A repeated load of the same UUID uses the same slot.
A physical dungeon receives an independent copy of its template’s ordinary slots, including unloaded mobs. Live editing uses loaded entities only,
so changing a name never loads a distant chunk. An older mob first enters this ledger
when its chunk loads after upgrading. The upgrade never scans unloaded chunks.
When restoring a backup, restore the dimension's entity files and saved data together.

Blocked status is synchronized only on changes and is not written into world saves.
Authored equipment, drop rules, delays, weighted potentials and boss one-shot behavior
remain intact. See [Batch 3 report](../ai/TESTING_BATCH_3_20261003.md) for test coverage.
