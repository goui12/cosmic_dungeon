# Region protection for Developers

Only Developers can run region commands, set wand positions or display overlays. Dungeoneer restrictions apply even when no Developer is online.

## What regions are

Regions are axis-aligned cuboids stored per world save in `cosmicdungeon_regions`. Each region has:
- `name`
- `dimensionId`
- `min`/`max` corners
- optional `parent`
- a `flags` map
- `createdOrder` (used as a tie-breaker)

When multiple regions overlap, effective behavior is resolved by parent/child specificity and deterministic ordering in code (not by a user-set `priority` command).

## Effective region resolution

At a position, the region system:
1. Finds all regions containing the position in the same dimension.
2. Prefers regions that are descendants of other matched regions (deepest nested candidate survives).
3. Falls back to deterministic tie-breaks using volume and creation order.

Use `/region info`, `/region list`, and `/region look` to inspect what exists and where it applies.

## Creation and inheritance

Create regions in the development world. During a temporary dungeon run, Developers
can still inspect the template rules and use Look. The wand and `/region record`
reject creation there and direct you to the development world.

New regions choose the smallest fully enclosing region in the same dimension. On a tie the newer region wins. Partial overlaps do not create a parent link. Existing parent links stay intact. New roots start with interaction allowed. New children can inherit interaction from their parent. A missing copy source leaves the selection and world unchanged.

## Region commands (actual)

### Root
- `/region`

### Wand / selection
- `/region wand`
  - Gives the Region Wand used for setting selection points (Pos1/Pos2).

### Create
- `/region new <name>`
- `/region create <name>`
- `/region new <name> copy <source>`
- `/region create <name> copy <source>`
  - Creates from your current wand selection.
  - `copy <source>` copies the source region flag map.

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
  - Set **Cosmic Dungeon → Region Look → Wall opacity** to adjust all six tinted faces for either command and the live recording. The setting starts at 15% and saves on this client. At 0% only outlines remain. Faces and outlines show through solid blocks from either side within view distance. They add no collision.

In a runtime dungeon instance, both visualization commands resolve authored template regions
through the same server-side dimension mapping used by region protection. Bounds are rendered
in the current physical world; another template or instance is not included. Saved regions and
protection rules are unchanged.

### Inspection / structure
- `/region info <name>`
- `/region here`
  - Shows the winning region, exception results, effective flags and the region supplying each setting.
- `/region list`
- `/region delete <name>`
- `/region parent <region> <newParent>`
  - `newParent` can be a region name, `none`, or `null` to clear parent.

### Flag UI + explicit flag edits on named region
- `/region flags <name>`
  - Opens clickable flag UI for that region.
- `/region flags <name> <flag> <allow|deny|clear>`
- `/region flags <name> inherit <flags|exceptions> <on|off>`
- `/region flags <name> exceptions <place|break>`
- `/region flags <name> exceptions <place|break> <torch|ladder|water> <allow|deny|clear>`
  - `water` exception exists only for `place` scope.

### Quick edit effective region at your current position
- `/region flag list`
- `/region flag <flag> <allow|deny>`
  - Applies to the effective region where you stand.

## Rules inside protected regions

A local rule wins, followed by the nearest inherited rule when inheritance is enabled, then the default. Clear a setting to restore inheritance. The keys `inherit.flags` and `inherit.exceptions` govern these paths separately.

| Flag | Default | Scope |
|---|---|---|
| containers | Allow | Chests, barrels and similar storage |
| doors | Allow | Doors, trapdoors and fence gates |
| redstone | Allow | Buttons and levers |
| spawners | Allow | Ordinary Cosmic Spawners |
| explode | Deny | Explosion damage to terrain |
| mobgrief | Deny | Mob destruction and changes to blocks |
| spread | Deny | New fire spreading to a protected block |
| burn | Deny | Burning away an existing block |

Specific rules decide those actions separately from general `interact`, `place` and `break` permissions. A region allowance still respects keys, quest checks, devices and class requirements. General placement and breaking default to denied except for shared allowed blocks and exceptions. Torches default to allowed. A specific denial overrides even a shared allowlist or a general grant. Ladders and water have no default exception.

Environmental checks use the affected block. Terrain protection preserves entity damage. A qualified Pyroclast can still destroy an eligible ordinary spawner when terrain damage is denied. A specific spawner denial and existing vetoes block that action. Boss protection is unchanged.

## Practical workflow (recommended)

1. `/region wand`
2. Select Pos1/Pos2 with wand.
3. `/region create <name>`
4. Optionally assign parent: `/region parent <child> <parent>`
5. Configure policy in `/region flags <name>`.
6. Validate with `/region look <name>`, `/region info <name>`, `/region list`.

## Compatibility

Existing region flags, relationships and save formats remain valid. Unset environmental flags now use the protective defaults for old regions too. Review these rules with `/region here` before testing an existing design.
