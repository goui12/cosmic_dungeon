# Doors and keys

Aim at either half of a vanilla door within five blocks. Both halves share the lock and counter stored at the lower block.

## Set up a locked door

1. Run `/door lock` to lock the door and receive a matching Door Key. If the door is already locked, the command reports its lock ID.
2. Use `/door info` on the door and `/door key info` with the key in either hand to compare the IDs. Click **Copy** to share the ID with another builder.
3. To make a spare, hold the bound key in your main hand and run `/door key duplicate`.
4. Test the door as a Dungeoneer. An allowed interaction with the matching key in the clicking hand or offhand consumes one key and removes the lock. Normal door behavior resumes. Closing the door does not restore the lock.

Locked doors have a redstone guard that forces both halves closed and unpowered on neighboring updates. The [region rules](../regions/Region_Protection_Guide.md) also check both halves. A denied interaction preserves the lock and key. Check the `doors` flag on both sides of a region boundary before replacing a key.

## Count passages and close a door

| Command | Effect |
| --- | --- |
| `/door count` | Read the current count. Takes no number. |
| `/door reset_count` | Reset the counter while keeping the limit. |
| `/door pass_limit 3` | Close the door when the count reaches three. If the count is already three or higher, the door closes immediately. |
| `/door pass_limit 0` | Clear the limit without changing the count. |

Use Developer access to set a limit or reset the count. The tracker counts players in the open doorway, with a 12-tick delay before counting the same player there again. Lingering in the doorway can count twice. A limit closes the door but leaves it unlocked. Reset the counter between rehearsals.
