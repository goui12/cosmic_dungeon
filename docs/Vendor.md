# Vendor

Right-click an assigned shopkeeper to open their shop. A locked shop explains which requirement you are missing. Purchases and sales use your [Trace account](Economy/Economy_and_Currency.md).

## Buying items

Use the arrows or mouse wheel to browse **Vendor Selling** on the left. Check the price shown on the row, then select **Buy**. The server checks the price, access, stock, balance and delivery before completing a purchase.

A **LOCKED** row can reflect an offer requirement, depleted personal stock or unavailable pricing. Your [NPC standing](Factions/NPC_Vendor_Faction.md) affects retail prices. See the [price list](Economy/Pricing_Master_List.md) for each offer’s base price, class restrictions and daily limit.

## Selling your items

The **Inventory (scroll)** pane on the right lists stacks eligible for a quote. Hover for item details. Click a stack to select it, then click it again to deselect it. You can select several stacks. **Selected Value** and **Inventory Value** preview the payouts.

| Action | What the quote includes |
| --- | --- |
| **Sell Selected** | The selected stacks, including any approved zero-Trace items |
| **Sell All** | Every approved stack with a positive payout, including stacks off screen |

Review every page of the quote. **Confirm sale** removes the listed items and deposits the total. **Confirm surrender / sale** also gives away any listed zero-Trace items without payment. You can back out before confirming.

Each quote works once and expires after 600 server ticks by default, about 30 seconds at normal speed. If an item or price changes, request a fresh quote. The server checks the shop, the quoted slots and the available account capacity again before completing the sale.

## Vendor entity shells

- `/vendor spawn <profileId>` creates the profile at your position and replaces its previous NPC. Beluzon (`save_teleport_npc`) defaults to a native Creaking. Other profiles default to villagers.
- `/vendor spawn <profileId> <mobType>` chooses another compatible shell, such as `/vendor spawn general_supply_vendor horse`. Short vanilla IDs mean `minecraft:<id>`. Full modded IDs are accepted. Beluzon requires `minecraft:creaking`.
- Successful `/vendor assign <profileId>` also makes the selected mob the current NPC for that profile. Both placement commands require developer authority.
- Identity is the stable profile ID and UUID. A loaded previous copy despawns, including in another dimension. An unloaded copy is rejected when its chunk loads. A refused new spawn preserves the previous NPC.
- The first loaded legacy binding is adopted automatically. Later duplicates cannot replace it. An explicit spawn or assignment chooses the intended current copy. Clearing a binding leaves a retirement marker so old copies cannot return.
- Personal unlocks, balances, purchases and Inn bonds remain independent of the NPC UUID. Regions, boundaries and coordinates remain authored in-game. See [in-game NPC placement](ai/D1_IN_GAME_NPC_PLACEMENT_2026-09-20.md).
- Assigned vendor shells show the vendor profile display name as a bold bright neon-green overhead name, are persistent, invulnerable, and have AI disabled so they stand still instead of roaming.
- Vendor opening and transaction validation are server-authoritative for any assigned mob shell, so client-side screen/network behavior continues to use the spawned entity id and cannot bypass distance, access-gate, profile, or buyback validation.

## Vendor profile authoring

Define each profile under `data/cosmicdungeon/vendor_profiles/<path>.json`. Keep full namespaced profile IDs and offer IDs stable. Commands accept unambiguous short aliases. Check the server log for rejected profiles.

- Set the retail price for the profile and offer in `all_vendors_prices.config`. A missing entry locks the offer and `-1` disables it. The JSON `cost` field alone cannot enable a purchase.
- Set `maxPurchasesPerPlayer` to a positive integer to limit successful purchases of that offer by each player per Overworld day. Buying one offer leaves the others available. The older `maxUses` field does not set this limit.
- Set `result.count` for the number delivered per purchase. Optional `result.maxStackSize` sets a positive stack limit on the delivered stack within Minecraft’s supported range. Daily purchase limits and stack capacity are independent.

## D1 vendor profiles

These profiles all use the `cosmicdungeon:d1/` prefix. The shops require Village access.

| Profile | NPC | Service |
| --- | --- | --- |
| `weapon_supplier` | [Elias Centvin](Vendors/Elias_Centvin.md) | Tier 2 weapons and tools, Dragoon-only trident and repair materials, and paid repairs through `/repair shop` |
| `general_supply_vendor` | [Naton Whitlock](NPCs/Naton_Whitlock.md) | Tier 1 flint and steel, torches, food and buckets |
| `food_vendor` | [Beatrix Farrow](NPCs/Beatrix_Farrow.md) | Raw foods and one personal Raw Farrow’s Chop at a time. Cooked Chops and the campfire are unavailable for purchase. |
| `brewing_store` | [Eon Penrose](Vendors/Eon_Penrose.md) | Tier 3 brewing ingredients, equipment and potions with class requirements on selected offers |
| `d1_nether_gritch_of_the_barter_pit` | Gritch of the Barter Pit | Tier 1 golden carrots and glistering melon slices |
| `save_teleport_npc` | Beluzon | Separate Inn service with a one-time bond of 15 Trace by default |

Use `/vendor profile d1/weapon_supplier` to inspect a profile or `/vendor spawn d1/food_vendor` to place a shopkeeper. See the [vendor commands](commands/In_Game_Commands.md).

## Access gates

The server checks Village access, NPC progression and required faction standing before the shop opens. Use `/vendor access <profileId>` to test your own access. Buying and direct shop repairs also require at least Cordial NPC standing. A player who can open the shop can still request buyback quotes separately.

## Offer-level gates

- `requiredClasses` accepts canonical class IDs such as `["theurgist", "judicator"]`. Missing or empty lists allow any class. Unknown IDs fail validation.
- `requiredProgressionFlag` supports `village_access`. Use `requiredNpcTier` to require an NPC unlock tier for a particular offer.
- `requiredFactionTier` uses the profile’s `requiredFaction`. Without a faction ID the offer stays locked. An invalid or unregistered faction ID causes the loader to reject the profile.

The server rechecks offer requirements at purchase time.

## Pricing and buyback authoring notes

Retail prices and buyback values are configured separately. [VendorPricingService](../src/main/java/net/goui/cosmicdungeon/economy/pricing/VendorPricingService.java) checks item restrictions and trusted item identity. Renaming an ordinary item cannot grant a named Dungeon 1 reward’s special value. Catalog values can change with enchantments, curses and price ceilings. Each stack contributes its own quoted value with no complete-set bonus.

See [pricing sources](Economy/Pricing_Master_List.md#pricing-sources) and [progression and unlocks](Progression/Progression_Factions_and_Unlocks.md).

## NPC lore links

Read the NPCs’ stories in their individual guides.

- [Naton Whitlock](./NPCs/Naton_Whitlock.md)
- [Elias Centvin](./NPCs/Elias_Centvin.md) and [Elias vendor details](./Vendors/Elias_Centvin.md)
- [Eon Penrose](./NPCs/Eon_Penrose.md) and [Eon vendor details](./Vendors/Eon_Penrose.md)
- [Beatrix Farrow](./NPCs/Beatrix_Farrow.md)
- [Tamsin Vane](./NPCs/Tamsin_Vane.md)
- [John Hamish Watson](./NPCs/John_Hamish_Watson.md)
