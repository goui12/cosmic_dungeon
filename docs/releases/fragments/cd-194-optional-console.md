# Testing the optional desktop console and opening cinematic

## Installation and compatibility

Use the [five-file installation table](../1.9.4-beta.1.md). Only the core and minimap belong on a server. No world or network migration is needed. Keep existing `config/cosmicdungeon/console/<player UUID>.windows` and `.properties` files. Back up both with Minecraft closed. Restore the matching files and previous JARs to roll back. The old combined build already includes console support, so remove the separate console JAR when reverting to it.

The shared mod owns server checks, event selection, the existing two-mask wire format and chat/HUD recovery. A client add-on registers through `ConsoleApiV1`. The code that starts the local helper, opens the OS file manager and draws, filters or saves windows belongs to Cosmic Console. The add-on derives its standalone feed names and bit positions from the same source at build time. Keep names and ordinals stable for v1. Use a new interface for breaking changes.

## Manual acceptance

1. Join with the required pair only. Check normal chat and action-bar notices, no desktop buttons or helper, and a working aura toggle across restart.
2. Add Cosmic Console to one client. Restore an old multi-window profile, change a text rule and a filter, and verify fonts, window positions and closed-window history after relaunch.
3. Trigger damage and party events on a Dungeoneer. Check overlapping filters, chat and HUD destinations, the other client and Developer restrictions. Stop the helper with notices in flight. Check unacknowledged notices return once, new notices route normally and reopening restores subscriptions. Disconnect and reconnect to check for stale output.
4. Try High, Low and Off. Check that closing the last window and its settings or exiting Minecraft ends the single helper. Open Config Folder should select the active profile.
5. Compare Tamsin’s first quest acceptance on clients with and without CosmicVideos. Check audio sync, aspect ratio, Skip, Esc and the missing-video prompt. Confirm the optional loading screen only changes client startup.

In-game multiplayer and Windows profile acceptance remain pending until played.
