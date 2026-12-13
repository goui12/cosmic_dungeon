package net.goui.cosmicdungeon.console.client;

import java.io.*;
import java.nio.file.*;
import java.util.concurrent.*;
import net.goui.cosmicdungeon.console.Feed;
import net.goui.cosmicdungeon.console.ConsoleWire.Line;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.ModList;

/** Never wait for the desktop on the render thread. One helper shared by all local windows. */
final class DesktopLink {
    private final ArrayBlockingQueue<Command> writes=new ArrayBlockingQueue<>(4096);
    private volatile Process process;
    private volatile boolean closed;
    private final Path layout;
    private final boolean low,create;
    private record Command(int kind,Line line,boolean low){}
    DesktopLink(Path layout,boolean low,boolean create){
        this.layout=layout;this.low=low;this.create=create;
        Thread.ofPlatform().daemon().name("Cosmic Console manager").start(this::run);
    }
    boolean send(Line line){return !closed&&writes.offer(new Command(1,line,false));}
    boolean add(){return !closed&&writes.offer(new Command(2,null,false));}
    void clear(){if(!writes.offer(new Command(3,null,false)))close();}
    void mode(boolean low){writes.offer(new Command(4,null,low));}
    void close(){
        closed=true;
        writes.clear();writes.offer(new Command(0,null,false));
        Process child=process;
        if(child!=null)child.onExit().orTimeout(3,TimeUnit.SECONDS).exceptionally(timeout->{child.destroy();return child;});
    }
    private void write(Process child){
        try(var out=new DataOutputStream(new BufferedOutputStream(child.getOutputStream()))){
            for(;;){
                Command cmd=writes.take();
                out.writeByte(cmd.kind);
                if(cmd.kind==0)return;
                if(cmd.kind==1){
                    Line line=cmd.line;
                    out.writeLong(line.sequence());out.writeLong(line.millis());
                    out.writeLong(line.mask().low());out.writeLong(line.mask().high());
                    out.writeUTF(line.text().replace('\r',' ').replace('\n',' '));out.writeBoolean(line.original().isPresent());
                }else if(cmd.kind==4)out.writeBoolean(cmd.low);
                if(writes.isEmpty())out.flush();
            }
        }catch(IOException ended){ /* Closing the last window closes the pipe. */ }
        catch(InterruptedException interrupted){Thread.currentThread().interrupt();}
    }
    private void run(){
        var mc=Minecraft.getInstance();boolean failed=false;
        Thread writer=null;
        try{
            Path runtime=Path.of(System.getProperty("java.home"),"bin");
            Path java=Files.exists(runtime.resolve("javaw.exe"))?runtime.resolve("javaw.exe"):runtime.resolve("java");
            Path jar=ModList.get().getModFileById("cosmicdungeon").getFile().getFilePath().toAbsolutePath();
            if(!Files.isRegularFile(jar)&&!Files.isDirectory(jar))throw new IOException("Missing console code source");
            if(closed)return;
            Process child=new ProcessBuilder(java.toString(),"-Djava.awt.headless=false","-Xms8m","-Xmx128m","-cp",jar.toString(),
                    "net.goui.cosmicdungeon.console.desktop.ConsoleDesktop",layout.toAbsolutePath().toString(),
                    Boolean.toString(low),Boolean.toString(create)).redirectError(ProcessBuilder.Redirect.INHERIT).start();
            process=child;
            writer=Thread.ofPlatform().daemon().name("Cosmic Console output").start(()->write(child));
            try(var in=new DataInputStream(new BufferedInputStream(child.getInputStream()))){
                loop:for(;;)switch(in.read()){
                    case 1 -> {
                        var mask=new Feed.Mask(in.readLong(),in.readLong());
                        mc.execute(()->ConsoleClient.update(this,mask));
                    }
                    case 2 -> {
                        long id=in.readLong();boolean accepted=in.readBoolean();
                        mc.execute(()->ConsoleClient.ack(this,id,accepted));
                    }
                    case -1 -> {break loop;}
                    default -> throw new IOException("Unexpected console event");
                }
            }
            if(!child.waitFor(3,TimeUnit.SECONDS)){child.destroy();failed=true;}
            else failed=child.exitValue()!=0;
        }catch(Exception ex){
            failed=true;
            if(process!=null)process.destroy();
            com.mojang.logging.LogUtils.getLogger().warn("Cosmic Console unavailable",ex);
        }finally{
            if(writer!=null)writer.interrupt();
            boolean error=failed&&!closed;
            closed=true;mc.execute(()->ConsoleClient.ended(this,error));
        }
    }
}
