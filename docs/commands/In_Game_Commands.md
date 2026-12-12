# Cosmic Dungeon commands

Use **Tab** in game to see available commands and arguments. Replace `<placeholders>` with values and omit the brackets around optional `[arguments]`. A position such as `<pos>` takes three block coordinates, for example `120 64 -35`.

[Players](#player-commands) · [Trade](#trade) · [Repairs](#repairs) · [Worlds](#worlds-and-runs) · [Spawners](#spawner) · [Regions](#region) · [Economy and progression](#economy-and-progression) · [Vendors](#vendor)

## Player commands

| Command | When to use it |
|---|---|
| `/map` | Toggle the corner map in an active run. **M** does the same. **Alt+M** opens the full map. |
| `/ff`, `/ff yes`, `/ff no` | Open a forfeit vote or answer the active one. Any dungeon member can vote. |
| `/d1 stats` | Check lifetime completions, Blooms and hostile kills in successful runs. |
| `/d1 unready` | Withdraw your ready state at the class selector. |
| `/d1 party leave` | Leave a party before entry. Use Tamsin’s prompts to respond to invitations and share supplies. |
| `/dungeoneer kick <player>` | Remove a run member as Group Leader. For an [AFK prompt](../DungeonLifecycle/Dungeon_AFK_Handling.md), click **Yes** or **No**. |
| `/d1 claim` | Retrieve stored belongings after your dungeon reset finishes. |
| `/d1 recover` | Retrieve protected items waiting to be returned. |
| `/d1 wolves` | Count living, loaded wolves in your current dungeon. Use **Skills → Wolfpack → Regroup** to recall them. The old `/d1 wolves recover` and `/d1 wolves call` commands point you there. Packs end with the run. |
| `/inn status`, `/home` | Check your Inn bond or return to your approved bed after the run. Establish the bond first and choose a usable bed. |
| `/currency balance`, `/currency value`, `/currency value inventory` | Check your account, held item or inventory value. |
| `/shake` | Trigger a screen shake for yourself. |

<a name="trade-15-player-to-player-foundation"></a>

### Trade

1. Invite an online player with `/trade <player>`. To invite someone you are looking at within three blocks, press **Caps Lock**. If that player has already invited you, the shortcut accepts their request.
2. Click **Accept Trade** or **Deny Trade** in chat, or type `/trade accept <player>` or `/trade deny <player>`. Invitations last 30 seconds. A successful request starts a three-second cooldown.
3. Review both offers. The other player’s slots are read-only. Offered currency is reserved. Each player clicks the checkmark once. Changing either offer clears both approvals. The exchange completes when both players approve the same offers.
4. To back out before completion, close the window or use `/trade cancel`. Use `/trade claim` for pending returns.

### Repairs

| Command | Action |
|---|---|
| `/repair anvil` | Open a Dragoon’s portable anvil at normal experience and material costs. |
| `/repair nearby` | List nearby customers for Repair Affinity. |
| `/repair invite <player>` or `/repair <player>` | Invite a customer as a Dragoon. Use the explicit invite form if their name matches a subcommand. |
| `/repair accept <player>`, `/repair deny <player>` | Answer a Dragoon’s invitation. The clickable chat actions do the same thing. |
| `/repair cancel`, `/repair claim` | End a repair or recover items awaiting return. |
| `/repair shop <increments>` | Hold a damaged, supported item within eight blocks of Elias in the settlement. Request 1–4 increments of up to 25% each. Review the Trace price and click **Confirm**. |

The personal anvil and customer repair actions are available to new Dragoons through Skills. For a shared repair, both players must remain alive, online, outside spectator mode, in the same dimension and within the configured `repairLinkRange` (three blocks by default). The customer controls the damaged item and optional labor payment. The Dragoon supplies the repair materials. See the [Dragoon repair guide](../Classes/Dragoon_Repair_System.md) for supported items and repair kits.

## Developer and operator tools

Some commands require a player because they act on your inventory, position or targeted block. Use these from a Developer character where indicated. Server operator checks are separate from class requirements.

### Worlds and runs

| Command | Action |
|---|---|
| `/world <target>` | Travel to a dimension or dungeon target. Use Tab for available targets. |
| `/world runs [dungeon]` | Inspect current dungeon runs. |
| `/world saves <dungeon>` | List available snapshots. |
| `/world save dungeon_1` | Capture the edited Dungeon 1 template for subsequent runs. |
| `/world reset <dungeon> [snapshot]` | Request a reset to the specified snapshot. Omitting it selects the latest snapshot. |

Check the [dungeon lifecycle guide](../DungeonLifecycle/Dungeon_Lifecycle_System.md) before resetting a world. For the Inn, use `/inn region <minimum> <maximum>` outside dungeon templates and runs. Both positions must be loaded. The selected area can contain up to one million blocks.

### Spawner

Look at a Cosmic Spawner within five blocks. Use `/spawner help` for syntax, `/spawner edit` for the editor or `/spawner info` for the block’s current settings. Developer rank enables the hover summary. Choose its rows under **Cosmic Dungeon → Cosmic Spawner HUD**. The **Nearby (inactive)** field is informational.

| Command | Action |
|---|---|
| `/spawner set <entity_type>` | Select a mob, for example `minecraft:silverfish`. |
| `/spawner name set <name>`, `/spawner name clear` | Change or remove this block’s mob name. Live updates skip mobs with conflicting owner tags. |
| `/spawner boss [true\|false]` | Enable boss mode by default. Boss mode locks the cap at one. Disabling it leaves the cap at one until edited. |
| `/spawner cap <amount>` | Set an independent living-mob limit. Zero means unlimited for ordinary spawners. Unloaded mobs still occupy slots. |
| `/spawner scale <factor>`, `/spawner delay <ticks>` | Set scale from 0.0625 to 4 or delay of at least one tick. |
| `/spawner preset save <name>`, `/spawner preset load <name>` | Save a named preset or apply an independent copy. Edits to that block leave the library copy intact. |
| `/spawner preset delete <name>`, `/spawner preset reload` | Delete a saved preset or refresh the preset directory. |
| `/spawner keybind <slot> <preset_name>` | Bind a preset to slot 1–5. The default keys are NumPad 1–5. Aim at the intended block until the server confirms its coordinates. |

For equipment, enchantments, drop settings, reset behavior and preset compatibility, see [Spawner commands](../Spawner_Commands_Features.md) and [Spawner systems](../Spawners/Spawner_Systems.md).

#### Intrinsic loot

```mcfunction
/spawner drop intrinsic minecraft:potato 1.0 1
/spawner drop intrinsic add minecraft:potato 0.5 2
/spawner drop intrinsic add minecraft:potato 0.1 5
/spawner drops
```

Use `/spawner drop intrinsic <namespace:item> <chance> [quantity]`. The chance ranges from 0 to 1. The optional quantity ranges from 1 to 64 and defaults to 1.

The potato example rolls three stacks independently. The first always gives one potato. The other two roll for two more potatoes at 50% and five more at 10%. One kill can therefore yield 1, 3, 6 or 8 potatoes.

- The basic command updates the matching item and count or creates a rule. Use `/spawner drop intrinsic add <item> <chance> [quantity]` for another independent roll.
- In `/spawner info`, use **+** or **−** on a row to change chance or count. **Remove** deletes just that row, even when multiple rows use the same item.
- `/spawner drop intrinsic default <item>` removes all rules for that item and restores its usual loot behavior. The alias `/spawner drop intrinsic clear <item>` does the same.

### Region

Use `/region wand` to select opposite corners or record by moving around the room. From a Developer character in the development world, run `/region record SpiderRoom start`, visit the outermost points, then run `/region record SpiderRoom stop`. Use `/region record SpiderRoom cancel` to discard the preview. In temporary runs you can still inspect the template’s rules and use Look.

- `/region here` identifies the winning region and the source of each effective rule at your position.
- `/region flags SpiderRoom` opens the clickable editor. Use `/region flags SpiderRoom doors deny` to restrict doors or `/region flags SpiderRoom doors clear` to remove the override.
- `/region look SpiderRoom` toggles one region. Use `/region look all` for nearby regions. **Cosmic Dungeon → Region Look → Wall opacity** adjusts the faces.

See the [region protection guide](../regions/Region_Protection_Guide.md) for the complete syntax, nesting rules, flag defaults and exceptions.

<a name="region-quest-reactions-151-location-quest-foundation"></a>

#### Region quest reactions

The `/region quest <quest>` subcommands require a registered quest handler. The built-in Dungeon 1 flag pads use [Watson’s marker](#d1-npc-placement-developer-authoring). Configure the marker to change pad locations.

### Map notes

In an editable dungeon template, stand or fly above a floor and type `/map note new east_gate Check the balcony`. The first word after `new` names the note. The rest is its text. Players see it after discovering that map cell. Use `/map note delete east_gate` to remove it. Note names ignore capitalization.

### Doors and keys

Target a door within five blocks. Inspect it with `/door info` or `/door count`. Use `/door lock`, `/door pass_limit <limit>` or `/door reset_count` to edit it. A limit of zero clears the pass limit. Hold the key to use `/door key info` or `/door key duplicate`. See [doors and keys](../Doors/Door_and_Key_Systems.md).

### Rift destination teleport

Create a destination at your current position with `/rd new <name>`. Inspect, move or delete it with `/rd info <name>`, `/rd move <name>` or `/rd delete <name>`. The long form starts with `/rift destination`. The separate `/rift list` and `/rift delete` commands manage rift blocks.

A Developer can travel with `/rd tp <name>` or `/rift destination tp <name>`. An exact spelling selects the destination when two old names differ only by case. Otherwise, a unique match ignores capitalization. From a Dungeon 1 run, a destination in its template pair resolves to the corresponding dimension of that run.

### Class selector

Use the position of the selector block for `<pos>`. For example, `/classselector destslot set 120 64 -35 1 east_gate` assigns the named destination to the first slot.

- `/classselector ui dest <pos>`, `/classselector ui destslot <pos> <slot>`, `/classselector ui players <pos>` open configuration menus.
- `/classselector destslot set <pos> <slot> <destination>` and `/classselector destslot clear <pos> <slot>` manage one slot.
- `/classselector dest set <pos> <destination>` and `/classselector dest clear <pos>` manage the fallback.
- `/classselector players set <pos> <count>` sets the player limit.

### Rank and utilities

- `/rank help` explains rank management. `/developer <password>` and `/dungeoneer` change your own rank.
- `/xray <radius>` shows a Developer a moving cutaway with a radius of 1–16 blocks. Use `/xray 0` to restore normal rendering. Other players and collisions are unaffected.
- Operator utilities include `/creative [target]`, `/survival [target]`, `/heal [target]`, `/fly`, `/flyspeed <speed>` (0–10), `/fullbright`, `/day`, `/night` and `/more [amount]`.
- `/metalmancer` is a Developer utility. Its presence does not unlock the class for players.

## Economy and progression

<a name="class-item-attunement-15-foundation"></a>

### Class item attunement

- `/classitem attune <class_name> <dungeon_number> <tier_number> <trace_value>`
- `/classitem clear`

Run these in game as a Developer with the item in your main hand. Attunement preserves the display name, enchantments, trims, lore, durability, stack count and unrelated data.

- Use a class ID such as `judicator`. Input ignores case and excludes `none`. Dungeon numbers are positive. For example, `d1`, `D1` and `1` all select Dungeon 1. Tier ranges from 1 to 10. Trace must be zero or greater.
- The tooltip shows the class name in its class color. Only a player with the matching class can equip or use guarded gear. This includes tools, weapons, shields and armor.
- Explicit attunement takes priority over a built-in class restriction such as the Metalmancer’s Satchel of Samples. Attuned banners can still be placed for Plant Flags.
- The item stores `cosmicdungeon:class_attunement`, `cosmicdungeon:class_item_dungeon`, `cosmicdungeon:class_item_tier` and `cosmicdungeon:class_item_trace_value`. The stored Trace field does not guarantee a sale or a price. Check `/currency value` for the current vendor quote.

<a name="currency-attunement-fragment-economy-foundation"></a>

### Currency

- `/currency balance [player]`
- `/currency add <player> <trace|mark|seal|crown|anchor> <amount>`
- `/currency remove <player> <trace|mark|seal|crown|anchor> <amount>`
- `/currency set <player> <trace|mark|seal|crown|anchor> <amount>`
- `/currency clear <player>`
- `/currency capacity <player> <traceAmount>`
- `/currency value`
- `/currency value inventory`

Players can check their own balance and item values. Checking another player’s balance and changing accounts require Developer or console access.

Developers can inspect totals with `/currency report`. A connected Developer or direct server console can list outstanding reviews with `/currency review pending` or inspect an owner with `/currency review <uuid>`.

A currency pickup deposits the whole amount only if the account has enough room.

<a name="faction-15-foundation"></a>

### Faction

- `/faction get <player> <faction>`
- `/faction set <player> <faction> <value>`
- `/faction add <player> <faction> <delta>`
- `/faction list <player>`

Players can read their own faction values. Other reads and all changes require a Developer or the console.

<a name="progression-15-long-term-progression-foundation"></a>

### Progression

- `/progression get <player>`
- `/progression d1 complete <player> <lesserBlooms>`
- `/progression lesser add <player> <amount>`
- `/progression lesser set <player> <amount>`
- `/progression cavern add <player> <amount>`
- `/progression cavern set <player> <amount>`
- `/progression village <player> <true|false>`

Players can read their own progression. Other reads and all changes require a Developer or the console.

<a name="achievement-15-advancement-foundation"></a>

### Achievement

- `/achievement d1regions status`
- `/achievement d1regions set <regionName> <pos1|pos2>`
- `/achievement d1 debug <achievementName> <player>`
- `/achievement grant <player> <achievementId>`
- `/achievement counters <player>`
- `/achievement counters reset <player>`
- `/achievement idol return <player>`
- `/achievement idol provide <provider> <receiver>`
- `/achievement vitalexchange <provider> <receiver> <item>`

Requires a Developer or the console.

- Uses `CosmicAdvancementUtil` with default criterion `triggered`.
- Use `idol return` and `idol provide` to increment Binding Idol counters and validate threshold advancement grants.

<a name="vendor-15-progression--faction-access"></a>

### Vendor

- `/vendor list`
- `/vendor reload`
- `/vendor profile <profileId>`
- `/vendor assign <profileId>`
- `/vendor clear`
- `/vendor info`
- `/vendor spawn <profileId>`
- `/vendor spawn <profileId> <mobType>`
- `/vendor access <profileId>`

Requires a Developer or the console. Targeted actions require a player in game.

Use `/vendor list` to see each short alias and full profile ID. Commands try an exact ID such as `cosmicdungeon:d1/brewing_store` first. A unique short alias such as `brewing_store` also works. If two profiles share an alias, use the full ID. The built-in profiles live under `data/cosmicdungeon/vendor_profiles/d1/`.

Spawning or assigning a profile replaces its prior NPC across dimensions, including future chunk loads. A failed spawn preserves the old NPC. Most profiles use a villager by default. `/vendor spawn save_teleport_npc` uses Beluzon’s Creaking. Use `/vendor spawn general_supply_vendor horse` to choose a compatible alternative. Check your own access and the deciding rule with `/vendor access <profileId>`.

### D1 NPC placement (developer authoring)

- In the template, place the **John_Watson** block at Watson’s feet or use `/d1 watson set <pos>`. Six slot-colored preview banners show where flags will be planted. A duplicate placement gives the Developer a teleport link to the existing marker. Break that marker to move it.
- Run `/world save dungeon_1` to capture the placement. Each new instance replaces its marker with Watson and generates wool pads five blocks around him.
- `/d1 watson status` reports the authored location. `/d1 watson goto` visits the marker and is also available from the duplicate-placement message.
- `/d1 tamsin bind <npc> <selectorX> <selectorY> <selectorZ>` binds a living starting-area NPC beside the selector and replaces the previous Tamsin.
- `/d1 tamsin status` shows the current identity and retained legacy binding records.
- `/d1 tamsin unbind <uuid>` removes that role assignment. Previous copies remain retired.
- For a walkthrough, see [placement and acceptance steps](../ai/D1_IN_GAME_NPC_PLACEMENT_2026-09-20.md).

### Dungeon 1 authoring and diagnostics

| Command | Purpose |
|---|---|
| `/d1 objective status`, `/d1 objective bind <key> <pos>` | Check objective locations or bind a target block. |
| `/d1 journal create <number>`, `/d1 journal preview <number>` | Create or preview the selected journal, numbered 1–3. Follow the returned prompts for edits. |
| `/d1 item inspect` | Check the identity of the item in your main hand before changing its loot designation. |
| `/d1 wolves inspect` | Inspect wolfpack state as a Developer. |
| `/d1 chop inspect <owner>`, `/d1 chop preview <owner> <slot>` | Review one online player’s Farrow’s Chop and preview recovery before applying a decision. |
