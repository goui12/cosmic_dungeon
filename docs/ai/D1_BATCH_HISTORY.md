# Dungeon 1 batch history

This archive preserves the December 21 checkpoint and the earlier September backlog. Dates, remaining counts, delivery instructions and stop points describe the original runs. Use the [current batch list and playtests](D1_REMAINING.md) to plan new work.

## Optional client companions • December 21

**TESTING** remains open for the [1.9.4 Beta 1 client and co-op checklist](../releases/fragments/cd-194-optional-console.md), including the original desktop profiles, fallback, role restrictions, video playback and optional installs. Server delivery is manual for this release.

## Console, class gear and brewing • December 19

[1.9.3 Beta 1 checks](../releases/fragments/cd-console-pouches-20261219.md) cover all ten changes. **TESTING** remains open for the two-client and two-machine steps, including the original blur crash, item recovery, real drops, developer controls and instance restart. Prior manual checks remain open.


## Console and encounters • December 12

One integrated update covers the [eight areas](../releases/fragments/cd-console-encounters.md). **TESTING** requires real client interaction. Verify two roles at multiple GUI scales, full-inventory armor returns, disconnects, a protected spawner with both hands, a saved preset and a one-shot mob after reload, rotating 25-Trace splits, poison damage and visibility, party markers and existing bottle limits. Verify five windows on two monitors, paused scrolling, filter changes during combat, restoring after game exit and closing the helper via Performance. Check HUD and chat fallback on failure. Existing manual checks below still apply.

Batch 1 covers [spawner save compatibility](../releases/old-update-notes/fragments/cd19-01-spawner-compat.md). The [audit](tasks/CD19_AUDIT.md) records every Alpha tag, build and publication receipt.

Batch 2 covers [independent origins and conflicting legacy tags](../releases/old-update-notes/fragments/cd19-02-spawner-ownership.md). Manual Tater/Tot, WorldEdit and ten-copy checks remain in testing.

Batch 3 covers [caps, boss lifecycle and loot](../releases/old-update-notes/fragments/cd19-03-boss-lifecycle.md). Live play checks include saving a template with a mounted test boss and replaying the dungeon.

Batch 4 covers [editing feedback and key conflicts](../releases/old-update-notes/fragments/cd19-04-spawner-editor.md). Licensed Controls and latency testing remains open.

Batch 5 covers [buffs and stat overrides](../releases/old-update-notes/fragments/cd19-05-spawner-buffs.md). Verify the licensed copy, combat and reload scenarios.

Batch 6 covers [spinning preview equipment](../releases/old-update-notes/fragments/cd19-06-spawner-preview.md). Compare the visible slots with new spawns during licensed testing.

Batch 7 covers [region protection](../releases/old-update-notes/fragments/cd19-07-region-protection.md). Verify real-world boundary cases and templates with both ranks.

Batch 8 covers [recording regions](../releases/old-update-notes/fragments/cd19-08-region-record.md). Live movement and cancellation checks remain.

Batch 9 covers [Adjustable region walls](../releases/old-update-notes/fragments/cd19-09-region-look.md).

Batch 10 covers [Survival hat slot](../releases/old-update-notes/fragments/cd19-10-hat-slot.md).

Batch 11 covers [Dragoon anvil and shared repairs](../releases/old-update-notes/fragments/cd19-11-dragoon-repair.md).

Batch 12 covers [Dungeon item cleanup and artwork](../releases/old-update-notes/fragments/cd19-12-item-assets.md).

Batch 13 covers [Minimap party dots](../releases/old-update-notes/fragments/cd19-13-minimap.md).

Batch 14 covers [Potion and water stack limits](../releases/old-update-notes/fragments/cd19-14-potion-stacks.md).

Batch 15 covers [Potion selector and class recipes](../releases/old-update-notes/fragments/cd19-15-selector.md).

Batch 16 covers [Venefex potions in combat](../releases/old-update-notes/fragments/cd19-16-combat.md).

Batch 17 covers [Integrated 1.9 feature set](../releases/old-update-notes/fragments/cd19-17-integration.md).

## Batch 18 · Official 1.9.0 release

All 17 implementation Alphas have been published. No implementation batches remain.
The [delivery audit](tasks/CD19_AUDIT.md) links each tested merge, Alpha and receipt.
The [official release](../releases/1.9.0.md) was promoted from [Beta 1](../releases/old-update-notes/1.9.0-beta.1.md) and installed on the client and stopped official server. See [official delivery](tasks/CD19_AUDIT.md#official-delivery) for the source revision and accepted file IDs. Licensed gameplay results remain unconfirmed. Use the [playtest sheet](tasks/CD19_PLAYTEST.md) on a backed-up world.

## Login hotfix

[1.9.1 Beta 1](../releases/1.9.1-beta.1.md) addresses login with an equipped hat.
TESTING remains open for both returning players. Check the hat and helmet, confirm
a second player sees hat changes, and reconnect with the hat equipped.

## Earlier series

[Previous rollouts and completed batches](../releases/old-update-notes/series-history.md) are historical records. The original follow-up lists below record their status at the time. Check the current code and the [open QA ledger](tasks/BATCH_1_7_20_REVIEW_NOTES_20261012.md) before treating a historical item as outstanding.

<details>
<summary>September review and backlog as originally recorded</summary>

# D1 readiness follow-ups after Batch38

Updated2026-09-20 after Cameron's requested repair, Lux and class-chest fixes.
Report: [readiness fixes and answers](D1_READINESS_FIXES_2026-09-20.md).
Parent948cb6bd39030dfc6982a21c650e8a415035cdc0; final local commit follows validation.

Completed: R02 Judicator Lux; R01 automatic supply marking was subsequently removed;
R06 reviewed class-chest-to-owner shift transfer, including existing physical denomination stacks.
Physical transfer does not redeem legacy coins or claim the displayed UUID account balance.
15,944 offline checks in44 groups, two config round trips and Java21 build passed.
Native gameplay remains untested. No new required PNG.

## Remaining reviewed follow-ups:5; numbered batches scheduled:0

- R01: resolve repair-service compatibility without altering authored class-chest stacks.
- R04: approved-recipe server policy across inventory, tables, automation and data packs.
- R05: shared balance widget for HUD/inventory/class chests; decide any separate treasure claim.
- R07: redirect retained legacy models to existing visuals through datagen, preserving IDs.
- R08: verify world bindings and legacy data on a consistent TEST backup before acceptance.

These are issues, not five already-authorized numbered implementation batches.
The101 audit totals remain46 implemented-unverified/19partial/9preserved/27deferred.
Narrower readiness fixes do not close their wider runtime/world acceptance.

---

# D1 remaining work

Updated after Batch38 on2026-09-20 UTC.
Cameron authorized38 only, offline validation and final local commit; stop after this checkpoint.
Verified parent:bbdd8fe3e1211669595e1a88853ae61a8e4fae1c.
Gameplay/multiplayer testing remains deferred for the cumulative licensed TEST pass.
All101 original audit IDs remain intact. Code implementation is not runtime acceptance.
Current dispositions: Google Docs and Sheet/Audit/D1_Batch_38_2026-09-20/implementation_findings.json.
Latest: [Batch38](D1_BATCH_38.md); [cumulative TEST handoff](D1_CUMULATIVE_TEST_HANDOFF.md);
[Batch37 bindings](D1_BATCH_37_BINDINGS.md).

## Planned implementation/review batches remaining: 0

Batch38 completes the currently numbered plan. No next numbered batch is authorized or scheduled.
This is distinct from the cumulative licensed TEST phase and explicit deferred follow-ups.
There are46 implemented/runtime-unverified,19 partial D1,9 preserved verification-pending and
27 deferred D2+ audit IDs. None has been promoted to native acceptance merely by finishing38.

Remaining work outside that completed plan:

- Cumulative TEST: onboarding, equipment, two-run progress/lifetime isolation, accounts, prices,
  custody/save interruptions, combat, achievements, travel, old-world spawners, menus and performance.
  The handoff contains19 short acceptance passes and all101 dispositions.
- M09 UI follow-up: dedicated HUD, ordinary-inventory and class-chest balance panels remain absent.
  Their source-backed code TODO requires client layout/cost design; /currency balance is available.
- Legacy/world review: unknown item/NPC/Chop/Watson history and authored bindings require a consistent
  backup and evidence-based decisions. No bulk migration or guessed grant was performed.
- M12/M106: custom/native recipe coverage, general crafting availability and three broken source
  links remain recorded. The workbooks are unchanged.
- M104: actual server/client measurements and any later safe snapshot dirty optimization remain.
- D2+ work is still TODO-only. M70/M71 future-class preserved-loadout review stays outside D1.

Any concrete issue found in TEST or the deferred UI design can produce a separately scoped task;
zero scheduled batches does not mean all Dad's source requirements or acceptance checks are complete.

## PNG requests

No new required item PNGs in this batch.
Optional: tamsin_d1_map.png, 512 x 256, a winding map ending at Base Camp, signed -JHW.
Place in src/main/resources/assets/cosmicdungeon/textures/gui/. A drawn fallback already works.
Conduits and the unmade D1 backpack remain explicitly deferred under Q&A D42/D48.

## Priority D1 items remaining (4)

- M10: Finish legacy item adoption and no-drop/world-container protections
- M72: Verify reviewed adoption against actual templates, containers and drop definitions
- M03: Verify legacy evidence and native replay guards; retain ambiguous historical grants
- M79: Complete remaining achievement and reward bindings

## Other D1 follow-ups (17)

- M05: Replace health-derived payouts with approved mob reward definitions
- M09: Verify native balance-display resync and stale-packet behavior
- M12: Complete production-cost/conversion review and named-drop runtime pricing acceptance
- M17: Correct the Beatrix/Beluzon profile roles and unlock mapping
- M20: Review duplicate/foreign Chops and orphan escrow; single-item preview/apply is implemented
- M41: Establish stable NPC identity and global spawn/personal-access separation
- M55: Implement exact restorative/vision/marking arrow identities and tier effects
- M58: Add the approved Venefex attack, debuff and movement mechanics
- M60: Reconcile Dragoon trident enchantments and chain lightning with bounded targeting
- M63: Align Pyroclast rockets and launchers with exact payload/damage rules
- M81: Reconcile every D1 quest, region, key and startup-room binding
- M93: Verify authored physical progression bindings and native outcome/cleanup recovery
- M101: Validate personal travel gates and existing destination isolation
- M104: Put explicit budgets around new AI, auras, snapshots and client effects
- M105: Update help, commands and player terminology only alongside approved behavior
- M106: Validate the retained item catalogue and repair broken references
- M107: Use the linked calculator as a checked pricing reference, not a runtime web dependency

## Implemented; runtime acceptance pending (44)

- M02: Durable wealth notifications, reviewed dispositions and legacy-cap observations

- M43: Durable Chop run-end entitlement and inventory handoff
- M102: Durable startup rollback, cleanup and stored-item claims

- M40: Verified Inn bond/bed persistence, respawn fallback and protected First Heart

- M08: Canonical death debit, recoverable logical drop and supply reconciliation

- M118: Exact consented zero-Trace surrender with durable item/account recovery

- M114: Exact trade custody and server-enforced item restrictions
- M115: Paired trade commit and owner-safe recovery

- M24: Timed two-party repair with exact target/component/payment reservations
- M25: Owner-local repair custody and verified decision/receipt recovery

- M44: Implement Bogatyr companion ownership, active cap, lifecycle and verified recall

- M76: Require distinct successful bell actions for Synchronous Peal
- M77: Make Sixfold Vigil lighting and variant credit match authored state

- M39: Implement personal Tamsin Tax eligibility, one-item payment and receipt recovery

- M01: Raise the default account cap and define migration of overrides
- M04: Distinguish automatic-reward overflow from transaction overflow
- M06: Use canonical 60-block and dead-player eligibility
- M07: Preserve and rotate split remainders
- M11: Support the approved universal purchase catalogue
- M13: Rebuild shop inventories and costs from the approved vendor lists
- M14: Replace lifetime caps with per-player morning stock where required
- M15: Add the distinct NPC/vendor faction and transaction-time effects
- M16: Wire Lesser Bloom gains and attributable NPC-death penalties
- M18: Wire persistent acquisition and canonical completion rounding
- M19: Complete the Torch Flower success and permanent-reward integration
- M21: Reconcile temporary Village travel with the persistent currency account
- M22: Replace the old material/gear whitelist with the revised repair matrix
- M23: Require marked repair components and update Elias's catalogue
- M26: Implement direct shop repair and revised price formulas
- M30: Remove the global instant-brewing override and implement approved class behavior
- M36: Implement TamsinÃƒÂ¢Ã¢â€šÂ¬Ã¢â€žÂ¢s persistent map and first-entry conversation
- M37: Replace incidental ready-order grouping with the specified party/invitation flow
- M42: Add the campfire placement, ownership, lifetime and interaction rules
- M61: Add Dragoon passive health-for-durability repair under the revised exclusions
- M62: Match Pyroclast transmutation to the explicit tool interaction
- M78: Track actual jukebox insertion/playback, not merely held-disc interaction
- M80: Connect Plant Flags completion to the intended JHW response
- M95: Disable JHW faction gating to match the retained NPC table
- M110: Apply the retained name-only achievement presentation rule
- M111: Make the First Trace reward and achievement one successful idempotent operation
- M112: Close the unrestricted Metalmancer class-toggle and ore-set command path
- M113: Protect mutable door and destination authoring commands consistently
- M116: Enforce managed-equipment repair restrictions in ordinary interfaces
- M117: Round selected repair percentage once and preserve the approved over-repair choice

## Preserved authored content; verification pending (9)

- M64: Reconcile every Bogatyr loadout and named-item row
- M65: Reconcile every Dragoon loadout and named-item row
- M66: Reconcile every Judicator loadout and named-item row
- M67: Reconcile every Pyroclast loadout and named-item row
- M68: Reconcile every Theurgist loadout and named-item row
- M69: Reconcile every Venefex loadout and named-item row
- M70: Reconcile every Metalmancer loadout and named-item row
- M71: Reconcile every Deadeye loadout and named-item row
- M103: Preserve existing spawner data when retained encounters or drops change

## Deferred D2+; notes only (27)

- M27: Finish magnet projectile and chain-attack behavior
- M28: Finish recall and active reforging
- M29: Make summon time a channel, and reconcile tier-specific regeneration
- M38: Enable Deadeye and Metalmancer at their approved D2 progression point
- M45: Implement the three scapula recruitment relics and assigned boss drops
- M46: Implement all three pack totem auras without same-class stacking
- M47: Implement four wolf armor tiers, recipes, repairs and totem synergies
- M48: Unify MetalmancerÃƒÂ¢Ã¢â€šÂ¬Ã¢â€žÂ¢s four-tier staff and golem statistics
- M49: Implement the complete ore/rest/heal exchange, not only doubled idle income
- M50: Implement the individual Metalmancer equipment modifiers and stacking policy
- M51: Validate held equipment and action context on every Metalmancer packet
- M52: Make one-golem ownership and link state robust across unload/restart
- M53: Finish bag tier capacities and safe inventory/ore persistence
- M54: Separate standard brewing from the proposed class-specific brewing station
- M56: Implement the approved Thanatropic Conduit / Binding Idol lifecycle
- M57: Deliver the Theurgist story arc without leaking internal epilogue knowledge
- M59: Add Deadeye zoom, draw and range-based damage progression
- M73: Populate all player-facing Codex and item descriptions with reveal controls
- M74: Correct Vital Exchange IÃƒÂ¢Ã¢â€šÂ¬Ã¢â‚¬Å“IV to real transfer events and the right tier identities
- M75: Wire Binding Idol provider/return milestones into actual gameplay
- M89: Build the remaining D2 rooms, encounters and progression hand-off
- M90: Implement D3ÃƒÂ¢Ã¢â€šÂ¬Ã¢â€žÂ¢s water/pressure puzzles and DagonÃƒÂ¢Ã¢â€šÂ¬Ã¢â‚¬Å“Hydra state sequence
- M91: Implement D4ÃƒÂ¢Ã¢â€šÂ¬Ã¢â€žÂ¢s portal maze, reflection encounters and Web completion
- M92: Implement D5ÃƒÂ¢Ã¢â€šÂ¬Ã¢â€žÂ¢s trap construction, boss endings and persistent outcomes
- M96: Create a checked-in approved language/codex corpus and lint inconsistent examples
- M97: Implement Webbound Priest journal drops and staged reading
- M108: Keep explicit future proposals and incompatible candidates outside automatic implementation

## September handoff before Batches 34–38

34. Review authored mob reward registrations and stable NPC/profile bindings against current sources.
Do not guess spawner ownership or mutate live placements. Native world changes require explicit scope.
The original handoff stopped after Batches 32–33. [Batch 34](D1_BATCH_34.md) through [Batch 38](D1_BATCH_38.md) followed. Their reports distinguish implementation from manual acceptance.

Before release: authored world/NPC/objective bindings, actual menus/mixins and all36 startup
pastes, legacy saves, full inventories/offline players, native save interruption and licensed multiplayer QA.

</details>
