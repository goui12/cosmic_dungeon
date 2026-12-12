## Potion and water stack limits

Identical drinkable, splash and lingering potions stack to 16. Ordinary water bottles stack to 99. Names, effects and other components must match. Drinking or throwing uses one bottle. Drinking returns one glass bottle.

Upgrade the client and server together. Existing oversized stacks retain their counts and have no room for new bottles until depleted below the new cap. No bulk conversion runs. Split stacks to limits accepted by the previous version before a downgrade, or restore a backup.

Test drag, split, shift-click, trade, death, pickup with a full inventory, crafting, drinking, throwing and container storage. Save and reload stacks of 16 and 99 as well as old 64-count crafted stacks. Verify the last drink replaces the bottle and throwing returns none.
