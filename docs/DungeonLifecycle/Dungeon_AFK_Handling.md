# Dungeon AFK handling

The server tracks inactivity for online members of an active dungeon. Movement, turning the camera, interacting with a block, item or entity, chatting and issuing commands can refresh the timer.

## AFK threshold and messages

After more than **15 minutes** of inactivity, the next activity check marks a member AFK. The default polling interval is 15 seconds. Other online members of the run receive a warning. The group leader receives a choice.

- **Yes** requests the same removal as `/dungeoneer kick <player>`. The server checks that the target is still online, AFK and in the same active run and that the person answering is still the leader.
- **No** leaves the player in the party. The warning alone never removes a member.

## Return from AFK

When the server observes activity, it clears the flag and tells the group that the member has returned.

## Group Split integration note

The warning says Group Split stops while a player is AFK. In the current implementation, the flag controls the kick prompt, but `DungeonGroupSplitService` does not test it. An idle player who meets the [normal payout conditions](Dungeon_Group_Split.md#eligible-dungeoneers) can still receive Trace.

## Persistence and update safety

The AFK timer clears on logout. [Disconnect handling](Dungeon_Lifecycle_System.md#disconnects-and-recovery) uses a separate timer that survives a restart.
