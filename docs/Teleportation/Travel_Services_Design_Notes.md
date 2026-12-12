# Travel services

| Goal | Use | Conditions |
| --- | --- | --- |
| Regroup with another player | [Potion of Companionship](../Potions/Potion_of_Companionship_teleportation.md) | Both players must be eligible to travel inside the same active run. |
| Visit the Village and resume the run | [Farrow's Chop](Farrows_Chop.md) | Requires Village access, an owned Raw Chop and a lit campfire in the active Dungeon 1 instance. |
| Follow a route built into a dungeon | [Cosmic Rift](../Rifts/Rift_System_Guide.md) | The server checks membership, destination and the portal's reset setting. |
| Travel to a claimed Inn bed | `/home` | Requires a permanent Inn bond and a valid bed outside an active run. |

## Beluzon and the Village Inn

After unlocking Village access, speak to Beluzon and select **Establish bond**. The default one-time cost is 15 Trace. Confirm within 30 seconds and eight blocks of Beluzon under the default settings. Right-click an approved Inn bed to register your home.

Use `/home` while alive, dismounted and outside an active dungeon run. A safe space beside the bed must be available. The Inn also provides a fallback respawn if your normal spawn point is missing or invalid.

## Developer setup

- Stand outside dungeon worlds and use `/inn region <x1> <y1> <z1> <x2> <y2> <z2>` to define the Inn. Both corners must be loaded. The volume limit is one million blocks.
- Keep both halves of each approved bed inside the Inn. Beluzon needs a native Creaking with the `cosmicdungeon:d1/save_teleport_npc` profile inside the Inn.
- Use `/rd info main_village` to inspect links to the Village. Stand at a safe arrival point and use `/rd move main_village` to change it. Startup creates this destination at the Overworld spawn only when missing.
- Set the bond price in `all_vendors_prices.config`. The server's `CosmicDungeon.config` controls `bondQuoteSeconds` and `bondInteractionRange`.

Other proposed vendor routes and faction travel perks remain planning ideas.
