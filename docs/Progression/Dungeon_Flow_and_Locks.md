# Dungeon flow and locks for Developers

Dungeon 1 uses a saved template, a run-specific Watson site, assigned class flags and a shared Bloom hand-in. Check the [run lifecycle](../DungeonLifecycle/Dungeon_Lifecycle_System.md) before changing the template.

## Set up the route

1. In the Dungeon 1 development world, check `/d1 watson status`. Use `/d1 watson goto` to visit an existing marker. To create one, choose an empty location and use `/d1 watson set <x> <y> <z>`. The server rejects a second marker or insufficient room for flag pads.
2. Check the [door and key route](../Doors/Door_and_Key_Systems.md). Make sure the party can reach the correct key before its lock, interact with the required containers and return to Watson. Check both halves of paired doors and double chests against the [region rules](../regions/Region_Protection_Guide.md).
3. Ensure all six spectral Bloom varieties are obtainable in the same run. Leave room around Watson for the party and the assigned wool pads.
4. Check `/world runs dungeon_1`. Once no active or resetting run remains, use `/world save dungeon_1` to publish the template changes for future runs.

## Check the hand-in

A fresh run prepares Watson and the flag pads from the saved marker. Players plant class flags on their assigned pads. Hires plant theirs when their hirer plants. Gathering near a pad can revive fallen hires.

| Symptom | What to check |
|---|---|
| Watson asks for flags | Check each assigned pad, including hired mercenaries. A recent disconnect temporarily delays flag completion. |
| Watson asks the party to gather | All Dungeoneers on the roster must be online, alive, outside spectator mode and in Watson’s dimension within the configured gathering radius, 16 blocks by default. A disconnected member can still be on the roster. |
| Inventory recovery is pending | Finish the outstanding inventory action before interacting again. |
| The run ends in failure | Check the six **distinct** spectral Bloom types in party inventories. A discovery entry, a duplicate or a Lesser Bloom cannot replace a missing type. |

**Interacting with Watson after the checks pass commits the outcome.** Watson takes one of each available spectral variety, even on an incomplete hand-in. Only a complete set restores Watson. See [progression and unlocks](Progression_Factions_and_Unlocks.md) for what persists.

## Rehearse a reset

Use a disposable copy for testing. Verify entry, a failed hand-in and a successful hand-in in separate runs. Check that the next party starts with fresh pads and objectives. Use `/world runs dungeon_1` to inspect cleanup. The [snapshot commands](../DungeonLifecycle/Dungeon_Lifecycle_System.md#relevant-commands) are for world administration. A party can end its own adventure with a [forfeit vote](../PLAYER_GUIDE.md#leaving-a-run).
