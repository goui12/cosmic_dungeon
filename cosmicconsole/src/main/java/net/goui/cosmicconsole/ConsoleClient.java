package net.goui.cosmicconsole;

import net.goui.cosmicdungeon.console.client.ConsoleApiV1;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import net.goui.cosmicdungeon.console.*;
import net.goui.cosmicdungeon.console.ConsoleWire.*;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.GameShuttingDownEvent;

@Mod(value="cosmicconsole",dist=Dist.CLIENT)
@EventBusSubscriber(modid="cosmicconsole",value=Dist.CLIENT)
public final class ConsoleClient implements ConsoleApiV1 {
    public ConsoleClient(){ConsoleApiV1.register(this);}
    enum Quality { HIGH, LOW, OFF }
    private static DesktopLink link;
    private static boolean started;
    private static Quality quality=Quality.HIGH;
    private static Path layout,options;
    private static String status="";
    @Override public void settings(net.minecraft.client.gui.screens.Screen parent){init();Minecraft.getInstance().setScreen(new PerformanceScreen(parent));}
    public static boolean showMobParticles(){return ConsoleApiV1.mobAuras();}
    static Quality quality(){return quality;}
    static String status(){return status;}
    @Override public boolean offer(Line line){return link!=null && link.send(line);}
    @Override public void clear(){if(link!=null)link.clear();}
    @Override public void stop(){if(link!=null){link.close();link=null;}}

    @Override public void open(){
        init();
        if(quality==Quality.OFF){
            warn("Consoles are off. Select HIGH or LOW.");
            settings(Minecraft.getInstance().screen);
            return;
        }
        if(link!=null&&link.add())return;
        start(true);
    }
    static void appearance(){
        init();
        if(quality==Quality.OFF){warn("Select HIGH or LOW to edit global appearance.");return;}
        if(link==null)start(false,true);
        else if(!link.settings())warn("Console is busy. Try again.");
    }
    static void reveal(){
        init();
        Path file=layout.toAbsolutePath();
        Thread.ofPlatform().daemon().name("Cosmic Console folder").start(()->{
            try {
                Files.createDirectories(file.getParent());
                // A fresh profile may not have opened a console yet. Never replace an existing profile.
                try { Files.createFile(file); }
                catch(FileAlreadyExistsException exists){if(!Files.isRegularFile(file))throw exists;}
                String os=System.getProperty("os.name","").toLowerCase(Locale.ROOT);
                if(os.startsWith("windows"))new ProcessBuilder("explorer.exe","/select,",file.toString()).start();
                else if(os.contains("mac"))new ProcessBuilder("open","-R",file.toString()).start();
                else new ProcessBuilder("xdg-open",file.getParent().toString()).start();
            } catch(IOException|SecurityException error){
                Minecraft.getInstance().execute(()->warn("Cannot open config/cosmicdungeon/console/"));
            }
        });
    }
    private static void start(boolean create){start(create,false);}
    private static void start(boolean create,boolean showSettings){
        if(quality==Quality.OFF||link!=null)return;
        status="Opening Cosmic Console…";link=new DesktopLink(layout,quality==Quality.LOW,create,showSettings);
    }
    private static void resume(){
        if(quality==Quality.OFF||!Files.isRegularFile(layout))return;
        try(var in=Files.newInputStream(layout)){
            if(Files.size(layout)>1_048_576)throw new IOException("Layout is too large");
            var props=new Properties();props.load(in);
            if(!props.getProperty("open","").isBlank())start(false);
        }catch(IOException|IllegalArgumentException ex){warn("Console layout could not be restored.");}
    }
    private static void init(){
        if(started)return;
        started=true;
        var id=Minecraft.getInstance().getUser().getProfileId();
        var dir=FMLPaths.CONFIGDIR.get().resolve("cosmicdungeon/console");
        layout=dir.resolve(id+".windows");options=dir.resolve(id+".properties");
        if(Files.isRegularFile(options))try(var in=Files.newInputStream(options)){
            Properties props=new Properties();props.load(in);
            quality=Quality.valueOf(props.getProperty("quality","HIGH"));

        }catch(IOException|IllegalArgumentException failed){quality=Quality.OFF;warn("Console preferences could not be read.");}
        resume();
    }
    static void configure(Quality next,boolean aura){
        Quality old=quality;quality=next;ConsoleApiV1.mobAuras(aura);
        boolean saved=false;status="";
        try{
            Files.createDirectories(options.getParent());
            var p=new Properties();
            if(Files.isRegularFile(options))try(var in=Files.newInputStream(options)){p.load(in);}
            p.setProperty("quality",next.name());p.setProperty("particles",Boolean.toString(aura));
            var tmp=Files.createTempFile(options.getParent(),"performance",".tmp");
            try{
                try(var out=Files.newOutputStream(tmp)){p.store(out,"Cosmic Dungeon performance");}
                try{Files.move(tmp,options,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
                catch(AtomicMoveNotSupportedException ex){Files.move(tmp,options,StandardCopyOption.REPLACE_EXISTING);}
            }finally{Files.deleteIfExists(tmp);}
            saved=true;
        }catch(IOException|IllegalArgumentException failure){ /* Apply to this session and report the save failure below. */ }
        if(next==Quality.OFF){
            if(link!=null){var child=link;ended(child,false);child.close();}
        }else if(link!=null)link.mode(next==Quality.LOW);
        else if(old==Quality.OFF)resume();
        if(!saved)warn("Performance preferences could not be saved.");
    }
    static void update(DesktopLink source,Feed.Mask selection){
        if(source!=link)return;
        status="";
        ConsoleApiV1.select(selection);
    }
    static void ended(DesktopLink source,boolean failed){
        if(source!=link)return;
        link=null;status="";
        ConsoleApiV1.closed();
        if(failed)warn("Console could not start or stopped. Standard notices restored.");
    }
    static void ack(DesktopLink source,long id,boolean accepted){
        if(link!=source)return;
        if(id==-1){warn("Could not save console settings. Check the profile folder.");return;}
        if(id==-2){warn("Close a console before opening another.");return;}
        if(id==-3){warn("Restore or forget a closed console before creating more.");return;}
        ConsoleApiV1.acknowledge(id,accepted);
    }
    private static void warn(String message){
        if(status.equals(message))return;
        status=message;var player=Minecraft.getInstance().player;
        if(player!=null)player.displayClientMessage(Component.literal(message),false);
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){if(!started)init();}
    @SubscribeEvent public static void exit(GameShuttingDownEvent event){if(link!=null)link.close();}
}
