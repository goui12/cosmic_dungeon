# Cosmic Spawner commands and editor

Use a **Developer** character and look directly at a Cosmic Mob Spawner within five blocks. Operator level alone does not grant Developer access. Use `/spawner edit` to work on a draft or `/spawner info` to inspect the live block. The [spawner systems guide](Spawners/Spawner_Systems.md) explains activation, placement, caps, bosses and world saves.

## Edit one spawner without changing the template

1. Aim at the first spawner and open `/spawner edit`.
2. In **Drops / files**, open the preset library, select a file on **Browse** and choose **Load**. This replaces your draft.
3. Under **Entity and name**, set the name to **Tater**. Select **Apply** to update this block.
4. Repeat on the second block with **Tot**. Check the two names with the hover panel or `/spawner info`.

Applying a draft leaves the named file alone. **Save draft** writes the entire draft to a named file and asks before replacing an existing one. It leaves the block alone. **Cancel** prompts only when you have unsaved changes.

Commands work directly. `/spawner preset load <name>` and preset shortcuts apply immediately. **`/spawner preset save <name>` can overwrite an existing file without the editor's confirmation.** Use a fresh name to make a copy.

## Command reference

Use Tab for suggestions. `/spawner` and `/spawner help` show a quick guide. Partial commands such as `/spawner equip` show syntax hints.

| Command | Result |
| --- | --- |
| `/spawner edit` | Open the editor for the targeted block. |
| `/spawner info` or `/spawner drops` | Inspect the block and edit individual loot rows. |
| `/spawner set <namespace:entity>` | Set the mob type. The special choice `minecraft:illager_captain` configures a captain. |
| `/spawner name set <display name>` | Set a name, including spaces, for this block's mobs. |
| `/spawner name clear` | Clear the name, including a name inherited from spawn data. |
| `/spawner boss [true\|false]` | Enable boss mode by default. Use `false` to unlock the cap, which remains at one. |
| `/spawner cap <amount>` | Limit this block's living mobs. Zero means unlimited outside boss mode. |
| `/spawner delay <ticks>` | Set a positive delay and derive its range. For example, 100 sets a 50–150 tick range. Use **Spawning and limits** for separate minimum and maximum values. |
| `/spawner scale <factor>` | Set future mob size from 0.0625 to 4. Use 0.5 for half size or 1 for the original size. |
| `/spawner reset` | Clear the block's embedded preset. The base spawner and named library files remain. |
| `/spawner preset save <name>` | Write the targeted block's configuration to a file. |
| `/spawner preset load <name>` | Apply a file to the targeted block. |
| `/spawner preset delete <name>` | Delete a library file. Existing blocks retain their copies. |
| `/spawner preset reload` | Ensure the directory exists and create examples if empty. Files are read on demand. |
| `/spawner keybind <1–5> <name>` | Assign a file to one of your five shortcut slots. |

### Equipment

Slots are `mainhand`, `offhand`, `head`, `chest`, `legs` and `feet`. As a Developer, right-click to copy armor, a shield, a weapon or an axe into the appropriate slot. Other items create a count-one drop at 0% with the original name, lore and components. A repeated click reports the existing chance. **Shift + right-click** explicitly equips unusual items. Your held stack stays intact. Dungeoneer right-clicks do nothing, including when sneaking. A skeleton with a main-hand bow uses its native ranged attack.

```mcfunction
/spawner equip <slot> <namespace:item>
/spawner equip <slot> fromhand
/spawner equip clear <slot>
/spawner equip clear all
/spawner enchant <slot> <namespace:enchantment> <level> [allowUnsafe]
/spawner enchant remove <slot> <namespace:enchantment>
/spawner enchant clear <slot>
```

`fromhand` copies your main-hand item into the specified slot. Enchantment levels accept 1–255. By default the item must support the enchantment. Equip the slot first.

## Spinning preview

The spinning mob shows the current weighted choice and configured equipment, including the captain banner. Copying an item into one slot preserves the other authored slots. Clear an override through the editor. The preview omits private stack details and cannot predict random gear rolled at spawn.

## Buffs and stats

Open **Entity flags → Buffs**. Select a positive effect and enter a level from 1–10. Choose **Until death** or **Timed** with 1–86,400 seconds. Instant healing fires once on eligible mobs and skips undead. Normal mob immunities apply.

Leave HP and armor blank to keep the mob's own values. Base health accepts 1–1,024 HP and base armor accepts 0–30. Damage and movement speed take multipliers from 0–100. A multiplier of 1 preserves normal behavior. Equipment and dungeon difficulty still apply. Damage covers melee and projectiles credited to the mob.

Choose **Done** to keep your draft, then **Apply** for the current block. Settings affect future root mobs. Existing mobs and passengers keep their own stats. A complete preset replaces these settings. Legacy partial overlays preserve them when omitted.

<a id="spawner-info"></a>

### Debuffs and Logix triggers

In **Buffs**, open **Debuffs** and add a harmful effect. Enter its cooldown in seconds on the right. Choose level, duration, range and either the current player target or all players in range. Only visible, living, eligible Dungeoneers in the active run can be affected. A debuff without a trigger recasts on cooldown.

Enable a positive effect or add a debuff before opening **Triggers**. For example, enable timed Regeneration II for six seconds, then choose **Triggers → Add → Regeneration**. Choose **Mob health**, **<**, **5** and **Once per crossing**. The effect waits for the condition. A crossing during cooldown is skipped. Heal above the threshold to rearm. Other choices include **Once per life** and **Repeat while true**. Missing targets fail target conditions. Percentages use rounded whole values. All triggers for the same effect share a cooldown on that mob. Save each page with **Done** and then **Apply**.

### Particle and Trace

**Entity flags → Particle** searches registered IDs. Enter any required parameters using Minecraft particle syntax. **Preview** updates the draft and shows the model with a sprite sample where available. **None** clears it. New mobs emit up to four particles per second within 32 blocks. Player performance settings can hide them.

**Drops / files → Trace per mob** sets the total shared through Group Split. Blank keeps the usual reward, including an authored override. Zero disables Trace without changing XP or drops. With two eligible players, 25 pays 13 and 12, rotating the remainder. The amount is fixed on each new mob even if its spawner later disappears. Check the value with `/spawner info`.

### Save compatibility

Back up the world and preset files together. Existing chunks load on demand with the current migration checks, including previously unloaded blocks. No world scan is necessary. Missing traits use defaults and original positive-only traits retain version 1. New encounter fields live in trait version 2 on the block and preset. Unsupported data stays read-only. Older builds cannot edit the extended format. For rollback restore the matching pre-upgrade world and presets.

## `/spawner info` display

The panel shows the mob type, effective name or `unnamed`, coordinates, equipment, boss mode, scale, cap, delay range and configured drop rows. The chance, count and **[Remove]** controls operate on one row at a time.

<a id="intrinsic-drops-in-spawner-info"></a>

## Authoring drops

Open **Drops / files → Drop table → Add item**. Choose an item, enter a chance from 0–100% and a count from 1–64, then choose **Save row**, **Save loot** and **Apply**. Under **Equipment and enchantments**, **Add drop** next to an occupied armor slot copies its exact stack into an editable row.

Each row rolls independently. Two guaranteed diamond swords yield two stacks of one. An empty table yields no items. Add explicit rows for ordinary mob loot, equipment or special items such as a Wither's Nether Star. This table leaves XP orbs, Trace rewards and naturally spawned mobs alone.

Commands use fractions from 0 to 1. The optional quantity defaults to one.

```mcfunction
/spawner drop intrinsic minecraft:diamond_sword 1.0 2
/spawner drop intrinsic add minecraft:bone 0.25 4
/spawner drop intrinsic clear minecraft:bone
```

The first command creates or updates a row matching the item and count. The second always adds an independent row. The third removes every row for that item. The legacy `default` command has the same effect as `clear`.

| Command | Effect |
| --- | --- |
| `/spawner drop <slot> <chance>` | Copy the configured equipment in that slot to its drop row. Use `armor`, `hands` or `all` for groups of slots. |
| `/spawner drop intrinsic <item> <chance> [quantity]` | Set the chance for an item and count. |
| `/spawner drop intrinsic add <item> <chance> [quantity]` | Add a separate roll. |
| `/spawner drop intrinsic remove <rule_id>` | Remove a specific row. |
| `/spawner drop intrinsic clear <item>` | Remove all rows for this item. |
| `/spawner adjustdrop <slot> <delta>` | Adjust the equipment drop chance. |
| `/spawner adjustintrinsic <item> <delta>` | Adjust the first matching row or create one. |
| `/spawner adjustintrinsicrule <rule_id> <delta>` | Adjust one row's chance. |
| `/spawner adjustintrinsiccount <rule_id> <delta>` | Adjust one row's count. |

Chance adjustments accept −1 to 1. Count adjustments accept whole numbers from −64 to 64. Final counts stay within 1–64.

## Preset file workflow

Files live under `<server_root>/cosmicdungeon/spawner_presets/`. For example, `/spawner preset save Skeleton_Master` writes `Skeleton_Master.json`. Names take 1–64 ASCII letters, digits, underscores or hyphens. Spaces, path separators and reserved device names are invalid. Each file is limited to 256 KiB. If the library exceeds 256 named presets, use commands to address files directly.

An empty directory can be seeded with `Skeleton_Master.json`, `Warden_Trial.json` and `Pillager_Captain_Elite.json`. These examples are partial overlays. See [saved data and migration](Spawners/Spawner_Systems.md#saved-data-and-migration) before editing files manually.

## Spawner preset hotkeys

- **Controls → Cosmic Dungeon** binds the five shortcuts to **Numpad 1–5** by default. Assign files with `/spawner keybind` or the library's **5 shortcuts** page.
- A shortcut targets the block you were looking at within five blocks. The server cancels if your aim or dimension changes and reports the coordinates on success.
- Existing duplicate preset keys repair on load. Controls warns in red on a conflicting assignment, restores the attempted slot's default and resolves any new conflict between presets. An unrelated action can share a restored default.

<a id="spawner-showlabels"></a>

## Developer hover panel

Hover details appear automatically for Developers looking at a spawner. Customize the fields under **Cosmic Dungeon Settings → Cosmic Spawner HUD**. Looking away, opening another screen or showing the debug overlay hides the panel. See [HUD options](Spawners/Spawner_Systems.md#developer-hover-panel) for details.
