package net.goui.cosmicdungeon.console;

import java.util.*;
import net.goui.cosmicdungeon.auth.Authority;
import net.goui.cosmicdungeon.dungeon.DungeonLifecycleService;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import static net.goui.cosmicdungeon.console.ConsoleWire.*;

/** Server thread only. One bounded queue per connection, regardless of desktop window count. */
@EventBusSubscriber(modid="cosmicdungeon")
public final class ConsoleEvents {
    private ConsoleEvents(){}
    private static final Map<UUID,Session> sessions=new HashMap<>();
    private static final Feed.Mask ALL=Feed.Mask.of(Feed.values());
    private static long sequence;
    private static final class Session {
        Feed.Mask mask;
        Boolean allowed;
        final ArrayList<Line> queue=new ArrayList<>();
        int lost;
    }
    static void subscribe(ServerPlayer player,Feed.Mask request){
        var mask=new Feed.Mask(request.low()&ALL.low(),request.high()&ALL.high());
        if(mask.equals(Feed.Mask.EMPTY)){
            Session old=sessions.remove(player.getUUID());
            if(old!=null){CombatEvents.forget(player.getUUID());restore(player,old);}
        }else sessions.computeIfAbsent(player.getUUID(),k->new Session()).mask=mask;
    }
    static boolean enabled(){return !sessions.isEmpty();}
    public static boolean watching(ServerPlayer p){
        return p!=null&&sessions.containsKey(p.getUUID())&&!Authority.isDeveloper(p);
    }
    static boolean watching(ServerPlayer p,Feed tag){
        if(p==null)return false;
        var session=sessions.get(p.getUUID());
        return session!=null&&session.mask.matches(Feed.Mask.of(tag))&&!Authority.isDeveloper(p);
    }
    private static boolean offer(ServerPlayer player,Feed.Mask mask,String text,Component original,boolean overlay){
        var s=sessions.get(player.getUUID());
        if(s==null||!s.mask.matches(mask)||Authority.isDeveloper(player))return false;
        if(s.queue.size()>=2048){if(original==null)s.lost++;return false;}
        s.queue.add(new Line(mask,++sequence,System.currentTimeMillis(),
                text.substring(0,Math.min(text.length(),512)),Optional.ofNullable(original),overlay));
        return true;
    }
    public static void emit(ServerPlayer viewer,String text,Feed... tags){
        if(viewer!=null&&!sessions.isEmpty())offer(viewer,Feed.Mask.of(tags),text,null,false);
    }
    /** Only replace a gameplay notice. Dialogue, choices and warnings always stay actionable. */
    public static void notice(ServerPlayer viewer,Component original,boolean actionBar,Feed... tags){
        if(sessions.isEmpty()||!offer(viewer,Feed.Mask.of(tags),original.getString(),original,actionBar))
            vanilla(viewer,original,actionBar);
    }
    private static void vanilla(ServerPlayer p,Component text,boolean overlay){
        if(overlay)p.displayClientMessage(text,true);else p.sendSystemMessage(text);
    }
    private static void restore(ServerPlayer p,Session s){
        for(Line line:s.queue)line.original().ifPresent(c->vanilla(p,c,line.overlay()));
        s.queue.clear();s.lost=0;
    }
    public static void party(ServerPlayer owner,String text,Feed... tags){
        if(sessions.isEmpty()||owner.isSpectator()||Authority.isDeveloper(owner))return;
        var run=DungeonLifecycleService.findActiveRunForPlayer(owner).orElse(null);
        if(run==null||!run.containsDimension(owner.level().dimension()))return;
        for(UUID id:run.orderedPlayers()){
            if(id.equals(owner.getUUID())||!sessions.containsKey(id))continue;
            var viewer=owner.level().getServer().getPlayerList().getPlayer(id);
            if(viewer!=null&&viewer.level()==owner.level()&&!viewer.isSpectator())emit(viewer,text,tags);
        }
    }
    @SubscribeEvent public static void flush(ServerTickEvent.Post event){
        CombatEvents.endTick();
        if(sessions.isEmpty())return;
        var players=event.getServer().getPlayerList();
        for(var it=sessions.entrySet().iterator();it.hasNext();){
            var pair=it.next();var player=players.getPlayer(pair.getKey());var s=pair.getValue();
            if(player==null){it.remove();continue;}
            boolean allowed=!Authority.isDeveloper(player);
            if(s.allowed==null||s.allowed!=allowed){
                PacketDistributor.sendToPlayer(player,new Lines(allowed,List.of()));
                s.allowed=allowed;
                if(!allowed)CombatEvents.forget(player.getUUID());
            }
            if(!allowed){restore(player,s);continue;}
            if(s.lost>0)s.queue.add(new Line(s.mask,++sequence,System.currentTimeMillis(),
                    "Console overloaded. "+s.lost+" events missed.",Optional.empty(),false));
            for(int start=0;start<s.queue.size();start+=BATCH){
                int end=Math.min(start+BATCH,s.queue.size());
                PacketDistributor.sendToPlayer(player,new Lines(true,List.copyOf(s.queue.subList(start,end))));
            }
            s.queue.clear();s.lost=0;
        }
    }
    @SubscribeEvent public static void leave(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p){
            sessions.remove(p.getUUID());CombatEvents.forget(p.getUUID());
        }
    }
    @SubscribeEvent public static void stopped(ServerStoppedEvent e){sessions.clear();CombatEvents.endTick();}
}
