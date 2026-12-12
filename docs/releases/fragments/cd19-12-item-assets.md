## Dungeon item cleanup and artwork

Five unused Dungeon 1 custom items have retired. Existing Gusting Bolts load as arrows. Shard of the Mad Strider and Fang of the Brute load as tipped arrows. Gonfalon of Judification and Ensign of the Judicator become paper with their names. Saved counts and explicit components carry over. Vanilla items and authored names stay intact. Arrow of Writ, the Initiate, Nascent and Abyssal Judge standards, and Abyssal Mace now have individual sprites. The chest particle uses oak planks. High Velocity Arrow uses a lossless atlas copy.

Back up the world before upgrading. Only failed decodes matching the five retired IDs have a fallback. After saving, those stacks use vanilla IDs. A version downgrade alone cannot recreate their previous IDs. Restore the pre-upgrade world to undo conversion.

A native container test covers the five IDs, custom names, potion data and two loads. Also test a disposable copy of an older world with a populated player and chest. Check the resource reload log, item previews, invisible chest geometry and the arrow at multiple distances.
