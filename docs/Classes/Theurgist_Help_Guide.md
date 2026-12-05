# Theurgist Help Guide

Class ID: `theurgist`. Enabled for Dungeon 1.

A healer-alchemist who balances care and chemistry. Use mace/bow and Theurgist-attuned gear; beneficial potion work and successful support contribute to the appropriate passive skills. Mending Sting and Verdant Jolt provide regenerative aid. The authored restorative arrows named Scintilla Vitalis and Lux Vitalis heal living targets and harm undead; these arrows are separate from the max-health potions below. Read actual item effects and server values rather than assuming every named arrow is an ordinary damage arrow.

Your positive thrown potions aid allies and their companions and do not affect hostile mobs, including healing damage against undead. Restorative class arrows have their own rules.

The **Potions** list appears automatically beside inventory. Only Theurgists may interact with brewing stands; valid brews finish rapidly under the server's instant-brewing setting while the stand is open. The stand still needs a valid recipe and fuel. Eon Penrose sells class-gated brewing equipment and advanced healing stock.

**Resurrect...** is available immediately in your inventory; its default shortcut is **Alt+4**. Opening the picker does not cast. Choose a dead teammate in the same active run. They have 60 seconds to accept or decline on the death screen. A successful accepted resurrection returns them to their latest recorded death location with five seconds of protection and the existing recoverable-inventory handling. It does not recreate destroyed or missing physical drops.

Player resurrection costs no items or currency and starts a **180-second cooldown only after success**. Declined, expired, stale, or failed offers start no cooldown. The cooldown survives death, reconnect, and run cleanup; server downtime pauses this game-time cooldown. Party hover and the death screen show each caster's readiness, cooldown, or reason for unavailability. Mercenary Theurgists retain their separate Positive Potions level-10 resurrection unlock and their displayed cooldown rules.

Hover the potion bottle or name for its inventory tooltip, including effects, duration and custom stat bonuses. The small icons on each row show the ingredients for one brew, including the starting potion and any fresh fuel after saved charges. Hover an ingredient to identify it. A green quantity means you own enough. Blue means eligible party contributions cover the shortfall. Yellow means you own some but still need more. Red means you own none and the group cannot cover it. A pink row shows the available route with the fewest missing units. Click its star to save the variant for this profile and class. Favorites sort first, with brewable recipes first inside each group. The Theurgist’s Max Health star carries forward when a new rank replaces the old one.

Picked-up blaze powder fills the fuel slot beside the gold charge gauge first. You can move it into ordinary storage. Place blaze rods in the slot to convert each whole rod into two powder. Extra rods stay with you. Spent powder refills the charge gauge. Leaving a brewing class returns its stored powder to inventory. If storage was full, make room and use `/d1 recover` in the same inventory context to collect the remainder.

## Max-health potions

Your **Positive Potions** level selects one named max-health potion in the inventory Potions list. It costs exactly the same ingredients and fuel as standard Splash Healing at every rank. Starting from water: nether wart, glistering melon slice, gunpowder, and three brewing charges; supported intermediate bottles skip completed steps. Only your highest unlocked rank is craftable. Existing lower-rank bottles remain usable.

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

Theurgist players keep the beneficial potion catalog, including normal/strong variants and the existing mixed-effect drinkable Turtle Master. The extra class potion bonus is zero through Positive Potions24 and starts at25, using the existing configurable slope/cap. The named percentage table applies only to max health.

Theurgist mercenaries brew and throw only **Healing and max health**. Their quality and cooldown bonuses start at Positive Potions25. Below25 they use standard Healing; at25 the existing chance of stronger Healing begins. A max-health throw uses the mercenary's current rank. Old supplies remain stored, but unsupported potions cannot be used or block the useful-stock cap. Resurrection retains its existing progression and cooldown.

## Shared rules and controls

See the [current player guide](../PLAYER_GUIDE.md) for party sharing, crafting/fuel/stacks, gear ownership, trading, progression and travel. [Controls](../PLAYER_GUIDE.md#controls-and-passive-progression) lists defaults and rebinding. The inventory class-name link opens this class in the H guide.

## Mercenary participation and healing

Mercenary kills from one Cosmic Spawner share a party counter. The hirer receives a private warning at **30** and refusal at **40**. The restriction includes melee, arrows, fireworks, charged area abilities, harmful potions and mercenary wolves. Other spawners and ordinary hostiles remain eligible.

To restore help, walk at least one block and actually damage enemies from that spawner. The movement must be recent (within ten seconds); simply looking, jumping vertically or being pushed does not prove walking. A party-player death resets all spawner counters. Reconnecting or reviving a mercenary does not reset them; a new dungeon does.

The separate healing rule observes each recipient. Repeated accepted injuries no more than ten seconds apart, while remaining within one horizontal block, warn after **30 seconds** and stop mercenary healing after **40 seconds**. Move one horizontal block to restore healing immediately. Attacking from the same position does not clear this restriction, and movement alone does not clear the spawner counter. A blocked player cannot receive healing indirectly from a splash aimed at an eligible teammate. Other allies, player potions, max-health buffs and resurrection remain available.
