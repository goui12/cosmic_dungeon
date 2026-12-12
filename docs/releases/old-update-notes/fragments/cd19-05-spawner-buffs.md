## Buffs for future spawns

Entity flags now supports positive effects and optional stats. The server validates all overrides. Each root mob receives its settings once before dungeon difficulty applies. Mounted passengers keep their own authored stats. Instant healing fires once and skips undead. No enchantments are added.

Existing saves require no conversion. The optional CosmicSpawnTraits version 1 compound travels in full preset SNBT. Unknown formats stay read-only. Older partial files retain the target settings. The editor protocol advances to 45. Use a matching client and server. For rollback restore backups of worlds and presets made before editing. Spawned entities retain native effects and attribute data.

In licensed testing, copy a spider with Resistance IV until death and a timed speed effect. Change one block, wait for the effect to expire, reload and check that it stays expired. Check melee, ranged damage, base armor plus gear, and dungeon difficulty. Compare the two copies after a restart.
