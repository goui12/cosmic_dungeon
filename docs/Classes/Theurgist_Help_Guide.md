# Theurgist Help Guide

Class ID: `theurgist`. Enabled for Dungeon 1.

A healer-alchemist who balances care and chemistry. Use mace/bow and Theurgist-attuned gear; beneficial potion work and successful support contribute to the appropriate passive skills. Mending Sting and Verdant Jolt provide regenerative aid. The authored restorative arrows named Scintilla Vitalis and Lux Vitalis heal living targets and harm undead; these arrows are separate from the max-health potions below. Read actual item effects and server values rather than assuming every named arrow is an ordinary damage arrow.

Your positive thrown potions aid allies and their companions and do not affect hostile mobs, including healing damage against undead. Restorative class arrows have their own rules.

The **Potions** list appears automatically beside inventory. Only Theurgists may interact with brewing stands; valid brews finish rapidly under the server's instant-brewing setting while the stand is open. The stand still needs a valid recipe and fuel. Eon Penrose sells class-gated brewing equipment and advanced healing stock.

**Resurrect...** is available immediately in your inventory; its default shortcut is **Alt+4**. Opening the picker does not cast. Choose a dead teammate in the same active run. They have 60 seconds to accept or decline on the death screen. A successful accepted resurrection returns them to their latest recorded death location with five seconds of protection and the existing recoverable-inventory handling. It does not recreate destroyed or missing physical drops.

Player resurrection costs no items or currency and starts a **180-second cooldown only after success**. Declined, expired, stale, or failed offers start no cooldown. The cooldown survives death, reconnect, and run cleanup; server downtime pauses this game-time cooldown. Party hover and the death screen show each caster's readiness, cooldown, or reason for unavailability. Mercenary Theurgists retain their separate Positive Potions level-10 resurrection unlock and their displayed cooldown rules.

## Inventory brewing

You start with the **Bloomgrave Sling**. Scroll over its slots to find ghast tears, golden carrots and turtle shells. Hover a silhouette for the ingredient name. Shift-click to store one stack per ingredient, including water bottles. The fuel slot holds blaze powder. Keep brewed potions in your normal inventory.

Your recipes consume pouch stock first, then loose ingredients, then consenting party supplies. A class switch returns your items. Make room and use `/d1 recover` for overflow.

Theurgists and Venefex craft from the **Potions** list during an active Dungeon 1 run. Hover a potion for effects, duration and custom stat bonuses. Hover a small icon for the ingredient’s name. Each row lists the starting bottle, ingredients in brewing order and any fresh fuel for **one** brew. If you have a usable intermediate potion, the recipe can skip completed steps. If you lack that bottle, check the full recipe from water.

| Ingredient count | Meaning |
|---|---|
| Green | You have enough. |
| Blue | An eligible teammate who opted in can cover the shortfall. |
| Yellow | You have some but still need more. |
| Red | You have none and the party cannot cover it. |

A pink row shows the route missing the fewest items. Star a variant to pin it for this profile and class. Brewable recipes come first within favorites and within the remaining list. A Max Health star follows the highest unlocked rank.

- **Click** crafts one potion onto a compatible cursor. **Shift-click** crafts one into your inventory, checking the hotbar first. A blocked destination spends nothing.
- Supplies come from your inventory first, then eligible party contributions. Counts show alternatives that may draw from the same ingredients. The server checks supplies on each click.
- Identical drinkable, splash or lingering potions stack to **16**. Ordinary water bottles stack to **99**. Names, effects and other components must match. Each use consumes one potion. Drinking returns one glass bottle.
- The gold gauge shows saved charges. Each remaining brewing step costs one charge. One blaze powder supplies **20 charges**. A recipe such as Strength can require powder both as fuel and as an ingredient.
- Loose blaze powder fills the fuel slot first. You can move it into ordinary storage. Place blaze rods there to turn each whole rod into two powder while space allows. Leaving a brewing class returns stored powder to inventory. For overflow, make room and use `/d1 recover` in the same inventory context.

## Max-health potions

Your **Positive Potions** level selects one named max-health potion in the inventory Potions list. It costs exactly the same ingredients and fuel as standard Splash Healing at every rank. Starting from water, use nether wart, a glistering melon slice, gunpowder and three brewing charges. Supported intermediate bottles skip completed steps. Only your highest unlocked rank is craftable. Existing lower-rank bottles remain usable.

| Positive Potions level | Potion | Extra max health |
|---|---|---|
| 0 | Scintilla Vitalis | 10% of base health |
| 25 | Favilla Vitas | 15% |
| 35 | Tepor Sanans | 20% |
| 42 | Flamma Vitalis | 25% |
| 50 | Lux Vitalis | 30% |
| 55 | Radius Sanans | 35% |
| 59 | Stella Sanans | 40% |
| 63 | Aurora Reficiens | 45% |
| 66 | Balsamum Solis | 50% |
| 68 | Fulgor Vitae | 55% |

A splash grants the full **45 minutes** to the caster and same-party players, mercenaries and allied wolves within **10 blocks of impact** in the active dungeon. It raises maximum health without healing. A stronger rank replaces a weaker rank; equal or weaker potions cannot stack, refresh the timer or earn support progress. Expiry removes the extra maximum and clamps current health if necessary. Buff time follows normal Minecraft effect ticking. An unlocked rank is announced to dungeoneers in that instance.

Theurgists can brew beneficial potions and the drinkable form of Turtle Master. The extra class potion bonus begins at Positive Potions level 25 and follows the server’s configured limits. The percentages above apply only to max health.

Theurgist mercenaries brew and throw only **Healing and max health**. Their quality and cooldown bonuses begin at Positive Potions level 25. Below that level they throw standard Healing. From level 25 onward they have a chance to throw stronger Healing. A max-health throw uses the mercenary's current rank. Old supplies remain stored, but unsupported potions cannot be used or block the useful-stock cap. Resurrection retains its existing progression and cooldown.

## Shared rules and controls

See the [current player guide](../PLAYER_GUIDE.md) for party sharing, crafting/fuel/stacks, gear ownership, trading, progression and travel. [Controls](../PLAYER_GUIDE.md#controls-and-passive-progression) lists defaults and rebinding. The inventory class-name link opens this class in the H guide.

## Mercenary participation and healing

Mercenary kills from one Cosmic Spawner share a party counter. The hirer receives a private warning at **30** and refusal at **40**. The restriction includes melee, arrows, fireworks, charged area abilities, harmful potions and mercenary wolves. Other spawners and ordinary hostiles remain eligible.

To restore help, walk at least one block and actually damage enemies from that spawner. The movement must be recent (within ten seconds); simply looking, jumping vertically or being pushed does not prove walking. A party-player death resets all spawner counters. Reconnecting or reviving a mercenary does not reset them; a new dungeon does.

The separate healing rule observes each recipient. Repeated accepted injuries no more than ten seconds apart, while remaining within one horizontal block, warn after **30 seconds** and stop mercenary healing after **40 seconds**. Move one horizontal block to restore healing immediately. Attacking from the same position does not clear this restriction, and movement alone does not clear the spawner counter. A blocked player cannot receive healing indirectly from a splash aimed at an eligible teammate. Other allies, player potions, max-health buffs and resurrection remain available.
