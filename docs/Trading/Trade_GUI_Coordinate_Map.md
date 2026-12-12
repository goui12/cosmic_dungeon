# Trade GUI layout

The trade panel measures 300 × 238 logical pixels and fits a 320 × 240 GUI. Coordinates start at the panel’s upper-left corner. [TradeScreenLayout](../../src/main/java/net/goui/cosmicdungeon/trade/TradeScreenLayout.java) defines the shared anchors. [TradeMenu](../../src/main/java/net/goui/cosmicdungeon/trade/TradeMenu.java) places slots and [TradeScreen](../../src/main/java/net/goui/cosmicdungeon/client/screen/TradeScreen.java) draws the controls.

| Area | X | Y | Details |
| --- | ---: | ---: | --- |
| Partner offer title | 9 | 8 | Partner name and approval state |
| Partner item offer | 9 | 19 | Read-only slots 0–8 |
| Partner currency offer | 9 | 39 | Read-only denomination counts |
| Partner approval indicator | 274 | 19 | Read-only checkmark |
| Your offer title | 9 | 62 | Your current approval state |
| Your item offer | 9 | 73 | Slots 9–17 |
| Your currency offer | 9 | 93 | Click a denomination to adjust |
| Accept | 274 | 73 | Approves the displayed offers once |
| Cancel | 274 | 93 | Calls off an unfinished trade |
| Your account | 8 | 114 | Available balance after the proposed offer |
| Inventory label | 9 | 148 | Above the main inventory |
| Main inventory | 9 | 158 | Three rows of nine slots, indexes 18–44 |
| Hotbar | 9 | 216 | Slots 45–53 |
| Player preview | 181 | 163 | Ends at 214,232 and follows the mouse |
| Trade status | 219 | 148 | Wrapped text with full status on hover |

Slots are spaced 18 pixels apart. Currency rows show Anchor, Crown, Seal, Mark and Trace in that order. Each cell has a 16-pixel icon, the exact count at x + 18 and y + 4, and four pixels of trailing space. Cell widths follow the displayed counts. The slot-frame sample in `trade_window.png` is 18 × 18 at 54,26.

## Manual checks

Use two players and include long names, multi-digit offers and the minimum GUI size. Check click, Shift-click, currency adjustments, tooltips and item returns. Change one offer after the other player accepts and check that both approvals clear. Complete one trade and cancel another. See [Trading with another player](Trading_Guide.md).
