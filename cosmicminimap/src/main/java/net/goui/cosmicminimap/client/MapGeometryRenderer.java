package net.goui.cosmicminimap.client;

import java.util.List;
import java.util.UUID;
import net.goui.cosmicminimap.MapContext;
import net.goui.cosmicminimap.client.layout.HudLayoutClient;
import net.goui.cosmicminimap.discovery.MapGeometryPacket;
import net.goui.cosmicminimap.discovery.SurveyMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.StairBlock;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;

@EventBusSubscriber(modid="cosmicminimap", value=Dist.CLIENT)
public final class MapGeometryRenderer {
    private static MapScene scene = new MapScene();
    private static final MapScene SAMPLE = sample();
    private static final List<PartyMarkers.Marker> SAMPLE_MARKERS = List.of(
            new PartyMarkers.Marker(new UUID(0,1),false,10,0,6),
            new PartyMarkers.Marker(new UUID(0,2),true,17,2,4));
    private static MapContext expected;
    private static long run;
    private static String dimension = "";
    private static int floor = Integer.MIN_VALUE;
    private MapGeometryRenderer() {}

    @SubscribeEvent public static void handlers(RegisterClientPayloadHandlersEvent event) {
        event.register(MapGeometryPacket.TYPE, (packet, context) -> receive(packet));
    }

    private static void receive(MapGeometryPacket packet) {
        if (expected == null || expected.runId() != packet.runId() || !expected.dimensionId().equals(packet.dimension())) return;
        if (packet.reset()) {
            scene = new MapScene();
            run = packet.runId();
            dimension = packet.dimension();
            floor = Integer.MIN_VALUE;
        }
        if (packet.runId() != run || !packet.dimension().equals(dimension)) return;
        for (int i = 0; i < packet.cells().length; i++) {
            long pos = packet.cells()[i];
            scene.put(BlockPos.getX(pos),BlockPos.getY(pos),BlockPos.getZ(pos),packet.flags()[i]);
        }
    }

    @SubscribeEvent public static void contextChanged(MapClientContextEvent event) {
        clear();
        expected = event.current().orElse(null);
        PartyMarkers.reset(expected);
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { expected = null; clear(); PartyMarkers.reset(null); }
    @SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        var current = MapClientSession.current();
        if (current.isEmpty()) return;
        if (mc.level == null || mc.player == null || current.get().runId() != run
                || !mc.level.dimension().location().toString().equals(dimension)) return;
        var p = mc.player;
        var support = BlockPos.containing(p.getX(), p.getY()-.05, p.getZ());
        boolean stair = mc.level.getBlockState(support).getBlock() instanceof StairBlock;
        int footY = (int)Math.ceil(p.getY()-.02);
        floor = SurveyMath.landing(floor, footY, stair, p.onGround());
    }

    private static void clear() { scene = new MapScene(); run = 0; dimension = ""; floor=Integer.MIN_VALUE; }

    @SubscribeEvent public static void render(MapRenderEvent event) {
        var mc = Minecraft.getInstance();
        var context = MapClientSession.current().orElse(null);
        if (context == null || mc.player == null || context.runId() != run || !dimension.equals(context.dimensionId())) return;
        var p=mc.player;
        draw(event.graphics(), event.x(), event.y(), event.width(), event.height(), event.round(), event.fullscreen(),
                scene, p.getX(),p.getY(),p.getZ(),p.getYRot(),floor,context,p.getUUID(),
                HudLayoutClient.playerDots(),HudLayoutClient.mercenaryDots());
    }

    public static void renderSample(GuiGraphics g,int x,int y,int width,int height,boolean round) {
        renderSample(g,x,y,width,height,round,HudLayoutClient.playerDots(),HudLayoutClient.mercenaryDots());
    }

    public static void renderSample(GuiGraphics g,int x,int y,int width,int height,boolean round,
                                    boolean players,boolean mercenaries) {
        draw(g,x,y,width,height,round,true,SAMPLE,3,0,3,220,0,null,null,players,mercenaries);
    }

    private static void draw(GuiGraphics g,int x,int y,int w,int h,boolean round,boolean full,
                             MapScene map,double px,double py,double pz,double yaw,int active,MapContext context,
                             UUID self,boolean players,boolean mercenaries) {
        if (w < 4 || h < 4) return;
        double cx=px, cv=MapProjection.vertical(pz,py);
        double scale=Math.max(.125,Math.min(w,h)/34.0);
        if (full && Double.isFinite(map.minX)) {
            double x0=Math.min(px,map.minX), x1=Math.max(px,map.maxX);
            double v0=Math.min(cv,map.minV), v1=Math.max(cv,map.maxV);
            double margin=round?0.67:0.91;
            scale=Math.min(12, Math.min(w*margin/Math.max(1,x1-x0),h*margin/Math.max(1,v1-v0)));
            cx=(x0+x1)*.5; cv=(v0+v1)*.5;
        }
        var projection=new MapProjection(x,y,w,h,round,cx,cv,scale);
        var painter=new Painter(g,projection);
        g.enableScissor(x,y,x+w,y+h);
        try {
            map.visit(projection,active,false,line -> painter.line(line,0xFF91979E));
            map.visit(projection,active,true,line -> painter.line(line,0xFFFFFFFF));
            if (context != null) NeoForge.EVENT_BUS.post(new DrawMapNotesEvent(g,projection,context,full));
            if (players || mercenaries) {
                var members = context == null ? SAMPLE_MARKERS : PartyMarkers.current(context,System.nanoTime());
                for (var member : members) {
                    if (member.visible(self,players,mercenaries)) PartyMarkers.draw(member,projection,painter);
                }
            }
            painter.player(projection.px(px),projection.py(pz,py),yaw);
        } finally { g.disableScissor(); }
    }

    private static final class Painter implements PartyMarkers.Pixels {
        private final GuiGraphics graphics;
        private final MapProjection p;
        Painter(GuiGraphics g,MapProjection p) { graphics=g; this.p=p; }

        void line(MapScene.Line s,int color) {
            int x0=p.px(s.x1()), y0=p.py(s.z1(),s.y1()), x1=p.px(s.x2()), y1=p.py(s.z2(),s.y2());
            if (y0==y1) { row(x0,x1,y0,color); return; }
            if (x0==x1) {
                if (x0<p.x || x0>=p.x+p.width) return;
                int a=Math.max(p.y,Math.min(y0,y1)), b=Math.min(p.y+p.height-1,Math.max(y0,y1));
                if (p.round) {
                    int radius=p.verticalRadius(x0), center=p.y+p.height/2;
                    a=Math.max(a,center-radius); b=Math.min(b,center+radius-1);
                }
                if (a<=b) graphics.fill(x0,a,x0+1,b+1,color);
                return;
            }
            // Only short, sloped stair rails/treads use this path; wall segments are rectangular draws.
            int count=Math.max(Math.abs(x1-x0),Math.abs(y1-y0));
            for (int i=0;i<=count;i++) {
                int sx=x0+Math.round((x1-x0)*(i/(float)count)), sy=y0+Math.round((y1-y0)*(i/(float)count));
                if (p.contains(sx,sy)) graphics.fill(sx,sy,sx+1,sy+1,color);
            }
        }

        @Override public void row(int x0,int x1,int sy,int color) {
            if (sy<p.y || sy>=p.y+p.height) return;
            int a=Math.max(p.x,Math.min(x0,x1)), b=Math.min(p.x+p.width-1,Math.max(x0,x1));
            if (p.round) {
                int radius=p.horizontalRadius(sy), center=p.x+p.width/2;
                a=Math.max(a,center-radius); b=Math.min(b,center+radius-1);
            }
            if (a<=b) graphics.fill(a,sy,b+1,sy+1,color);
        }

        void player(int cx,int cy,double yaw) {
            double angle=Math.toRadians(yaw);
            double dx=-Math.sin(angle), dy=Math.cos(angle)*.86, len=Math.hypot(dx,dy);
            dx/=len; dy/=len;
            for (int sy=-7;sy<=7;sy++) {
                int min=8,max=-8;
                for (int sx=-7;sx<=7;sx++) {
                    double along=sx*dx+sy*dy, across=sx*dy-sy*dx;
                    if (along>=-3 && along<=7 && Math.abs(across)<=(7-along)*.36) {
                        min=Math.min(min,sx); max=Math.max(max,sx);
                    }
                }
                if (min<=max) row(cx+min,cx+max,cy+sy,0xFFFFDD22);
            }
        }
    }

    private static MapScene sample() {
        var s=new MapScene();
        for(int z=0;z<10;z++) for(int x=0;x<15;x++) {
            int flags=(x==0?8:0)|(x==14 && (z<3||z>5)?2:0)|(z==0?1:0)|(z==9?4:0);
            s.put(x,0,z,(byte)flags);
        }
        for(int x=15;x<22;x++) for(int z=3;z<=5;z++) {
            int y=Math.min(4,Math.max(0,x-15));
            s.put(x,y,z,(byte)((z==3?1:0)|(z==5?4:0)|(x<20 && x>15?32:0)|(x==21?2:0)));
        }
        return s;
    }
}
