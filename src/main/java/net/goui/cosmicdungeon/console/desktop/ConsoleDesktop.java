package net.goui.cosmicdungeon.console.desktop;

import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.*;
import javax.swing.Timer;
import net.goui.cosmicdungeon.console.Feed;

/**
 * Entry point of the single desktop child. Minecraft explicitly sets java.awt.headless=true.
 * JDK only, fixed binary input format over the parent's private pipes. No listener or commands.
 */
public final class ConsoleDesktop {
    // The input thread snapshots destinations when each line arrives. Only Swing touches windows.
    private volatile Map<ConsoleWindow,Feed.Mask> routes=Map.of();
    private record Item(long sequence,long time,Feed.Mask mask,String text,boolean reply,Map<ConsoleWindow,Feed.Mask> routes){}
    private static final DateTimeFormatter CLOCK=DateTimeFormatter.ofPattern("HH:mm:ss.SSS").withZone(ZoneId.systemDefault());
    private final DataOutputStream messages=new DataOutputStream(new BufferedOutputStream(System.out));
    private final List<ConsoleWindow> windows=new ArrayList<>();
    private final ArrayBlockingQueue<Item> events=new ArrayBlockingQueue<>(4096);
    private final AtomicBoolean stopped=new AtomicBoolean();
    private final Path path;
    private final Timer save=new Timer(300,e->save()),update=new Timer(50,e->drain());
    private Feed.Mask active;
    private final Timer heartbeat=new Timer(3000,e->{
        try{messages.writeByte(3);messages.flush();}catch(IOException lost){stop();}
    });
    private ConsoleDesktop(Path path){this.path=path;save.setRepeats(false);}
    private void save(){
        try{Layout.write(path,windows.stream().map(w->w.layout).toList());}
        catch(IOException | RuntimeException failed){answer(-1,false);}
    }
    private void answer(long id,boolean accepted){
        try{messages.writeByte(2);messages.writeLong(id);messages.writeBoolean(accepted);messages.flush();}
        catch(IOException closed){stop();}
    }
    private void changed(){
        if(stopped.get())return;
        var selected=Feed.Mask.EMPTY;
        var next=new LinkedHashMap<ConsoleWindow,Feed.Mask>();
        for(var w:windows){selected=selected.union(w.mask);next.put(w,w.mask);}
        routes=Map.copyOf(next);
        if(!selected.equals(active)){
            active=selected;
            try{messages.writeByte(1);messages.writeLong(active.low());messages.writeLong(active.high());messages.flush();}
            catch(IOException lost){stop();}
        }
        save.restart();
    }
    private void add(Layout layout,boolean restore){
        if(windows.size()>=Layout.MAX_WINDOWS){answer(-2,false);return;}
        windows.add(new ConsoleWindow(layout,this::changed,w->{
            windows.remove(w);w.dispose();changed();
            if(windows.isEmpty())stop();
        },restore));
    }
    private void create(){add(new Layout(windows.size()+1),false);changed();}
    private void setMode(boolean low){
        ConsoleWindow.history=low?500:2500;
        windows.forEach(ConsoleWindow::trim);
        update.setDelay(low?250:50);update.setInitialDelay(update.getDelay());
    }
    private void drain(){
        if(events.isEmpty())return;
        var lines=new LinkedHashMap<ConsoleWindow,StringBuilder>();
        var sent=new ArrayList<Long>();
        for(int i=0;i<2048;i++){
            Item item=events.poll();if(item==null)break;
            boolean accepted=false;
            String stamp=CLOCK.format(Instant.ofEpochMilli(item.time));
            for(var w:windows)if(item.mask.matches(item.routes.getOrDefault(w,Feed.Mask.EMPTY))){
                accepted=true;
                lines.computeIfAbsent(w,k->new StringBuilder()).append('[').append(stamp).append("] ").append(item.text).append('\n');
            }
            if(item.reply){
                if(accepted)sent.add(item.sequence);else answer(item.sequence,false);
            }
        }
        try{
            lines.forEach((w,text)->w.append(text.toString()));
            for(long id:sent)answer(id,true);
        }catch(RuntimeException failure){stop(2);}
    }
    private void stop(){stop(0);}
    private void stop(int code){
        if(!stopped.compareAndSet(false,true))return;
        SwingUtilities.invokeLater(()->{
            heartbeat.stop();update.stop();save.stop();save();
            for(var window:windows)window.dispose();
            System.exit(code);
        });
    }
    private void run(boolean low,boolean create) throws Exception {
        List<Layout> layouts=Layout.read(path);
        SwingUtilities.invokeAndWait(()->{
            setMode(low);
            for(Layout layout:layouts)add(layout,true);
            if(create)create();
            if(windows.isEmpty()){stop();return;}
            changed();update.start();heartbeat.start();
        });
        DataInputStream input=new DataInputStream(new BufferedInputStream(System.in));
        try{
            while(!stopped.get()){
                switch(input.read()){
                    case 1 -> events.put(new Item(input.readLong(),input.readLong(),new Feed.Mask(input.readLong(),input.readLong()),input.readUTF(),input.readBoolean(),routes));
                    case 2 -> SwingUtilities.invokeLater(this::create);
                    case 3 -> SwingUtilities.invokeAndWait(()->{events.clear();windows.forEach(ConsoleWindow::clear);});
                    case 4 -> {boolean lowMode=input.readBoolean();SwingUtilities.invokeLater(()->setMode(lowMode));}
                    default -> {return;}
                }
            }
        }finally{stop();}
    }
    public static void main(String[] args) throws Exception {
        var desktop=new ConsoleDesktop(Path.of(args[0]));
        ProcessHandle.current().parent().ifPresent(p->p.onExit().thenRun(desktop::stop));
        UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        try{desktop.run(Boolean.parseBoolean(args[1]),Boolean.parseBoolean(args[2]));}
        catch(Exception failure){failure.printStackTrace(System.err);System.exit(2);}
    }
}
