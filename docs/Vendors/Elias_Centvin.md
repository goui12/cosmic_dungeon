# Elias Centvin — weapon supplier

Elias runs the Dungeon 1 weapon supplier. You need Village access and Dungeon 1 NPC tier 2 to open his shop. Purchases and direct shop repairs require at least Cordial [NPC standing](../Factions/NPC_Vendor_Faction.md).

## Equipment and supplies

- Elias sells swords, axes, pickaxes, shields, bows, crossbows, maces and arrows. The trident requires Dragoon.
- Only Dragoons can purchase the repair materials and kits. Use the marked kit for its matching weapon. Chainmail takes iron ingots and shields take spruce planks.
- Check [Elias’s prices and personal stock limits](../Economy/Pricing_Master_List.md#elias-centvin-live-d1-weapon-supplier-pricing) before applying any faction adjustment.

## Direct shop repair services

1. Stand within eight blocks of Elias in the settlement, outside an active dungeon. Hold one supported damaged item in your main hand. Finish any open trade or customer repair first.
2. Use `/repair shop 1`, `/repair shop 2`, `/repair shop 3` or `/repair shop 4` for up to 25%, 50%, 75% or 100% of maximum durability. A bow, crossbow or trident always gets a full repair for one kit. A mace uses one kit per requested increment.
3. Read the Trace quote in chat. Keep the same item in hand, stay in range, close other interfaces and select **Confirm**. If the quote expires or the price changes, request a fresh one.

Elias charges Trace directly. For ordinary repairs choose the fewest increments that cover the damage. The price uses the requested components even when the last increment restores only a few durability points. The default shop multiplier is 2.25 times the component list subtotal, rounded up before the faction adjustment. The quote lasts 600 ticks by default.

A Dragoon’s [personal anvil and nearby customer repairs](../Classes/Dragoon_Repair_Affinity.md) are separate services. The customer repair range defaults to three blocks.

## References

- [Weapon supplier profile](../../src/main/resources/data/cosmicdungeon/vendor_profiles/d1/weapon_supplier.json) (`cosmicdungeon:d1/weapon_supplier`)
- [Direct shop repair rules](../../src/main/java/net/goui/cosmicdungeon/playerclass/dragoon/repair/DirectRepairService.java)
- [Vendor guide](../Vendor.md) and [Elias’s backstory](../NPCs/Elias_Centvin.md)
