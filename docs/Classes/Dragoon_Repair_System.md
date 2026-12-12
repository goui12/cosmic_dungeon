# Dragoon repair options

| Goal | How to start | Cost |
|---|---|---|
| Work on your own gear as a Dragoon | **Skills → Anvil** or `/repair anvil` | Normal anvil levels and materials |
| Repair a customer’s gear | **Skills → Repair Affinity** or `/repair nearby` | The Dragoon supplies components. The customer may offer an account fee. |
| Pay Elias for a repair | Hold damaged equipment near Elias in the settlement and use `/repair shop <1–4>` | Quoted Trace price |
| Restore worn Dragoon armor passively | Equip a supported damaged armor piece | One heart per durability point by default |

## Personal anvil

The portable anvil is available immediately. Clear your cursor, finish other trades or repairs and use the action while alive and out of spectator mode. It uses the standard anvil rules and requires no placed block. Closing it returns unused inputs. Keep special repair components for [Repair Affinity](Dragoon_Repair_Affinity.md).

## Elias’s shop

Stay within **eight blocks** of Elias, outside an active dungeon instance, and meet the shop’s access requirements. Hold one supported damaged item in your main hand. For example, `/repair shop 2` requests up to 50% of its maximum durability. Bow, crossbow and trident quotes always cover the full repair.

Check the quoted Trace cost in chat. Keep the same item in hand, close any other interface, clear your cursor and click **Confirm**. The server checks your shop access, item and price again. Request a new quote if the old one expires or changes.

## Passive armor repair

By default, every 15 seconds the server checks a Dragoon’s helmet, chestplate, leggings and boots in that order. Each eligible damaged piece can regain one durability point. Before each piece, health must be above half of maximum **and** greater than the repair cost. The check stops once either condition fails.

## Server settings and recovery

| Setting | Default | Applies to |
|---|---|---|
| `repairLinkRange` | 3 blocks | Distance between Dragoon and customer |
| `repairReadyTicks` | 600 ticks | Deadline to start after both players are ready |
| `repairStepTicks` | 40 ticks | Duration of each quarter repair |
| `passiveRepairPollSeconds` | 15 seconds | Armor check interval |
| `passiveRepairHealthGate` | 0.5 | Required fraction of maximum health |
| `passiveRepairHealthCost` | 2 health points | Health spent per durability point |

Repair invitations and live menus are temporary. The server keeps recovery records for items and payment decisions. After an interruption, follow [cancellation and recovery](Dragoon_Repair_Affinity.md#cancellation-and-recovery).

See the [Dragoon guide](Dragoon_Help_Guide.md) and [class access rules](Class_Restrictions_and_Inventory.md).
