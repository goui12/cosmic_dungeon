# Known limitations and troubleshooting

[Offline guides](README.md) · [Playtest checklist](ai/tasks/CD19_PLAYTEST.md) · [Historical change notes](releases/old-update-notes/guide-history.md)

## Gameplay discrepancies

- **AFK warnings and Trace.** The message says Group Split stops for an AFK player. The payout service does not check the AFK flag, so an otherwise eligible member can still receive a share. See [party rewards](DungeonLifecycle/Dungeon_Group_Split.md) and [AFK handling](DungeonLifecycle/Dungeon_AFK_Handling.md).
- **Region flags.** The flag menu says every missing flag denies access. Containers, doors, switches and ordinary spawner breaking actually default to allowed. Check `/region here` and the [region rules](regions/Region_Protection_Guide.md) for the effective permissions.
- **Cthonian Gnawling.** The current entity code leaves its movement goals empty, releases its latch and stops movement. Avoid relying on a latching attack when designing an encounter. See [mob behavior](Mobs/Mob_Behavior_Reference.md).
- **Crystal Creeper.** The amethyst eating goal still uses the vanilla amethyst item mapping. Test custom variants before relying on them.
- **Unavailable classes.** [Metalmancer](Classes/Metalmancer_Help_Guide.md) actions and staff tiers remain incomplete. Neither Metalmancer nor [Deadeye](Classes/Deadeye_Help_Guide.md) can be selected in Dungeon 1.

## When a spawner looks wrong

| Symptom | What to check |
| --- | --- |
| A renamed mob keeps its old name | Compare the block, dimension and mob ID with server log entries marked `[CosmicSpawner][AMBIGUOUS_OWNER]`. Conflicting legacy owners prevent live edits. The cause of the original shared-name incident remains unconfirmed. |
| No replacement spawns after a chunk unload | Living mobs still count while unloaded. A mounted boss frees its slot after every member dies or despawns. See [spawner limits](Spawners/Spawner_Systems.md). |
| A spawner is read-only | Check the field and coordinates in the migration log. Keep the original world and presets together and investigate a copy. |
| A drop has no exact percentage | Conditions, looting and weighted alternatives can affect the result. Use [spawner commands](Spawner_Commands_Features.md) to inspect the distinction between table drops and explicit rules. |

## Builder checks

- For [rift operations](Rifts/Rift_System_Guide.md), confirm the dimension and exact portal coordinates before changing a record. A name alone can be ambiguous.
- For a refused [selector edit](Classes/Class_Selector_System.md), check range, slot bounds and the target block entity.
- If a [snapshot or reset](DungeonLifecycle/Dungeon_Lifecycle_System.md) stops, inspect occupancy, missing paths and pending chunk unloads before trying again. Keep the existing snapshot intact.
