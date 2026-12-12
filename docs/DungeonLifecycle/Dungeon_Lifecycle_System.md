# Dungeon lifecycle for Developers

## Runtime model

A **template** is the development world. A **snapshot** is a saved copy used for new adventures. A **run** is the party’s own temporary copy. Several parties can use the same template at once.

The server has ten logical instance slots. Each new run gets unique physical dimensions even when it reuses a slot. Dungeon 1 has a main dimension and a linked Nether. Record the run ID and dimension when investigating a problem.

## What developers should expect

1. At [Tamsin](../NPCs/Tamsin_Vane.md), the leader sets the roster limit and difficulty. When the last human member confirms readiness, the group queues automatically. The first player on the ordered roster is the run leader.
2. The server checks the latest saved snapshot, reserves a slot and copies each required dimension. It sets up the instance’s rift links. Template-bound rifts route members to their own run. Developers outside a run retain access to the template.
3. The Dungeon 1 startup plan applies 36 schematic operations to the **instance**. All must succeed before party registration. The server checks the roster again before entering players. A failed paste leaves player inventories alone and starts cleanup of the unused copy.
4. During play, [Watson’s hand-in](../Progression/Dungeon_Flow_and_Locks.md) determines the shared outcome. A successful forfeit vote ends the run without a Watson reward.
5. On exit, the server settles inventory and recovery work, closes the temporary worlds and retires their files. If retirement cannot finish safely, the slot can remain occupied. The next party receives a fresh copy.

## Operational consequences

- Save changes in the development world. Wand creation and region recording are blocked in temporary runs. Developers can still inspect the inherited [region rules](../regions/Region_Protection_Guide.md) and use Look there.
- You can save with a marked development boss alive. The new run excludes the test group and keeps its spawner armed. Ordinary mobs captured in a snapshot count against the copied spawner’s own limit, including across linked dimensions. Their deaths in the run do not free slots in the template.
- Preserve player data, entity files, saved data, snapshots and presets together in a backup. Do not manually clear occupied worlds or reuse an instance directory after a failed operation.

## Relevant commands

| Command | When to use it |
|---|---|
| `/world runs dungeon_1` | Check active and pending runs before changing the template. |
| `/world save dungeon_1` | Save approved development changes. An active or resetting run blocks the save. |
| `/world saves dungeon_1` | List existing snapshots. |
| `/world reset dungeon_1 [snapshot]` | Restore a selected snapshot or the latest one. This replaces world data. Clear occupants and back up first. |
| `/d1 watson status` | Check Watson’s configured site. |

## Disconnects and recovery

A disconnect does not immediately end the run. Default Dungeon 1 timings are measured in server game time.

- For five minutes after a disconnect, the party cannot newly complete the flag objective.
- After ten minutes offline, the server attempts to remove the disconnected member. Inventory recovery can delay removal. While that player remains on the roster, Watson waits for them to rejoin. Server downtime does not advance these timers.
- A leader can use `/dungeoneer kick <player>` to remove an online member. An unresolved inventory handoff can delay or block removal.
- A visit to Main Village with Farrow’s Chop keeps separate dungeon and outside inventories. After cleanup, players can use `/d1 claim` with free inventory space to retrieve stored belongings.

## Persistence and upgrades

Run records keep their instance slot and physical dimension IDs across restarts. Older records without a slot use a compatibility path that assigns an available slot after a successful refresh. Inspect `/world runs dungeon_1` and the server log if recovery stalls. Restore a matching backup if a downgrade requires an older save format.

## Dungeon AFK handling

An online idle member follows [AFK handling](Dungeon_AFK_Handling.md). See [Group Split](Dungeon_Group_Split.md) for the separate combat reward checks.
