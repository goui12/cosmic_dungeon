# Class selector and dungeon entry

## System behavior

1. Meet Tamsin Vane and choose **Bogatyr, Dragoon, Judicator, Pyroclast, Theurgist or Venefex**. The selector hides None, Metalmancer and Deadeye. A missing, unknown or disabled class cannot enter.
2. Assemble the party. The player who creates the group leads it. Each player may reserve one mercenary if space and funds allow. Players and hires share the Dungeon 1 limit of six spots. A smaller group can start without filling every slot.
3. Each player chooses **Yes** or **No** for group resources. **Always contribute** remembers consent for future groups. Ready alone does not grant access to personal supplies.
4. The leader selects **Begin ready check**. The final valid **Ready** closes outstanding trades and queues entry. Unresolved trade recovery can delay entry. Changing the roster or class requires another ready check.

The roster determines slot order. The leader occupies the first slot, followed by other players in join order and then hired mercenaries. Readying first gives no priority. The server checks the roster and hire fees again before entry.

## Developer interactions

Configure the selector with the Developer rank within 16 blocks of it, measured by adding the absolute X, Y and Z offsets. Use the selector block’s coordinates in place of `<x> <y> <z>`. The initial limit is three. Use values from one to six for Dungeon 1. Set the capacity before assigning higher slots.

| Task | Command |
|---|---|
| Inspect slot assignments | `/classselector ui dest <x> <y> <z>` |
| List destinations for a slot | `/classselector ui destslot <x> <y> <z> <slot>` |
| Configure capacity interactively | `/classselector ui players <x> <y> <z>` |
| Set capacity | `/classselector players set <x> <y> <z> <count>` |
| Assign a slot | `/classselector destslot set <x> <y> <z> <slot> <destination>` |
| Clear a slot | `/classselector destslot clear <x> <y> <z> <slot>` |
| Set the fallback | `/classselector dest set <x> <y> <z> <destination>` |
| Remove the fallback | `/classselector dest clear <x> <y> <z>` |

Use a registered destination. Enclose names containing spaces in double quotes. An empty slot assignment uses the fallback. An invalid assignment blocks entry. Check every occupied slot, including those for hires, and keep destinations within the chosen dungeon template.

## Related dungeon lifecycle systems

Dungeon 1 prepares six schematic groups with six slot operations each. Unused slots receive the `blankslot` token. All 36 operations must complete before the run is registered and the party travels. [Personal slot chests](Class_Restrictions_and_Inventory.md#personal-slot-chests) bind to the assigned roster at entry.

The active run’s leader can use `/dungeoneer kick <player>` to remove a member. The server restores the removed player’s pre-run state and takes them out of the run. See [Dungeon AFK handling](../DungeonLifecycle/Dungeon_AFK_Handling.md) for the inactivity timer and kick prompt.

## Development spawners and startup diagnostics

Cosmic Spawners upgrade when their chunks naturally load in the development main
overworld or registered dungeon template dimensions. Owned instance worlds never
perform this migration. Previously unloaded chunks are handled when visited, with
no forced chunk loading. Supported presets retain authored fields and unknown components. Unsupported
records stay read-only. Check the migration log for the affected block and field.

After visiting/upgrading or editing the required development chunks, the developer
must explicitly run `/world save dungeon_1` (or the matching dungeon). No migration
or adventure start saves a snapshot automatically. An old instance snapshot emits
a bounded developer notice explaining this action and remains compatible.

`[DungeonStartupTiming]` reports snapshot copying, world opening, synchronous
chunk access (cached hits, initialization and waits), schematic load/paste,
chest binding, migration, wolf admission, run registration, mercenary admission
and teleport attempts. Nested times overlap; do not sum them. Failed phases retain
their timings. These measurements do not change readiness, save or teleport order.
