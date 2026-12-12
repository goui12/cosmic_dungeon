# Potion of Companionship

Drink this light-pink potion to regroup with an eligible online Dungeoneer inside your active run. Check that a teammate is available **before drinking**. An empty list or a canceled selection still costs the potion and starts the cooldown.

## How to use it

1. Enter the dungeon with your party. Both players must be alive, inside the same active run and eligible to travel. A teammate visiting the Village, spectating or waiting for an inventory handoff is unavailable.
2. Drink one potion. In Survival, you receive one empty glass bottle. Matching potions stack to 16.
3. Choose a teammate in **Teleport to a Dungeoneer**. The server checks both players again and looks for a loaded, safe arrival position near that teammate.

The visible **Teleport Cooldown** begins when you finish drinking. The default cooldown and selection window are both five minutes. The server setting `companionshipSeconds` controls both.

## If travel fails

- A cooldown or an ineligible drinker blocks the drink and leaves the potion intact.
- If a teammate leaves or the landing area becomes unsafe after you drink, travel can fail. The drink and cooldown still count.
- A successful trip uses the selection. Death, disconnecting, changing dimensions or the end of the selection window invalidates it.

## Availability

The Creative inventory includes this potion under **Food & Drinks** and **Dungeon Items**. Beluzon provides the [Inn bond and home service](../Teleportation/Travel_Services_Design_Notes.md). His current Village profile has no potion offer.
