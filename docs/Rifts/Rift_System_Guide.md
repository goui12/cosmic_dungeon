# Cosmic Rifts

A **destination** is a named landing point with a dimension and block position. A **rift** is a set of connected floor tiles linked to a destination. Several rifts can share one destination.

## Build a route

1. Stand on a safe landing block and run `/rd new SpiderHall`. Choose a unique name of up to 48 characters. The command records your current dimension and block position.
2. As a Developer, place a **Cosmic Rift** at the departure point. The placer fills connected, replaceable spaces on the same horizontal plane. If the space exceeds 64 blocks in either direction, it tries a 4 × 4 footprint instead. Keep separate portals apart so they do not touch along an edge.
3. Right-click a tile with an empty hand. Name the portal, select **SpiderHall** as its destination and click **Save**. Leave **Dungeon Reset Trigger** off for travel between rooms.
4. Walk onto the tiles with your feet on the ground. The destination needs a safe landing spot. Test the actual route with a Dungeoneer in a disposable run because Developer and member routing differ.

A successful crossing normally has a 12-tick cooldown. A refused or unsafe attempt normally waits 40 ticks before retrying. The server controls these delays with `riftCooldownTicks` and `riftRetryTicks`.

## Inspect or change a destination

`/rd` is the short form of `/rift destination`.

| Command | Result |
| --- | --- |
| `/rd info SpiderHall` | Lists rifts using that destination. |
| `/rd tp SpiderHall` | Teleports the issuing Developer to a safe position near the destination. An exact name wins, then a unique case-insensitive match. If names differ only by case, use the exact spelling. |
| `/rd move SpiderHall` | Moves the landing point to your current block and dimension. Every linked rift follows the move. |
| `/rd delete SpiderHall` | Removes an unused destination. Reassign or remove any linked rifts first. |

## Inspect or remove a portal

- Use `/rift list` for the current dimension or `/rift list <dimension>` to inspect another. Check the anchor coordinates in the intended world, especially when a template and its copies share coordinates.
- **Chat delete buttons act in your current dimension**, even after listing another one. Visit the intended dimension and confirm the actual tiles before deleting.
- Use `/rift delete <x> <y> <z>` on a confirmed tile to remove the connected horizontal portal. Deleting by name can be ambiguous. Removing a portal leaves its named destination available.

## Dungeon routing

A Dungeoneer's template destination resolves to the corresponding level in that player's active run. The server checks membership, class eligibility and inventory recovery. Enter through Tamsin with a ready party. A rift cannot grant membership or access to someone else's instance.

For a Developer inspecting an active instance, `/rd tp` to a matching dungeon template follows the same run's primary or Nether level. Outside an instance a Developer can inspect the development world directly.

Within Dungeon 1, use ordinary rifts for internal travel. An exit marked **Dungeon Reset Trigger** must point outside the dungeon. It hands the group to the dungeon cleanup process and can wait for inventory recovery. Use [Farrow's Chop](../Teleportation/Farrows_Chop.md) for a temporary Village visit.

## Main Village

Startup creates `main_village` at the shared Overworld spawn only if the destination is missing. Existing edits survive. Run `/rd info main_village` to check links. To change the landing point, stand at the new location and run `/rd move main_village`. Dungeoneers unlock Village access by completing Dungeon 1 with Watson.
