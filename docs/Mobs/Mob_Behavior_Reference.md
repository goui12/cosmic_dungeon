# Mobs and encounter behavior

## Registered custom mobs

Use the `cosmicdungeon:` namespace for these entity IDs. For example, a Developer can aim at a Cosmic Spawner and run `/spawner set cosmicdungeon:stone_warden`.

| Entity ID | Behavior to account for when building a room |
| --- | --- |
| `magma_glob` | Pursues players in melee and retaliates when hit. It is distinct from a vanilla magma cube. |
| `stone_warden` | Starts a melee attack animation, waits 50 ticks and checks reach again before dealing damage. Leave space for players to dodge. |
| `goblin_ambusher` | Closes distance and fires a dart after a short windup. The target must still be visible and within 16 blocks when the attack resolves. |
| `crystal_creeper` | Pursues players, swells and explodes. It can seek and consume dropped vanilla amethyst shards to grow up to stage three. |
| `cthonian_gnawling` | Currently stationary. Its AI goals are disabled and it releases any latch on tick. Avoid encounters that depend on it pursuing or attaching to players. |
| `metalmancer_golem` | Follows and protects its assigned owner. A placed golem needs an owner for these behaviors. |
| `mercenary` | A companion with a hire contract and class behavior. Use the party's hiring flow to create a hire. |

The registered `d1_arrow` entity is a projectile. It is outside the mob list.

## Spawner integration

- New mobs from a Cosmic Spawner wait independently for a visible player within eight blocks or damage from a living attacker. A mob can occupy a slot while idle.
- [Spawning and limits](../Spawners/Spawner_Systems.md#population-limits) controls how many of this block's own mobs can live at once. A mounted boss group occupies one slot.
- [Buffs and stats](../Spawner_Commands_Features.md#buffs-and-stats) affect future root mobs. Passengers keep their own stats. **No AI** and **Persistent** can materially change encounter timing.
- [Equipment](../Spawner_Commands_Features.md#equipment) and [item drops](../Spawner_Commands_Features.md#authoring-drops) are separate. Equipping a mob does not automatically award that item on death.
- For vanilla Wardens, slimes and magma cubes, see [mob-specific defaults](../Spawners/Spawner_Systems.md#mob-specific-defaults). For Withers, see [visibility requirements](../Spawners/Spawner_Systems.md#item-drops-and-wither-visibility).
