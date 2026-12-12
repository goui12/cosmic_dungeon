# Cosmic Spawners for Developers

A Cosmic Mob Spawner (`cosmicdungeon:cosmic_mob_spawner`) owns its settings and living population. Its named presets are reusable copies. Editing one block leaves the file and other blocks unchanged.

## Authoring workflow

1. Place a spawner in the development world. Aim at it from within five blocks as a Developer and enter `/spawner edit`.
2. Under **Entity and name**, choose a mob. Set the equipment, enchantments and [item drops](#item-drops-and-wither-visibility) separately.
3. Under **Spawning and limits**, set the minimum and maximum delay in ticks, the living mob cap and the scale. Under **Entity flags**, configure boss mode, AI, sounds, invulnerability, persistence, name visibility and [buffs and stats](../Spawner_Commands_Features.md#buffs-and-stats).
4. Select **Apply**, then inspect the live block with `/spawner info`. Test the room from a player's approach path.
5. Visit any other changed development chunks before saving the template. Run `/world save dungeon_1` for Dungeon 1, substituting the appropriate dungeon name for another template.

See [commands and editor shortcuts](../Spawner_Commands_Features.md) for direct commands, copying equipment and managing preset files.

## Population limits

- **Ordinary spawners** count their own living mobs, whether idle or fighting. A cap of three on each of four adjacent spider spawners allows twelve spiders. Wild spiders and other spawners' mobs do not affect those limits. A mounted group must fit the available slots before it can spawn.
- **Zero means unlimited** for an ordinary spawner. The old `MaxNearbyEntities` field is kept for compatibility and never limits Cosmic Spawner populations.
- **Unloaded mobs keep their slots** across chunk unloads and server restarts. Death or despawn frees the slot. Reloading a mob with the same UUID does not count it twice. Older mobs enter the saved count the first time their chunks load.
- **Dungeon runs have separate counts.** Ordinary mobs saved in a template are copied and count toward the corresponding spawner in the new run. This includes unloaded mobs and mobs that crossed into the template's Nether. A death in a run leaves the development world's count unchanged.

## Boss encounters

Enable **Boss one-shot** to set and lock the cap at one. Switching it off leaves the cap at one until you edit it.

| Where | What happens after spawning |
| --- | --- |
| Development world | The spawner stays in place. The entire group occupies one slot until the last member dies or despawns. Dismounting, leaving the area and restarting the server do not free the slot. |
| Saved template copied into a run | Marked test bosses and their group members are excluded. Armed spawners and hand-placed enemies remain. |
| Active dungeon run | The block disappears only after the server accepts the entire group. A blocked, canceled or incomplete spawn leaves it in place. |

Boss and read-only spawners are excluded from ordinary spawner destruction permissions. See [region protection](../regions/Region_Protection_Guide.md) for the separate Pyroclast rules.

## Mob size

`/spawner scale 0.5` halves the size of future root mobs, including weighted choices. The editor accepts factors from 0.0625 to 4. The default of 1 uses the entity's authored size. The spawner applies scale before testing the hitbox. Existing mobs and passengers keep their sizes. Spawned mobs retain their modifier when the chunk reloads.

## Placement and activation

The server tries the block above the spawner, then north, west, south, east, northeast, northwest, southwest and southeast. The mob's feet are centered in the candidate block. The entire group must clear solid blocks, build limits and the world border within loaded chunks. Overlap with other entities is allowed. Old `SpawnRange` and absolute `Pos` data stay serialized but do not set placement.

If none of the nine positions fits, look for red particles and the **BLOCKED** warning in the Developer HUD. Clear space for the entire group, including riders and scaled mobs. The server retries after ten ticks. Blocked status is temporary.

Each spawned mob wakes independently when it sees a living Survival or Adventure player within eight blocks or takes damage from a living attacker. Sight checks run every ten ticks. An earlier wave's fight does not wake a new wave. The saved awareness state survives reloads.

### Mob-specific defaults

- A vanilla Warden receives a 1,200-tick digging cooldown. The custom Stone Warden has its own behavior.
- Vanilla slimes and magma cubes smaller than size four grow to four. Larger ones keep their size.
- These defaults apply once to mobs emitted by Cosmic Spawners. The entity marker `cosmicdungeon:spawner_spawn_defaults_applied_version` prevents repeated application.

<a id="intrinsic-loot-table-drops-and-per-spawner-rules"></a>

## Item drops and Wither visibility

Use **Drops / files → Drop table** to author each item, chance and count. Every row rolls independently. The mob's ordinary loot, equipment and special items such as the Nether Star require explicit rows. An empty table produces no items. XP orbs, Trace rewards and naturally spawned mobs keep their usual behavior. Breaking a Cosmic Spawner no longer awards Bottles o' Enchanting.

The mob carries its drop table across saves, even if the one-shot block has disappeared. A legacy mob without stored rules can recover them from its unambiguous source if that chunk is loaded. See [authoring drops](../Spawner_Commands_Features.md#authoring-drops) for commands and examples.

Spawns containing a Wither also require a clear path from an eligible in-range player's eyes to the center of the spawner. A solid wall or closed solid door delays the attempt. Facing away does not prevent a spawn if the path is clear. Creative and Spectator players cannot trigger this check.

## Ownership and live edits

The server assigns every emitted mob a `cosmic_spawner_<x>_<y>_<z>` marker, including mobs from blocks with only a base entity. New mobs also remember their dimension. The coordinate marker supports [Dungeon Group Split](../DungeonLifecycle/Dungeon_Group_Split.md) and identifies the source for live edits.

Renaming a mob in the editor updates the block's loaded living mobs and future spawns. The server never forces a distant chunk to load for an edit. Saving or applying a preset removes internal ownership markers from copied spawn data, including weighted choices and passengers.

If a legacy mob has conflicting owners, the server skips live edits and logs `[CosmicSpawner][AMBIGUOUS_OWNER]`. Check the dimension, mob UUID and candidate positions in the warning. Inspect the copied spawn data and source preset on a backup. The server limits examples per loaded dimension and summarizes conflicts on unload.

## Saved data and migration

Back up worlds, entity files, saved data and named presets together before upgrading or restoring. In particular, restore the entity files and the per-dimension spawner counts from the same backup.

| Data | Compatibility |
| --- | --- |
| Placed block, `CosmicSpawnerDataVersion` 154 | A missing version denotes legacy data. Existing entity IDs, custom rules, delays, ranges, weighted choices, equipment, components and unknown fields are retained. `CosmicMobScale` defaults to 1. `CosmicSpawnTraits` carries optional buffs and stats. |
| Embedded `SpawnerPreset`, schema 6 | Existing item rules and older `intrinsicDrops` chance maps remain readable. A legacy chance map supplies count-one rolls. Positive, explicitly authored equipment chances become rows when the corresponding stack is known. An empty slot or an implicit native chance creates no row. |
| Named JSON, format 4 | `blockEntitySnbt` preserves typed block data. Full presets replace settings, including resetting an omitted scale override to 1. Formats 1–3 remain partial overlays and retain omitted target settings such as scale. Reading a file never rewrites it. |
| Ordinary occupants | `cosmicdungeon_spawner_occupants_v1` records each mob UUID against its source. |
| Development bosses | `cosmicdungeon_dev_boss_groups_v1` records group members. `cosmicdungeon:developer_boss_source` distinguishes test members when a run loads the template. |

Upgrades occur when a chunk naturally loads in the development overworld or an eligible dungeon template outside a run. The game marks upgraded chunks for a normal world save. It does not force chunks to load or rewrite the snapshot. Runtime instances read legacy data compatibly without migrating it. Explicitly save the development template to update future instances.

Unsupported or malformed records stay read-only. Review the `[SpawnerMigration]` log for the block position, affected field and totals at shutdown. Preserve the original data while investigating. Older builds cannot read the current preset schema, so restore a pre-upgrade backup to revert.

<a id="client-cosmic-dungeon-settings-and-spawner-hud-preferences"></a>

## Developer hover panel

Aiming at a Cosmic Spawner as a Developer automatically requests an inspection panel. The server checks rank and target. Other players only receive the public spinning preview. Open **Options → Cosmic Dungeon Settings → Cosmic Spawner HUD** to customize the panel. The same settings are available from the mod list when its Config button is enabled.

- **Default fields** show mob type, effective name, configured cap and delay range. The range stays steady while the live countdown changes.
- **Optional fields** show coordinates, boss mode, boss completion, configured spawn count, required player range, the inactive nearby limit, preset presence and equipment. Boss completion describes the persisted one-shot flag. Spawn count describes the configured wave size.
- **Layout** starts at the bottom right. Client settings under `spawnerHud` control the corner, offsets, opacity, maximum width and equipment display. Equipment can use icons or compact text. Disabled rows collapse and long rows wrap.
- **Loot** is available from [`/spawner info`](../Spawner_Commands_Features.md#spawner-info-display).
