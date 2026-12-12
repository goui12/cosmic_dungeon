# Signature skills and shared controls

Players and mercenaries use the same six signature skills. Your progress persists across runs. A mercenary’s progress belongs to the current run.

| Class | Signature | Abbreviation |
|---|---|---|
| Bogatyr | Wolves | WLF |
| Dragoon | Chain Lightning | CL |
| Judicator | Smite | SM |
| Pyroclast | Fireworks | FW |
| Theurgist | Positive Potions | PP |
| Venefex | Negative Potions | NP |

## Controls

Drag the **Skills** header to either side of your inventory. Hover an action to see its binding and requirements. Remap shortcuts in **Options → Controls → Key Binds → Cosmic Dungeon**. Bindings carry over when you change class.

| Default | Action |
|---|---|
| G | Arm Dragoon Chain Lightning or activate Judicator Smite when charged |
| Z | Use the current [party buff](#shared-party-buffs) as Bogatyr, Dragoon, Judicator or Venefex |
| X and C | Class skill slots 2 and 3 are unassigned and gray |
| Alt+1, Alt+2, Alt+3 | Bogatyr Patrol, Stay and Feed Pack |
| Alt+4 | Open the Theurgist resurrection picker |

Potion crafting and the two Dragoon repair actions use the inventory. See the [class index](Help_Menu_Classes.md) for individual abilities.

Shortcuts act once per press in the world or player inventory. Chat, other menus, carried stacks, dragging, modal controls, lost focus and conflicting bindings block execution. A rejected action gives a short on-screen reason. The server owns the active class, run, slot availability and revision.

## Earning progress

The **Skills** panel shows your current signature level and progress. Smite starts at level 1 and caps at 4. Other tracks cap at 100. Positive Potions uses your existing potion XP. Weapon skills progress separately.

- **Chain Lightning and Smite** award one success per activation that damages an eligible target.
- **Negative Potions** awards one success per useful cast. Instant damage, a new or stronger harmful effect, or poison or wither damage can qualify. Repeated ticks and multiple targets grant no extra credit for that launch.
- **Fireworks** awards one success for a rocket that damages a hostile.
- **Wolves** awards one success for a new owned wolf entering the run. Reloading that wolf grants no extra credit.
- **Positive Potions** gains XP from effective support. Your [max-health potion](Theurgist_Help_Guide.md#max-health-potions) advances from Scintilla Vitalis at level 0 to Fulgor Vitae at level 68. A new or stronger max-health effect can earn support XP. Equal or weaker doses cannot refresh the effect or earn progress.

## Charged primary skills

- **Dragoon:** 10 valid damaging melee/thrown trident hits fill one bar. The player presses G (or the remapped Primary class skill) to arm the next valid trident strike. Mercenaries automatically arm at 10. A chain with no effective additional target retains the full armed bar.
- **Judicator:** ten credited undead kills fill one bar. G activates an undead-only Smite around the player; mercenaries activate automatically when useful. [Smite ranks](Judicator_Help_Guide.md#smite) unlock after 0, 10, 30 and 60 successful activations. An activation that damages nothing retains all charge and displays: **Smite only works on undead! You did not damage any mobs**

Both bars have no overflow bank. Secondary ability damage cannot refill them. Charge and the armed state survive death/reconnect in the same run and reset with the run; player proficiency persists separately, while mercenary proficiency stays with its run. Historical mercenary Combat progress is retained separately from Smite.

Your primary meter sits above the hearts during play. The bound key shimmers when Smite or Chain Lightning is ready. Open inventory for compact Skills and Group panels. Use the arrow on a party row to hide its skills. Human choices persist on your client and mercenary choices last for the run. Default collapse skills in Cosmic Dungeon settings starts everyone closed. Expand individual rows temporarily or turn the setting off to restore saved human choices.

## Shared party buffs

Class skill 1 (default **Z**) activates the current class buff from the world or inventory. Remap it once in Controls; the numbered button shows your current key in small italics and a **m:ss** cooldown. Each buff has a **five-minute cooldown** and includes the caster, nearby party players, mercenaries and allied wolves within **10 blocks** in the same active dungeon.

| Class | Buff | Effect | Duration |
|---|---|---|---|
| Bogatyr | Flurry of Fangs | +10% melee attack speed, including mercenaries and wolves | 30 minutes |
| Dragoon | Blackiron Sheath | 20% damage reduction through native Resistance | 15 minutes |
| Judicator, Smite 1 | Judicator’s Aegis | +3 melee attack damage (1½ hearts) | 30 minutes |
| Judicator, Smite 3 | Defender’s Bulwark | +6 melee attack damage (3 hearts), replacing Aegis | 30 minutes |
| Venefex | Banish Afflictions | Remove harmful effects only; keep beneficial and neutral effects | Instant |

Mercenaries cast automatically when useful. Equal/weaker timed buffs cannot stack or refresh the current family; a stronger effect replaces it. Strength and Resistance share their native potion effects instead of adding duplicate bonuses. A cast that helps nobody spends no cooldown. Flurry changes melee cadence, not ranged attacks or mining.

Cooldowns survive death, reconnect and class switching within the same run, and reset with a new run. X/C remain unassigned. Pyroclast has no new buff; Theurgist potion crafting and resurrection retain their existing controls. Party cards display effect attribution, remaining duration and class-buff cooldowns.

## Mercenary participation and healing

Mercenary kills from one Cosmic Spawner share a party counter. The hirer receives a private warning at **30** and refusal at **40**. The restriction includes melee, arrows, fireworks, charged area abilities, harmful potions and mercenary wolves. Other spawners and ordinary hostiles remain eligible.

To restore help, walk at least one block and actually damage enemies from that spawner. The movement must be recent (within ten seconds); simply looking, jumping vertically or being pushed does not prove walking. A party-player death resets all spawner counters. Reconnecting or reviving a mercenary does not reset them; a new dungeon does.

The separate healing rule observes each recipient. Repeated accepted injuries no more than ten seconds apart, while remaining within one horizontal block, warn after **30 seconds** and stop mercenary healing after **40 seconds**. Move one horizontal block to restore healing immediately. Attacking from the same position does not clear this restriction, and movement alone does not clear the spawner counter. A blocked player cannot receive healing indirectly from a splash aimed at an eligible teammate. Other allies, player potions, max-health buffs and resurrection remain available.

## Party skill and effect displays

World party names show the class in yellow and the abbreviated signature level in blue, for example **Rowan / Theurgist / PP – 35**. Hover details retain the full identity when a narrow layout clips the label.

Inventory party cards and group inspection show each available charge bar and class-buff cooldown. Buff cooldown bars have five one-minute sections; charge bars show the actual count and armed/readiness state separately. The client counts down between server snapshots; reaching zero locally never authorizes an action before server confirmation.

Hover an effect for its name and amount in green, **Cast by** the winning caster in blue, and **Remaining** in yellow (for example **32m 18s**). Historical effects with no recorded caster say **Unknown**. Equal/weaker rejected applications cannot change the winner. Offline/unloaded members retain known signature identity but show no invented effect or ability readiness.
