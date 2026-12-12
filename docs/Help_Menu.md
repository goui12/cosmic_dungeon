# Cosmic Dungeon H guide

Press **H** in the world to open help. Click your class name in inventory to jump directly to your class page. The guide leaves the game running.

## Navigation

| Action | Controls |
|---|---|
| Open a topic | Click the directory or an underlined page link. Use Tab or Shift+Tab to move focus and Enter to follow a link. |
| Go back and restore the previous scroll position | Back, Backspace or Alt+Left |
| Scroll | Wheel over either pane. Up, Down, Page Up and Page Down move the focused pane. |
| Jump to the top or bottom of a pane | Home or End |
| Return to the guide’s first page | Click the Home button. |
| Close the guide | Esc or your Help key. If you opened help from inventory, closing it returns you there. |

Hover a skill link to see your current binding. Change it in **Options → Controls → Key Binds → Cosmic Dungeon**. Item examples show real tooltips. You can inspect these examples without consuming an item or casting a skill. Commands in the guide are reference text.

## Find a topic

- **Get Started** and **Dungeons** cover Tamsin’s introduction, readiness and objectives. For the group leader, the final Ready and the queue, see [class selection and entry](Classes/Class_Selector_System.md).
- **Party** covers resource sharing, mercenaries, progression, travel and vendors. Look under Village Souls for [NPC backstories](NPCs/).
- **Classes** lists [six available classes](Classes/Help_Menu_Classes.md). See [charged skills and party buffs](Classes/Signature_Skills_and_Controls.md), [Dragoon repair options](Classes/Dragoon_Repair_System.md) or [inventory brewing](Classes/Theurgist_Help_Guide.md#inventory-brewing). Deadeye and Metalmancer remain unavailable.
- **General** covers achievements, currency and trading.
- **References** lists controls and useful commands. The [player guide](PLAYER_GUIDE.md) also covers the minimap, gear and picking up a run after reconnecting.

## Content and artwork

The [player guide](PLAYER_GUIDE.md), [class guides](Classes/Help_Menu_Classes.md) and in-game [HelpMenuContent](../src/main/java/net/goui/cosmicdungeon/client/screen/HelpMenuContent.java) describe the same gameplay. Update them together when controls, classes or rules change. Feed Pack’s food list follows the synchronized wolf-food tag plus bones.

The screen fills about 80% of the scaled window. Category art uses 16:9 masters and crops to fit while preserving text contrast and class emblems. See [artwork provenance](../art/help/README.md).

## Developer references

Help is read-only. The [Developer reference](PLAYER_GUIDE.md#developer-only-reference--outside-the-h-guide), [spawner systems](Spawners/Spawner_Systems.md) and [spawner controls](Spawner_Commands_Features.md) cover authoring outside the H guide.

When testing the guide in a client, check narrow and wide windows at different GUI scales. Try long NPC pages, keyboard focus, Back, scrolling and item tooltips.
