# Dragoon Repair Affinity

For your own equipment, open **Inventory → Skills → Anvil** or use `/repair anvil`. To repair another player’s equipment, choose **Repair Affinity** or use `/repair nearby`. Both actions are available from the start.

## Live behavior

1. **Dragoon** — Click an eligible customer in chat or use `/repair <player>`. The explicit form `/repair invite <player>` also works.
2. **Customer** — Accept or decline within 30 seconds using the chat buttons, `/repair accept <dragoon>` or `/repair deny <dragoon>`.
3. **Customer** — Place one damaged item in the repair slot or click a worn piece in the top row. Click its original slot again to put it back before Ready. After repair it returns to that slot if available, otherwise use the normal item recovery process. Choose **Light** (25%), **Standard** (50%), **Heavy** (75%) or **Full** (100%). Use the Mark and Trace buttons to offer an optional labor fee. Only you can move the item. The Dragoon supplies the repair materials from their inventory.
4. **Both players** — Review the amount, materials and fee. When both select **Ready**, the server reserves the materials and fee. The Dragoon must start the repair within 30 seconds by default.
5. **Dragoon** — Click **Repair**. Each quarter of maximum durability takes two seconds by default. The customer retains the item. The server settles the fee and consumes the materials on successful completion.

Stay alive, in the same dimension, within **three blocks** by default and out of spectator mode. Keep the repair screen open through completion. Neither participant can trade during the service.

## Supported repairs

The table applies to shared repairs. The supported armor slots are helmet, chestplate, leggings and boots. Supported tiered weapons and tools are swords, axes, pickaxes and shovels.

| Equipment | Material per 25% of maximum durability |
|---|---|
| Wooden | Oak planks |
| Stone | Cobblestone |
| Leather armor | Leather |
| Gold | Gold ingot |
| Copper | Copper ingot |
| Chainmail or iron | Iron ingot |
| Diamond | Diamond |
| Netherite | Netherite ingot |
| Shield | Spruce planks |
| Mace | Mace Repair Kit |
| Bow, crossbow or trident | One matching Repair Kit covers the entire repair |

Bow, crossbow and trident repairs always use all four increments for one kit. A mace uses one kit per selected increment. For other equipment, select one to four increments. Repairs stop at maximum durability.

Ordinary unmarked raw materials can qualify. Weapon kits must carry the matching repair marker. A spare weapon or a renamed item cannot substitute for a kit. Components must be undamaged, unenchanted and free of protected item identity. Hoes, elytra, fishing rods, unbreakable equipment and unlisted modded items are unsupported.

## Cancellation and recovery

Use `/repair cancel` to end an active repair. Closing the menu, moving out of range, dying or disconnecting interrupts the session. Automatic cleanup stays quiet when no repair is active.

A canceled repair releases the reservation. If an item is still due, make room in your inventory, close other menus, empty your cursor and use `/repair claim`. The server checks the saved transaction before returning items.

See [Dragoon repair options](Dragoon_Repair_System.md) for portable anvils, passive armor repairs, shop service and server settings.
