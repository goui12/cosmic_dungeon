package net.goui.cosmicdungeon.client.screen.skills;

import net.goui.cosmicdungeon.playerclass.api.ClassKeys;
import net.goui.cosmicdungeon.client.screen.skills.SharedInventoryLayout.Rect;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** The inventory and HUD share this skin and the same pointer geometry. */
public final class SkillsPanelComponent {
    private static final ResourceLocation STONEWORK = ResourceLocation.fromNamespaceAndPath(
            "cosmicdungeon", "textures/gui/skill_stonework.png");
    private static final int ATLAS = 128;
    private static final int LINTEL = 0, PLATE = 16, HOVER = 32, SELECTED = 48, DISABLED = 64, STATUS = 80;
    private static final int CONTROLS = 96;
    private static final int IVORY = 0xFFF2E8CE, BRASS = 0xFFFFDE9C, ASH = 0xFFB3ADAA;

    private SkillsPanelComponent() {}

    private static void fill(GuiGraphics g, Rect r, int color) {
        if (r.width() > 0 && r.height() > 0) g.fill(r.x(), r.y(), r.right(), r.bottom(), color);
    }

    private static void patch(GuiGraphics g, int x, int y, int w, int h, int u, int v, int sourceW, int sourceH) {
        if (w > 0 && h > 0)
            g.blit(RenderPipelines.GUI_TEXTURED, STONEWORK, x, y, u, v, w, h, sourceW, sourceH, ATLAS, ATLAS);
    }

    /** Keep the corner straps and carved edges at one GUI pixel per texel. */
    private static void stone(GuiGraphics g, Rect box, int v, int sourceHeight) {
        int cap = Math.min(4, box.width() / 2);
        patch(g, box.x(), box.y(), cap, box.height(), 0, v, cap, sourceHeight);
        patch(g, box.x() + cap, box.y(), box.width() - 2 * cap, box.height(),
                cap, v, ATLAS - 2 * cap, sourceHeight);
        patch(g, box.right() - cap, box.y(), cap, box.height(), ATLAS - cap, v, cap, sourceHeight);
    }

    private static void text(GuiGraphics g, Font font, String label, Rect box, int color) {
        int width = (int)(Math.max(0, box.width() - 6) / SkillBindingLabels.TEXT_SCALE);
        int offset = Math.max(0, (box.height() - (int)Math.ceil(font.lineHeight * SkillBindingLabels.TEXT_SCALE)) / 2);
        SkillBindingLabels.drawText(g, font, font.plainSubstrByWidth(label, width), box.x() + 3, box.y() + offset, color);
    }

    private static void control(GuiGraphics g, Rect box, int u, int mouseX, int mouseY) {
        patch(g, box.x(), box.y(), box.width(), box.height(), u + (box.contains(mouseX, mouseY) ? 16 : 0),
                CONTROLS, 14, 10);
    }

    /** Horizontal position of each enamel shield in the bottom course of the atlas. */
    private static int shield(String classId) {
        return switch (classId) {
            case ClassKeys.CLASS_ID_BOGATYR -> 0;
            case ClassKeys.CLASS_ID_DRAGOON -> 16;
            case ClassKeys.CLASS_ID_JUDICATOR -> 32;
            case ClassKeys.CLASS_ID_PYROCLAST -> 48;
            case ClassKeys.CLASS_ID_THEURGIST -> 64;
            case ClassKeys.CLASS_ID_VENEFEX -> 80;
            case ClassKeys.CLASS_ID_DEADEYE -> 96;
            case ClassKeys.CLASS_ID_METALMANCER -> 112;
            default -> -1;
        };
    }

    private static void header(GuiGraphics g, Font font, SkillsPanelModel model, SkillsPanelState state,
                               int mouseX, int mouseY) {
        var box = state.geometry();
        var head = box.header();
        stone(g, head, LINTEL, 14);
        int width = Math.max(0, box.help().x() - head.x());
        int inset = 0;
        if (head.height() >= 12 && width >= 14) {
            int u = shield(model.classId());
            int needed = SkillBindingLabels.textWidth(font, model.title()) + 6;
            if (u >= 0 && (width >= needed + 12 || width < 28)) {
                patch(g, head.x() + 2, head.y() + (head.height() - 12) / 2, 11, 12, u, 112, 11, 12);
                inset = 12;
            }
        }
        text(g, font, model.title(), new Rect(head.x() + inset, head.y(), width - inset, head.height()), BRASS);
        control(g, box.help(), 0, mouseX, mouseY);
        control(g, box.minimize(), state.minimized() ? 64 : 32, mouseX, mouseY);
    }

    private static void tooltip(GuiGraphics g,Font font,Component text,int x,int y){
        if (x < 0 || y < 0) return;
        int wrap = Math.max(1, Math.min(250, g.guiWidth() - 24));
        g.setTooltipForNextFrame(font, font.split(text, wrap), x, y);
    }
    /** Use the same row and control bounds as pointer input, including while scrolled. */
    private static void tooltip(GuiGraphics g,Font font,SkillsPanelModel model,SkillsPanelState state,int mouseX,int mouseY){
        var box=state.geometry();Component tip=null;
        if(box.help().contains(mouseX,mouseY))tip=Component.literal("Open the class guide");
        else if(box.minimize().contains(mouseX,mouseY))tip=Component.literal(state.minimized()?"Expand Skills":"Minimize Skills");
        else if(box.header().contains(mouseX,mouseY))tip=Component.literal(model.title() + "\nDrag the title bar to move Skills to either side of the inventory.");
        else if(box.resource().contains(mouseX,mouseY))tip=model.resourceTooltip();
        else if(box.body().contains(mouseX,mouseY)){
            if(box.track().contains(mouseX,mouseY)&&state.scroll().max()>0)tip=Component.literal("Scroll Skills");
            else for(int i=0;i<model.actions().size();i++)if(box.row(i,state.scroll().offset()).contains(mouseX,mouseY)){
                var action=model.actions().get(i);
                tip=SkillBindingLabels.tooltip(action.id(),action.label(),action.tooltip());
                if (!action.enabled() || action.selected()) {
                    var status = action.selected() ? "Selected" : "Unavailable";
                    var color = action.selected() ? net.minecraft.ChatFormatting.GOLD : net.minecraft.ChatFormatting.GRAY;
                    tip = tip.copy().append(Component.literal("\n" + status).withStyle(color));
                }
                break;
            }
        }
        if(tip!=null)tooltip(g,font,tip,mouseX,mouseY);
    }

    public static void draw(GuiGraphics g, Font font, SkillsPanelModel model, SkillsPanelState state,
                            int mouseX, int mouseY) {
        g.nextStratum();
        var box = state.geometry();
        fill(g, box.panel(), 0xFF1A191B);
        header(g, font, model, state, mouseX, mouseY);
        if (model.resourceSnapshot() != null) {
            ClassResourceBar.draw(g, font, box.resource(), model.resourceSnapshot());
        } else {
            stone(g, box.resource(), STATUS, 16);
            text(g, font, model.resource(), box.resource(), 0xFFD1C8B8);
        }
        var body = box.body();
        if (body.height() > 0) {
            g.fill(body.x(), body.y(), body.x() + 1, body.bottom(), 0xFF675A48);
            g.fill(body.right() - 1, body.y(), body.right(), body.bottom(), 0xFF483D34);
            g.enableScissor(body.x(), body.y(), body.right(), body.bottom());
            try {
                if (model.actions().isEmpty()) text(g, font, "No panel actions", body, ASH);
                for (int i = 0; i < model.actions().size(); i++) {
                    var row = box.row(i, state.scroll().offset());
                    if (!row.intersects(body)) continue;
                    var action = model.actions().get(i);
                    boolean hovered = body.contains(mouseX, mouseY) && row.contains(mouseX, mouseY);
                    int course = action.selected() ? SELECTED : !action.enabled() ? DISABLED : hovered ? HOVER : PLATE;
                    stone(g, row, course, SkillsPanelState.BUTTON);
                    int ink = !action.enabled() ? ASH : action.selected() ? BRASS : IVORY;
                    if (action.id().equals("portable_anvil") && row.width() >= 18) {
                        g.pose().pushMatrix();
                        g.pose().translate((float)row.x() + 2, (float)row.y() + 1);
                        g.pose().scale(0.75f, 0.75f);
                        g.renderItem(net.minecraft.world.item.Items.ANVIL.getDefaultInstance(), 0, 0);
                        g.pose().popMatrix();
                        row = new Rect(row.x() + 15, row.y(), row.width() - 15, row.height());
                    }
                    SkillBindingLabels.draw(g, font, action.id(), action.label(), row, ink);
                }
            } finally {
                g.disableScissor();
            }
            if (state.scroll().max() > 0) {
                var track = box.track();
                fill(g, track, 0xFF100F11);
                int top = state.scroll().thumbTop(track.y());
                int height = state.scroll().thumbHeight();
                boolean lit = state.scroll().captured() || track.contains(mouseX, mouseY);
                g.fill(track.x() + 1, top, track.right() - 1, top + height, lit ? 0xFFB39460 : 0xFF8B7558);
                g.fill(track.x() + 1, top, track.right() - 1, top + 1, 0xFFDFBE88);
            }
        }
        tooltip(g, font, model, state, mouseX, mouseY);
    }
}
