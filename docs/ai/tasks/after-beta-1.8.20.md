# Cosmic Dungeon 1.8.20 Beta 1 follow-up report

This report was opened during development from GitHub main at `6ac284805409265c81ca454c8510489092cf64a9`. It records maintenance findings independently of the Beta publication receipt.

| Priority | Finding and evidence | Follow-up |
|---|---|---|
| Medium | NeoForge reports three uses of `Advancement.Builder.parent(ResourceLocation)` marked for removal in `ModAdvancementProvider`. The calls are present on the starting revision. The new Anonymity advancement generated successfully. | Migrate parent references together during an API maintenance pass. Compare every generated advancement’s ID, parent, criterion and visible status before and after. |
| Medium | WorldEdit’s `Keyed.getId()` is marked for removal. `DungeonSlotChestBindings` uses it when reading clipboard block IDs. The compiler reproduced the warning on the pinned dependencies. | Migrate the lookup before upgrading WorldEdit. Test that template and instanced dungeon chests resolve to the same authored slots. |
| Low | Historical PR #275 is still open even though its head is an ancestor of the current main branch. | Reconcile the PR with its integration history and close it as already integrated if appropriate. |

[Advancement generation](https://github.com/goui12/cosmic_dungeon/blob/6ac284805409265c81ca454c8510489092cf64a9/src/main/java/net/goui/cosmicdungeon/datagen/ModAdvancementProvider.java) · [Chest lookup](https://github.com/goui12/cosmic_dungeon/blob/6ac284805409265c81ca454c8510489092cf64a9/src/main/java/net/goui/cosmicdungeon/dungeon/DungeonSlotChestBindings.java#L78) · [Historical PR #275](https://github.com/goui12/cosmic_dungeon/pull/275)

## Recovery behavior encountered during this batch

The existing protected-item return and claim paths inferred a successful insert from a reduced source stack. Vanilla Creative inventory can empty that source when ordinary storage is full. This can erase a pending item without giving the player a physical stack. The fuel-slot implementation uses the same recovery facility, so its draft fixes insertion accounting for Creative players and keeps the existing survival insertion behavior. Full-inventory recovery and re-login belong in the Beta acceptance checks.
