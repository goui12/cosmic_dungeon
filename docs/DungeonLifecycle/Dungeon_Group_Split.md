# Dungeon Group Split

In an active Dungeon 1 run, eligible party members share Trace from qualifying [Cosmic Spawner](../Spawners/Spawner_Systems.md) kills. The award appears above the hotbar and goes to the player’s [currency account](../Economy/Economy_and_Currency.md).

## Trace payout source

A death needs credit for a member of this run. The server checks the attacker or the owner of a controlled attacker. When the final blow has no player controller, it can use the last player who damaged the mob. Developer and spectator kills do not qualify. Neither do unmarked mobs, assigned vendors, Tamsin or Watson.

The mob must have a single valid spawner origin. An explicit Trace amount or reward category on the entity takes precedence over a registered spawner reward, followed by the mob type. Mob health and display names do not determine value. Conflicting or malformed rewards pay zero and produce a diagnostic warning. Each mob can pay only once per run.

## Eligible dungeoneers

The server checks eligibility when the mob dies.

- You must be an online Dungeoneer in that run and in the same dimension as the mob. Spectators are excluded.
- Stay within the configured reward radius, **60 blocks** by default. The boundary counts. A dead member awaiting respawn needs a recorded death position within range.
- The [AFK warning](Dungeon_AFK_Handling.md) mentions suspended rewards. The current payout service does not check the AFK flag itself.

## Remainders, capacity, and small mobs

The server divides the pool into whole Trace and distributes leftover units in rotating party order, skipping ineligible members. A pool of 7 split among three eligible members pays 3, 2 and 2. If the same three players qualify next time, the extra Trace goes to the next person. A smaller pool can pay some members zero.

An account near its cap can accept a partial share. The player receives a warning showing the credited and rejected amounts. The unused portion does not pass to the next member.

## Server/client and storage safety

The server stores the rotation and paid mob IDs with the run. For diagnostics, inspect `DungeonKillCredit`, `DungeonGroupSplitService`, `D1MobRewardRules` and `D1RewardRules`. Check the server’s `partyRewardRadius`, `registeredMobRewards` and `registeredSpawnerRewards` settings before changing a reward.
