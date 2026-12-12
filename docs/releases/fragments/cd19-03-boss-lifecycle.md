## Spawner limits and boss encounters

The native nearby entity field remains readable for compatibility. It no longer limits Cosmic Spawners. Check old zero-cap encounters for increased spawn density.

The development boss ledger lives in each development dimension’s saved data under `cosmicdungeon_dev_boss_groups_v1`. Restoring the dimension restores the matching occupancy, including for unloaded groups. Physical runs ignore the copied ledger. The original group members retain their source under `cosmicdungeon:developer_boss_source`. Death or despawn releases each member. Ordinary unloading keeps the group. Active physical runs consume a boss block only after checking actual admission of each member. When a run reads copied entities from disk it excludes marked test members. This avoids rewriting development saves or scanning snapshot region files.

Older worlds start with no ledger. Existing boss-mode caps read as one. For a downgrade preserve the pre-upgrade world backup, including the original caps. Earlier builds cannot enforce encounter membership across unloaded chunks.

**Licensed checks** — Compare four adjacent cap-three spawners against twelve spawned spiders and one wild spider. Unload and restart with a dismounted live boss group. Save the template with one member alive and run it twice. Confirm the hand-placed encounter remains, the test member is absent and one successful run spawn consumes the block. Check a canceled spawn, regular mining and both Pyroclast paths.
