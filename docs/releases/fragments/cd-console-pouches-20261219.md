# Console, class equipment and dungeon authoring

See [1.9.3 Beta 1](../1.9.3-beta.1.md) for the ten changes and the [player guide](../../PLAYER_GUIDE.md) for controls and recovery.

## Multiplayer checks

1. Open both affected screens with blur enabled and disabled. Check successful, canceled and denied Companionship teleports.
2. Restart with old spawner caps of 0, 1, 7 and 25. Check a distant chunk, a boss mount, live reservations and a second save.
3. Apply a yellow 12 pt rule to “Blaze hit another blaze.” Test two windows, inherited sizes, overlaps, renamed and restored windows, import on a PC with a missing font and five busy windows.
4. Trade Venefex arrows to a Theurgist and back. Check green VENEFEX text, denied shot and preserved count. Repeat with a chest potion and gear. Check that water stays untagged.
5. With each brewer, test mixed supplies, party consent, fuel, a full cursor, reconnect, death, run reset and class-switch overflow. Try a second switch after recovery.
6. Write a long Scroll in each hand. Try saving and canceling, then reading in both worlds as each role. Compare Done, Esc, a lost connection and swapping in an identical copy.
7. Add named items from both hands. Check a Scroll drop still carries its full contents after editing the source.
8. Save two potions with the same bottle and different effects. Replace one, then compare both drops with the saved preview.
9. Select “Healing” with mouse drag and Shift+Arrow, paste “Harming,” and try Ctrl+A after a search with no results.
10. Compare door and key info before and after Developer toggles. Start two runs. Check powered double doors, a distant room, other dimensions, correct and incorrect keys and an unlocked door revisited after restart.

## Save compatibility

Back up the world, player files and client console profiles together before upgrading. Existing player saves omit the new trailing ingredient slots, which start empty. The hat and fuel indexes stay fixed. Console profiles retain window IDs and filters. The client writes a backup before replacing settings. Class labels use an additional item component, preserving old progression fields. Existing runs have no initial-door marker and retain their progress.

Old spawners use the new ceiling on load. Development chunks save corrections on the next eligible save. Visit distant chunks before explicitly saving an updated template. Stored snapshots remain unchanged. Restore the pre-upgrade backups with the older build for rollback, since it cannot represent the new Scrolls, class labels and pouch slots.
