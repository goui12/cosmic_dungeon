package net.goui.cosmicdungeon.console.client;

import java.io.*;
import java.nio.file.*;
import java.util.concurrent.*;
import java.util.jar.*;
import net.goui.cosmicdungeon.console.Feed;
import net.goui.cosmicdungeon.console.ConsoleWire.Line;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.ModList;

/** Never wait for the desktop on the render thread. One helper shared by all local windows. */
final class DesktopLink {
    private final ArrayBlockingQueue<Command> writes=new ArrayBlockingQueue<>(4096);
    private volatile Process process;
    private volatile boolean closed;
    private volatile long heartbeat;
    private static final String MAIN="net.goui.cosmicdungeon.console.desktop.ConsoleDesktop";
    private static final String ENTRY=MAIN.replace('.', '/')+".class";
    // Packaged NeoForge uses the resolved mod file. Dev and nested mod paths can be virtual.
    private static boolean directlyRunnable(Path path){
        if(path.getFileSystem()!=FileSystems.getDefault())return false;
        if(Files.isDirectory(path))return Files.isRegularFile(path.resolve(ENTRY));
        try(var jar=new JarFile(path.toFile())){return jar.getEntry(ENTRY)!=null;}
        catch(IOException ignored){return false;}
    }
    private static void copyDesktop(Path target) throws IOException {
        try(var jar=new JarOutputStream(Files.newOutputStream(target))){
            for(String suffix:new String[]{
                    "Feed$Mask","Feed","desktop/ConsoleDesktop$1",
                    "desktop/ConsoleDesktop$Item","desktop/ConsoleDesktop","desktop/ConsoleSettings$1",
                    "desktop/ConsoleSettings","desktop/ConsoleText$Fonts","desktop/ConsoleText$Match",
                    "desktop/ConsoleText$Painter","desktop/ConsoleText$Rule","desktop/ConsoleText$Style",
                    "desktop/ConsoleText","desktop/ConsoleWindow$1","desktop/ConsoleWindow$2",
                    "desktop/ConsoleWindow$3","desktop/ConsoleWindow$4","desktop/ConsoleWindow",
                    "desktop/Layout$Profile","desktop/Layout","desktop/StyleFields$Swatch",
                    "desktop/StyleFields"}){
                String name="net/goui/cosmicdungeon/console/"+suffix+".class";
                try(var entry=DesktopLink.class.getResourceAsStream("/"+name)){
                    if(entry==null)throw new FileNotFoundException(name);
                    jar.putNextEntry(new JarEntry(name));entry.transferTo(jar);jar.closeEntry();
                }
            }
        }
    }
    private void monitor(Process child){
        try{
            while(!closed&&child.isAlive()){
                if(child.waitFor(5,TimeUnit.SECONDS)||closed)return;
                if(System.nanoTime()-heartbeat>TimeUnit.SECONDS.toNanos(20)){
                    child.destroyForcibly();
                    return;
                }
            }
        }catch(InterruptedException stop){Thread.currentThread().interrupt();}
    }
    private final Path layout;
    private final boolean low,create,showSettings;
    private record Command(int kind,Line line,boolean low){}
    DesktopLink(Path layout,boolean low,boolean create,boolean showSettings){
        this.showSettings=showSettings;
        this.layout=layout;this.low=low;this.create=create;
        Thread.ofPlatform().daemon().name("Cosmic Console manager").start(this::run);
    }
    boolean send(Line line){return !closed&&writes.offer(new Command(1,line,false));}
    boolean add(){return !closed&&writes.offer(new Command(2,null,false));}
    boolean settings(){return !closed&&writes.offer(new Command(5,null,false));}
    void clear(){
        writes.removeIf(cmd->cmd.kind==1);
        if(!writes.offer(new Command(3,null,false)))close();
    }
    void mode(boolean low){
        writes.removeIf(cmd->cmd.kind==4);
        if(!writes.offer(new Command(4,null,low)))close();
    }
    void close(){
        closed=true;
        writes.clear();writes.offer(new Command(0,null,false));
        Process child=process;
        if(child!=null)child.onExit().orTimeout(3,TimeUnit.SECONDS).exceptionally(timeout->{child.destroyForcibly();return child;});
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
        Thread writer=null;Path temporary=null;
        try{
            Path runtime=Path.of(System.getProperty("java.home"),"bin");
            Path java=Files.exists(runtime.resolve("javaw.exe"))?runtime.resolve("javaw.exe"):runtime.resolve("java");
            Path jar=ModList.get().getModFileById("cosmicdungeon").getFile().getFilePath().toAbsolutePath();
            if(!directlyRunnable(jar)){
                temporary=Files.createTempFile("cosmic-console-", ".jar");
                copyDesktop(temporary);jar=temporary;
            }
            if(closed)return;
            Process child=new ProcessBuilder(java.toString(),"-Djava.awt.headless=false","-Xms8m","-Xmx128m","-cp",jar.toString(),
                    MAIN,layout.toAbsolutePath().toString(),
                    Boolean.toString(low),Boolean.toString(create),Boolean.toString(showSettings)).redirectError(ProcessBuilder.Redirect.INHERIT).start();
            process=child;heartbeat=System.nanoTime();
            Thread.ofPlatform().daemon().name("Cosmic Console watchdog").start(()->monitor(child));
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
                    case 3 -> heartbeat=System.nanoTime();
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
            if(temporary!=null)try{Files.deleteIfExists(temporary);}catch(IOException locked){temporary.toFile().deleteOnExit();}
            boolean error=failed&&!closed;
            closed=true;mc.execute(()->ConsoleClient.ended(this,error));
        }
    }
}
