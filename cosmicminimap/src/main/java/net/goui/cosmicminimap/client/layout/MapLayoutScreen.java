package net.goui.cosmicminimap.client.layout;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import net.goui.cosmicdungeon.client.screen.D1PartyHud;
import net.goui.cosmicdungeon.client.screen.skills.SharedInventoryLayout.Rect;
import net.goui.cosmicdungeon.client.screen.skills.SkillsPanelClient;
import net.goui.cosmicminimap.client.MapClientSession;
import net.goui.cosmicminimap.client.MapGeometryRenderer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

final class MapLayoutScreen extends Screen {
    private final Screen parent;
    private boolean visible, round, players, mercenaries, initialized;
    private Button visibility, shape, playerDots, mercenaryDots, apply;
    private Rect baseGroup;
    private SkillsPanelClient.LayoutPreview baseSkills;
    private MapLayout.Panels draft;
    private MapLayout.Handle capture;
    private Rect start;
    private double grabX, grabY;
    private int oldWidth, oldHeight;
    private String error = "";
    private float zoom, left, top;

    MapLayoutScreen(Screen parent) {
        super(Component.literal("Cosmic Minimap"));
        this.parent = parent;
    }

    @Override protected void init() {
        var layouts = HudLayoutClient.INSTANCE;
        // A GUI-scale change rebuilds widgets. Retain the unsaved geometry in the new coordinate space.
        SavedMapLayout pending = initialized && draft != null ? SavedMapLayout.capture(draft,oldWidth,oldHeight,round) : null;
        capture=null;
        baseGroup=D1PartyHud.naturalWorldBounds(width,height);
        baseSkills=SkillsPanelClient.preview(width,height);
        draft=layouts.editor(width,height,baseGroup,baseSkills);
        if (!initialized) {
            visible=MapClientSession.cornerPreference(); round=layouts.round();
            players=HudLayoutClient.playerDots(); mercenaries=HudLayoutClient.mercenaryDots();
            initialized=true;
        } else if (pending != null) {
            var v=pending.map(width,height);
            var projected=MapLayout.fit(new Rect(v.x(),v.y(),v.width(),v.height()),pending.group(baseGroup,width,height),
                    baseSkills.bounds(),baseSkills.palette(),width,height);
            if (projected!=null) draft=projected;
        }
        if (draft!=null) baseGroup=draft.group();
        oldWidth=width;oldHeight=height;
        boolean compact=width<476;
        int header=compact?64:40;
        zoom=Math.max(.05f,Math.min((width-16f)/width,(height-header-40f)/height));
        left=(width-width*zoom)*.5f;
        top=header+(height-header-34-height*zoom)*.5f;
        int buttonWidth=Math.max(1,Math.min(112,(width-20)/2));
        int first=width/2-buttonWidth-2, step=buttonWidth+4;
        int start=compact?first:first-step, markers=compact?first:first+step, row=compact?40:16;
        visibility=button(start,16,buttonWidth,"",b->{visible=!visible;labels();});
        shape=button(start+step,16,buttonWidth,"",b->{round=!round;labels();});
        playerDots=button(markers,row,buttonWidth,"",b->{players=!players;labels();});
        mercenaryDots=button(markers+step,row,buttonWidth,"",b->{mercenaries=!mercenaries;labels();});
        apply=button(width/2-buttonWidth-2,height-23,buttonWidth,"Apply",b->apply());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL,b->onClose()).bounds(width/2+2,height-23,buttonWidth,20).build());
        apply.active=draft!=null && layouts.writable();
        if (!layouts.writable()) error="The saved layout could not be read.";
        else if (draft==null) error="The panels need more room. Try a smaller GUI scale.";
        labels();
    }

    private Button button(int x,int y,int w,String label,Button.OnPress press) {
        return addRenderableWidget(Button.builder(Component.literal(label),press).bounds(x,y,w,20).build());
    }
    private void labels() {
        visibility.setMessage(Component.literal("Visible: "+(visible?"On":"Off")));
        playerDots.setMessage(Component.literal("Player dots: "+(players?"On":"Off")));
        mercenaryDots.setMessage(Component.literal("Mercenary dots: "+(mercenaries?"On":"Off")));
        shape.setMessage(Component.literal("Shape: "+(round?"Round":"Rectangle")));
    }
    private void apply() {
        if (draft==null) return;
        try {
            HudLayoutClient.INSTANCE.save(draft,width,height,round,visible,players,mercenaries);
            onClose();
        } catch (IOException ex) {
            error="Could not save your minimap layout.";
            LogUtils.getLogger().warn("Could not apply minimap layout",ex);
        }
    }
    @Override public void onClose() {minecraft.setScreen(parent);}

    private double sx(double x) {return (x-left)/zoom;}
    private double sy(double y) {return (y-top)/zoom;}
    private MapLayout.Handle hit(double x,double y) {
        if (draft==null || x<left || y<top || x>left+width*zoom || y>top+height*zoom) return null;
        return MapLayout.hit(draft.map(),sx(x),sy(y),Math.min(5/zoom,Math.min(draft.map().width(),draft.map().height())/4.0));
    }

    @Override public boolean mouseClicked(MouseButtonEvent event,boolean twice) {
        if (event.button()==0) {
            capture=hit(event.x(),event.y());
            if (capture!=null) {
                start=draft.map(); grabX=sx(event.x()); grabY=sy(event.y());
                return true;
            }
        }
        return super.mouseClicked(event,twice);
    }
    @Override public boolean mouseDragged(MouseButtonEvent event,double dx,double dy) {
        if (capture==null || event.button()!=0) return super.mouseDragged(event,dx,dy);
        int mx=(int)Math.round(sx(event.x())-grabX), my=(int)Math.round(sy(event.y())-grabY);
        var target=MapLayout.drag(start,capture,mx,my,width,height);
        var next=MapLayout.fit(target,baseGroup,baseSkills.bounds(),baseSkills.palette(),width,height);
        if (next!=null) draft=next;
        return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if (capture!=null && event.button()==0) {capture=null;return true;}
        return super.mouseReleased(event);
    }

    private static void border(GuiGraphics g,Rect r,int color) {
        g.fill(r.x(),r.y(),r.right(),r.y()+1,color);g.fill(r.x(),r.bottom()-1,r.right(),r.bottom(),color);
        g.fill(r.x(),r.y(),r.x()+1,r.bottom(),color);g.fill(r.right()-1,r.y(),r.right(),r.bottom(),color);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partialTick) {
        g.drawCenteredString(font,title,width/2,4,0xFFFFFFFF);
        var pose=g.pose();
        pose.pushMatrix();pose.translate(left,top);pose.scale(zoom,zoom);
        var canvas=new Rect(0,0,width,height);
        g.fill(0,0,width,height,0xD01D2230);border(g,canvas,0xFF657383);
        if (draft!=null) {
            D1PartyHud.drawWorldPreview(g,draft.group(),width,height);
            baseSkills.draw(g,draft.skills());
            var r=draft.map();
            MapGeometryRenderer.renderSample(g,r.x(),r.y(),r.width(),r.height(),round,players,mercenaries);
            var hover=capture!=null?capture:hit(mx,my);
            border(g,r,hover!=null && hover.move()?0xFFFFD98A:0xFF98A4B5);
            if (hover!=null && !hover.move()) {
                int c=0xFFFFD34F;
                if (hover.x()<0) g.fill(r.x(),r.y(),r.x()+2,r.bottom(),c);
                if (hover.x()>0) g.fill(r.right()-2,r.y(),r.right(),r.bottom(),c);
                if (hover.y()<0) g.fill(r.x(),r.y(),r.right(),r.y()+2,c);
                if (hover.y()>0) g.fill(r.x(),r.bottom()-2,r.right(),r.bottom(),c);
                if (hover.x()!=0 && hover.y()!=0) {
                    int x=hover.x()<0?r.x():r.right()-4, y=hover.y()<0?r.y():r.bottom()-4;
                    g.fill(x,y,x+4,y+4,0xFFFFFFFF);
                }
            }
        }
        pose.popMatrix();
        if (!error.isEmpty()) g.drawCenteredString(font,error,width/2,height-34,0xFFFF9999);
        super.render(g,mx,my,partialTick);
    }
}
