# Economy & Currency Guide

Trace is the balance in your server account. Dungeon rewards, vendor sales, purchases, paid repairs and player trades use the same balance. The [First Trace achievement](../Achievements/Achievements_and_Advancements.md) grants 5 Trace by default.

In lore, Trace consists of stabilized fragments of severed divine attunement recovered from dungeon-bound or attuned beings. Freed NPCs gather it to resist future binding, re-attunement, displacement and enslavement.

## Denominations

The server stores whole Trace. Larger denominations are display units for the same account. For example, a price of `5S 7M` costs 570 Trace.

| Denomination | Trace value |
| --- | ---: |
| Trace | 1 |
| Mark | 10 |
| Seal | 100 |
| Crown | 1,000 |
| Anchor | 10,000 |

## Checking balances and prices

- `/currency balance` shows your balance.
- `/currency value` checks the item in your main hand. `/currency value inventory` checks your inventory. Review the vendor’s itemized quote for the actual payout before selling.
- Developer or console authority is required to inspect another player’s balance or change balances. See [currency commands](../commands/In_Game_Commands.md).

## Death drops and old currency items

With default settings, a balance below 20 Trace incurs no death loss. At 20 or more, the server drops 2% of the balance rounded down, with a minimum of 1 Trace. For example, a balance of 250 drops 5 Trace in a single pickup. The collecting account must have room for the full amount. A drop can despawn like an ordinary item.

If an old Attunement Fragment item triggers a developer review message, pickup is blocked and your balance stays unchanged. The pickup handler leaves the old item in place. Its face value alone cannot establish whether an account has already received credit.

## Dungeon Group Split payouts

In an active Dungeon 1 run, a party member must receive credit for killing an eligible mob from a Cosmic Spawner. The server uses the registered reward or override for that mob or spawner. Mob health and custom names do not set the reward.

[Dungeon Group Split](../DungeonLifecycle/Dungeon_Group_Split.md) divides that pool among online party members in the same instance within 60 blocks by default, excluding spectators and Developers. Before respawn, the distance check uses the member’s recorded death position. Extra whole Trace rotate among eligible members when the pool cannot divide evenly.

## Related topics

- [Pricing Master List](Pricing_Master_List.md) lists default retail prices and daily limits.
- [Vendors](../Vendor.md) explains purchase requirements and sale confirmations.
- [Trading Guide](../Trading/Trading_Guide.md) covers item and currency offers between players.
- [Class Restrictions & Inventory](../Classes/Class_Restrictions_and_Inventory.md) covers class-attuned items.
