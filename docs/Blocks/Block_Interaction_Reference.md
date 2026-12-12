# Block interactions for dungeon builders

Block IDs below use the `cosmicdungeon:` namespace. Test the finished room as a Dungeoneer as well as a Developer. The two ranks have different permissions.

## Dungeon controls

| Block | How it works |
| --- | --- |
| [`class_selector_block`](../Classes/Class_Selector_System.md) | Developers can configure the rift destination, player count and Tamsin placement. Dungeoneers speak with [Tamsin Vane](../NPCs/Tamsin_Vane.md) to choose a class and group. |
| [`cosmic_mob_spawner`](../Spawners/Spawner_Systems.md) | A Developer can use `/spawner edit` within five blocks. Shift + right-click copies held equipment. Ordinary spawners and boss encounters have separate protection rules. |
| [`redstone_transmitter` and `redstone_receiver`](../RedstoneRF/Redstone_Signal_Pipeline.md) | Send and receive redstone signals on a configured channel. |
| [`cosmic_rift` and `cosmic_rift_tile`](../Rifts/Rift_System_Guide.md) | Provide rift placement and destination routing. |
| [`infinite_dispenser`](#infinite-dispenser) | Selects the first eligible stack on a redstone pulse and leaves the stack intact. |
| Class chests, such as `dragoon_chest` | A chest bound to a party slot checks ownership first. Dungeoneers must also meet the class requirement. |
| [`beatrix_campfire`](../Travel/Farrows_Chop_and_Beatrixs_Campfire.md) | Use a raw Farrow's Chop on the lit campfire to start the dungeon exit and return-item process. |

## Region protection

Inside protected regions, containers, doors, redstone controls and ordinary spawner breaking default to allowed. Explosion damage to blocks, mob griefing, fire spread and burning default to denied. Apply explicit restrictions to rooms with sensitive controls. Use `/region here` to inspect the deciding rules. [Region protection](../regions/Region_Protection_Guide.md) explains inheritance and exceptions.

- Double chests and linked doors check both halves. Test both sides when the pair crosses a region boundary. A denied door interaction leaves the lock and key intact.
- An allowed storage interaction can succeed even while the player holds a building block. Placement is checked separately. Other access checks, including class and ownership, still apply.
- A qualified Pyroclast can destroy an exposed ordinary spawner even where ordinary explosion damage to terrain is disabled. An explicit spawner denial still protects it. Boss and read-only spawners remain protected from this ability.
- `region_ghost_glass` is a visual helper without a BlockItem. The Region Look overlay draws temporary walls and outlines without filling the world with blocks.
- `barrier_block` is unbreakable through normal mining and has no loot table.

## Infinite Dispenser

The dispenser has nine slots. Power at the dispenser or the block above schedules one activation four ticks later. Remove power before the next pulse. The dispenser searches slots in order, so an eligible stack in an earlier slot takes precedence on every activation.

- Regular, tipped and spectral arrows fire without allowing pickup.
- Vanilla and modded spawn eggs using `SpawnEggItem` attempt to spawn their mob in the adjacent block in front of the dispenser.
- The `cosmicdungeon:infinite_shootables` item tag can make additional stacks eligible for selection. A new item still needs firing behavior in code. A selected item without a supported action gives failure feedback.

## Encounter and decorative blocks

The spectral Bloom family includes the Lesser Bloom and potted variants. The colored amethyst family includes solid blocks, budding blocks, buds, clusters and lit variants. A [Crystal Creeper](../Mobs/Mob_Behavior_Reference.md) looks for dropped amethyst shards when feeding.
