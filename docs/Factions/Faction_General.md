# Faction standing

Each player has two independent standing scores. Use `/faction list <your_name>` to see both, or `/faction get <your_name> cosmicdungeon:npc_vendor` to check shop standing. Developers and the console can inspect other players and use `/faction set` or `/faction add`.

| Faction | Starting value | Range | What to check |
| --- | ---: | ---: | --- |
| `cosmicdungeon:npc_vendor` | 0 | −100 to 100 | [Shop access and retail prices](NPC_Vendor_Faction.md) |
| `cosmicdungeon:jhw` | 80 | 0 to 500 | Watson standing and any profile that explicitly requires it |

## Watson standing

| Tier | Score |
| --- | ---: |
| Hostile | 0–59 |
| Suspicious | 60–139 |
| Indifferent | 140–219 |
| Cordial | 220–299 |
| Favorable | 300–379 |
| Warmly | 380–459 |
| Ally | 460–500 |

Village access, dungeon NPC unlock tiers and faction scores are separate checks. A high Watson score alone cannot unlock a shop. See [progression and unlocks](../Progression/Progression_Factions_and_Unlocks.md) and [faction definitions](../../src/main/java/net/goui/cosmicdungeon/faction/FactionDefinitions.java).
