# Dungeon 1 vendor price list

All prices below are **base retail prices in Trace per item**. Use the price in your shop window for the final cost. Server settings can change these defaults. At Cordial standing a player pays 110%, at Warmly 100% and at Ally 90%, rounded to the nearest Trace. Hostile players cannot buy. [NPC standing](../Factions/NPC_Vendor_Faction.md) and the shop’s own access gates apply separately.

**Daily limit** counts purchases of each individual offer by one player. Stock refreshes as the Overworld advances to a new day. Buying one wooden sword leaves the stone sword available. Inventory stack limits are separate.

## Elias Centvin live D1 weapon-supplier pricing

See [Elias Centvin](../Vendors/Elias_Centvin.md) for the repair service and shop requirements.

| Material | Sword | Pickaxe | Axe | Daily limit per offer |
| --- | ---: | ---: | ---: | ---: |
| Wooden | 60 | 72 | 72 | 1 |
| Stone | 96 | 120 | 120 | 1 |
| Golden | 192 | 216 | 216 | 1 |
| Copper | 300 | 372 | 372 | 1 |
| Iron | 588 | 744 | 744 | 1 |
| Diamond | 684 | 864 | 864 | 1 |
| Netherite | 828 | 1,056 | 1,056 | 1 |

| Item | Trace | Daily limit | Class |
| --- | ---: | ---: | --- |
| Shield | 288 | 1 | Any |
| Bow | 264 | 1 | Any |
| Crossbow | 432 | 1 | Any |
| Mace | 720 | 1 | Any |
| Trident | 696 | 1 | Dragoon |
| Arrow | 2 | 64 | Any |

### Dragoon repair material prices

All these offers require Dragoon. The kit rows supply marked repair components. A weapon with the same appearance cannot substitute for a kit.

| Component | Trace | Daily limit |
| --- | ---: | ---: |
| Oak planks | 2 | 16 |
| Spruce planks | 5 | 16 |
| Cobblestone | 3 | 16 |
| Leather | 2 | 16 |
| Gold ingot | 4 | 16 |
| Copper ingot | 8 | 16 |
| Iron ingot | 12 | 16 |
| Diamond | 18 | 16 |
| Netherite ingot | 22 | 16 |
| Mace repair kit | 18 | 16 |
| Bow repair kit | 8 | 4 |
| Crossbow repair kit | 14 | 4 |
| Trident repair kit | 36 | 4 |

## Naton Whitlock live D1 general supply pricing

| Item | Trace | Daily limit |
| --- | ---: | ---: |
| Flint and steel | 36 | 5 |
| Torch | 2 | 5 |
| Bread | 3 | 20 |
| Baked potato | 3 | 20 |
| Cooked chicken | 4 | 20 |
| Apple | 2 | 20 |
| Carrot | 2 | 20 |
| Bucket | 60 | 1 |

## Beatrix Farrow live D1 food-vendor pricing

| Item | Trace | Daily limit |
| --- | ---: | --- |
| Potato or kelp | 2 each | 20 per item |
| Raw beef, chicken, rabbit, porkchop, mutton, cod or salmon | 3 each | 20 per item |
| Raw Farrow’s Chop | 2,000 | One Chop owned at a time |

Only the owner can sell back an unpowered Raw Chop, for 1,600 Trace by default. A cooked or bound Chop cannot be sold back. A Chop in storage or pending recovery can prevent another purchase.

## Eon Penrose Brewing Store pricing

See [Eon Penrose](../Vendors/Eon_Penrose.md) for shop requirements and the separate list of planned Dungeon 2 stock.

| Item | Trace | Daily limit | Class |
| --- | ---: | ---: | --- |
| Nether wart | 24 | 20 | Any |
| Sugar | 2 | 20 | Any |
| Spider eye | 10 | 20 | Any |
| Fermented spider eye | 11 | 20 | Any |
| Magma cream | 9 | 20 | Any |
| Glistering melon slice | 24 | 20 | Any |
| Blaze powder | 6 | 20 | Any |
| Ghast tear | 24 | 20 | Any |
| Redstone dust | 5 | 20 | Any |
| Glowstone dust | 8 | 20 | Any |
| Gunpowder | 6 | 20 | Any |
| Dragon’s breath | 36 | 20 | Any |
| Glass bottle | 6 | 20 | Any |
| Brewing stand | 96 | 1 | Theurgist |
| Cauldron | 60 | 1 | Theurgist |
| Potion of Night Vision | 36 | 20 | Any |
| Potion of Fire Resistance | 48 | 20 | Any |
| Potion of Healing | 24 | 20 | Theurgist or Judicator |
| Splash Potion of Healing | 36 | 20 | Theurgist or Judicator |
| Potion of Healing II | 48 | 20 | Theurgist |
| Potion of Regeneration | 48 | 20 | Theurgist |
| Lingering Potion of Healing | 60 | 20 | Theurgist |

## Other services

- **Gritch of the Barter Pit** lists golden carrots for 120 Trace and glistering melon slices for 24 Trace. Neither offer has a daily purchase limit.
- **Beluzon** charges a one-time Inn bond of 15 Trace by default. This uses the Inn service’s own quote.

## Pricing sources

- The [stock profiles](../../src/main/resources/data/cosmicdungeon/vendor_profiles/d1) define item results, class gates and purchase limits. [VendorPricesConfig](../../src/main/java/net/goui/cosmicdungeon/config/VendorPricesConfig.java) sets the retail defaults for `all_vendors_prices.config`. A profile’s JSON cost alone cannot enable a purchase.
- [Buyback quotes](../Vendor.md#pricing-and-buyback-authoring-notes) use separate purchase values. For example, the default iron sword lists at 588 Trace. A starting buyback value of 490 Trace can change with item properties and pricing limits.
- Players negotiate [trade offers](../Trading/Trading_Guide.md) and [Dragoon labor fees](../Classes/Dragoon_Repair_Affinity.md) independently.
