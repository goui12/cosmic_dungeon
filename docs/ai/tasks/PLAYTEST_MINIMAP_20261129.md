# November 29 playtest and minimap

| Card | Change | Source |
|---|---|---|
| 1 | Transmitter unload, loaded receiver reconciliation, live-level bus isolation | [PR 292](https://github.com/goui12/cosmic_dungeon/pull/292) |
| 2 | In-world settings and spawner HUD submenu blur | [PR 289](https://github.com/goui12/cosmic_dungeon/pull/289) |
| 3 | Boss-mode spawners survive player and hired Pyroclast fireworks | [PR 290](https://github.com/goui12/cosmic_dungeon/pull/290) |
| 4 | Crossbow reload on R and one ammo HUD indication | [PR 295](https://github.com/goui12/cosmic_dungeon/pull/295) |
| 5 | Reciprocal targeted invites and one approval per person per offer revision | [PR 293](https://github.com/goui12/cosmic_dungeon/pull/293) |
| 6 | Matching stews stack to 16 across all dimensions | [PR 291](https://github.com/goui12/cosmic_dungeon/pull/291) |
| 7 | Separate minimap JAR, dungeon lifecycle and input | [PR 294](https://github.com/goui12/cosmic_dungeon/pull/294) |
| 8 | Per-player discovery, stairs and both map views | [PR 296](https://github.com/goui12/cosmic_dungeon/pull/296) |
| 9 | Case-insensitive developer-authored notes and active-run deletion | [PR 297](https://github.com/goui12/cosmic_dungeon/pull/297) |
| 10 | Layout editor, production artifact packaging and set integration | This change |

**RF evidence.** On the pre-fix commit the native fixture observed an unexpected reload on tick 33. The first fixed run observed one natural unload, zero unexpected reloads and zero idle fixture tickers over 60 ticks. Its separate isolation fixture required two live generated instances and was revised. The repeated fixture passed with the same zero-reload counts alongside isolation checks in two live temporary dungeon dimensions. All 158 required core tests passed. The official watchdog incident remains an inference. [Corrected RF suite](https://github.com/goui12/cosmic_dungeon/actions/runs/46291664190). [Baseline CI](https://github.com/goui12/cosmic_dungeon/actions/runs/46290836978) · [First fixed run](https://github.com/goui12/cosmic_dungeon/actions/runs/46291186706)

**Integrated gameplay validation.** All 911 JUnit tests passed (895 core and 16 minimap). All 161 native GameTests passed. In the map fixture, 20 idle ticks examined four columns and sent no packets. Over 37 moving ticks, discovery examined 898 columns and sent eight packets totaling 1,093 bytes. Retiring the run cleared all 145 retained cells. These measurements describe the fixture. [Integrated native test run](https://github.com/goui12/cosmic_dungeon/actions/runs/46292532302).

**Licensed playtest.** In a world, enter both settings screens and return. With two players, cross-invite, edit the offer after one approval and trade including currency. Cycle away from a loaded arrow, interrupt, and repeat to fire a named rocket. Check simultaneous HUD text. Eat the first and last stew with full inventory. Try a mixed pair of ordinary and boss spawners.

**Map acceptance.** In a dungeon with blind corners, closed and open doors, stacked rooms and stairs, take different routes. Reconnect to the same run and enter a fresh run. Test rebinding both controls, Alt+M with the corner hidden, and cancel/apply on two GUI scales. Verify the draggable inventory Skills panel and group HUD match the preview. Create a note with spaces and punctuation, discover it as one player, and delete it with mixed case while both are connected. Record client frame time on a representative dungeon. Confirm the eventual CurseForge pack manifest lists the actual minimap project and file as required when available.
