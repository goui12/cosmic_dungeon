# Update 1.5.1 Notes

## Later release assembly: FixSet F1-F6 Beta

The six approved inventory, readiness, wolves, development-spawner, ammunition and
loot/reward batches are assembled in [1.8.8-beta.1](1.8.8-beta.1.md).
The [acceptance matrix](../../ai/tasks/FIXSET_F6_20261013.md) distinguishes automated
coverage from pending licensed gameplay. Historical entries below retain their context.

## Later release assembly: Set C Beta

The inventory Skills, class resources, group consent, player Theurgist and run-only
Wolfpack work from Batches19-26 is assembled in
[1.6.16-beta.1](1.6.16-beta.1.md). This supersedes older planned/stub descriptions
only for those completed features; the historical1.5.1 entries below retain their context.
See the [integration report](../../ai/tasks/set-c-integration-20261007.md) for automated
coverage, compatibility and the remaining licensed gameplay acceptance.


## Dungeon party leadership

- The first player to ready up through the class selector is now announced as the **Group Leader** for that dungeon run.
- Added `/dungeoneer kick <player>` for the active Group Leader to remove another member from the run immediately. Kicked players are restored from their pre-run state, returned to the main overworld spawn, and removed from lifecycle/progression tracking so they do not count against completion, abandonment, or dungeon reset registration.

## Added
- Added instant brewing stand ability for the Theurgist class. See [Theurgist Help Guide](../../Classes/Theurgist_Help_Guide.md).

- Added support for Dragoon passive innate ability 3% chain lightning. See [Dragoon Help Guide](../../Classes/Dragoon_Help_Guide.md).

- Added gunpowder crafting ability for Pyroclast class. See [Pyroclast Help Guide](../../Classes/Pyroclast_Help_Guide.md).


## Dragoon Repair Affinity polish

- Dragoon Repair Affinity is implemented as a player-to-player repair service using `/repair <player>`, `/repair accept <player>`, `/repair deny <player>`, and `/repair cancel`. The customer places the damaged item into the repair interface, and the Dragoon supplies required repair materials from inventory.
- The implemented payment model is an account-currency labor fee agreed through the repair UI, not a physical payment slot. The customer confirms readiness, the Dragoon confirms repair, and on successful server validation only the Dragoon materials are consumed, the customer item durability is restored by selected repair units, and the account-currency labor fee transfers.
- Cancel, close, range break, death, logout, server stop, or failed validation paths do not consume/transfer repair materials or currency and return the repair item according to the customer-owned slot rules. The client now clears stale repair state when opening/closing the UI, ignores state packets for non-current container ids, and uses the supplied Repair Affinity textured button PNGs.
- Existing repair-material registrations for `cosmicdungeon:leather_patch`, `cosmicdungeon:chain_link`, and `cosmicdungeon:netherite_repair_fragment` remain unchanged, and this polish pass does not change currency saved-data schemas, vendor profile pricing, class restrictions, spawner/rift/door/progression/faction data, or PNG assets. Updating existing 1.5.0 worlds requires no repair-data migration because repair sessions and invites are in-memory only.

## Region quest reactions

- Moved Plant Flags operator tooling from `/plantflags ...` to `/region quest plant_flags ...`. See [In-Game Commands](../../commands/In_Game_Commands.md#region-quest-reactions-151-location-quest-foundation) and [Achievements & Advancements](../../Achievements/Achievements_and_Advancements.md).
- Quest identifiers for region-backed reactions are single words; use `plant_flags` exactly. This leaves room for future quests such as `JHW_Returns` without allowing multi-word quest names to be confused with command arguments.
- Region-backed quest commands now route through a small handler registry, so future quests can register their own `RegionQuestHandler` without adding quest-specific branches to `/region quest`.
- This refactor reuses the existing Plant Flags saved data format (`cosmicdungeon_plant_flags_v1`) and only changes the command surface. It does not add required saved fields or alter entity/block-entity storage for [Cosmic Mob Spawners](../../Spawners/Spawner_Systems.md), [Rifts](../../Rifts/Rift_System_Guide.md), doors/keys, class selector data, teleportation, or access-policy records. Updating from 1.5.0 to 1.5.1 requires no migration for those systems; keep a normal world backup, deploy the 1.5.1 jar, and run `/region quest plant_flags status` to verify the existing configured cuboid loaded.

## Trading prompt and achievement

- Player-to-player trades can now complete as item-only, currency-only, mixed item/currency, or no-currency item exchanges. The shared server-side finalization harness skips zero-value currency withdraw/deposit operations while preserving balance, capacity, inventory, and menu lifecycle validation, and registered GameTests cover item-only, currency-only, mixed, full-inventory, and currency-capacity-limit paths. See [Trading Guide](../../Trading/Trading_Guide.md#trade-window).
- The trade GUI now spaces coin controls farther apart, treats coins as visual buttons without stack-count overlays, and displays both players' synced balances next to the trade panels. See [Trade GUI Coordinate Map](../../Trading/Trade_GUI_Coordinate_Map.md#trade-gui-layout).
- Fixed the player-to-player trade look prompt so the player name and `CAPS LOCK` instruction render over the prompt background instead of appearing as only a gray box. See [Trading Guide](../../Trading/Trading_Guide.md#starting-a-trade).
- Added the **Handshake Protocol** achievement for completing one successful player-to-player trade. After the server finalizes a trade and grants this advancement, the client stops showing the CAPS LOCK onboarding prompt for that player. See [Achievements & Advancements](../../Achievements/Achievements_and_Advancements.md#trade-onboarding-achievement).
- This change uses generated advancement data and a small login/finalization prompt-state sync. It does not modify server-data-storage methods for entity/block-entity data such as [Cosmic Mob Spawners](../../Spawners/Spawner_Systems.md), doors/keys, [Rifts/RD](../../Rifts/Rift_System_Guide.md), [classes](../../Classes/Class_Selector_System.md), teleportation, or access-policy records. Updating from 1.5.0 to 1.5.1 requires no migration for those systems: keep a normal world backup, deploy the 1.5.1 jar, and let advancement progress sync on player login.

## Vendor mob shells

- [`/vendor spawn <profileId>`](../../commands/In_Game_Commands.md#vendor-15-progression--faction-access) remains backward-compatible and spawns a villager by default. Operators can now pass a mob type, such as `/vendor spawn <profileId> horse`, to use another mob as the vendor shell. See [Vendor entity shells](../../Vendor.md#vendor-entity-shells).
- Vendor shells now render the profile display name above the mob in bold bright neon green, are always marked invulnerable, and have mob AI disabled so they stand still and do not roam.
- The interaction and purchase/sell validation paths are still server-authoritative and keyed to the assigned entity id/profile, so [vendor access gates](../../Vendor.md#access-gates), [class restrictions](../../Classes/Class_Restrictions_and_Inventory.md), [teleportation/rifts](../../Rifts/Rift_System_Guide.md), and [Cosmic Mob Spawners](../../Spawners/Spawner_Systems.md) do not share state with this command change.
- This feature only stores the existing `cosmicdungeon.vendor_profile_id` string on vendor entities and does not modify server-data-storage methods for block entities or existing entity systems such as mob spawners, doors/keys, rifts/RD, class selector data, teleportation, or access-policy records. Updating from 1.5.0 to 1.5.1 requires no migration for those systems: keep a normal world backup, deploy the 1.5.1 jar, and respawn/reassign only the vendors you want to visually change from villager shells to another mob type.

## Vendor profile infrastructure

- Vendor buy offers now support optional `maxPurchasesPerPlayer` positive-integer limits, enforced server-side before currency withdrawal and recorded only after successful item delivery. Limit records are kept in new additive saved data (`cosmicdungeon_vendor_purchase_limits_v1`) keyed by player UUID, vendor profile id, and offer id. Existing 1.5.0 worlds do not require manual conversion because no existing vendor, currency, progression, faction, trade, spawner, rift, door/key, class, teleportation, achievement, or access-policy saved-data schema is modified.
- Vendor result JSON now supports optional `result.maxStackSize` positive integers up to the safe Minecraft item-stack cap. The implementation uses the vanilla `DataComponents.MAX_STACK_SIZE` component on the vendor-provided `ItemStack` only, so vanilla item definitions are not globally changed and `result.count` remains the number sold per click.
- Vendor GUI buy rows now normalize mixed-denomination costs with the same Trace conversion rules used by the server, so storage-friendly Trace prices such as `570 trace` render as `5S 7M` instead of raw `570 Trace`.

## D1 Gritch vendor profile

- Added [`cosmicdungeon:d1/d1_nether_gritch_of_the_barter_pit`](../../Vendor.md#d1-vendor-profiles), displayed as **Gritch of the Barter Pit**, with two buy offers: one golden carrot for `1000` Trace and one glistering melon slice for `1000` Trace.
- This is a datapack vendor-profile addition under the existing vendor reload/list/spawn path. It does not change access-policy records, class systems, teleportation/rifts, Cosmic Mob Spawner entity or block-entity storage, doors/keys, or server-data-storage methods. Updating from 1.5.0 to 1.5.1 requires no data migration for those systems: keep a normal world backup, deploy the 1.5.1 jar, and use `/vendor reload` or restart the server so the new profile is loaded.


## Infinite Dispenser mob eggs

- [Infinite Dispensers](../../Blocks/Block_Interaction_Reference.md#infinite-dispenser) now recognize every `SpawnEggItem` as shootable even when the generated `cosmicdungeon:infinite_shootables` item tag exists for other projectiles. This lets operators fire vanilla eggs such as zombie spawn eggs and modded mob eggs without maintaining duplicate tag entries.
- The spawn-egg path is server-authoritative and reuses the existing block-entity inventory/menu path, so it does not add packets, registries, saved fields, or storage migrations. [Cosmic Mob Spawners](../../Spawners/Spawner_Systems.md), doors/keys, [Rifts/RD](../../Rifts/Rift_System_Guide.md), [classes](../../Classes/Class_Selector_System.md), teleportation, and access-policy records are unchanged. To update safely from 1.5.0 to 1.5.1, keep a normal world backup, deploy the 1.5.1 jar, and leave existing block entities in place; no data fixer or manual conversion is required.


## Cosmic Spawner intrinsic-drop refactor

- [Cosmic Mob Spawners](../../Spawners/Spawner_Systems.md#intrinsic-loot-table-drops-and-per-spawner-rules) now display active mob loot-table drops in [`/spawner info`](../../Spawner_Commands_Features.md#intrinsic-drops-in-spawner-info), including base spawners that only have `SpawnerEntityId` and no custom preset. The display comes from active server loot-table resources/registry data, not a hardcoded vanilla list.
- Developers can set final per-spawner intrinsic chances with `/spawner drop intrinsic <item> <0.0-1.0>`, remove them with the preferred `/spawner drop intrinsic default <item>`, or use the legacy `/spawner drop intrinsic clear <item>` alias. Chat rows expose `[+]`, `[-]`, and `[Default]` controls for the same server-authorized command path.
- Per-spawner rules can override default loot-table items or add custom intrinsic items such as `minecraft:pink_wool` to a zombie spawner. These rules do not modify global vanilla/datapack loot tables.
- Configured intrinsic rules are copied onto spawned entities and applied server-side on death, so custom drops and overrides continue to work for boss one-shot spawns after the spawner block self-destructs. Older already-spawned mobs without entity-attached rules still fall back to the existing `cosmic_spawner_<x>_<y>_<z>` block lookup when possible.
- Existing 1.5.0 placed/configured Cosmic Spawners are preserved. Missing `CosmicSpawnerDataVersion` is treated as legacy 1.5.0 data, loaded lazily, and saved with the current version after normal chunk save. Old `SpawnerPreset/intrinsicDrops` entries are preserved as final configured chances and re-evaluated against active loot tables as overrides or custom-added rows.
- Preset JSON files in `<server_root>/cosmicdungeon/spawner_presets/` are read safely across the 1.5.1 transition. Older `formatVersion: 1` files are logged for upgrade on next save, and nested legacy `spawnerPresetNbt` intrinsic drops remain supported. Keep normal world backups before updating, but developers do not need to redo placed Cosmic Spawners.
- Complex/conditional loot-table chances may display as `complex`, `conditional`, `rare/player/looting`, or similar rather than fake exact percentages. Use explicit per-spawner overrides when an exact final chance is required.

## Fixed
- Fixed hitbox on class chests.

## Potion of Companionship

- Added the Potion of Companionship, a light-pink dungeon party teleport potion.
- Drinking it inside an active dungeon group opens a dungeoneer selection GUI containing only online players in the same active dungeon lifecycle.
- Selecting a dungeoneer teleports the drinker to that player and applies a visible five-minute Teleport Cooldown effect.
- Cooldown and non-dungeon attempts do not consume the potion and provide clear error messages.
- Added the potion to the Food & Drinks and Dungeon Items creative tabs.
- Added the potion to Beluzon Everly's Save Teleport NPC shop for one Seal.

## Dungeon AFK handling

- Added active dungeon AFK detection after more than 15 minutes without server-observable player input. See [Dungeon AFK Handling](../../DungeonLifecycle/Dungeon_AFK_Handling.md).
- Other dungeoneers are warned that the AFK player will no longer receive Group Split until returning; Group Split payout enforcement is active for dungeon mob kills, so AFK members are excluded from the divisor and payout.
- Group Leaders receive clickable `[YES]` / `[NO]` kick prompts for AFK members. `[YES]` reuses the existing Group Leader kick path and `[NO]` does nothing.
- AFK state is transient and does not modify saved entity/block-entity data, so 1.5.0 worlds can update to 1.5.1 without spawner, door/key, rift/RD, class selector, or access-policy migration for this feature.

## Dungeon Group Split

- Dungeon mob kills now pay [Trace Group Split](../../DungeonLifecycle/Dungeon_Group_Split.md) from the mob max-HP heart value. Eligible dungeoneers split the pool evenly through the existing [currency account](../../Economy/Economy_and_Currency.md) deposit path.
- Eligibility is server-side: active run membership, same world as the mob, within 100 blocks, online/non-spectator, and not AFK according to [Dungeon AFK Handling](../../DungeonLifecycle/Dungeon_AFK_Handling.md).
- [`/spawner info`](../../Spawner_Commands_Features.md#spawner-info-display) now shows the configured custom mob name near the top of the panel as `Mob Name`, matching names set by `/spawner name set <display name>` and using `unnamed` when cleared. This is a chat-output-only refactor and does not change Cosmic Mob Spawner block-entity storage, preset JSON formats, entity save data, rift/RD data, door/key data, class selector data, teleportation data, or access-policy records. Updating from 1.5.0 to 1.5.1 requires no spawner data migration for this display fix; keep normal backups and deploy the 1.5.1 jar.
- [Cosmic Mob Spawners](../../Spawners/Spawner_Systems.md) now tag every newly spawned mob with the shared `cosmic_spawner_<x>_<y>_<z>` marker used by Group Split, including base-entity-only spawners with no optional preset, boss one-shot flag, or mob cap.
- These 1.5.1 trade GUI/finalization fixes are runtime menu/network behavior and do not change currency saved-data schemas. This update also keeps runtime/server-player currency and runtime SpawnData state only; it does not add required saved fields or invalidate existing entity/block-entity storage for [Cosmic Mob Spawners](../../Spawners/Spawner_Systems.md), [Rifts](../../Rifts/Rift_System_Guide.md), doors/keys, [classes](../../Classes/Class_Selector_System.md), teleportation, or access-policy data. Updating from 1.5.0 to 1.5.1 requires no data migration for those systems; keep normal world backups, deploy the 1.5.1 jar, and let existing placed spawners tick naturally to tag future spawns.

## Help Menu Classes Subpage

- Added a [Help Menu Classes Subpage](../../Classes/Help_Menu_Classes.md) under the in-game **H** help menu with four visible class buttons, up/down paging through sixteen class slots, class text pages, and left-arrow navigation back to the previous help page.
- Metalmancer and Deadeye are visible but disabled for unreleased Dungeon 2 content; eight placeholder slots are disabled as **COMING SOON!** until their class guides are defined.
- Help-menu class metadata now lives in a small client-side model, while editable titles and guide copy use the standard `en_us.json` language file.
- This is a client-only GUI/content change. It does not change server-data-storage methods for entity/block-entity data such as [Cosmic Mob Spawners](../../Spawners/Spawner_Systems.md), doors/keys, [Rifts/RD](../../Rifts/Rift_System_Guide.md), [classes](../../Classes/Class_Selector_System.md), teleportation, or access-policy records. Updating from 1.5.0 to 1.5.1 requires no migration for those systems: keep a normal world backup, deploy the 1.5.1 jar, and let clients open the updated H menu.

## Cosmic Spawner summary HUD

- [`/spawner showlabels [true|false]`](../../Spawner_Commands_Features.md#spawner-showlabels) now controls a per-player, developer-only bottom-right HUD panel while looking at a [Cosmic Mob Spawner](../../Spawners/Spawner_Systems.md), replacing the old teal in-world mob-type label. The panel shows mob type, configured mob name, per-spawner cap, and delay range, then disappears when that developer looks away. Developers can tune the panel locally through client config values for position, opacity, and pixel offsets.
- This change uses per-server-session, per-player in-memory showlabels preferences keyed by player UUID, with server-authorized sync on command use, login, and rank loss. It does not change server-data-storage methods for entity/block-entity data such as Cosmic Mob Spawners, doors/keys, [Rifts/RD](../../Rifts/Rift_System_Guide.md), [classes](../../Classes/Class_Selector_System.md), teleportation, or access-policy records. Updating from 1.5.0 to 1.5.1 requires no migration for these systems: keep a normal world backup, deploy the 1.5.1 jar, and let each developer enable their own HUD with `/spawner showlabels [true|false]`.

## Phase 6 Cosmic Spawner Intrinsic Drop Counts

Cosmic Mob Spawner intrinsic drops now use lossless rule rows with a stable rule id, item id, final chance, stack count, and rule kind. Use `/spawner drop intrinsic <namespace:item> <chance 0.0-1.0> [quantity]`; omitted quantity defaults to `1`, and counts are clamped to the safe 1-64 range.

Multiple independent rules for the same item are supported. For example, potato rules at `1.0 1`, `0.5 2`, and `0.1 5` roll separately, so one kill can drop 1, 3, 6, or 8 potatoes depending on which rows succeed. Chance always applies to that configured stack, not to the combined item total.

`/spawner info` shows configured rows as `Chance: <percent> [+] [-] Count: <n> [+] [-] [Default]`. The chance and count buttons target the stable rule id for that row, so duplicate item rows are safe. Clicking `[Default]` on a configured row removes only that rule; `/spawner drop intrinsic default <item>` and the backward-compatible `/spawner drop intrinsic clear <item>` remove all configured rules for that item and restore vanilla/datapack default behavior. `/spawner drop intrinsic add <item> <chance> [quantity]` always adds a new independent rule, while `/spawner drop intrinsic <item> <chance> [quantity]` upserts by item/count for convenience.

Save migration is lazy and backward-compatible: 1.5.0 data, block-entity data versions 150/151, preset versions 2/3, preset file formats 1/2, old `intrinsicDrops` maps, and Phase-5 `intrinsicDropRules` keyed by item id are read as one count-1 rule per old item chance. New block entities save as data version 152, presets save as preset version 4, and preset JSON saves as format version 3 while preserving the full `spawnerPresetNbt` rule list. The legacy `intrinsicDrops` mirror remains compatibility-only and cannot represent duplicate rows.

## Phase 7 Cosmic Spawner Spawn Defaults

Cosmic Mob Spawners now apply a small server-side spawn-default pass only to mobs carrying that spawner's `cosmic_spawner_<x>_<y>_<z>` marker. Vanilla Wardens spawned by Cosmic Spawners receive a 1200-tick `minecraft:dig_cooldown` brain memory so they do not immediately dig after spawning.

Vanilla `minecraft:slime` and `minecraft:magma_cube` spawned by Cosmic Spawners are raised to the max standard size 4 using the entity API so health and dimensions refresh correctly. Larger entities are not shrunk, and naturally spawned mobs are unaffected.

This phase does not change Cosmic Spawner block-entity storage, preset JSON/NBT storage, intrinsic drop rule storage, rift/RD data, door/key data, access policy, class, teleportation, or dungeon reset data. The only new marker is per spawned entity: `cosmicdungeon:spawner_spawn_defaults_applied_version`, used to avoid reapplying the defaults forever.

## Preflight audit baseline (help menu, vendors, factions, repair, teleportation)

This audit records the source-verified baseline that guided the help-menu polish, settings, spawner HUD, vendor pricing, faction, and repair documentation work. Later 1.5.1 sections below describe the integrated GUI and documentation updates.

### Help menu and asset baseline

- The current H help menu is client-only and opens/closes from the registered `H` keybind. It uses `HelpMenuScreen`, `HelpMenuContent`, and `HelpMenuKeybindClient` with titles/body copy from `assets/cosmicdungeon/lang/en_us.json`.
- `HelpMenuScreen` now uses the supplied `384x240` `textures/gui/menu/background_large.png` canvas for the large player help GUI. The legacy `background.png` remains documented as small/legacy art only and is not a fallback for the large menu.
- `HelpMenuScreen` and helper classes use the supplied `128x24` text-button assets and `28x28` arrow assets without modifying PNG files.
- PNG dimension baseline for supplied help-menu art:
  - `background_large.png`: `384x240` and should be used for the professional large help GUI.
  - `background.png`: `256x192` legacy/small art only; do not use it as the fallback for the large help GUI.
  - `title.png`: `128x32`.
  - `text_button.png`, `text_button_hover.png`, `text_button_selected.png`, `text_button_disabled.png`: `128x24`.
  - `left_button.png`, `left_button_hover.png`, `right_button.png`, `right_button_hover.png`, `up_button.png`, `up_button_hover.png`, `down_button.png`, `down_button_hover.png`: `28x28`.

### Current system baseline for later prompts

- Achievement onboarding grants `achievements/im_rich` on first login, deposits 5 Trace, and sends a reward message. The visible lang title is now `First Trace`, and the description introduces Trace as currency for purchases, upgrades, and dungeon rewards.
- Keeping the internal achievement id `achievements/im_rich` while changing only the visible lang title to `First Trace` is the safest future path because code, generated advancement JSON, and persisted player advancement progress all key off the id.
- Class vanilla-use restrictions are server-side through `AccessPolicy.allowClassGatedVanillaUse`: Dragoon can use anvils, Theurgist can use brewing stands, and developers bypass the gate. Judicator is not the anvil class.
- Class-attuned equipment restrictions are server-side and centralized through the class item guard/restriction event path; future UI/help text must not imply client-only enforcement is authoritative.
- Vendor profiles are datapack JSONs under `data/cosmicdungeon/vendor_profiles`. Elias Centvin exists as the `cosmicdungeon:d1/weapon_supplier` profile display name.
- Vendor access currently supports profile-level village access, NPC tier/system, and faction tier requirements, plus offer-level progression flag, NPC tier, and faction tier checks. Offer-level `requiredFactionTier` now evaluates against the profile-level registered faction id and is enforced in both the server-built unlocked-offer state and the server purchase path; invalid or unregistered profile `requiredFaction` ids fail closed during loading/access checks instead of inheriting the faction service fallback tier. The later 1.5.1 vendor work adds the class-restricted `requiredClasses` offer field, so class-gated stock is now server-authoritative where profile JSON declares it.
- Vendor buyback pricing currently uses class-attuned trace metadata and optional buyback rule multipliers parsed from profile JSON. NPC/vendor faction pricing multipliers are not implemented as active code.
- Active faction code currently defines the JHW faction and player faction saved data/service/command support. NPC/vendor faction concepts beyond that are design-only unless represented as profile access requirements.
- Teleportation is active for the Potion of Companionship and rift systems. The potion opens a dungeoneer-target selection flow, performs server-side teleport validation, and applies a teleport cooldown. Broader travel-service concepts are integrated into the travel-service design notes and remain future/design documentation unless source code implements them.
- Cosmic Spawner HUD/label code is split between a server-authoritative `/spawner showlabels` path and client rendering/config state. The client config controls position/opacity only; later changes must not let client-only settings authorize developer HUD access.
- Important saved-data/storage ids observed in source/docs include spawners via block entity NBT with `CosmicSpawnerDataVersion`, doors/keys via `cosmicdungeon_door_passages_v2` and `cosmicdungeon_door_locks_v1`, rifts via `cosmicdungeon_rifts_v2` with legacy `cosmicdungeon_rifts`, regions/access policy via `cosmicdungeon_regions` and ranks/dev password data, class selector block-entity data, teleportation runtime cooldown/effect state, vendors via assigned entity profile id, currency via player currency data, factions via player faction data, progression via player progression data, and achievements via generated advancements plus achievement counter data.

### Integrated design-note exposure classification

The design-note context for factions, NPC/vendor faction behavior, First Trace, Elias Centvin, pricing, Dragoon repair, and travel services has been integrated into repository documentation. Player-facing H-menu content should continue to expose only source-verified, dungeoneer-safe behavior:

- Implemented and safe to expose in player help: `First Trace`/first-login Trace reward, player currency denominations, Potion of Companionship target teleport with cooldown, player-facing class basics that are already implemented, rift use where documented as gameplay, and Elias as an active weapon-supplier vendor profile.
- Implemented but developer/world-designer-only, docs only: `/vendor` authoring/spawn/reload/list flows, faction setup/debug, `/spawner` authoring/HUD label controls, `/rift` authoring, `/rank`, `/developer`, `/classitem`, achievement debug, region setup, and door debug/configuration commands.
- Design/future documentation only: broader travel services, NPC/vendor faction price multipliers, Dragoon Repair Affinity UI, class-restricted vendor offer visibility/purchase, and pricing-master-list values not already encoded in vendor profile JSON or class-attuned item metadata.

### Compile baseline

- Initial `./gradlew compileJava` ran under Java 25 and failed before compilation with `Unsupported class file major version 69`.
- Re-running with Java 21 is the valid baseline path for this repository; `JAVA_HOME=$(mise where java@21.0.2) PATH="$(mise where java@21.0.2)/bin:$PATH" ./gradlew compileJava` completed successfully with two existing deprecation warnings in `ModAdvancementProvider`.

## Client Help Menu Framework

- Refactored the H-key Cosmic Dungeon help menu from the legacy compact 256x192 layout into a centered 384x240 two-pane GUI using `background_large.png`.
- Added reusable client-only layout, asset, textured-button, scroll-state, and rich-text renderer helpers for scalable future help pages.
- Replaced hardcoded main/class button math with a data-driven scrollable navigation index sourced from help content pages.
- Added scrollable clipped navigation and rich-text content panes with mouse-wheel support, scroll clamping, and contextual up/down scroll buttons.
- Standardized text buttons to the 128x24 normal/hover/selected/disabled PNG states already present under `textures/gui/menu/`.
- Replaced the old class cycling screen with visible class entries for Theurgist, Pyroclast, Bogatyr, Dragoon, Venefex, Judicator, plus disabled Metalmancer and Deadeye placeholders marked Coming in Dungeon 2.
- This is a client-only UI refactor. It changes no packets, saved data, server authorization, access policy, class storage, teleportation, rifts/RD, spawners, doors/keys, vendors, trading, currency, progression, factions, or achievements. No data migration is required.

## First Trace, Dragoon anvil access, and design-note documentation

- Renamed the visible first-login onboarding achievement to **First Trace** while preserving the internal `cosmicdungeon:achievements/im_rich` advancement path for existing player advancement compatibility. The reward remains 5 Trace, and the login chat copy now identifies the First Trace reward.
- Updated Trace documentation with lore/value framing: Trace is stabilized severed divine attunement used for purchases, upgrades, dungeon rewards, vendor buyback, and trades where implemented.
- Corrected class vanilla-use access so Dragoon is the anvil/repair-support class. Judicator is not the anvil class. Theurgist brewing stand access and class-attuned equipment restrictions remain unchanged.
- Added documentation homes for faction, NPC/vendor faction, Elias Centvin, pricing master list, Dragoon repair-system design, and travel-service planning notes. Future systems such as NPC faction pricing, Elias stock overhauls, class-restricted vendor offers, broader travel services, and a full Dragoon Repair Affinity UI remain documented as design/future unless source support exists.


## Vendor/Elias/pricing/faction consistency pass

- Verified Elias Centvin is the active `cosmicdungeon:d1/weapon_supplier` profile at `data/cosmicdungeon/vendor_profiles/d1/weapon_supplier.json` with village access, D1 NPC tier 2, and current weapon/tool stock. Because D1 NPC tier 2 derives from 10 cumulative Lesser Blooms, the profile matches the vendor-access design note without data migration.
- Implemented the already-parsed offer-level `requiredFactionTier` gate server-side. It now affects the unlocked-offer list sent to the client and is rechecked when purchase packets are handled. Unknown profile faction ids are rejected during profile loading and fail closed if encountered at runtime.
- Earlier planning kept Dragoon-only repair materials out of Elias stock until class gates existed; the later live D1 vendor pricing alignment now adds those offers with server-authoritative `requiredClasses: ["dragoon"]` gates.
- Documented NPC/vendor faction ranges, Lesser Bloom faction gain, NPC kill faction loss, and dynamic faction price multipliers as design-only; no NPC faction saved data, kill tracking, Lesser Bloom faction gain, or dynamic faction pricing was added.
- Saved-data formats were not changed.

## Complete dungeoneer-facing H help menu

- Populated every main H-key help-menu category with concise player guidance for getting started, dungeons, classes, party flow, trading, vendors, currency, progression, factions, teleportation, achievements, and quick references.
- The in-game menu is intentionally external/dungeoneer-facing only: player-safe commands are listed, while developer, operator, debug, and world-authoring commands remain in markdown documentation instead of the live H menu.
- Class pages now describe currently supported player mechanics for Theurgist brewing, Pyroclast gunpowder crafting, Dragoon anvil access and chain lightning, and class-attuned gear/chest use without exposing unreleased mechanics.
- Metalmancer and Deadeye remain the only disabled help-menu stubs and say only that they are Coming in Dungeon 2.
- Future/internal teleport, faction, vendor, and Dragoon repair notes are not presented as live mechanics unless current source support exists.
- This is a client-only help-content and documentation update. It does not change packets, saved data, server authorization, access policy, class storage, teleportation, rifts/RD, spawners, doors/keys, vendors, trading, currency, progression, factions, achievements, or PNG assets. No data migration is required.

## Cosmic Dungeon Settings and Spawner HUD preferences

- Added a client-side **Cosmic Dungeon Settings** screen reachable from Minecraft **Options** through a visible **Cosmic Dungeon** button, and from **Mods → Cosmic Dungeon → Config** through NeoForge's config screen extension point when that flow is available.
- Added a **Cosmic Spawner HUD** settings subsection for local HUD field toggles. The existing four-line HUD defaults are preserved: mob type, mob name, cap, and delay remain enabled by default.
- The authorized bottom-right Cosmic Spawner preview is now dynamically assembled from enabled fields only, with no gaps for disabled rows. Its height follows actual rendered rows, its width follows content up to `spawnerHud.maxWidth`, and long text wraps within that cap. The Delay row reports the stable configured min/max range only, avoiding stale client-side live countdown values; Spawn Count remains the configured value because temporary server-side boss/cap limiting is no longer saved or synced.
- Added optional client display toggles for coordinates, boss one-shot, boss spawned, spawn count, spawn range, required player range, max nearby entities, preset present, and equipment. These new extras default off.
- Added compact equipment icon/text modes. Icon mode renders configured non-empty preset equipment slots with slot labels and wraps icon rows at the HUD max width; text mode renders compact slot/item names. Loot tables and intrinsic drop rules remain intentionally excluded from the HUD and stay in `/spawner info`/documentation.
- Added client HUD preferences for maximum width and equipment mode while preserving the existing bottom-right default position, opacity, horizontal offset, and vertical offset config behavior.
- These settings are client display preferences only. The server-authoritative per-player `/spawner showlabels [true|false]` permission/sync path still controls whether the HUD can appear, so local config changes do not authorize non-developers to see spawner HUD data.
- No Cosmic Spawner saved-data format, block entity storage, preset storage, rift/RD data, door/key data, teleportation data, class selector data, vendor data, faction data, currency data, progression data, access-policy data, or achievement tracking data changed for this settings UI. See [Spawner Systems](../../Spawners/Spawner_Systems.md#client-cosmic-dungeon-settings-and-spawner-hud-preferences) for usage details.
- A dedicated HUD/showlabels saved-data audit confirmed that block-entity keys, preset NBT keys, preset JSON fields, equipment serialization, boss/cap/delay/spawn settings serialization, and intrinsic drop compatibility handling remain on the existing 1.5.1 paths; no additional migration is required for placed spawners or preset files. The audit also verified that HUD rows use configured/static client-synced state rather than unsynced live server counters, with `Boss Spawned` documented as the persisted one-shot completion flag.


## Per-player Cosmic Spawner showlabels authorization

- Replaced the old global `/spawner showlabels` developer HUD switch with a per-player server-session preference. `/spawner showlabels` toggles only the executing developer, while `/spawner showlabels true` and `/spawner showlabels false` explicitly set that developer's personal state.
- Login sync now sends each player only their effective state: developers receive their stored in-memory preference for the current server session, while non-developers or players who lost developer status receive `false`. Rank demotion and `/dungeoneer rank` revoke the HUD immediately for the affected online player.
- The client still stores only the last server-authorized `SpawnerLabelPayload` value; client config can choose how authorized HUD rows display but cannot grant label access.
- This is command/network/session state only. It does not change Cosmic Spawner block-entity NBT, Cosmic Spawner preset files, entity/block saved data, rift/RD data, door/key data, class selector data, teleportation data, vendor data, faction data, currency data, progression data, access-policy data, or achievement tracking data.

## Final migration and regression-safety notes

- Help menu UI/content changes are client presentation only and require no server data migration. See [Help Menu](../../Help_Menu.md).
- **First Trace** is a visible title/description rename for the onboarding achievement; the internal advancement id remains `cosmicdungeon:achievements/im_rich`, preserving existing advancement-file compatibility and the 5 Trace reward path. See [Achievements & Advancements](../../Achievements/Achievements_and_Advancements.md#first-trace-onboarding-achievement).
- Dragoon anvil access is a server-side behavior correction, not a saved-data change; Judicator remains unrelated to anvil access, and Theurgist brewing stand access is unchanged. See [Class Restrictions & Inventory](../../Classes/Class_Restrictions_and_Inventory.md#dragoon-anvil-access).
- Cosmic Spawner HUD field toggles and per-player `/spawner showlabels` authorization do not change `cosmic_spawner` block-entity saved data or Cosmic Spawner preset file formats. See [Spawner Systems](../../Spawners/Spawner_Systems.md#client-cosmic-dungeon-settings-and-spawner-hud-preferences) and [Spawner Commands](../../Spawner_Commands_Features.md#spawner-showlabels).
- Existing 1.5.0 spawners, doors/keys, rifts/RD, class selector data, teleportation data, region/access policy data, vendor data, currency, faction, progression, and achievement tracking should not need manual conversion for these help-menu, First Trace display, Dragoon anvil, settings, or showlabels changes unless another feature-specific section explicitly documents a migration.
- As always, take a normal world backup before deploying a new jar.


## Farrow's Chop, Beatrix's Campfire, and default Main Village rift destination

- Added default rift destination seeding for `main_village`. It is created only if missing, stored in existing `cosmicdungeon_rifts_v2` rift destination data, and never overwrites developer edits.
- Added `/rd move <name>` / `/rift destination move <name>` so developers can update a destination to their current dimension and block position without deleting portal links or rift blocks.
- Added Raw Farrow's Chop, Farrow's Chop, Beatrix's Campfire, and the Nostalgia Bait advancement. Farrow's Chop targets `main_village` and is not consumed if teleport fails.
- This is additive and does not change rift saved-data schema, portal records, tile links, spawners, doors/keys, class selector data, Potion of Companionship data, AccessPolicy/rank data, vendors, currency, factions, progression, or achievement storage schemas. Existing worlds need no manual conversion.


## Eon Penrose Brewing Store

- Updated the live Dungeon 1 Eon Penrose Brewing Store profile with the requested ingredient, brewing equipment, potion, splash potion, and lingering potion prices.
- Added server-authoritative offer-level class gates for vendor profiles through `requiredClasses`; the client shows gated rows locked, and the server rechecks gates during purchase.
- Kept Dungeon 2 brewing stock as documentation/planning only until a real server-authoritative Dungeon 2 gate exists.
- Live brewing offers sell one item per click so per-item prices cannot be exploited through stack-count results.

## Prompt 03 help guide, NPC lore, and achievement content

- Expanded the H help menu with concise dungeoneer-facing pages for the Brewing Store and Village Souls, plus updated Vendor, Travel, Progression, and Achievements copy.
- Added markdown lore/docs for Naton Whitlock, Elias Centvin, Eon Penrose, Beatrix Farrow, Tamsin Vane, John Hamish Watson, and Farrow's Chop teleportation.
- Documented **Nostalgia Bait** as live through successful Farrow's Chop travel.
- Documented **The Tamsin Tax** as planned/docs-only because the current source has no player-facing Tamsin payment interface. No developer-only command grant path was added.
- No saved-data format, rift/RD schema, spawner schema, door/key data, class selector data, teleportation saved data, vendor saved data, currency data, progression data, faction data, or achievement tracking storage changed for this content pass.

## Dragoon Repair Affinity UI/system

- Added the live player-to-player Dragoon Repair Affinity interface and `/repair` command flow.
- Dragoons can invite a customer, the customer owns the damaged-item slot and optional labor fee, and successful finalization consumes Dragoon repair materials, transfers the optional fee, and repairs the item in 25% max-durability units.
- Supported groups are leather armor, gold gear, chainmail armor, iron gear, diamond gear, and netherite gear. Unsupported special items remain unsupported with a friendly message.
- This does not add direct Elias shop repair service, D2 Deadeye exceptions, unsupported special-item repair, or any world saved-data migration.


## Live D1 vendor pricing alignment: Elias, Naton, Eon, and Beatrix

- Aligned Elias Centvin's live `cosmicdungeon:d1/weapon_supplier` profile to the current weapon/tool/ammunition pricing list, including Trace-total costs for mixed denominations and a max-stack-64 Arrow result.
- Added Elias's live Dragoon-only repair-material offers using server-authoritative `requiredClasses: ["dragoon"]` gates. Direct Elias shop repair services remain design/future because no direct repair-service offer type exists in the live vendor system.
- Replaced Naton Whitlock's old placeholder/extras with the current General Supply stock and added Bucket at 5 Marks.
- Added Beatrix Farrow's live D1 `cosmicdungeon:d1/food_vendor` profile for raw food, Beatrix's Campfire, and one-per-player Raw Farrow's Chop/Farrow's Chop offers. Existing worlds do not require manual conversion because vendor profiles reload from datapack JSON and purchase-limit storage was already additive.
- Added vendor-result stack caps to Eon Penrose's D1 Brewing Store offers and kept the D2 potion list documented as future-only instead of adding those offers to the D1 profile.
- Vendor pricing tables remain in markdown vendor/economy docs, not in the in-game H help menu.

## Prompt 03 NPC lore and H-menu pages

- Added full dungeoneer-facing NPC lore/backstory pages to the H-key help menu for Naton Whitlock, Elias Centvin, Eon Penrose, Beatrix Farrow, Tamsin Vane, and John Hamish Watson.
- Added a small `HelpBlock.longText(...)` helper so long lore blocks are split into readable wrapped paragraphs inside the existing scrollable help-menu content viewport.
- Updated NPC documentation with the same full lore and linked vendor documentation back to NPC lore pages without duplicating price tables in the in-game help menu.
- Clarified that Watson's six spectral blooms are unique placed dungeon bloom items tied to his D1 spiritual release/objective, while Lesser Blooms remain separate restoration/progression collectibles for NPC/vendor access, achievements, and unlocks.
- Tamsin Vane's lore is documented, but her map interface, dungeon broker UI, Tamsin Tax payment flow, and queue system remain future/stubbed unless implemented by live source.
- This is a client help-content and markdown documentation update only. It does not change server-data-storage formats, Cosmic Mob Spawner NBT/presets, doors/keys, rifts, class selector data, teleportation, access-policy records, vendor transaction state, currency state, faction state, or progression saved data; existing 1.5.0 worlds do not require manual conversion.

## Final vendor/lore/repair regression audit

- Re-audited the D1 live vendor profiles after the Elias/Naton/Eon pricing alignment and Beatrix Farrow addition. The live vendor JSONs continue to use registered item ids, registered potion ids, valid class gates, and valid currency denominations; D2 brewing/potion concepts remain documentation-only until a real D2 vendor system exists.
- Confirmed `maxPurchasesPerPlayer` is additive saved data only, is enforced on the server purchase path, and records counts only after item delivery succeeds. Existing worlds require no manual conversion for this purchase-limit data.
- Tightened the vendor purchase inventory precheck so purchases can still complete when a full inventory has room in an existing compatible stack, including stacks whose vendor-provided max-stack component differs from vanilla. Failed delivery still refunds currency and does not increment purchase limits.
- Re-audited NPC lore/help-menu content for Naton, Elias, Eon, Beatrix, Tamsin, and Watson. The H-menu pages remain scrollable lore/backstory pages rather than vendor price tables; Tamsin remains future/stubbed, Watson's six spectral blooms remain distinct from Lesser Blooms, and Lesser Blooms remain the side-hustle/restoration collectible track for achievements, vendor access, and unlocks.
- Re-audited Dragoon Repair Affinity UI/state safety. The screen uses the existing textured repair button PNGs with normal, hover, disabled, and selected states; client state clears on open/close; incoming state packets are ignored for inactive container ids; in-memory sessions clear on server stop; and documentation describes the implemented account-currency labor-fee model rather than a physical payment slot.
- No spawner/rift/door/key/class selector/class-attuned item/currency/progression/faction/achievement/teleportation/access-policy saved-data schema migration was introduced by this final audit.

## Dungeon world reset entity cleanup

- `/world reset <dungeon>` now performs an extra server-side entity-storage restore pass after chunk/entity IO cache invalidation. This prevents mobs spawned after the latest `/world save <dungeon>` from surviving an in-process reset just because the server has not restarted yet, while entities present in the saved snapshot, such as intentionally placed villagers or vendor shells, remain part of the restored world state.
- The reset path is still server-authoritative, still refuses to run while players are inside the target dungeon dimensions, and does not add packets, registries, command arguments, block-entity fields, or new saved-data schemas. It only tightens the filesystem restore sequence for the dungeon dimension `entities` and chunk `region` folders that are already included in snapshots.
- Safe update from 1.5.0 to 1.5.1: keep a normal world backup, deploy the 1.5.1 jar, and run `/world saves <dungeon>` before resetting. Existing snapshots, [Cosmic Mob Spawners](../../Spawners/Spawner_Systems.md), [Rifts/RD](../../Rifts/Rift_System_Guide.md), doors/keys, [class selector and teleportation workflows](../../Classes/Class_Selector_System.md), and access-policy records do not require migration.

## Beatrix Campfire model/entity compatibility and vendor locked-label polish

- Beatrix's Campfire now remains compatible with the vanilla `minecraft:campfire` block entity through NeoForge's block-entity add-blocks event, preserving normal campfire lighting, extinguishing, waterlogging, smoke, cooking, breaking, chunk reloads, and the lit-only Raw Farrow's Chop to Farrow's Chop interaction without adding a duplicate custom campfire block entity.
- The Beatrix's Campfire item definition now points at the existing lit 3D block model generated by datagen, and both Beatrix Campfire block models declare cutout rendering. The stale handwritten item model that referenced the missing `cosmicdungeon:item/beatrix_campfire` model was removed after datagen confirmed the normal generated item definition is emitted.
- Beatrix's Campfire is now included in the vanilla `minecraft:campfires` and `minecraft:mineable/axe` block tags generated by server datagen.
- Locked vendor offers now use a single disabled **LOCKED** button as the visual lock indicator. The locked row border, paging, tooltips, and server-authoritative purchase validation remain unchanged, so manipulated purchase packets for locked offers still fail server-side.
- Safe update from 1.5.0 to 1.5.1: stop the server, make a full backup of the server folder/world, replace the Cosmic Dungeon mod jar on the server and every client with the same 1.5.1 build, then restart. Do not delete world, config, datapack, player-data, rift/RD, vendor, currency, faction, progression, access-policy, door/key, spawner, or other data files.
- This fix does not change registry IDs, NBT keys, saved-data schemas, rift/RD storage, teleportation storage, Cosmic Mob Spawner data, door/key data, vendor transaction storage, currency storage, faction storage, progression storage, or Access Policy data. No 1.5.0 data migration or rollback-specific storage conversion is required; rollback is the normal jar rollback paired with restoring the pre-update backup if the world was opened with the newer jar.
- Regression audit: Access Policy, classes, teleportation/rifts/RD, Cosmic Mob Spawners, doors/keys, vendors, currency, factions, progression, and dedicated-server/client shared-jar compatibility were reviewed for this patch and were not modified beyond the vendor locked-label presentation and Beatrix Campfire compatibility/model/tag fixes described above.

### H-key help menu directory refactor

- Refactored the H-key help menu from a flat page list into a directory-style guide with root entries for Get Started, Dungeons, Party, Classes, General, and References.
- Added directory navigation with Back support, pane-specific navigation/content arrow buttons, and semi-transparent dark backgrounds behind both panes.
- Fixed rich-text measurement for Note blocks by sharing wrap-width calculations between measuring and rendering, plus bottom scroll padding so final lines can scroll fully into view.
- Increased the current page title slightly through GUI pose scaling while preserving the title artwork and color.
- Preserved the client-only boundary: this refactor does not change server data, registries, networking, access policy, class logic, vendors, teleportation/rifts, or Cosmic Mob Spawner behavior.

## Cosmic Dungeon 1.8.20 Beta 1

[Cosmetic hats, potion selectors and brewing fuel](1.8.20-beta.1.md).
