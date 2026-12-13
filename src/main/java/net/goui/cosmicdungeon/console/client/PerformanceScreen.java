package net.goui.cosmicdungeon.console.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Local preferences only. No change to other players' gameplay or visibility. */
final class PerformanceScreen extends Screen {
    private final Screen parent;
    private static final String HELP="High refreshes up to 20 times/s and keeps 2,500 lines per window. Low refreshes up to 4 times/s and keeps 500 lines (80% lower limits). Off stops the shared helper and all console feed traffic. FPS impact varies.";
    PerformanceScreen(Screen parent){super(Component.literal("Cosmic Dungeon Performance"));this.parent=parent;}
    private static Component mode(){return Component.literal("Consoles: "+ConsoleClient.quality());}
    private static Component aura(){return Component.literal("Spawner mob auras: "+(ConsoleClient.showMobParticles()?"On":"Off"));}
    @Override protected void init(){
        int x=width/2-105,y=height/2-48;
        addRenderableWidget(Button.builder(mode(),b->{
            var next=switch(ConsoleClient.quality()){
                case HIGH->ConsoleClient.Quality.LOW;
                case LOW->ConsoleClient.Quality.OFF;
                case OFF->ConsoleClient.Quality.HIGH;
            };
            ConsoleClient.configure(next,ConsoleClient.showMobParticles());b.setMessage(mode());
        }).bounds(x,y,210,20).tooltip(Tooltip.create(Component.literal(HELP))).build());
        addRenderableWidget(Button.builder(aura(),b->{
            ConsoleClient.configure(ConsoleClient.quality(),!ConsoleClient.showMobParticles());b.setMessage(aura());
        }).bounds(x,y+26,210,20).tooltip(Tooltip.create(Component.literal(
                "Off skips 100% of added spawner mob aura particles on this PC. Most useful near crowds. Other effects stay visible. FPS impact varies."))).build());
        addRenderableWidget(Button.builder(Component.literal("Done"),b->onClose()).bounds(x,height-30,210,20).build());
    }
    @Override public void render(GuiGraphics g,int mx,int my,float t){
        int x=width/2,y=height/2;
        g.drawCenteredString(font,title,x,y-80,0xfffee7ac);
        g.drawCenteredString(font,"Slower PC? Cycle Consoles to LOW or OFF.",x,y+12,0xffe8eeee);
        g.drawCenteredString(font,"Turn off mob auras to reduce particles.",x,y+25,0xffe8eeee);
        g.drawCenteredString(font,"Hover a setting for its impact.",x,y+38,0xffbacacb);
        if(!ConsoleClient.status().isEmpty())
            g.drawCenteredString(font,font.plainSubstrByWidth(ConsoleClient.status(),width-20),x,y+54,0xffffbd8c);
        super.render(g,mx,my,t);
    }
    @Override public void onClose(){minecraft.setScreen(parent);}
}
