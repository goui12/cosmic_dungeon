package net.goui.cosmicdungeon.client.advancements;

import net.goui.cosmicdungeon.achievement.tutorial.TutorialAchievements;
import net.goui.cosmicdungeon.client.advancements.AdvancementGalleryLayout.Rect;

/** Rows form a single path except for the two alternative Watson outcomes. */
record TutorialPathLayout(Rect grid) {
    private static final int ROW_HEIGHT = 28;
    private static final int NODE_HEIGHT = 20;

    int rowsPerPage() { return Math.max(1, grid.height() / ROW_HEIGHT); }
    int pageCount() { return Math.ceilDiv(TutorialAchievements.PATH.size(), rowsPerPage()); }

    Rect node(int row, int column, int page) {
        int count = TutorialAchievements.PATH.get(row).size();
        int cell = grid.width() / count;
        int width = Math.min(220, cell - 8);
        int center = grid.x() + cell * column + cell / 2;
        int top = grid.y() + (row - page * rowsPerPage()) * ROW_HEIGHT + (ROW_HEIGHT - NODE_HEIGHT) / 2;
        return new Rect(center - width / 2, top, width, NODE_HEIGHT);
    }
}
