# Region protection for Developers

Only Developers can run region commands, set wand positions or display overlays. Dungeoneer restrictions apply even when no Developer is online.

## What regions are

A region is a rectangular box with inclusive corners. The world stores its name, dimension, minimum and maximum corners, optional parent, flags and creation order in `cosmicdungeon_regions`.

## Effective region resolution

Use `/region here` while standing at the point you want to check. For a door or container, check the blocks it occupies as well. The server resolves overlapping regions in this order.

1. Find all regions covering the block in the same dimension. A dungeon run looks up its template dimension.
2. Exclude any region that is an ancestor of another match.
3. Choose the smallest remaining volume. For equal volumes, the most recently created region wins.

## Creation and inheritance

Create regions in the development world. During a temporary dungeon run, Developers
can still inspect the template rules and use Look. The wand and `/region record`
reject creation there and direct you to the development world.

New regions choose the smallest fully enclosing region in the same dimension. On a tie the newer region wins. Partial overlaps do not create a parent link. Existing parent links stay intact. New roots start with interaction allowed. New children can inherit interaction from their parent. A missing copy source leaves the selection and world unchanged.

## Region commands

Use these from a Developer character in game. Replace names in angle brackets with your own names.

### Wand selection

1. Run `/region wand` and hold the wand in your main hand.
2. Left-click one corner for Pos1. Right-click the opposite corner for Pos2 in the same dimension.
3. Run `/region create SpiderRoom` for a fresh region **or** `/region create SpiderRoom copy SpiderHall` to copy settings. Both forms also accept `new` in place of `create`.

Copying replaces the new region’s local flags, including exception and inheritance settings. It keeps the selected bounds and automatic parent. Later changes to the source only affect the copy if they also reach it through inheritance.

### Record by walking or flying

1. Type `/region record SpiderRoom start` while standing inside the intended region.
2. Visit the furthest points of the region. Watch the outline and dimensions. Returning to the start keeps the outer limits.
3. Type `/region record SpiderRoom stop` to save or `/region record SpiderRoom cancel` to discard.

Use the same case-sensitive name each time. Use 1–64 letters, digits, periods, underscores, plus signs or hyphens. Feet coordinates count both endpoints. Standing still gives 1 × 2 × 1. Travelling nine blocks north, nine east and nine up gives 10 × 10 × 10. Teleporting, changing worlds, disconnecting, dying or losing access cancels recording. A delayed movement update alone keeps it active.

### Visualization

- `/region look <name>`
  - Toggle rendering for one named region.
- `/region look all`
  - Toggle rendering for nearby regions.

Set **Cosmic Dungeon → Region Look → Wall opacity** to adjust all six tinted faces for either command and the live recording. The setting starts at 15% and saves on this client. At 0% only outlines remain. Faces and outlines show through solid blocks from either side within view distance. They add no collision.

In a runtime dungeon instance, both visualization commands resolve authored template regions
through the same server-side dimension mapping used by region protection. Bounds are rendered
in the current physical world. Other templates and instances stay hidden. Looking at a region leaves its rules unchanged.

### Inspection and structure

- `/region info <name>`
- `/region here`
  - Shows the winning region, exception results, effective flags and the region supplying each setting.
- `/region list`
- `/region delete <name>`
- `/region parent <region> <newParent>`
  - Give a region name to change the parent. Use `none` or `null` to clear the link. Deleting a parent also clears its direct children’s parent links.

### Edit a named region

- `/region flags <name>`
  - Opens clickable flag UI for that region.
- `/region flags <name> <flag> <allow|deny|clear>`
- `/region flags <name> inherit <flags|exceptions> <on|off>`
- `/region flags <name> exceptions <place|break>`
- `/region flags <name> exceptions <place|break> <torch|ladder|water> <allow|deny|clear>`
  - `water` exception exists only for `place` scope.

### Edit the region at your feet

- `/region flag list`
- `/region flag <flag> <allow|deny>`
  - Applies to the effective region where you stand.

## Rules inside protected regions

The flag menu still says “Missing flags behave as deny by default.” Use the table below and `/region here` to check each rule.

A local rule wins. If no local rule exists, the server follows enabled parent links to the nearest inherited rule, then uses the default. Both inheritance switches start on. Clear a local setting to let the inherited rule or default take effect. The keys `inherit.flags` and `inherit.exceptions` govern these paths separately.

A newly created root gets an explicit `interact allow` setting. A child starts without this override. Clearing the last applicable interaction setting leaves general interaction denied, apart from explicitly allowed blocks. The table shows what happens when no local or inherited rule applies.

| Flag | Default | Scope |
|---|---|---|
| interact | Deny | General interactions when no specific rule applies |
| place | Deny | Placing blocks, subject to exceptions and allowed blocks |
| break | Deny | Breaking blocks, subject to exceptions and allowed blocks |
| containers | Allow | Chests, barrels and similar storage |
| doors | Allow | Doors, trapdoors and fence gates |
| redstone | Allow | Buttons and levers |
| spawners | Allow | Ordinary Cosmic Spawners |
| explode | Deny | Explosion damage to terrain |
| mobgrief | Deny | Mob destruction and changes to blocks |
| spread | Deny | New fire spreading to a protected block |
| burn | Deny | Burning away an existing block |

A specific rule such as `doors` takes precedence over general interaction. Both halves of a linked door or double chest must allow the interaction. Holding a building block still lets you open permitted storage. Placing that block needs its own permission. Keys, quest checks, device protection and class requirements still apply.

Torch placement and removal default to allowed. Ladders and water have no default exception. An explicit exception overrides the general placement or breaking rule, even for a block that would otherwise be allowed.

Environmental checks use the affected block. Terrain protection preserves entity damage. A qualified Pyroclast can still destroy an eligible ordinary spawner when terrain damage is denied. A specific spawner denial and existing vetoes block that action. Boss protection is unchanged.

## Example · Protect a treasure room

Suppose you want players to enter a room and reach its switches while keeping storage locked and allowing ladders. After creating `TreasureRoom`, run these commands in chat.

```mcfunction
/region flags TreasureRoom containers deny
/region flags TreasureRoom doors allow
/region flags TreasureRoom redstone allow
/region flags TreasureRoom exceptions place ladder allow
/region look TreasureRoom
/region here
```

Stand inside the room for the last command. Check which region supplied each rule, especially where rooms overlap. To remove the storage override, use `/region flags TreasureRoom containers clear`. Check access with a Dungeoneer because Developers have different permissions.

## Compatibility

Existing region flags, relationships and save formats remain valid. Unset environmental flags now use the protective defaults for old regions too. Review these rules with `/region here` before testing an existing design.
