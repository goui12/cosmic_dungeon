# Progression, factions and unlocks

## D1 collectibles and unlocks

Dungeon 1 tracks three kinds of progress separately.

| Goal | What counts | Where to check |
|---|---|---|
| Restore John Hamish Watson | All six spectral Bloom varieties across the party’s inventories when you hand them in. Plant the flags and gather near Watson first. | [Dungeon objectives](../PLAYER_GUIDE.md#dungeon-objectives-doors-and-progression) |
| Unlock NPC tiers | Cumulative Lesser Bloom credit from successful runs. Tiers 1 through 4 unlock at 5, 10, 15 and 20. | `/progression get <your_name>` |
| Track personal history | Completed adventures and actual harvest and kill totals credited on successful runs. | `/d1 stats` |

A successful hand-in unlocks Village access and the completion advancement for the selected difficulty and all lower difficulties. The first success earns 1,000 Trace and the first failed hand-in earns 10 Trace. Each award is personal and pays once. A forfeit pays neither award.

## Watson blooms vs. Lesser Blooms

Watson needs **Quiet Assurance**, **Gentle Lies**, **Waning Mercy**, **Constricting Bonds**, **Unspoken Resignation** and **Elegy**. Carry one of each in the party before starting the [hand-in](Dungeon_Flow_and_Locks.md#check-the-hand-in). Spectral Blooms are a fresh objective in each run.

Harvesting an original Lesser Bloom credits eligible active members inside the instance. Each location counts once per run. Placing another flower or dropping and picking up the same item does not earn another harvest. A personal pickup for the [tutorial](../Achievements/Achievements_and_Advancements.md#dungeon-1-tutorial) is a separate event.

On success the game rounds each player’s positive harvest credit **up to a multiple of five** for NPC progression. For example, six credited harvests add ten to that player’s progression count and six to the successful-run harvest statistic. Zero stays zero.

## Factions

Use `/faction list <your_name>` to see standings. Two different tracks apply.

- `cosmicdungeon:npc_vendor` ranges from −100 to 100. Eligible Lesser Bloom harvests increase this standing. Killing an assigned vendor or the marked Watson can decrease it.
- `cosmicdungeon:jhw` uses a separate 0–500 scale. Its value does not set the retail price.

## Vendor access gates

Check `/faction get <your_name> cosmicdungeon:npc_vendor` for NPC standing. Hostile standing (below 5) blocks retail purchases. Default price multipliers are 1.10 for Cordial (5–49), 1.00 for Warmly (50–99) and 0.90 for Ally (100). The server can configure these prices.

A vendor or individual offer can also require Village access, a class, an unlock tier or another condition. Check the displayed reason and [vendor access gates](../Vendor.md#access-gates). The progression readout also lists Cavern Residue and the Dungeon 2 NPC tier.

## Related topics

- [Faction overview](../Factions/Faction_General.md) and [NPC standing](../Factions/NPC_Vendor_Faction.md)
- [Achievements and advancements](../Achievements/Achievements_and_Advancements.md)
- [Command reference](../commands/In_Game_Commands.md)
