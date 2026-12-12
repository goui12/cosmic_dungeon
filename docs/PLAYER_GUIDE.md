# Cosmic Dungeon player guide

Current source guide, including the unpublished 1.8.9-beta.1 class-skills foundation. The in-game **H** guide contains the same current player rules, class pages, and full Village NPC backstories. Artwork illustrates the lore; it does not unlock a class, recipe, location, or encounter.

## Getting started and finding help

Accepting Tamsin’s quest for the first time plays the 4K intro if you installed the optional CosmicVideos mod in your CurseForge profile. Use Skip or Esc to return to the map. Each party member controls their own playback.

Meet Tamsin Vane, follow her introduction, choose an enabled class, and assemble your party at the class selector. Dungeon 1 entry is free. The six available classes are **Bogatyr, Dragoon, Judicator, Pyroclast, Theurgist, and Venefex**. Metalmancer and Deadeye remain unavailable.

Press **H** to read the guide. Use its left directory or underlined links to move between topics. **Alt+Left** or **Back** returns to the previous guide page. The wheel scrolls the pane under your pointer; **Page Up / Page Down** scroll the focused pane (information pane by default). **Tab / Shift+Tab** moves focus; **Enter** opens the focused link. The class name in your inventory opens your class guide. Demonstration item tiles are read-only: hover for the actual item tooltip; they cannot give, take, craft, equip, or move items. **Esc** closes the guide without pausing the world.

Your inventory keeps armor, offhand, storage, and hotbar controls. The old 2x2 crafting grid and recipe book are absent. Class actions occupy that space where applicable. Normal crafting remains subject to the server's recipe rules; a guide example is not a recipe unlock. Loot can arrive cooked when its native drop conditions allow it. Crafting, furnaces and automatic crafters still require approved recipes.

## Party, readiness, and sharing

The default party size is three to six. The leader starts readiness; each player confirms their own **Ready / Not Ready** state. Membership changes clear readiness. The last human to choose **Ready** automatically queues the group. Mercenaries do not have a Ready toggle. Ready controls disappear after entry. Starting an adventure cancels any party member's open trade safely.

The enabled **Ready** action is green with a restrained two-second pulse. It stops pulsing while waiting for the server or once the action becomes **Not Ready**; each player still controls only their own readiness.

Tamsin asks each player whether to share crafting ingredients. Choose **Yes** or **No** before starting. **Always contribute** remembers Yes for future groups. Uncheck it to be asked again, or choose No to stop sharing. Choices lock when everyone is ready, including the queue and countdown, and stay fixed for the run. Change them after completion/forfeit returns you to pre-game; canceling a submitted start also returns to pre-game. YES permits eligible recipe ingredients in your inventory to help party crafting. It does not hand over your entire inventory. Hover a party member to see their class, health, skill progress, sharing choice, resources used/contributed, and relevant resurrection availability.

A crafter uses their own materials first. If they cannot afford the recipe alone, consenting online, living members of the same party can supply the missing ingredients regardless of distance. A donor must have a free inventory: another container, carried cursor stack, or pending transaction can make them unavailable. The server checks the current membership, consent, ingredients, and output space on every craft. Missing materials may come from several inventories. Least-recent donors are preferred; each donor receives an item-and-recipient notification. Preview counts reserve nothing.

Stay near the party for combat rewards: qualifying Cosmic Spawner mob rewards are shared with eligible active members within 60 blocks in the same instance. A dead member's death position is used before respawn; disconnected players receive no share. After 15 minutes without observed activity, a member is marked AFK and the leader receives a kick prompt. The leader may use `/dungeoneer kick <player>`.

Supported hostile dungeon mobs now all have default registrations, including zombie villagers (3 Trace) and shulkers (4 Trace) before the group split. Authored encounter and server-config overrides take priority. Ordinary unbound mobs and protected NPCs do not qualify; pets have no automatic reward. Past kills are not paid retroactively.

Mercenaries follow their hirer and use their own class-specific combat/skill rules. They have separate run-based progression, do not drop their equipment on death, and may catch up when stuck or separated. Player class controls do not command every mercenary skill. Check party hover for the actual skill level and availability. New hires draw from 80 distinct historical names: English, French, German-speaking, Italian, Asia, Africa, Russia and Mediterranean, with five male and five female names per pool. Names stay at most nine letters; existing hires keep their displayed names, and saved names stay stable through respawn and reload.

## Gear, ownership, and trading

Class-attuned gear and class chests require the matching class. The first eligible acquisition binds attuned gear to its owner; picking up another player's discarded gear does not transfer ownership. You may manually drop gear, including class ammunition, and gear drops on death. Only its owner can collect those player drops. Ground drops remain vulnerable to normal environmental loss; dropping an item is not a way to give it to a friend.

Use `/trade <player>` or the **CAPS LOCK** trade-request default while looking at an eligible nearby player. If that player has already invited you, the same key accepts their request. Requests expire after 30 seconds. You can also accept with `/trade accept <player>`, decline with `/trade deny <player>`, or end the exchange with `/trade cancel`.

All potions may be traded, including types your class cannot craft. Other inventory items may be traded unless they are explicitly class-attuned non-potions; ordinary price, quest, or ability labels are not blanket trade bans. Ownership and transaction checks still apply. Put items and whole currency denominations into your offer. Offered currency is immediately reserved from the available balance. Review both offers and click your checkmark once. The trade completes as soon as both players accept the same offers. Changing either player’s items or currency clears both checkmarks. Cancel, closing, disconnect, or an invalid trade returns the held items and reserved currency safely. A successful authorized trade transfers item custody.

Wear one block in the skull-marked **Hat** slot between your character preview and effects. Other players and your inventory preview see the hat. Your equipped helmet still provides armor and enchantments and takes normal wear. Equipping your first hat awards **Anonymity**.

## Potion crafting, fuel, and stacks

Inside an active Dungeon 1 run, a **Theurgist** or **Venefex** opens inventory to the always-visible **Potions** list on its right. Theurgists craft beneficial vanilla-brewable splash potions; Venefex craft harmful ones. Theurgists alone can craft mixed-effect **drinkable Turtle Master**. Its splash and lingering forms are not offered. Luck has no vanilla brewing recipe and is not a craft tile. Existing potions remain usable/tradable according to their item rules even when absent from this palette.

**Throwable Potion of Harm** uses the same recipe and fuel as regular Splash Harming. Aim directly at one enemy. A hit has twice the base power of Harming I. A miss has no effect. Harming heals undead enemies.

**Splash Poison** reaches visible enemies up to eight blocks from impact, including above or below you. Walls block it. Allies and neutral bystanders are safe. The rule covers ordinary, extended and strong Poison thrown by players or hires. Extra effects in a Poison mixture keep their shorter splash range and also require a visible enemy.

Each legal Normal, Strong, and Extended variant has its own labeled row. Scroll with the mouse wheel or drag the scrollbar. Recipes stay visible as disabled previews outside a dungeon. Hover a row for its potion effects and availability explanation:

| Tile | Meaning |
|---|---|
| Green row | Your own inventory can supply this many crafts. |
| Blue row and count | Eligible shared inventories can supply the recipe. |
| Pink row with a red 0 | You are missing at least one requirement. |

The count is an alternative capacity for that recipe, not a reservation or a promise that all displayed tiles can be crafted together.

**Click** crafts exactly one potion onto your cursor. Matching drinkable, splash and lingering potions stack to **16**. Ordinary water bottles stack to **99**. Different names, effects or components keep stacks separate. A different potion or full cursor spends nothing. **Shift-click** crafts exactly one directly into inventory, preferring the hotbar. Potion crafting requires the open inventory and has no hotkey. Throwing or drinking consumes one potion at a time; drinkable potions return their bottle. Ordinary split, drag, drop, trade, and inventory movement apply within the stack's actual component rules. Old oversized potion stacks retain their contents and cannot be topped up while over the new limit.

Matching stews and soups stack to 16 everywhere. Names, suspicious-stew effects and other components must match. Eating a serving returns one bowl.

Hover the potion bottle or name for its inventory tooltip, including effects, duration and custom stat bonuses. The small icons on each row show the ingredients for one brew, including the starting potion and any fresh fuel after saved charges. Hover an ingredient to identify it. A green quantity means you own enough. Blue means eligible party contributions cover the shortfall. Yellow means you own some but still need more. Red means you own none and the group cannot cover it. A pink row shows the available route with the fewest missing units. Click its star to save the variant for this profile and class. Favorites sort first, with brewable recipes first inside each group. The Theurgist’s Max Health star carries forward when a new rank replaces the old one.

Picked-up blaze powder fills the fuel slot beside the gold charge gauge first. You can move it into ordinary storage. Place blaze rods in the slot to convert each whole rod into two powder. Extra rods stay with you. Spent powder refills the charge gauge. Leaving a brewing class returns its stored powder to inventory. If storage was full, make room and use `/d1 recover` in the same inventory context to collect the remainder.

The selector lists ingredients in brewing order from a water bottle when no usable intermediate is available. Recipes use the complete applicable vanilla chain: a water bottle or supported intermediate potion, all remaining ingredients, and gunpowder for a splash output. Not every route needs nether wart. Intermediate potions skip already completed steps. The fuel gauge at the top of the list shows your remaining **brewing charges**. One blaze powder supplies **20 steps**; each remaining brewing operation consumes one charge. Strength may need blaze powder both as an ingredient and as fuel when the gauge is empty. Unused charges survive normal saves, reconnects, and death. Invalid/full destinations or changed eligibility spend neither ingredients nor fuel.

Requests, random-potion skills, and the virtual Brewing Supplies resource are retired. They are not required to craft or resurrect, and obsolete balances do not become physical item refunds. Theurgist and Venefex now show shared skill slots alongside the Potions list; retired random-potion actions remain absent.

## Shared class skill controls

Drag the Skills header to either side of the inventory. Hover a skill for its action and binding. The inventory Skills panel shows the current signature track and generic slots: **Primary class skill (G)** and **Class skill 1/2/3 (Z/X/C)**. Remap these once in Controls; the bindings remain unchanged when switching classes. Buttons show the actual binding in smaller italic text. Primary class skill arms Dragoon Chain Lightning or activates Judicator Smite when charged. Watch the meter above your health hearts. The key beside it shimmers when you can activate the skill. The inventory button also shows charge and readiness, including the armed state. Use each party member’s arrow to hide their skills. Cosmic Dungeon Settings → Default collapse skills starts every row closed and lets you expand individual rows. Turning it off restores your saved choices for human players. Class skill 1 (Z) activates the Bogatyr, Dragoon, Judicator or Venefex party buff and shows its remaining cooldown; X/C and other unassigned primary slots stay gray. Existing Bogatyr utility and Theurgist resurrection remain available. See [signature tracks and controls](Classes/Signature_Skills_and_Controls.md) for progress and legacy-binding details.

## Theurgist

A healer-alchemist who balances care and chemistry. Use mace/bow and Theurgist-attuned gear; beneficial potion work and successful support contribute to the appropriate passive skills. Mending Sting and Verdant Jolt provide regenerative aid. The authored restorative arrows named Scintilla Vitalis and Lux Vitalis heal living targets and harm undead; these arrows are separate from the max-health potions below. Read actual item effects and server values rather than assuming every named arrow is an ordinary damage arrow.

Your positive thrown potions aid allies and their companions and do not affect hostile mobs, including healing damage against undead. Restorative class arrows have their own rules.

The **Potions** list appears automatically beside inventory. Only Theurgists may interact with brewing stands; valid brews finish rapidly under the server's instant-brewing setting while the stand is open. The stand still needs a valid recipe and fuel. Eon Penrose sells class-gated brewing equipment and advanced healing stock.

**Resurrect...** is available immediately in your inventory; its default shortcut is **Alt+4**. Opening the picker does not cast. Choose a dead teammate in the same active run. They have 60 seconds to accept or decline on the death screen. A successful accepted resurrection returns them to their latest recorded death location with five seconds of protection and the existing recoverable-inventory handling. It does not recreate destroyed or missing physical drops.

Player resurrection costs no items or currency and starts a **180-second cooldown only after success**. Declined, expired, stale, or failed offers start no cooldown. The cooldown survives death, reconnect, and run cleanup; server downtime pauses this game-time cooldown. Party hover and the death screen show each caster's readiness, cooldown, or reason for unavailability. Mercenary Theurgists retain their separate Positive Potions level-10 resurrection unlock and their displayed cooldown rules.

Max-health potions use standard Splash Healing materials at every rank and last 45 minutes without healing. Scintilla starts at +10% of base health; Favilla unlocks at Positive Potions25 with +15%, reaching Fulgor Vitae at68 with +55%. Only the highest unlocked rank is craftable. The 10-block splash includes the caster and same-party players, mercenaries and wolves; stronger replaces weaker, and equal/weaker doses cannot refresh or earn progress. [Full rank table and rules](Classes/Theurgist_Help_Guide.md#max-health-potions).

Theurgist mercenaries use Healing and max health only. Standard Healing applies below level25; positive potion quality/cooldown bonuses begin at25. Player beneficial recipes and resurrection remain available.

## Venefex

A sword-and-bow toxicologist who weakens enemies and exploits their ailments. The **Potions** list beside inventory shows eligible harmful splash recipes. Infestation and Turtle Master are excluded from Venefex crafting. The same shared ingredients, fuel, cursor/Shift-click, and stack rules apply; brewing-stand interaction remains Theurgist-only.

The D1 arsenal includes the Tree Viper, Bushmaster, and Fer-de-Lance poison family; Pestis and Black Bubo weakness; Vapours, Melancholia, and Deathly Stupor slowing; and Spicule Breach/Rend instant harm. Spicule damage against living enemies grows with harmful effects under the server's balance settings. Spicule instead heals undead, and native poison immunities still matter. Sword/bow progression and the appropriate arrow-duration benefits are passive, not new hotkey abilities.

## Bogatyr

A northern survivalist who fights with sword, bow, shield, and a loyal wolfpack. Acquire companions through existing wolf eggs, ordinary bone taming, and breeding. Player packs are uncapped, survive ordinary saves/reconnects within the run, and end on completion, forfeit, or reset. Old archives cannot summon a previous run's pack. Hired Bogatyrs admit at most 20 dogs, starting at one summon every 30 active seconds. Their existing skill progression improves cadence down to 20 seconds. Saved packs already above 20 are retained, but receive no new dogs until below the limit.

Open inventory **Skills** for three actions:

| Action | Default | Behavior |
|---|---|---|
| Patrol | Alt+1 | Free default mode. Wolves follow, defend themselves and their master, and assist against hostile monsters their master successfully attacks. |
| Stay | Alt+2 | Free mode. Wolves return within five blocks, sit, and hold their individual settled positions even when you move. They ignore threats. |
| Feed Pack | Alt+3 | Uses up to ten actual food items from your own inventory, healing before breeding. |

Patrol and Stay are mutually exclusive. Selecting Stay again does not move settled wolves. Selecting Patrol stands them up without resuming old fights.

Feed Pack prefers bones/rotten flesh, then raw meat, then remaining meat by player food value. At default settings raw food/bones heal two hearts and cooked meat heals four. Injured wolves receive care first; remaining food goes to healthy eligible adult pairs within eight blocks. No mate, breeding cooldown, insufficient pair food, or an individually seated Patrol adult creates no breeding charge. Healthy pups do not consume breeding food. Bones act as food only through Feed Pack; normal bones and taming are unchanged.

In Stay, eligible pairs move temporarily for native mating, then return to their original held spots after birth or a failed attempt (30 seconds by default). Changing modes cancels the attempt. Reloads end unfinished attempts without invented offspring or refunds. Allies cannot harm your wolves, apply hostile effects, or sit them; they can feed and breed them. Kibble, paid Summon/Breed/Regroup/Heal, and the former combat modes are retired.

## Dragoon

A trident specialist and repair supporter. Land **10 valid melee or thrown trident hits** against hostile mobs to fill Chain Lightning. Hits must deal damage; sword hits, arrows, misses and immune targets do not charge it. At 10/10, press **Primary class skill (default G)** or its inventory button to arm your next valid trident strike. That strike releases the chain against eligible nearby enemies in line of sight. Dragoon mercenaries use the same 10-hit bar and automatically arm for their next valid trident strike.

There is one bar with no overflow bank. If the chain damages no additional enemy, it stays fully charged and armed for another strike. A useful chain spends the bar and earns one Chain Lightning proficiency success. Chain damage does not refill the bar or trigger another chain. Existing trident weapon progression still affects the triggering strike; Chain Lightning is a separate signature track.

From the beginning, open inventory Skills → **Anvil** (`/repair anvil`) for a portable anvil at normal level and material costs. Special repair components stay reserved for shared repairs. Choose **Repair Affinity** (`/repair nearby`) and click a customer in chat within the configured range (three blocks by default), or invite a customer with `/repair <player>`; accept with `/repair accept <player>`, decline with `/repair deny <player>`, or cancel with `/repair cancel`. The customer supplies damaged supported gear and may offer an optional account-currency labor fee. The Dragoon supplies compatible repair components, including approved ordinary unmarked materials where accepted. The customer retains ownership. Both participants must remain nearby with the interface open and review the quote/readiness controls. Items, materials, and fees move only after successful validation; not every special item is supported. See [Repair Affinity](Classes/Dragoon_Repair_Affinity.md).

## Pyroclast

A sword, bow, and crossbow fighter with explosive utility. **Right-click flint** while carrying gravel to make gunpowder. Default cost is one flint plus one gravel for one gunpowder; keep output space free. The old shapeless inventory-grid instructions no longer apply.

Only Pyroclasts can load and fire rockets, using a crossbow. Cinderkiss, Cinderbite and Cindermaul keep their names, components and effects. Rockets cannot be launched by hand or used for Elytra boosts. Pyroclast hires receive a crossbow and fire their own charges. Hold a bow or crossbow and press **R** to cycle legal ammunition in a stable order; exact tipped-arrow and other component variants remain separate. R shows the current ammunition in one HUD row. On a loaded crossbow, switching ammunition returns the paid shot to your inventory and starts a timed reload. The new round is consumed when loading finishes. Switching weapons or interrupting the reload leaves the crossbow empty. If your inventory cannot hold the old round, the crossbow stays loaded. Native consumption, enchantments and class/ownership/run restrictions still apply.

Boss-mode Cosmic Spawners survive Pyroclast fireworks, including rockets fired by hires. Exposed ordinary Cosmic Spawners can still break in areas with protected terrain. A region can separately forbid spawner destruction, including rockets fired by hires. They drop no experience bottles or spawner items. A boss spawner disappears once its full encounter has spawned in an active run.

Authored D1 Cinderbite and Cindermaul retain their supported abilities. Their enhanced explosions affect eligible enemies, respect obstruction, and do not damage terrain. Actual damage follows the server configuration. Sword, bow, and crossbow skills progress passively. Renaming an ordinary item does not grant a class ability.

## Judicator

An oathbound mace-and-bow protector. Scintilla Vitalis and Lux Vitalis provide healing to living targets and harm undead; Ebonsight provides night vision, and Vielpiercer reveals targets with Glowing. Follow each authored item's tooltip and class restrictions. Mace/bow progression is passive. Eon sells the shared Theurgist/Judicator healing offers. Repair Affinity and anvil access belong to Dragoon.

**Smite** charges from **10 credited undead kills**. Press **Primary class skill (default G)** or its inventory button to strike hostile undead around you. Judicator mercenaries activate Smite automatically when charged and a useful target is nearby. Allies, companions and non-undead are protected.

| Smite level | Skill | Radius | Damage | Successful activations to unlock |
|---|---|---|---|---|
| 1 | Gravehammer | 3 blocks | 2.5 HP (1.25 hearts) | 0 |
| 2 | Bonegrinder | 4 blocks | 2.5 HP (1.25 hearts) | 10 |
| 3 | Deathpurge | 5 blocks | 5 HP (2.5 hearts) | 30 |
| 4 | Last Rites | 6 blocks | 5 HP (2.5 hearts) | 60 |

Each activation that damages at least one undead spends the ten-charge bar and earns **one** proficiency success, regardless of how many targets it hits. Kills fill charge; successful activations improve Smite. The bar stores no overflow, and Smite's own damage does not recharge it. If no mob takes damage, all charge is retained and the player sees: **Smite only works on undead! You did not damage any mobs**

## Controls and passive progression

**Cycle ammunition** defaults to **R** and can be rebound or unbound in Controls. It works once per physical press while holding a bow or crossbow in the world; screens, chat, modals, lost focus and conflicting bindings block it. The ammo name appears once. Other notices use separate HUD rows. The following inventory shortcuts are class skills.

Change bindings under **Options > Controls > Key Binds > Cosmic Dungeon**. Gray hints beside active skills show your saved binding, including an unbound state. Active shortcuts work once per press in the world or your inventory when the action is eligible. Chat, other menus, dragging, held cursor items, and modal controls block them. Resolve duplicate chords with other actions in Controls. Different modifier chords are distinct even if Controls highlights the same base key.

The movable Bogatyr Skills panel retains its position; use the Cosmic Dungeon settings reset control if needed. Theurgist/Venefex use their inventory actions. Passive weapon/potion progression has no activation key: eligible combat and useful support earn the relevant class skill, with server-configured limits and bonuses. A class's passive skill is not an unlock for an inactive class or later dungeon.

## Cosmic Dungeon Minimap

The corner map starts visible in dungeons for new profiles. Saved visibility choices still apply. Press **M** or type `/map` to toggle the corner view. **Alt+M** opens the full map even when the corner is hidden. Esc or the full-map binding returns to the previous view. Both bindings can be changed under Key Binds.

You discover visible rooms and corridors within 16 blocks, including while the corner map is hidden. The current floor has white borders, other explored floors are gray, and stairs connect the levels. The yellow triangle points where you face. Blue dots show other live party members and active hired mercenaries in your current run and dimension. Use **Player dots** and **Mercenary dots** in Cosmic Minimap to toggle them independently. Each player discovers their own route and notes. Returning to the same run restores your discoveries. A new run starts blank.

Open **Cosmic Dungeon Settings → Cosmic Minimap** to change visibility, shape, position or size. Drag the interior to move the map, an edge to resize one axis, or a corner to resize both. Apply keeps the displayed map, group HUD and draggable Skills panel placements. Cancel discards the preview.

## Dungeon objectives, doors, and progression

Follow the dungeon's current messages, route clues, keys, and assigned objectives. Keep keys available for their matching locks; a renamed ordinary item is not a key. Class flags remain usable where the dungeon expects them.

Open the **Cosmic Dungeon Tutorial** chapter in Advancements to read your objectives before earning them. When you first encounter a planted or dropped spectral Bloom within five blocks, a flashing arrow points to it and **Blooms collected N/6** shows how many distinct varieties your team carries. After your first personal spectral pickup, collecting a Lesser Bloom earns **One of Many**. A completed trade with a villager inside an active dungeon earns **Merchant Endeavors**.

Find your colored wool pad near Watson. If you have never planted your flag, a yellow arrow identifies your pad within five blocks. Approaching your own pad revives your fallen mercenaries. Plant your class flag there and your mercenaries plant theirs on their assigned pads. **Cosmic Dungeon Settings → Tutorials Enabled / Tutorials Disabled** controls the arrows and hint text for your client.

For Dungeon 1, collect **all six spectral Blooms**, plant the group's banners, and gather the group near **John Hamish Watson**. Watson checks the group's inventories and gives the group one shared completion outcome. Your first success earns 1,000 Trace and your first failed hand-in earns 10 Trace. Repeat outcomes and forfeits pay zero. Spectral Blooms are the main objective; **Lesser Blooms** are separate restoration/progression collectibles. Cumulative Lesser Bloom tiers are 5, 10, 15, and 20. Village access unlocks through Dungeon 1 completion.

Spectral Blooms, flags, and run objectives restart in each dungeon instance. Lifetime contributions, completion totals, personal vendor unlocks, and the Trace account persist. Use `/d1 stats` for lifetime totals and `/d1 claim` for stored belongings when you have inventory space. After a forfeit, the party returns at full health. A fresh dungeon also starts at full health. Reconnecting to the current run keeps your current health. Forfeit ends the run and its player wolfpack.

## Trace, factions, and shops

Trace is stabilized attunement residue kept in one persistent account shared by your classes, runs, shops, and trades. **Trace = 1; Mark = 10; Seal = 100; Crown = 1,000; Anchor = 10,000.** Onboarding grants five Trace. `/currency balance` shows your balance; `/currency value` and `/currency value inventory` inspect held/inventory value. Old physical currency is not converted automatically. Death-currency recovery waits if the entire amount cannot fit in the account.

NPC standing uses Hostile, Cordial, Warmly, and Ally; other factions may use other tiers. Standing affects shop prices and access. Use `/faction list <your_name>` and `/faction get <your_name> <faction_id>` for visible factions. Follow the reason shown by a locked vendor. Stock depends on class, dungeon progression, and personal stock; personal stock refreshes each Overworld morning. Shop balances update while open. Use **Buy**, **Sell Selected**, or **Sell All** for eligible rows after reviewing prices and capacity.

| NPC | Current role |
|---|---|
| Naton Whitlock | General supplies: food, fire, light, and containers. |
| Elias Centvin | Weapons, tools, repair components, and direct repairs. Nearby `/repair shop 1` through `4` request 25%, 50%, 75%, or 100% repair. |
| Eon Penrose | Brewing ingredients, bottles, equipment, and potions. Some healing/equipment rows require Theurgist or Judicator. |
| Beatrix Farrow | Food and Raw Farrow's Chop. |
| Beluzon | One-time First Heart bond and approved Inn-bed home. |
| Tamsin Vane | Introduction, party/class flow, JHW map, and the later eligible Tamsin Tax offer. D1 entry is free. |
| John Hamish Watson | Six spectral Blooms, the abandoned Base Camp, and Dungeon 1 progression. |

The H guide keeps the full NPC backstories. Tamsin's optional later payment flow presents an eligible recovered item for review and confirmation; it is not a Trace entry fee.

## Travel

Drink **Potion of Companionship** inside your active dungeon when eligible. Drinking consumes it and immediately starts Teleport Cooldown (five minutes by default). Choose an eligible online companion in the same run for safe arrival nearby. A blocked drink keeps the potion; after drinking, a blocked destination permits another choice during the selection window.

Hold **Raw Farrow's Chop** at a lit campfire. Cooking inside your active dungeon (four seconds by default) remembers your location and takes you to Main Village. Eat the owner-bound cooked chop to return. You may own one chop at a time, and the return campfire must still exist.

After Village access, Beluzon's one-time bond lets you claim an approved Inn bed and use `/home`. Changing approved beds does not require a second bond. The Inn bed is a fallback when no stronger valid respawn point exists. Use rifts only where the world presents them.

## Achievements and references

Read the in-game advancement descriptions for objectives and locked requirements. D1 milestones include First Trace, Handshake Protocol, Nostalgia Bait, Plant Flags, Synchronous Peal, Sixfold Vigil, Cycle of Recorded Sound, Fire Escape, Librarian I, Shulker Express, Stairway To Heaven, Tired, Not Broken, Wolves in Piglin Clothing, Boom!, and The Tamsin Tax. Artwork and a visible title alone do not grant an achievement.

Useful commands: `/progression get <your_name>`, `/d1 stats`, `/d1 claim`, `/currency balance`, `/trade <player>`, `/repair <player>`, `/home`, and `/d1 wolves` for a Bogatyr's living loaded run-pack count. Commands shown in the guide are reference text; clicking a guide link does not execute a command.

## Developer-only reference â€” outside the H guide

The spawner editor is an authoring tool, not a Dungeoneer feature. The server's actual **Developer rank** is required; operator level alone does not supply that rank. A Developer looks at a Cosmic Spawner within five blocks and uses `/spawner edit`. Detailed spawner hover information is intrinsic to that rank; there is no player showlabels opt-in.

Ordinary right-clicks at a Cosmic Spawner allow bow drawing and crossbow loading/firing. Developers can deliberately **Shift + right-click** with held equipment to copy its exact components into the preset; ordinary combat never copies equipment. A copied bow enables a skeleton's native ranged attack. Only uninterrupted actual wrong-tool mining warns after one second; holding/using a bow or crossbow does not spam the mining title.

The editor keeps changes in a draft until Apply. Review the target and unsaved-change prompt; Cancel abandons the draft. Entity/name/captain selection, six equipment slots, searchable item selection, copying real held-item components, enchantments, flags, the item drop table, boss/cap/delay controls, and named preset operations belong here. Normal enchantments retain compatibility and normal limits; Advanced/Unsafe permits deliberate bounded exceptions. The preview is visual only and does not spawn mobs. Existing five preset shortcuts remain available. An empty table gives no item drops. Click **Add drop** beside an armor piece to copy it into the drop table, then set its percentage and quantity. Wither spawners need an unobstructed line from an in-range player’s eyes to the spawner.

Use [Spawner Systems](Spawners/Spawner_Systems.md) and [Spawner Commands and Features](Spawner_Commands_Features.md) for authoritative authoring controls and permission boundaries. Dungeoneers see only ordinary gameplay feedback, including a wrong-tool warning after sustained breaking of the same spawner.

## Documentation maintenance

Mechanics above were checked against the shipped class, crafting, sharing, trade, ownership, resurrection, wolf, travel, and spawner services for Batch 19. The H content source is `src/main/java/net/goui/cosmicdungeon/client/screen/HelpMenuContent.java`; class summaries link from [Help Menu Classes](Classes/Help_Menu_Classes.md). Update these together when player behavior changes.

Class atmosphere retains the local canon mirror reviewed for Batch 18 (six active class sources and full NPC lore). Later-dungeon equipment in that mirror remains deferred; artwork is not evidence of availability. No online canon refresh or gameplay balance change is implied by this guide.

Chop trades transfer the personal ownership record with the item. Each recipient must still satisfy the one-Chop limit; offer an existing Chop in the same exchange if necessary. A bound return Chop requires the recipient's own stored inventory in that active run. Trades never transfer another player's stored inventory, grant run membership, or bypass the return destination checks. If these conditions fail, the trade cancels and returns its original offers.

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

Cooldowns survive death, reconnect and class switching within the same run, and reset with a new run. X/C remain unassigned. Pyroclast has no new buff; Theurgist potion crafting and resurrection retain their existing controls. Group effect attribution/timers and the final combat HUD are reserved for Batch6.

## Mercenary participation and healing

Mercenary kills from one Cosmic Spawner share a party counter. The hirer receives a private warning at **30** and refusal at **40**. The restriction includes melee, arrows, fireworks, charged area abilities, harmful potions and mercenary wolves. Other spawners and ordinary hostiles remain eligible.

To restore help, walk at least one block and actually damage enemies from that spawner. The movement must be recent (within ten seconds); simply looking, jumping vertically or being pushed does not prove walking. A party-player death resets all spawner counters. Reconnecting or reviving a mercenary does not reset them; a new dungeon does.

The separate healing rule observes each recipient. Repeated accepted injuries no more than ten seconds apart, while remaining within one horizontal block, warn after **30 seconds** and stop mercenary healing after **40 seconds**. Move one horizontal block to restore healing immediately. Attacking from the same position does not clear this restriction, and movement alone does not clear the spawner counter. A blocked player cannot receive healing indirectly from a splash aimed at an eligible teammate. Other allies, player potions, max-health buffs and resurrection remain available.

## Party skill and effect displays

World party names show the class in yellow and the abbreviated signature level in blue, for example **Cameron / Theurgist / PP – 35**. Hover details retain the full identity when a narrow layout clips the label.

Inventory party cards and group inspection show each available charge bar and class-buff cooldown. Buff cooldown bars have five one-minute sections; charge bars show the actual count and armed/readiness state separately. The client counts down between server snapshots; reaching zero locally never authorizes an action before server confirmation.

Hover an effect for its name and amount in green, **Cast by** the winning caster in blue, and **Remaining** in yellow (for example **32m 18s**). Historical effects with no recorded caster say **Unknown**. Equal/weaker rejected applications cannot change the winner. Offline/unloaded members retain known signature identity but show no invented effect or ability readiness.
