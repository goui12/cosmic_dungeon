## Spinning equipment preview

The server projects six visible equipment slots for the currently selected spawn. The client applies this projection once per display entity or block update. Public updates exclude entity NBT, inventory contents, custom names and loot. Very large model payloads fall back to their base item. Random equipment from a future spawn roll has no fixed appearance to preview.

The first held-item assignment on a block without a preset overrides only that equipment slot. The existing equipment masks and native save format are unchanged. No migration is required. Rollback to the previous matching client and server removes the visual update.

In licensed testing, copy a bow, a helmet and boots. Compare the spinner to a fresh skeleton. Check a cleared slot, a second spawner using the same preset, weighted changes, a captain banner, reconnect and chunk reload. Verify no item is lost and unauthorized users cannot assign gear.
