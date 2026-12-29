# Cosmic Dungeon · Current batch list

**December 29, 2026 · 0 implementation batches open.** The next update starts from [1.9.4-beta.1](../releases/1.9.4-beta.1.md), released from [d56ca4cb](https://github.com/goui12/cosmic_dungeon/commit/d56ca4cb85f8f7229524340612105e700ce986b3). No next version or batch numbers have been assigned.

## Next update

Add the next approved changes here. Keep their acceptance criteria with each batch. See the [completed plans](D1_BATCH_HISTORY.md) for previous decisions.

## Open playtests

| Scope | Checks still awaiting playtest results |
| --- | --- |
| [1.9.4 · Client add-ons](../releases/fragments/cd-194-optional-console.md) | Join with the required pair alone and with the add-ons. Restore Windows profiles across monitors. Compare roles and filters, stop the helper and check chat and HUD recovery. Test Tamsin’s video, audio, Skip and Esc. |
| [1.9.3 · Gear, brewing, loot and doors](../releases/fragments/cd-console-pouches-20261219.md) | Run the ten two-client and two-machine checks, including the blur crash, old saves, item recovery, Scrolls, drop controls and door state after restart. |
| [1.9.2 · Encounters and Console](../releases/fragments/cd-console-encounters.md) | Check repairs with a full inventory, both hands on protected spawners, presets, one-shot mobs, Trace splits, poison, minimap dots and stack limits. Compare five windows under load and reconnect. |
| [1.9.1 · Login](../releases/1.9.1-beta.1.md) | Reconnect both returning players with hats equipped. Verify the helmet and hat state from a second client. |
| [1.9.0 · Dungeon playtest](tasks/CD19_PLAYTEST.md) | Run the spawner, boss, region, equipment, repair, map and potion scenarios on a backup. Retain the [individual batch checks](D1_BATCH_HISTORY.md). |

The [earlier QA ledger](tasks/BATCH_1_7_20_REVIEW_NOTES_20261012.md) tracks the remaining P2 checks and conditional profiling with their source revisions. Record results only after the relevant scenario has been played.

## Release follow-up

- All five [GitHub beta files](https://github.com/goui12/cosmic_dungeon/releases/tag/v1.9.4-beta.1) share the same version. As of December 29, CurseForge approved four files. Cosmic Console’s project is live and its [beta file](https://authors.curseforge.com/#/projects/1893331/files/10515860) remains under manual review.
- Install the core and minimap together. The loading screen is a separate optional client install. The [publisher receipt](https://github.com/goui12/cosmic_dungeon/releases/download/v1.9.4-beta.1/curseforge-receipt.json) records the deferred dependency link.
- The owner handles the test server update manually. Installation remains unverified. Stable promotion awaits gameplay acceptance.

## Completed work

The [batch archive](D1_BATCH_HISTORY.md), [1.9 delivery audit](tasks/CD19_AUDIT.md) and [earlier release history](../releases/old-update-notes/series-history.md) preserve the original scope and evidence. [PR 323](https://github.com/goui12/cosmic_dungeon/pull/323) covered the eight encounter and console areas, [PR 324](https://github.com/goui12/cosmic_dungeon/pull/324) covered the ten gear and authoring changes, and [PR 325](https://github.com/goui12/cosmic_dungeon/pull/325) separated Cosmic Console and shipped the five matching builds.

The 36 earlier pull requests below were closed on December 29, 2026. Each head commit was already in the listed merge and in the 1.9.4 beta. No second merge was needed.

| Closed pull requests | Count | Merge that included the work |
| --- | ---: | --- |
| #190–214 | 25 | [#215 · 1.5.2-beta.1](https://github.com/goui12/cosmic_dungeon/pull/215) |
| #219–226 | 8 | [#227 · 1.6.0-beta](https://github.com/goui12/cosmic_dungeon/pull/227) |
| #273–275 | 3 | [#276 · 1.8.8-beta.1](https://github.com/goui12/cosmic_dungeon/pull/276) |
