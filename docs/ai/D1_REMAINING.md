# Cosmic Dungeon 1.9

Batch 1 covers [spawner save compatibility](../releases/fragments/cd19-01-spawner-compat.md). GitHub and CurseForge Alpha publication requires a verified tag and receipt. No Alpha updates Goggins or the server.

Batch 2 covers [independent origins and conflicting legacy tags](../releases/fragments/cd19-02-spawner-ownership.md). Manual Tater/Tot, WorldEdit and ten-copy checks remain in testing.

Batch 3 covers [caps, boss lifecycle and loot](../releases/fragments/cd19-03-boss-lifecycle.md). Live play checks include saving a template with a mounted test boss and replaying the dungeon.

Batch 4 covers [editing feedback and key conflicts](../releases/fragments/cd19-04-spawner-editor.md). Licensed Controls and latency testing remains open.

Batch 5 covers [buffs and stat overrides](../releases/fragments/cd19-05-spawner-buffs.md). Verify the licensed copy, combat and reload scenarios.

Batch 6 covers [spinning preview equipment](../releases/fragments/cd19-06-spawner-preview.md). Compare the visible slots with new spawns during licensed testing.

Batch 7 covers [region protection](../releases/fragments/cd19-07-region-protection.md). Verify real-world boundary cases and templates with both ranks.

Batch 8 covers [recording regions](../releases/fragments/cd19-08-region-record.md). Live movement and cancellation checks remain.

Batch 9 covers [Adjustable region walls](../releases/fragments/cd19-09-region-look.md).

Batch 10 covers [Survival hat slot](../releases/fragments/cd19-10-hat-slot.md).

Batch 11 covers [Dragoon anvil and shared repairs](../releases/fragments/cd19-11-dragoon-repair.md).

Batch 12 covers [Dungeon item cleanup and artwork](../releases/fragments/cd19-12-item-assets.md).

Batch 13 covers [Minimap party dots](../releases/fragments/cd19-13-minimap.md).

Batch 14 covers [Potion and water stack limits](../releases/fragments/cd19-14-potion-stacks.md).

Batch 15 covers [Potion selector and class recipes](../releases/fragments/cd19-15-selector.md).

Batch 16 covers [Venefex potions in combat](../releases/fragments/cd19-16-combat.md).

Batch 17 covers [Integrated 1.9 feature set](../releases/fragments/cd19-17-integration.md).

## Batch 18 · Official 1.9.0 release

All 17 implementation Alphas have been published. No implementation batches remain.
The [delivery audit](tasks/CD19_AUDIT.md) links each tested merge, Alpha and receipt.
The project owner directed publication of [1.9.0](../releases/1.9.0.md) from
[Beta 1](../releases/1.9.0-beta.1.md). Gameplay is unchanged. Licensed gameplay results
remain unconfirmed. Use the [playtest sheet](tasks/CD19_PLAYTEST.md) on a backed-up world.

Keep matching core and minimap versions on both sides. The Loading Screen is client-only.
CosmicVideos stays on its own release track.

## Earlier series

---

# Cosmetic hats and potion selectors

The six implementation cards cover the Hat slot and Anonymity, physical fuel, ingredient quotes, selector presentation, favorites and final integration. [Beta notes](../releases/1.8.20-beta.1.md) · [Maintenance findings](tasks/after-beta-1.8.20.md).

Licensed acceptance includes checking a skull and ordinary block over an enchanted helmet with a second player, changing brewing classes with full storage, comparing both potion selectors at two GUI scales, restarting with a favorite and re-opening Theurgist Help with menu blur enabled. Build, CI, publication and official-server delivery are tracked separately.

# Dungeon Skills artwork

One Alpha batch. [Changes and compatible companions](../releases/1.8.19-alpha.1.md). In-game acceptance is pending: inspect a class at two GUI scales, hover a long binding, drag and minimize the panel, then compare the world HUD.

# November 29 playtest and minimap

[Ten-card delivery and remaining playtest checks](tasks/PLAYTEST_MINIMAP_20261129.md) · [1.8.18 Beta 1](../releases/1.8.18-beta.1.md). Follow the GitHub release and publisher receipt for artifact availability.

# November 28 gameplay, developer tools, and CosmicVideos

[Eight-batch scope and Batch 8.5 production receipt](tasks/DUNGEON_VIDEO_AND_AUTHORING_20261128.md) · [1.8.17 Beta 1 changes](../releases/1.8.17-beta.1.md). One release batch remains open. Batch 8.5 packaged the supplied 4K intro and verified its checksum, size and a native decode sample. Licensed in-game checks remain in TESTING. CurseForge accepted the gameplay beta (file `9879473`) and loading-screen companion (`9879471`). The verified CosmicVideos JAR is on the [GitHub prerelease](https://github.com/goui12/cosmic_dungeon/releases/tag/v1.8.17-beta.1). [CosmicVideos publication](../CURSEFORGE_RELEASES.md#cosmicvideos-distribution) to project `1838591` and official-server delivery are tracked separately.

# Dungeon 1 tutorial and Watson

[Two-batch implementation and acceptance](tasks/D1_TUTORIAL_WATSON_20261127.md) · [1.8.16 Beta 1](../releases/1.8.16-beta.1.md). Batch 1 contains five parallel assignments. Batch 2 reviews the integrated result. The pull request and release workflow record source validation and publication; the deployment receipt records official-server delivery.

# 1.8.15 Beta

One authorized batch. [Changes and player controls](../releases/1.8.15-beta.1.md). Official-server delivery uses the pinned saved WinSCP site on Goggins. The controller records the actual build, CI, publication and delivery receipts. No further implementation cards are queued. [Outstanding QA and review items](tasks/BATCH_1_7_20_REVIEW_NOTES_20261012.md).

# 1.8.14 Beta

One authorized batch for all-class activation checks, the gameplay primary meter and compact inventory panels. See [release notes](../releases/1.8.14-beta.1.md). Manual gameplay acceptance remains pending.

# Active class-skills series, 2026-11-15

Batches 1–5 have verified source checkpoints. Batch 6 completes party signature/effect/ability presentation and successful-action integration: [scope and checks](tasks/CLASS_SKILLS_B6_20261117.md). The completed set targets official **1.8.13** as explicitly authorized by Cameron. Merge, exact full CI, publication and stopped TEST delivery are verified in the active controller completion receipt; this source note does not pre-claim those operations.

After that receipt, **zero implementation cards remain**. Stop at Batch 6. Licensed GUI/co-op acceptance remains TESTING. [Approved plan](tasks/CLASS_SKILLS_BATCHES_20261115.md) · [all remaining recommendations](tasks/BATCH_1_7_20_REVIEW_NOTES_20261012.md).


---

# Active FixSet, 2026-10-13

F1 inventory/potions, F2 Ready/frozen sharing, F3 wolves/Patrol and F4 development
spawners/startup/names with bounded wolf incident logging are complete. F4 published
1.8.7-alpha.1; exact source/CI/review/publication IDs are in its controller receipt.
F5 ammunition and spawner weapon compatibility is implemented as a source checkpoint;
[behavior, checks and exact changed files](tasks/FIXSET_F5_20261013.md).
Its exact build/native CI/review/commit status lives in the F5 controller receipt.
No F5 version, tag, publication or installation is required by the approved milestones.
One card remains: F6 loot-smelting/reward registrations, final integration and Beta.
Cameron explicitly authorized F6 on October13: "yes sorry batch6."
F6 candidate1.8.8-beta.1 is prepared on PR276: [scope, approved Trace table and
six-batch acceptance matrix](tasks/FIXSET_F6_20261013.md). Cameron approved all18
missing reward assignments on October13. The catalog covers45 supported hostile types
with saved-config compatibility; native loot smelting preserves production restrictions.
No payout decision remains. Finish the final full build/native CI/review, validated
completed-set main merge, unique Beta publication and stopped TEST runtime delivery.
The exact source, gates and delivery outcome live in the F6 controller completion receipt;
this source note does not pre-claim publication or deployment. After that receipt,
zero FixSet cards remain: STOP after F6. No new batch or stable promotion is authorized.
All current recommendations/Codex dispositions: [active ledger](tasks/BATCH_1_7_20_REVIEW_NOTES_20261012.md).
The immediate player wolf flood remains unreproduced; F4 logs await the next incident.
Real world/GUI/co-op/Controls acceptance remains TESTING. Earlier Batch25 Beta TEST
delivery remains separately pending in series-1.7; historical prose does not prove it.

---

# Current plan, 2026-10-12

[1.7 Alpha / 1.8 Beta batch plan](tasks/ALPHA_1_7_BATCH_PLAN_20261010.md).
Batches1-19 completed. Exact Batch19 source b8c9aa48d9f4c489097d84470aa9bea10bb05ef5,
CI38201815436, publisher38202005228, CurseForge9141993/helper9141991.
**Batch20 complete: merged main ef3c18f8, CI38266158401, publisher38266655070, CurseForge9146786/helper9146785; stopped TEST installed1.8.0-beta.1. Batch21 recovery implementation/automated validation complete; exact Alpha publication is tracked in its controller receipt. Batch22 Stay implementation/native validation complete; exact Alpha publication is tracked in its controller receipt. Batch23 implementation/native validation and Alpha1.8.3-alpha.1 publication complete: runtime CurseForge9148415, companion9148412; TEST delivery not required. Batch24 concurrency/native validation and Alpha1.8.4-alpha.1 publication complete: runtime CurseForge9150901, companion9150900; TEST not required. Batch25 metrics/history implementation and automated validation are complete; requested completed-set Beta1.8.5-beta.1 release/delivery is verified in its compact completion receipt.**

The final actual-code/review audit found required corrections. Card20 therefore returns through
unique corrective1.7.21-alpha.1 (first1.7.20 publisher failed before upload) before merged-main1.8.0-beta.1.
[Full audit/report](tasks/BATCH_1_7_20_20261012.md),
[all recommendations and Codex notes](tasks/BATCH_1_7_20_REVIEW_NOTES_20261012.md),
[requirements/evidence/manual matrix](tasks/BATCH_1_7_20_REQUIREMENTS_20261012.md).
Blocking defects or failed required tests block Beta. Final exact release/delivery evidence is recorded
in series-1.7/receipts/batch-20.json only after completion.

Alpha ends at runtime/companion publication without TEST I/O.
Beta requires stopped TEST sFTP runtime delivery. No local-client installs, restarts,
server.properties writes or extra postpublication hashes. Licensed native GUI/co-op/world acceptance
remains TESTING; stable requires a separate decision after Beta acceptance.
Batches21–24 have exact completed controller receipts. Batch25 implementation, measured retain-all policy and copied/restored history validation are complete. The explicitly requested completed-set Beta1.8.5-beta.1 requires validated merged main and stopped TEST delivery before its compact controller completion. Zero engineering cards remain. Stop after that release; no further engineering card, stable promotion or manual-testing batch is authorized. [Approved follow-up scope](tasks/FOLLOWUP_BATCHES_21_25_20261012.md) is installed in the active controller. The archived queue remains complete. No stable or manual-testing batch is authorized.
The previous15-26 controller remains COMPLETE; historical notes below are preserved.

---

# Current rollout, 2026-10-07

Batch26: final Set C integration, target **1.6.16-beta.1**, on
feature/set-c-integration-20261007. Baseline Batch25:
ce1090505fd2df8afe45f906bb508b55e0fc6800.
Exact main-merge/source/CI/publication/TEST facts live in
BatchRunner/receipts/batch-26.json and linked evidence.
Batch25 completed: PR243, full CI37696933160, release37697267289,
CurseForge main9094153/helper9094152, stopped TEST sFTP installed.
This source note does not pre-claim Batch26 delivery.

Set C integrates movable/resettable class panels,600-cap resources and tagged recycling,
explicit group supply consent, player Theurgist crafting/resurrection, run-only paid
Wolfpack care and all six free combat modes. Cross-component client and native tests
exercise shared input, transactions, latest death, mode changes and friendly protection.
Earlier old-save/reset/relog and1/30/120-wolf work regressions remain required.
No new cap or gameplay/schema migration is introduced by this integration batch.

[Coverage, exact files and manual QA](tasks/set-c-integration-20261007.md).
[Approved plan](PARTY_SKILLS_BATCHES_20261006.md).
[Set C Beta notes](../releases/1.6.16-beta.1.md).

**After Batch26 completes,0 planned implementation batches remain. Stop at26.**
Licensed full Beta GUI/co-op/terrain acceptance remains TESTING before stable.
Delivery ends with matching CurseForge files and stopped TEST sFTP; no local-client
installation, additional post-publication artifact hashes or legacy feed gate.

---

# Current rollout, 2026-10-05

[CurseForge and mercenary batch plan](CURSEFORGE_AND_MERCENARY_BATCHES_20261004.md).
Stage 1 and Batches 1-9 are validated, published and installed. Batch 9 is 1.5.12-alpha.1:
Positive Potions level 10 resurrection, exact death position, five-second protection and
three-minute cooldown. Clean CI plus all 33 GameTests passed.
Companion moderation/licensed app delivery and cumulative gameplay QA remain pending.

**One planned implementation batch remains:**
10. Tamsin's top-right 20x18 "i" button replays first-time lore/map while preserving
    agreement, class, group/readiness and progression; then validated completed-set
    main merge and exact **1.6.0-beta** publication.
Stop before Batch 10 implementation until requested. The earlier zero-batch statements
below refer to the previous completed request.

---

# Testing rollout, 2026-10-03

[Current approved queue](TESTING_ROLLOUT_20261003.md). Batches 1ÃƒÂ¢Ã¢â€šÂ¬Ã¢â‚¬Å“11 are implemented and validated.
Zero implementation batches remain; cumulative licensed TEST acceptance is pending.
[Batch 1 report](TESTING_BATCH_1_20261003.md) | [Batch 2 report](TESTING_BATCH_2_20261003.md) | [Batch 3 report](TESTING_BATCH_3_20261003.md) | [Batch 4 report](TESTING_BATCH_4_20261003.md) | [Batch 5 report](TESTING_BATCH_5_20261003.md) | [Batch 6 report](TESTING_BATCH_6_20261003.md) | [Batch 7 report](TESTING_BATCH_7_20261004.md) | [Batch 8 report](TESTING_BATCH_8_20261004.md) | [Batch 9 report](TESTING_BATCH_9_20261004.md) | [Batch 10 report](TESTING_BATCH_10_20261004.md) | [Batch 11 report](TESTING_BATCH_11_20261004.md).
Batch 11 completes lifetime statistics, the teal pause-menu entry and eight curated leaderboards;
the October 4 follow-up removes the exhaustive catalog and defaults to Dungeons completed.
The older zero-batch statements below apply to earlier completed requests.

---

# D1 requested readiness implementation complete, 2026-09-23

[Current report, exact files and candidate hash](D1_READINESS_IMPLEMENTATION_2026-09-23.md).

Completed R01: unmarked raw repair compatibility with strict weapon-kit identity.
Completed R04: server recipe allowlists covering players, automation and reloads.
Completed R05: synchronized shared-account HUD/inventory/class-chest panels.

Java21 build,22,387 offline checks in50 groups, two config round trips and1,994 JSON checks passed.
No new PNG; no chest content, world, active server config or persistence-schema changes.
Native gameplay/UI acceptance remains NOT RUN.

**0 planned implementation batches remain from the three requested areas.**
**1 readiness area remains: R08 cumulative licensed TEST.**
R08 checks ammunition, repair transactions, crafting/remainders, balances, world bindings,
NPC replacement and simultaneous dungeon instances. No new numbered batch is scheduled.

The historical101 disposition ledger remains45/20/1/8/27 pending separate evidence-backed
reclassification. Previous proposed/open descriptions below are historical and superseded
where R01/R04/R05 were implemented by this checkpoint.

---

# D1 edited textures imported, 2026-09-23

[Texture import and attribute verification](D1_TEXTURE_IMPORT_2026-09-23.md) |
[Next three proposed passes](D1_READINESS_NEXT_STEPS_2026-09-23.md).

All 44 edited PNGs are now in project assets and the built jar. All 18 custom ammunition
identities retain their 20 class-specific server-config mappings. Existing effects were
reviewed; no gameplay values, authored stacks or chest contents changed.
Java 21 build, 17,165 offline checks, two config round trips and 1,994 JSON checks passed.
Native firing/rendering/save acceptance remains NOT RUN.

R07 asset import is complete. Its remaining visual checks are now part of R08.
Remaining areas: 3 implementation passes proposed plus 1 cumulative TEST area.
Numbered batches scheduled: 0; the next three passes were not started by this import.

- R01: accept approved unmarked vanilla repair supplies in service logic; distinguish special kits safely.
- R04: enforce approved recipe IDs on the server across crafting, reloads and automation.
- R05: reuse existing currency icons for synchronized HUD/inventory/class-chest balance panels.
- R08: cumulative licensed TEST for ammunition, interfaces, world bindings and NPC/instance behavior.

The broad101 dispositions remain45 implemented-unverified/20 partial D1/
1 preserved-verification-pending/8 author-owned outside AI work/27 deferred D2+.
Earlier pending-import descriptions and five-area totals below are historical.

---

# D1 custom ammunition checkpoint, 2026-09-22

[Pre-texture implementation and exact item list](D1_CUSTOM_AMMUNITION_2026-09-22.md).

Dedicated D1 ammunition now covers18 identities:14 new item IDs, four retained IDs and
one shared arrow entity. All modifiers reuse the existing server configuration.
Cameron's Desktop/CameronsNewPNGs9_22_26 contains44 exact vanilla1.21.10 PNG copies.
Project textures are intentionally pending his edits and later import instruction.
No class-chest contents, authored stacks, equipment, world data or active configs changed.

Client/server datagen and Java21 build passed sequentially;17,165 offline checks,
two config round trips and1,994 JSON checks passed. Native gameplay/render/save acceptance
is still NOT RUN. Final local commit follows notes and staged review; no push/deployment.

Remaining readiness areas:5; numbered batches scheduled:0.
- R01: repair-service compatibility with unchanged authored materials.
- R04: approved-recipe server policy.
- R05: balance displays and the separate treasure-credit decision.
- R07: import edited D1 ammunition textures, then verify visuals; later-dungeon assets stay deferred.
- R08: world bindings, NPC replacement and simultaneous-instance acceptance.

Current101 dispositions remain45 implemented-unverified/20 partial D1/1 preserved-verification-pending/
8 author-owned outside AI work/27 deferred D2+. This supersedes older texture plans below.

---

# Authored class-chest boundary correction

Cameron's2026-09-20 correction: class-chest contents are his work, including equipment,
repair materials and renamed vanilla rockets. No AI content audit, reconstruction,
rebalancing, payload inspection, marking or conversion is authorized.
Requested menu/display/shift-transfer work must preserve the authored stacks.

Removed the automatic Dragoon repair-marker hook and its helpers. Shift-click support
and the NPC/Watson changes remain. R03 authored rocket inspection is outside AI work.
R01 repair compatibility is reopened as a service-only issue; current validation still
requires existing repair markers. Its solution must not rewrite the user's items.

Remaining readiness areas:5; numbered batches scheduled:0.
- R01: repair-service compatibility with unchanged authored materials.
- R04: approved-recipe server policy.
- R05: balance displays and the separate treasure-credit decision.
- R07: legacy registered-item visuals using existing textures.
- R08: world bindings, NPC replacement and simultaneous-instance acceptance.

See [correction and validation](D1_AUTHORED_CHEST_CORRECTION_2026-09-20.md).
Current101 dispositions:45 implemented-unverified,20 partial D1,1 preserved-verification-pending,
8 author-owned/outside AI work,27 deferred D2+. Historical counts and class-chest content
tasks below are superseded by this correction.

---

# D1 in-game NPC placement checkpoint

Updated2026-09-20: [NPC identity and placement](D1_IN_GAME_NPC_PLACEMENT_2026-09-20.md).
Cameron's latest instruction keeps regions, boundaries, quest and NPC positions in-game.
No coordinate config was added. Successful vendor spawn/assign and Tamsin bind replace
their previous global identity; stale chunks remain retired. Watson keeps one saved
template placement and a separate owner per D1 run.

16,875 offline checks in46 groups, Java21 build, two config round trips and1,964 JSON passed.
New independent NPC identity SavedData; existing vendor/Tamsin/Watson keys remain.
Native replacement, restart, unload and two-instance acceptance remain unperformed.
No new required PNG; no deployment/push. Final local commit follows validation.

Remaining readiness areas:5; numbered batches scheduled:0.
- R01: resolve repair-service compatibility without marking or changing authored materials.
- R04: implement approved-recipe server policy.
- R05: add shared balance panels; settle any distinct treasure-credit path.
- R07: redirect legacy item models to existing textures through datagen.
- R08: verify actual world bindings and the new NPC identity behavior on licensed TEST.

The101 broader audit dispositions remain unchanged; this completes the NPC authoring
subtask, not world acceptance. See the cumulative handoff for exact manual steps.

---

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

## Batch38 completed in code

B38-1: native menu opening identities reject stale/reused-container vendor/trade/repair views.
B38-2: configurable scalar polls refresh open account state only when displayed values change.
B38-3: visible-entity tag membership replaces full-level spawner scans; maintenance shares a fair budget.
B38-4: D1 help corrects party/currency/travel/lifetime rules, adds Beluzon and hides deferred navigation.
B38-5: cumulative licensed TEST handoff includes every audit disposition and explicit missing UI panels.
15,615 offline checks (2,683 new), two config round trips, Java21 build and1,964 JSON passed.
Counts remain46 implemented/19partial/9preserved/27deferred=101. No new required PNG.
Protocol5->6 requires matching jars. No Batch38 save/preset/registry format change or spawner migration.
No world, source workbook, active config, runtime launch, deployment or push.

## Batch37 completed in code

B37-1: World Spawn Stairway chest and backward-compatible once-per-player Elytra receipts.
B37-2: six simultaneous Piglin-head characters at authored Camp4, shared credit separate from run reset.
B37-3: active instance/class/custody gates and personal named-Village access for ordinary travel.
B37-4: D1 reset exits use saved cleanup before movement; denial attempts are bounded.
B37-5: run-bound companion sessions, live endpoint validation, safe arrival and paid cooldown preservation.
12,932 offline checks (128 new), two config round trips, Java21 build/server datagen and1,964 JSON passed.
M79 is implemented/runtime-unverified; M81/M93/M101 retain authored/native/legacy acceptance.
Counts46 implemented/19partial/9preserved/27deferred=101. No new required PNG.
No world, workbook or active config edits; no game runtime launch, deployment or push.

## Batch36 completed in code

B36-1: recognized ammo rechecks active D1 owner/class/attunement; denied effects cannot fall back.
B36-2: restorative arrows aid teammates without ordinary wounds, including friendly-fire-disabled teams.
B36-3: native poison/regeneration immunity; stronger effects win and equal power retains longer duration.
B36-4: chain lightning requires a successful active-D1 trident hit; unrelated damage cannot trigger it.
B36-5: configurable candidate caps bound rocket/chain storage and obstruction work.
12,804 offline checks (866 new combat plus5 config), two config round trips, Java21 offline build
and1,963 source JSON checks passed. Native mixin target verified by bytecode, not runtime launch.
M55/M58/M60/M63 retain native/world acceptance: shields, teams, effects/vetoes, payloads and saturation.
Counts45 implemented/20partial/9preserved/27deferred=101. No new required PNG; existing effect atlas aliases.
No world, workbook or active config edits; no runtime launch, deployment or push.

## Batch35 completed in code

B35-1: native Sweeping Edge maps to the retained config section and developer overrides.
B35-2: reviewed conversion ceilings account for yield, fuel, returned containers and cheaper inputs.
B35-3: disabled-input isolation, existing caps and player-trade separation preserved.
B35-4:182 source price fixtures,23 named-price reconciliations and1509 calculator formulas reviewed.
11,933 offline checks (1,139 new), two config round trips, Java21 build and1,963 source JSON passed.
M107 reference tooling is implemented/runtime-unverified. M12/M106 retain custom/native recipe,
crafting access, legacy/world and source-link checks explicitly recorded in code TODOs.
Counts45 implemented/20partial/9preserved/27deferred=101. No new required PNG.
No world, workbook or active config edits; no runtime launch, deployment or push.

## Batch34 completed in code

B34-1: native SpawnData/weighted potentials and authored NBT preserved when provenance is added.
B34-2: exact typed rewards, optional per-spawner config, ambiguous registrations blocked, NPCs excluded.
B34-3: ray-targeted developer binding, role/type checks, original-state evidence and safe clear.
B34-4: shared role-conflict guards and personal offer tiers isolated to their dungeon system.
10,794 offline checks (173 new reward/binding plus4 config), two config round trips,
Java21 offline build and1,963 source JSON checks passed. No new required PNG.
M05/M17/M41 remain partial for authored-world/legacy acceptance; M103 still needs native
spawner/preset loading verification. Counts44 implemented/21partial/9preserved/27deferred=101.
No world edits or assumed NPC/encounter mappings. Full native SpawnData codec needs
Minecraft registry bootstrap and is explicitly reserved for licensed TEST.

## Batches32 and33 completed in code

B32-1: unverified physical denominations no longer auto-credit/discard; existing items
remain review evidence. Managed logical death currency retains its current journal.
B32-2: bounded developer/direct-console legacy inventory/entity and receipt inspection.
B32-3: exact retired-run intervals preserve replay rejection when mob receipt rows compact;
active/lifetime/paired/operation receipts and all balances remain intact.
B33-1: eighteen D1 ammunition identities, canonical/legacy aliases and strict marker/signature checks.
B33-2: explicit held-ammunition preview/apply/undo; recognized legacy ammo shares no-drop guards.
B33-3: all23 named-drop enchantment signatures verified during new named adoption.
B33-4: six class loadout/source mappings, preserved quantities and explicit unknown world assignments.
Combined10,617 offline checks (1,400 new32;620 new33), two config round trips, Java21 build,
four new native account images and1,963 source JSON checks passed. No new required PNG.
Counts remain44 implemented/21partial D1/9preserved/27deferred=101. Runtime remains untested.
Legacy bulk conversion, unknown templates/spawners and historical grants were not guessed.

## Batch31 completed in code

B31-1: First threshold notices now share the authoritative account/ledger image. Bounded
developer delivery waits for save readback and replays unacknowledged notices after reconnect.
B31-2: Developer/direct-console acknowledgment, resolution and reopening use expected revisions,
exact retry detection and a zero-value ledger decision retaining the original evidence.
B31-3: Older balances/markers/final-review rows become honest observations, including before
an immediate debit/reset. Existing over-cap money and capacity overrides remain intact.
8,597 offline checks (135 wealth plus5 new config), two config round trips and Java21 build passed.
M02 is implemented/runtime-unverified. Counts44/21/9/27=101. No new required PNG.
Legacy physical currency remains scheduled for32; it was not folded into this M02 pass.

## Batch30 completed in code

B30-1: Developer inspect/preview/apply recovers one reviewed orphan Chop through the existing
save journal, retaining exact original item/ownership evidence in the owner receipt.
B30-2: Purchases and automatic recovery respect old escrow/stored belongings and conflicting
return/ownership data. Orphan escrow has a constant-time owner index.
B30-3: Item-adoption preview/apply/undo rechecks pending recovery, live session, empty cursor
and original dungeon scope. Unknown mappings and ambiguous items remain untouched.
8,457 offline checks (506 new), two config round trips and Java21 build passed.
M03/M20/M10/M72 remain partial for their broader legacy/world/runtime follow-ups.
Counts remain43/22/9/27=101. No new required PNG. See Batch30 for exact files and TEST steps.

## Batch29 completed in code

One saved Watson decision now controls exact physical Bloom inputs, Tax eligibility and
receipt-protected lifetime/progression/faction projections. Matching settled outcomes alone
authorize final cleanup; login/poll recovery handles interrupted inputs without repeated awards.
New Lesser harvest statistics commit only on success, while immediate harvest faction remains.
Old totals stay intact; old unreceipted Watson flags and uncertain historical counts require review.
7,951 offline checks (4,112 Watson plus3 new config), two config round trips and Java21 build passed.
M03/M93 retain their broader legacy/world/runtime follow-ups. Counts remain43/22/9/27=101.
No new required PNG. See Batch29 for save compatibility, configuration and licensed TEST steps.

## Batch28 completed in code

D1 success/failure/kick/offline cleanup now saves an owner decision before retiring run escrow.
Success stores the other inventory; failure restores outside belongings. Raw Chop entitlement
shares that decision. Player receipts and per-owner completed-run watermarks prevent replay.
Stored claims are bounded, component-preserving and recover their exact remainder.
Startup retains full pre-entry inventories and ownership until all members' entry saves verify;
an incomplete startup rolls back the roster after restart and retains personally chosen classes.
Reset/direct restore waits for durable handoffs. Legacy unreceipted copies remain held for review.
3,836 offline checks (683 new), two config round trips and Java21 build passed; runtime untested.
M43/M102 are implemented/runtime-unverified. M03/M93 retain Watson's earlier reward transaction.
Totals:43 implemented,22 partial D1,9 preserved,27 deferred=101. No new required PNG.

## Batch27 completed in code

Verified Inn bond/bed writes, both-half bed approval, per-bed dimensions, valid respawn priority,
and native protection/First Heart hooks. No authored world or NPC was changed.
Chop travel now has exact inventory/location/ownership/escrow decisions with owner save receipts.
Single Raw adoption and run-end Raw delivery use that journal; ambiguous legacy stacks remain intact.
Direct world restore, member removal and reset wait for unresolved journeys.
3,153 offline checks, two config round trips and Java21 build passed. Runtime testing remains pending.
M40 is implemented/runtime-unverified. M20/M43 retain legacy review and final lifecycle handoff;
M17 remains world identity verification. Totals:41 implemented,24 partial D1,9 preserved,27 deferred.
No new required PNG. See the Batch27 report for native TEST steps and migration/rollback limits.

## Batch26 completed in code

Canonical configured death loss, unique persisted intent, one recoverable logical Trace drop,
whole-amount pickup and ordinary destruction/expiry accounting now share the account save.
Recovery is bounded and does not force-load chunks. Dimension reset covers unloaded records.
Active-drop value joins supply reports; older account shapes load an empty extension.
2,549 offline checks, two config round trips and Java21 build passed;116 new death checks and7 config checks.
M08 is implemented/runtime-unverified; M03 retains Inn/travel, legacy physical-currency and native QA work.
No required PNG, new registry/network protocol, active config/world edit, launch or deployment.

## Batch25 completed in code

Vendor sales, retail purchases and direct repairs use an account decision plus owner-file
custody/receipt. Daily stock and Chop purchase/sale ownership recover with that decision.
A verified account outbox feeds fixed-size native-NBT ledger pages; exact items and quote
breakdowns persist. Reports separate generation, sinks, gross transfers and admin changes;
recent daily totals, median/percentiles, rejected cap value and final-review evidence persist.

Combined23-25: 2,426 offline checks, two config round trips and Java21 build passed.
Batch25 adds387 commerce/stock/interruption checks,34 ledger/report checks,3 config checks.
M118 normal implementation complete; M02/M03/M09 retain explicit follow-ups below.
No new required PNG, network/registry change, active-config edit or gameplay launch.

## Batch24 completed in code

One saved account decision now controls both item offers and both payments. Each owner recovers
once after a verified player-file receipt; unfinished reservations cancel on restart. Run resets
wait for unresolved offline participants. First Trade credit survives the owner save boundary.
2,002 offline checks plus two configuration round trips and Java21 build passed;114 new trade
commit/interruption checks model11 save boundaries. Existing five GameTest cases retain their
assertions and use the shared account engine; GameTests themselves were not launched.
M114/M115 normal D1 implementation complete; native runtime acceptance remains pending.

## Batch23 completed in code

Owner-local trade offers/cursors, exact accepted-offer checks, eligibility/pricing checks and
lifecycle cancellation now use player-local protected recovery. Legacy world-file copies remain
held for review. 1,888 offline checks and two configuration round trips plus Java21 build passed.
Cross-player account/item commit was completed in Batch24. No runtime launch/deployment/new PNG.

## Batches21 and22 completed in code

- B21: Owner-local target/cursor custody, exact component escrow and protected lifecycle returns.
- B22: Verified account/item commit decision, one-time participant recovery and cleanup/Chop guards.
- Repair completion and Ready expiry wake on exact ticks, without an idle-session scan.

1,808 offline checks plus two configuration round trips and Java21 build passed.
New checks:65 custody/player-save checks in21;126 commit/interrupted-save/timing checks in22.
The save fixtures model11 interruptions around the account/customer/provider save boundaries.
M24/M25 normal D1 implementation is complete; native runtime and licensed multiplayer acceptance
remain pending. Corrupt/ambiguous/older unreceipted saves retain evidence for developer review.
No actual game launch, deployment, world/spawner edits, active config edits or new PNGs.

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

## Next work (await Cameron)

34. Review authored mob reward registrations and stable NPC/profile bindings against current sources.
Do not guess spawner ownership or mutate live placements. Native world changes require explicit scope.
STOP after the validated32-33 local commit. Batch34 has not started.
The queued breakpoint remains: "finish what you're doing and stop".
No launch/GameTest/deployment/push or active-world/config edit occurred.

Before release: authored world/NPC/objective bindings, actual menus/mixins and all36 startup
pastes, legacy saves, full inventories/offline players, native save interruption and licensed multiplayer QA.
