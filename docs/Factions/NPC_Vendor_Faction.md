# NPC standing and shop prices

Your `cosmicdungeon:npc_vendor` standing starts at zero. By default, each eligible Lesser Bloom harvest gives participating party members one point. Killing an assigned vendor or a Watson identified by the run costs the responsible player 26 points. The server can configure both amounts.

| Standing | Tier | Default retail price |
| --- | --- | --- |
| −100 to 4 | Hostile | Purchases and direct shop repairs unavailable |
| 5 to 49 | Cordial | 110% of list price |
| 50 to 99 | Warmly | List price |
| 100 | Ally | 90% of list price |

The server applies the multiplier once to the subtotal and rounds to the nearest whole Trace, rounding halves up. A positive price costs at least one Trace. For example, a bow listed at 264 Trace costs 290 at Cordial, 264 at Warmly or 238 at Ally. The server can adjust these multipliers in the `NpcFaction` settings.

## Locked shops and offers

- The shop checks village access, NPC unlock tier and any required faction tier before opening.
- Each purchase also checks NPC retail standing, the configured price, remaining personal stock and any class, progression or faction requirement. An offer that requires a faction tier needs a registered faction ID on the profile.
- Selling uses a separate buyback quote. The player’s retail multiplier does not set the payout.

See [vendor profiles and access](../Vendor.md#access-gates), [default prices](../Economy/Pricing_Master_List.md), [Watson standing](Faction_General.md) and the [NPC faction service](../../src/main/java/net/goui/cosmicdungeon/faction/NpcFactionService.java).
