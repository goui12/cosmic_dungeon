# Spawner Commands Features

This document covers the full `/spawner` command surface for Cosmic Dungeon operators. See also the [Cosmic Spawner runtime model](Spawners/Spawner_Systems.md) and the [1.5.1 release notes](releases/Update_1.5.1.md#cosmic-spawner-intrinsic-drop-refactor).

## Core behavior
- A Developer deliberately **Shift + right-clicking** a Cosmic Mob Spawner with held equipment applies that exact `ItemStack` (name, lore, enchantments, components/NBT) to the matching mob equipment slot in the spawner preset.
- Ordinary right-click passes through to native weapon use. Equipping a bow in a skeleton's main hand enables its native ranged attack; exact components survive preset save/load.
- Commands target the **Cosmic Mob Spawner block you are currently looking at** (within 5 blocks).
- Existing spawners placed before this feature update are supported, including base spawners that only have `SpawnerEntityId` and no preset.
- Default preset equipment drop chance is `0.0` for all armor and hand slots unless explicitly changed with `/spawner drop ...`.
- Intrinsic drops are mob loot-table drops, separate from equipment-slot drops.

## Full command syntax
- `/spawner help`
- `/spawner set <namespace:entity>`
- `/spawner name set <display name>`
- `/spawner name clear`
- `/spawner boss [true|false]` locks the cap at one while enabled. Disabling keeps one until you edit it.
- `/spawner cap <amount>` counts this block’s living mobs. The count survives chunk unloads and restarts until each mob dies or despawns. Set zero for unlimited.
- `/spawner scale <0.0625..4>` sets the size multiplier for future root mobs. Look at a wither skeleton spawner and enter `/spawner scale 0.5` to halve its size. A value of 1 restores the authored size for future spawns. The same field is available under **Spawning** in `/spawner edit`.
- `/spawner equip <slot> <namespace:item>`
- `/spawner equip <slot> fromhand`
- `/spawner equip clear <slot>`
- `/spawner equip clear all`
- `/spawner enchant <slot> <namespace:enchantment> <level> [allowUnsafe]`
- `/spawner enchant remove <slot> <namespace:enchantment>`
- `/spawner enchant clear <slot>`
- `/spawner drop <slot> <0.0-1.0>`
- `/spawner drop armor <0.0-1.0>`
- `/spawner drop hands <0.0-1.0>`
- `/spawner drop all <0.0-1.0>`
- `/spawner drop intrinsic <namespace:item> <0.0-1.0>`
- `/spawner drop intrinsic default <namespace:item>` preferred reset/default command
- `/spawner drop intrinsic clear <namespace:item>` legacy alias for the same reset behavior
- `/spawner drops`
- `/spawner delay <ticks>`
- `/spawner showlabels [true|false]`
- `/spawner info`
- `/spawner preset save <preset_name>`
- `/spawner preset load <preset_name>`
- `/spawner preset delete <preset_name>`
- `/spawner preset reload`
- `/spawner keybind <1-5> <preset_name>`
- `/spawner reset`

## Auto-complete and syntax tips
- Brigadier tab completion is available for entity IDs, item IDs, enchantment IDs, equipment slots, root subcommands, and preset names where supported.
- Running a partial parent command such as `/spawner drop` or `/spawner equip` prints command-specific syntax hints.
- Unknown subcommand text (example: `/spawner dropp`) shows an error plus the full syntax guide in chat.

## `/spawner info` display
- The top of the panel shows both the entity type (`Mob`) and the custom mob name (`Mob Name`) set by `/spawner name set <display name>`, or `unnamed` when no name is configured.
- The panel displays equipment, coordinates, runtime properties and configured drop rows. A spawner with an empty table has no item drops.

## Authoring drops

Open **Drops and preset files → Drop table → Add item**. Choose an item, enter a chance from 0–100% and a count from 1–64, then choose **Save row**, **Save loot**, and **Apply**. From **Equipment**, **Add drop** beside an occupied armor slot opens an editable copy of its exact stack, including damage, name, lore and enchantments. Apply commits the draft.

Each row rolls independently. Two guaranteed diamond swords produce two sword stacks of one. Multiple entries for one item can succeed on the same kill. Vanilla and datapack mob drops, equipped items and special drops such as the Wither's Nether Star require an explicit row. Ordinary mobs, XP orbs and Trace rewards retain their existing behavior.

```mcfunction
/spawner drop intrinsic minecraft:diamond_sword 1.0 2
/spawner drop intrinsic add minecraft:bone 0.25 4
/spawner drop intrinsic clear minecraft:bone
```

The first command creates or updates a row with the given item and count. The second always adds an independent row. The third removes every row for that item. The legacy command `/spawner drop intrinsic default <item>` also clears those rows. In `/spawner info`, the chance, count and **[Remove]** controls apply to one row. Slot-based drop commands copy the configured equipment into the table.

## `/spawner drops`
- Kept as a compatibility alias that opens the same `/spawner info` panel.

## Preset file workflow
- Presets are stored as editable JSON files in `<server_root>/cosmicdungeon/spawner_presets/`.
- `preset_name` becomes the file name, e.g. `/spawner preset save Skeleton_Master` writes `Skeleton_Master.json`.
- Names cannot contain spaces; only `A-Z`, `a-z`, `0-9`, `_`, and `-` are accepted.
- `/spawner preset load <preset_name>` applies entity, boss one-shot, cap, delay, and nested `spawnerPresetNbt` data to the targeted spawner.
- Intrinsic drop rules are saved inside the nested spawner preset NBT. Legacy `intrinsicDrops` data is still read and mirrored during the 1.5.1 transition.
- `/spawner preset delete <preset_name>` removes that JSON file.
- `/spawner preset reload` ensures the directory exists and seeds examples if empty.
- If the directory is empty, three examples are auto-generated: `Skeleton_Master.json`, `Warden_Trial.json`, and `Pillager_Captain_Elite.json`.
- Dev reminder: when future cosmic spawner fields are added/removed, update preset read/write parsing to keep files in sync.

## `/spawner showlabels`

- `/spawner showlabels [true|false]` controls only the executing developer's personal, server-authorized **Cosmic Spawner summary HUD** instead of rendering a teal nameplate above spawners. Without an argument it toggles; `true` and `false` explicitly set that same personal preference.
- When enabled, that developer sees a bottom-right screen panel with mob type, configured mob name, per-spawner cap, and delay range while looking directly at a Cosmic Mob Spawner. Other developers are not changed by the command.
- Looking away from the spawner, opening another screen, or disabling the toggle hides the panel.
- Developers can tune the HUD locally in the client config with `spawnerHud.position`, `spawnerHud.opacity`, `spawnerHud.horizontalOffset`, and `spawnerHud.verticalOffset` for different screen layouts.
- Non-developers never receive this HUD mode, command attempts from non-developers sync `false`, and the client config cannot authorize labels.
- This HUD uses server-to-client sync for display only; the per-player preference is in-memory server-session state and intrinsic info, drop behavior, block-entity NBT, and preset files remain server-authoritative and unchanged. The 1.5.1 HUD/showlabels audit confirmed no placed Cosmic Spawner or preset file migration is required for this display feature.

## Spinning preview

The spinning mob shows the current weighted choice and configured equipment, including the captain banner. Shift + right-click copies your held item into its equipment slot and preserves the other authored slots. Clear an override through the editor. The preview omits private stack details and cannot predict random gear rolled at spawn.

## Buffs and stats

Open **Entity flags → Buffs**. Select each positive effect and enter a level from 1–10. Choose **Until death** or **Timed** with 1–86400 seconds. Instant healing fires once on eligible mobs. Normal mob immunities apply.

Leave HP and armor blank to keep the mob's own values. Base health accepts 1–1024 HP, base armor accepts 0–30, and damage and movement speed accept multipliers from 0–100. A multiplier of 1 preserves normal behavior. Equipment and dungeon difficulty still apply. Damage covers melee and projectiles credited to the mob.

Choose **Done** to keep your draft, then **Apply** for the current block. Settings affect future root mobs. Existing mobs and passengers keep their own stats. A complete preset replaces these settings. Legacy partial overlays preserve them.

## Spawner preset hotkeys
- Five client keybinds are available under **Cosmic Dungeon** in Controls.
- Defaults: `NUMPAD 1`..`NUMPAD 5`.
- Assign each slot with `/spawner keybind <1-5> <preset_name>`.
- A shortcut applies one preset to the block you targeted within five blocks. The server cancels if your aim or dimension changes and reports the coordinates on success.
- Duplicate preset keys repair on load. Controls rejects a conflicting edit in red, resets the attempted preset to its default and resolves any resulting chain. An unrelated action can share a restored default.
- Apply edits the targeted spawner. Saving a file or confirming Overwrite changes the library. A deliberate name clear overrides names in native spawn data.
- `/spawner preset load <preset_name>` is unchanged and still supported.

## Preset compatibility

Preset schema 6 reads existing item chance maps and rule rows. An older positive, explicitly owned equipment chance becomes one editable row when the equipped stack is known. Named presets and previously unloaded chunks use the same compatible reader. An empty slot or an implicit native chance contributes no row. Old builds cannot interpret schema 6 presets, so reverting requires a world/preset backup from before the upgrade.

## Phase 7 Cosmic Spawner Spawn Defaults

Cosmic Mob Spawners now apply a small server-side spawn-default pass only to mobs carrying that spawner's `cosmic_spawner_<x>_<y>_<z>` marker. Vanilla Wardens spawned by Cosmic Spawners receive a 1200-tick `minecraft:dig_cooldown` brain memory so they do not immediately dig after spawning.

Vanilla `minecraft:slime` and `minecraft:magma_cube` spawned by Cosmic Spawners are raised to the max standard size 4 using the entity API so health and dimensions refresh correctly. Larger entities are not shrunk, and naturally spawned mobs are unaffected.

This phase does not change Cosmic Spawner block-entity storage, preset JSON/NBT storage, intrinsic drop rule storage, rift/RD data, door/key data, access policy, class, teleportation, or dungeon reset data. The only new marker is per spawned entity: `cosmicdungeon:spawner_spawn_defaults_applied_version`, used to avoid reapplying the defaults forever.
