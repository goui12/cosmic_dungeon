# Changes previously listed in individual guides

These entries describe older builds. See the [offline guide index](../../README.md) for current instructions.

[Back to Old Update Notes](README.md)

## Class Restrictions and Inventory

Source guide · [Class_Restrictions_and_Inventory.md](../../Classes/Class_Restrictions_and_Inventory.md)

- **1.5:** Added class-item attunement metadata, dynamic class tooltips, server-side equipment restrictions, Metalmancer policy unification, Plant Flags banner carve-out, and class-attuned vendor sell values.

## Economy and Currency

Source guide · [Economy_and_Currency.md](../../Economy/Economy_and_Currency.md)

- **1.5:** Added account balances, tender-item pickup, denominations, capacity checks, value commands, vendor integration, and trade integration.

## Trading Foundation (1.5) (IN GAME COMMANDS)

Source guide · [IN_GAME_COMMANDS.md](../../IN_GAME_COMMANDS.md)

- Added direct player-to-player trading foundation with item offers plus Attunement Fragment (Trace) balance transfers via CurrencyService.
- Added normal-player trade commands: `/trade <player>`, `/trade accept <player>`, `/trade deny <player>`, `/trade cancel`.
- Added pending invite metadata with 30-second expiration, 3-second requester cooldown, clickable accept/deny chat buttons, active-trade validation, logout/menu-close cleanup, safe item returns, and read-only other-player offer slots.
- Added server-authoritative active-trade flow with ready + confirm states: GUI accept first locks the current offer as accepted/ready, the same GUI accept confirms/finalizes only after both players are ready, GUI deny cancels and returns offered items, and one-sided finalization is rejected.
- Added trade network payloads via ModNetwork for request/accept/currency/ready/confirm/cancel, server-to-client `S2C_TradeState`, and the CAPS LOCK look-target trade request hotkey payload. The hotkey uses the existing Cosmic Dungeon Controls category, does nothing while screens are open, and shares the same invite path/cooldown as `/trade <player>` after server range/dimension/look validation. `S2C_TradeState` is view-specific and keeps trade screens synced with self/other names, Trace balances, Trace offers, ready/confirm status, and status messages while item offers remain menu-slot synchronized; legal pre-acceptance offer changes reset both players' ready/confirm state, while accepted offers lock item and currency editing until cancel.

## Phase 6 Cosmic Spawner Intrinsic Drop Counts (Known Bugs)

Source guide · [Known_Bugs.md](../../Known_Bugs.md)

Cosmic Mob Spawner intrinsic drops now use lossless rule rows with a stable rule id, item id, final chance, stack count, and rule kind. Use `/spawner drop intrinsic <namespace:item> <chance 0.0-1.0> [quantity]`; omitted quantity defaults to `1`, and counts are clamped to the safe 1-64 range.

Multiple independent rules for the same item are supported. For example, potato rules at `1.0 1`, `0.5 2`, and `0.1 5` roll separately, so one kill can drop 1, 3, 6, or 8 potatoes depending on which rows succeed. Chance always applies to that configured stack, not to the combined item total.

`/spawner info` shows configured rows as `Chance: <percent> [+] [-] Count: <n> [+] [-] [Default]`. The chance and count buttons target the stable rule id for that row, so duplicate item rows are safe. Clicking `[Default]` on a configured row removes only that rule; `/spawner drop intrinsic default <item>` and the backward-compatible `/spawner drop intrinsic clear <item>` remove all configured rules for that item and restore vanilla/datapack default behavior. `/spawner drop intrinsic add <item> <chance> [quantity]` always adds a new independent rule, while `/spawner drop intrinsic <item> <chance> [quantity]` upserts by item/count for convenience.

Save migration is lazy and backward-compatible: 1.5.0 data, block-entity data versions 150/151, preset versions 2/3, preset file formats 1/2, old `intrinsicDrops` maps, and Phase-5 `intrinsicDropRules` keyed by item id are read as one count-1 rule per old item chance. New block entities save as data version 152, presets save as preset version 4, and preset JSON saves as format version 3 while preserving the full `spawnerPresetNbt` rule list. The legacy `intrinsicDrops` mirror remains compatibility-only and cannot represent duplicate rows.

## Phase 7 Cosmic Spawner Spawn Defaults (Known Bugs)

Source guide · [Known_Bugs.md](../../Known_Bugs.md)

Cosmic Mob Spawners now apply a small server-side spawn-default pass only to mobs carrying that spawner's `cosmic_spawner_<x>_<y>_<z>` marker. Vanilla Wardens spawned by Cosmic Spawners receive a 1200-tick `minecraft:dig_cooldown` brain memory so they do not immediately dig after spawning.

Vanilla `minecraft:slime` and `minecraft:magma_cube` spawned by Cosmic Spawners are raised to the max standard size 4 using the entity API so health and dimensions refresh correctly. Larger entities are not shrunk, and naturally spawned mobs are unaffected.

This phase does not change Cosmic Spawner block-entity storage, preset JSON/NBT storage, intrinsic drop rule storage, rift/RD data, door/key data, access policy, class, teleportation, or dungeon reset data. The only new marker is per spawned entity: `cosmicdungeon:spawner_spawn_defaults_applied_version`, used to avoid reapplying the defaults forever.

## Dungeon Flow and Locks

Source guide · [Dungeon_Flow_and_Locks.md](../../Progression/Dungeon_Flow_and_Locks.md)

- **1.5:** Added links from dungeon flow concepts to long-term D1 progression, faction gates, and vendor unlock documentation. See [Progression, Factions & Unlocks](../../Progression/Progression_Factions_and_Unlocks.md).

## Progression Factions and Unlocks

Source guide · [Progression_Factions_and_Unlocks.md](../../Progression/Progression_Factions_and_Unlocks.md)

- **1.5:** Added JHW faction data, Lesser Bloom/Cavern Residue progression counters, village access, D1/D2 NPC unlock tiers, and centralized vendor gate inputs.

## Phase 7 Cosmic Spawner Spawn Defaults (Spawner Commands Features)

Source guide · [Spawner_Commands_Features.md](../../Spawner_Commands_Features.md)

Cosmic Mob Spawners now apply a small server-side spawn-default pass only to mobs carrying that spawner's `cosmic_spawner_<x>_<y>_<z>` marker. Vanilla Wardens spawned by Cosmic Spawners receive a 1200-tick `minecraft:dig_cooldown` brain memory so they do not immediately dig after spawning.

Vanilla `minecraft:slime` and `minecraft:magma_cube` spawned by Cosmic Spawners are raised to the max standard size 4 using the entity API so health and dimensions refresh correctly. Larger entities are not shrunk, and naturally spawned mobs are unaffected.

This phase does not change Cosmic Spawner block-entity storage, preset JSON/NBT storage, intrinsic drop rule storage, rift/RD data, door/key data, access policy, class, teleportation, or dungeon reset data. The only new marker is per spawned entity: `cosmicdungeon:spawner_spawn_defaults_applied_version`, used to avoid reapplying the defaults forever.

## Phase 6 Cosmic Spawner Intrinsic Drop Counts (Spawner Systems)

Source guide · [Spawner_Systems.md](../../Spawners/Spawner_Systems.md)

Each saved drop row has a stable ID, an item, a count, a chance and optional exact stack components. The current block data version is 154, the preset schema is 6, and named file format 4 still carries typed block-entity data. Earlier presets recover authored drop rows and identifiable, positive, explicitly configured equipment chances. Unknown fields survive. Older builds cannot interpret schema 6 presets. Keep the pre-upgrade world and named presets for rollback.

## Phase 7 Cosmic Spawner Spawn Defaults (Spawner Systems)

Source guide · [Spawner_Systems.md](../../Spawners/Spawner_Systems.md)

Cosmic Mob Spawners now apply a small server-side spawn-default pass only to mobs carrying that spawner's `cosmic_spawner_<x>_<y>_<z>` marker. Vanilla Wardens spawned by Cosmic Spawners receive a 1200-tick `minecraft:dig_cooldown` brain memory so they do not immediately dig after spawning.

Vanilla `minecraft:slime` and `minecraft:magma_cube` spawned by Cosmic Spawners are raised to the max standard size 4 using the entity API so health and dimensions refresh correctly. Larger entities are not shrunk, and naturally spawned mobs are unaffected.

This phase does not change Cosmic Spawner block-entity storage, preset JSON/NBT storage, intrinsic drop rule storage, rift/RD data, door/key data, access policy, class, teleportation, or dungeon reset data. The only new marker is per spawned entity: `cosmicdungeon:spawner_spawn_defaults_applied_version`, used to avoid reapplying the defaults forever.

## Trading Guide

Source guide · [Trading_Guide.md](../../Trading/Trading_Guide.md)

- **1.5.1:** Allows item-only, currency-only, and mixed trades; improves trade currency spacing; shows both players' balances in the GUI; removes decorative coin stack counts; fixed the CAPS LOCK look prompt text rendering; and added first-trade progress so the prompt retires permanently after a successful player trade. The later lore audit removes the public Handshake Protocol award while preserving this internal marker.
- **1.5:** Added trade invites, clickable chat responses, item/currency offer slots, ready/confirm flow, CAPS LOCK look-target request, server validation, and disconnect cleanup.

## Vendor

Source guide · [Vendor.md](../../Vendor.md)

- **1.5.1:** Added `maxPurchasesPerPlayer`, vendor-result `maxStackSize`, and normalized purchase-cost display support for vendor profiles.
- **1.5.1:** Added server-authoritative offer-level `requiredClasses` gates and activated them for Eon Penrose brewing-store stock and Elias Dragoon-only repair-material stock.
- **1.5.1:** Aligned D1 Elias, Naton, and Eon vendor profile prices to the pricing master list and added Beatrix Farrow as the live D1 food vendor.
- **1.5.1:** Activated server-side evaluation for existing offer-level `requiredFactionTier` locks.
- **1.5.1:** Added the D1 Gritch of the Barter Pit vendor profile for expensive golden food purchases.
- **1.5.1:** Added optional mob-type vendor shells, bright neon-green friendly overhead names, and enforced invulnerable/no-AI vendor standing behavior.
- **1.5:** Added assigned vendor NPCs, profile-loaded offers, buy/sell GUI flows, centralized access gates, profile aliases, buyback, and atomic transaction validation.

## Approved logo refresh - 2026-09-24 (Menu Branding Assets)

Source guide · [Menu_Branding_Assets.md](../../client/Menu_Branding_Assets.md)

The approved wider silver/blue/violet title and matching edition artwork replace the two
old dark PNGs byte-for-byte. Title remains 1024 x 256; edition remains 512 x 64, with real
transparency. Existing renderer geometry and theme settings are retained. The preparation
task copies the new title into the early-loading theme. Desktop source originals are kept.
Originals and transfer evidence: sibling CosmicDungeon_AI/backups/menu-logo-refresh-20260924.
Cameron supplied screenshots of the earlier menu/loading integration; the refreshed images
still require his native runClient check for contrast, size and button/splash overlap.

Refresh validation: Java21 build and all 29 branding checks passed; 1,996 source JSON files
parsed, all 12 authored assets match the built JAR, and the loading title matches the approved
PNG. Previous loading title backup verified. FML config/theme bytes and unrelated Git changes
are preserved. No datagen, game, server or GameTest was run for this image replacement.

## Haunted loading background and dark wordmarks - 2026-09-24 (Menu Branding Assets)

Source guide · [Menu_Branding_Assets.md](../../client/Menu_Branding_Assets.md)

The approved background is installed without pixel edits. The original dark logos were
used as image-generation edit references: wide single-line charcoal stone lettering with
uneven silver, ice-blue and violet fractured edges. PNG dimensions stay 1024 x 256 and
512 x 64 with real transparency. Desktop originals and prior repo assets are backed up.

FML 10.0.32 renders decorations after its controls. A dedicated OOP early-window provider
extends NeoForge DisplayWindow and moves only cosmicBackground to the first render slot
at construction. A delegating scheduler runs this once on the native rendering executor
before the first frame; it adds no thread, per-frame reflection or new rendering loop.
Native window management, progress, fox/version/credits, scheduling, error UI and the
Minecraft resource-loading handoff remain delegated to NeoForge. The adapter isolates
two private fields; check compatibility again when upgrading FML.

The helper lives in src/earlyLoading and builds as cosmicdungeon-1.5.1-loading-screen.jar.
Only the development client receives that artifact on its brandedClient runtime classpath.
The shared mod JAR and server configurations do not include the provider. The static
1672 x 941 image requires about 6 MiB decoded and uses the native fitted loading layout;
non-widescreen windows receive deep-charcoal margins. No animated backdrop or new heap
setting is introduced. The main-menu panorama and music retain their existing behavior.

Java21 build and 42 offline checks passed (34 branding + 8 ordering/scheduler checks).
All 1,996 source JSON files parsed and 13 asset entries matched the built mod JAR.
Generated client launch classpath includes the helper; server classpath and shared mod JAR
exclude it. runClient dry-run orders helper/theme preparation before launch. Only the FML
provider selection changed in fml.toml; unrelated settings and staged changes are preserved.
No game, GL context, server or GameTest was launched. Manual preview must check the very
first frame, progress text/bars,
fox/version/credit, resizing and the initial Minecraft loading transition. Later resource
reload overlays are still native. Also inspect the new wordmarks at usual GUI scales.
Backups/evidence: sibling CosmicDungeon_AI/backups/haunted-loading-20260924.
Rollback: restore this pass's source assets/config and both prior FML setting values from
that backup; the prepare task must match the rollback or it will reselect the new provider.
Future improvement: tune logo scale and backdrop contrast after the native preview.

## Public client packaging, 1.5.2 Beta 1 (2026-10-04) (Menu Branding Assets)

Source guide · [Menu_Branding_Assets.md](../../client/Menu_Branding_Assets.md)

This supersedes the development-only distribution notes above. The separate helper now
bundles the theme JSON and all four startup PNGs. Its selected provider refreshes only
those owned files before NeoForge initializes the theme; unchanged files and unrelated
settings are preserved. Both FML selectors still need to be enabled once in a new profile.
See [CurseForge distribution](../../CURSEFORGE_RELEASES.md) for the companion-project setup.
The shared gameplay JAR remains free of client startup service classes. No world or save
migration is involved. Two standalone artifact tests load the built helper in an isolated classloader
and verify asset installation, upgrades, no-op rewrites and unrelated-file preservation.

## In Game Commands

Source guide · [In_Game_Commands.md](../../commands/In_Game_Commands.md)

- **1.5.1:** Added default protected-region dungeoneer allowances for buttons/levers, cobwebs, Cosmic Mob Spawners, Lesser Blooms, and torches while keeping ladder placement denied by default for explicit per-region enablement.
- **1.5.1:** Moved Plant Flags operator tools from `/plantflags` to `/region quest plant_flags ...` as the first standardized location-based quest reaction command.
- **1.5:** Added command coverage for currency, class item attunement, faction, progression, achievements, Plant Flags, vendors, and trading.

### Dungeon AFK prompt commands

AFK kick prompt clicks use internal `/dungeoneer afk-kick yes <uuid>` and `/dungeoneer afk-kick no <uuid>` command fallbacks. Players should normally use the clickable `[YES]` / `[NO]` text documented in [Dungeon AFK Handling](../../DungeonLifecycle/Dungeon_AFK_Handling.md); manual `/dungeoneer kick <player>` remains the normal explicit Group Leader kick command.

## Phase 6 Cosmic Spawner Intrinsic Drop Counts (In Game Commands)

Source guide · [In_Game_Commands.md](../../commands/In_Game_Commands.md)

Cosmic Mob Spawner intrinsic drops now use lossless rule rows with a stable rule id, item id, final chance, stack count, and rule kind. Use `/spawner drop intrinsic <namespace:item> <chance 0.0-1.0> [quantity]`; omitted quantity defaults to `1`, and counts are clamped to the safe 1-64 range.

Multiple independent rules for the same item are supported. For example, potato rules at `1.0 1`, `0.5 2`, and `0.1 5` roll separately, so one kill can drop 1, 3, 6, or 8 potatoes depending on which rows succeed. Chance always applies to that configured stack, not to the combined item total.

`/spawner info` shows configured rows as `Chance: <percent> [+] [-] Count: <n> [+] [-] [Default]`. The chance and count buttons target the stable rule id for that row, so duplicate item rows are safe. Clicking `[Default]` on a configured row removes only that rule; `/spawner drop intrinsic default <item>` and the backward-compatible `/spawner drop intrinsic clear <item>` remove all configured rules for that item and restore vanilla/datapack default behavior. `/spawner drop intrinsic add <item> <chance> [quantity]` always adds a new independent rule, while `/spawner drop intrinsic <item> <chance> [quantity]` upserts by item/count for convenience.

Save migration is lazy and backward-compatible: 1.5.0 data, block-entity data versions 150/151, preset versions 2/3, preset file formats 1/2, old `intrinsicDrops` maps, and Phase-5 `intrinsicDropRules` keyed by item id are read as one count-1 rule per old item chance. New block entities save as data version 152, presets save as preset version 4, and preset JSON saves as format version 3 while preserving the full `spawnerPresetNbt` rule list. The legacy `intrinsicDrops` mirror remains compatibility-only and cannot represent duplicate rows.

### Repair Affinity (Dragoon player-to-player repair)
`/repair <player>`
`/repair accept <player>`
`/repair deny <player>`
`/repair cancel`

Authority: the initiator must be a Dragoon. The target accepts or denies the invite with command fallbacks or clickable chat buttons.

Notes:
- Both players must be online, alive, non-spectators, in the same dimension, and within 8 blocks when the session opens and while it remains active.
- The customer owns the repair slot: only the customer can place or remove the damaged item, and the Dragoon cannot take it.
- Labor payment is optional account currency selected by the customer in the UI; it is withdrawn only after successful repair finalization.
- The Dragoon supplies repair materials from inventory. Supported rules are leather armor with Leather Patch, gold gear with Gold Ingot, chainmail armor with Chain Link, iron gear with Iron Ingot, diamond gear with Diamond, and netherite gear with Netherite Repair Fragment. Copper gear remains unsupported unless the running Minecraft/source version exposes explicit copper equipment.
- Unsupported special damaged items such as bows, crossbows, tridents, elytra, and fishing rods are rejected with a friendly status instead of being repaired.

## Publisher history

The initial v1.5.2-beta.1 CI artifacts remain immutable. Its rejected upload was
reconciled against the owner console before a corrected manual publisher resumed
those same hashes. A tooling-only correction does not retag or rebuild that release.

The first beta main file is
9063474, companion file 9063592, and legacy archive 9063594. Upload acceptance is recorded;
companion project moderation and licensed-client app update testing remain separate gates.

## Exact completed-set beta versions

The publisher accepts both major.minor.patch-beta and numbered -beta.N versions.
Batch 10 uses the explicitly requested 1.6.0-beta. Both jars and the tag must match
that exact string; Beta tags still require merged main ancestry. Alpha builds retain
-alpha.N; the next distributed alpha increments the patch (1.6.1-alpha.1).
