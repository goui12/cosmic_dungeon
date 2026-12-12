# Cosmic Dungeon offline guides

[Update notes](releases/1.9.0.md) · [Old Update Notes](releases/old-update-notes/README.md) · [Installation](../README.md#install)

Open this file in a Markdown reader with the repository folders together. The guides below use relative links. In game, press **H** for help. Check **Controls** if you changed a key.

## Play

| I want to… | Open |
| --- | --- |
| Start a run with friends or hires | [Player guide](PLAYER_GUIDE.md) · [Tamsin Vane](NPCs/Tamsin_Vane.md) · [Class selector](Classes/Class_Selector_System.md) |
| Choose a class or use a skill | [Classes](Classes/Help_Menu_Classes.md) · [Skills and controls](Classes/Signature_Skills_and_Controls.md) · [Equipment and inventory](Classes/Class_Restrictions_and_Inventory.md) |
| Brew or stack potions | [Ingredients, fuel and stacks](PLAYER_GUIDE.md#potion-crafting-fuel-and-stacks) · [Venefex](Classes/Venefex_Help_Guide.md) |
| Find my party on the map | [Minimap keys and markers](PLAYER_GUIDE.md#cosmic-dungeon-minimap) |
| Repair an item | [Dragoon repairs](Classes/Dragoon_Repair_Affinity.md) · [Repair rules](Classes/Dragoon_Repair_System.md) · [Elias Centvin](NPCs/Elias_Centvin.md) |
| Buy, sell or trade | [Vendors](Vendor.md) · [Trading](Trading/Trading_Guide.md) · [Currency](Economy/Economy_and_Currency.md) · [Prices](Economy/Pricing_Master_List.md) |
| Understand the dungeon objective | [Watson and the Blooms](NPCs/John_Hamish_Watson.md) · [Progression](Progression/Progression_Factions_and_Unlocks.md) · [Achievements](Achievements/Achievements_and_Advancements.md) |
| Check travel and party rules | [Travel items](Travel/Farrows_Chop_and_Beatrixs_Campfire.md) · [Companionship](Potions/Potion_of_Companionship_teleportation.md) · [Party rewards](DungeonLifecycle/Dungeon_Group_Split.md) · [AFK](DungeonLifecycle/Dungeon_AFK_Handling.md) |

### Class guides

[Bogatyr](Classes/Bogatyr_Help_Guide.md) · [Dragoon](Classes/Dragoon_Help_Guide.md) · [Judicator](Classes/Judicator_Help_Guide.md) · [Pyroclast](Classes/Pyroclast_Help_Guide.md) · [Theurgist](Classes/Theurgist_Help_Guide.md) · [Venefex](Classes/Venefex_Help_Guide.md)

### Village guide

[Tamsin Vane](NPCs/Tamsin_Vane.md) · [Beatrix Farrow](NPCs/Beatrix_Farrow.md) · [Elias Centvin](NPCs/Elias_Centvin.md) · [Eon Penrose](NPCs/Eon_Penrose.md) · [Naton Whitlock](NPCs/Naton_Whitlock.md) · [John Hamish Watson](NPCs/John_Hamish_Watson.md)

## Build a dungeon

1. Start with [development worlds, snapshots and runs](DungeonLifecycle/Dungeon_Lifecycle_System.md). Use the [command reference](commands/In_Game_Commands.md) to check syntax and permissions.
2. Define [regions](regions/Region_Protection_Guide.md), [doors and keys](Doors/Door_and_Key_Systems.md) and [rift destinations](Rifts/Rift_System_Guide.md). Temporary runs support region inspection. Create regions in the development world.
3. Configure [spawner presets](Spawner_Commands_Features.md), [ownership and limits](Spawners/Spawner_Systems.md), [mobs](Mobs/Mob_Behavior_Reference.md), [block interactions](Blocks/Block_Interaction_Reference.md) and [Redstone RF](RedstoneRF/Redstone_Signal_Pipeline.md).
4. Check [dungeon flow and locks](Progression/Dungeon_Flow_and_Locks.md), [factions](Factions/Faction_General.md) and [vendor access](Factions/NPC_Vendor_Faction.md). Rehearse the [playtest checklist](ai/tasks/CD19_PLAYTEST.md) in a separate copy.

## Before opening an older world

Back up worlds, player data and preset files together. Finish trades and repairs before switching builds. Test a disposable copy first.

- **Spawner counts.** A cap of zero means unlimited. Each source counts its own living mobs, including unloaded ones. Older mobs enter that count when their chunks next load. Restore saved data and entity files together.
- **Boss encounters.** Saving a development world with a marked test boss keeps the spawner armed for new runs. Ordinary mobs saved in the template count against their own spawner in each run.
- **Old item stacks.** Gusting Bolt converts to an arrow. Shard of the Mad Strider and Fang of the Brute convert to tipped arrows. Gonfalon of Judification and Ensign of the Judicator convert to named paper. Quantities and explicit components carry over. Restore the backup to reverse a saved conversion.
- **Potions.** Matching potions stack to 16 and ordinary water bottles to 99. Existing larger stacks keep their count. Split them or use them before adding more.
- **Unsupported spawner data.** Leave the original intact. Use the logged dimension, coordinates and field to investigate a copy. An `AMBIGUOUS_OWNER` warning identifies conflicting ownership markers.

## Maintain a server or client

[Menu and loading screen](client/Menu_Branding_Assets.md) · [Help menu](Help_Menu.md) · [Metrics history](METRICS_HISTORY.md) · [Known limitations](Known_Bugs.md) · [Source and tests](ai/ARCHITECTURE_INDEX.md) · [Release workflow](CURSEFORGE_RELEASES.md)
