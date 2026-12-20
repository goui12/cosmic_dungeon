# Class restrictions and inventory

## Class system behavior

[Six classes](Help_Menu_Classes.md) are selectable in Dungeon 1. The server retains the `metalmancer` and `deadeye` IDs for compatibility. Their presence in a save or registry does not unlock them.

## Class-attuned equipment

The stored class determines access to guarded equipment. Explicit stack attunement takes precedence over intrinsic item rules. Dungeon, tier and Trace labels describe progression or value. The Satchel of Samples has an intrinsic Metalmancer restriction even without those labels. Players can still place class banners for Plant Flags.

A class chest labels equipment, ammo and potions with its class. An existing valid restriction stays with the item. Shared brewing and repair ingredients stay shareable. Check the colored uppercase footer before equipping, shooting, drinking or throwing an item. A class label never binds the item to its first recipient. Use [Trading](../Trading/Trading_Guide.md) to hand it to someone else. Player drops and personal class chests retain their separate protections. See [vendor rules](../Vendor.md) and [currency](../Economy/Economy_and_Currency.md) for valuation.

## Dragoon anvil access

Dragoons can use placed anvils and the personal **Skills → Anvil** action. [Repair Affinity](Dragoon_Repair_Affinity.md) is a separate shared menu. Brewing stands remain Theurgist-only for ordinary players. Developer bypass on placed blocks does not grant the portable anvil action.

## Cosmetic hat slot

The skull-marked slot sits between the character preview and effects in both standard and expanded Survival inventories. A block worn here changes appearance. The helmet still supplies armor and enchantments and takes normal wear. Equipping the first hat earns **Anonymity**. Creative retains its own layout.

## Personal slot chests

For new Dungeon 1 runs, each occupied slot's class chests belong to the player assigned
that slot at entry. This applies to the starting-room schematic and all five later chest
groups. Players of the same class still have separate ownership.

Nearby chests display their owner's name. A non-owner receives a red explanation instead
of a menu. The server checks the UUID when opening and while the menu remains open;
owned chests also reject automated insertion/extraction. Developer status does not bypass
another player's slot ownership. Existing class restrictions still apply to the owner.

Ownership persists through saving, chunk reloads and restarts. Leaving the party does not
shift ownership to someone else. New runs bind fresh pasted chests to their own roster.
Name labels fit within one chest column and use ordinary depth testing, with no floating
entities or extra polling.

Chest items, names, quantities and item components remain authored as-is. Optional
CosmicSlotOwner metadata is separate from inventory data; only that metadata is synchronized
for labels. Existing unbound/template chests retain their previous class/developer rules.
A previously unbound chest gains no retroactive owner. Start a new run to bind the new copies.

See the [task and validation notes](../ai/tasks/slot-chest-ownership-20260926.md).

## Client player replacement

After travel or respawn replaces the client player, the client requests the server’s class snapshot. Standard and expanded inventories keep their native slots. Theurgists and Venefex see their legal potion variants in a single scrollable list alongside Skills.

Players can update ingredient sharing during party assembly and readiness. Entry locks the choice for the queue and run. The server checks each donor’s eligibility at crafting time. The inventory shows sharing status and usage while the run is active.

See [class selection and entry](Class_Selector_System.md) and [achievements](../Achievements/Achievements_and_Advancements.md).
