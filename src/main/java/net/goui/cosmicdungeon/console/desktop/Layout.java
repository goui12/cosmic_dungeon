package net.goui.cosmicdungeon.console.desktop;

import net.goui.cosmicdungeon.console.Feed;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** Per-account preferences. Never store event text. */
final class Layout {
    static final int MAX_WINDOWS=32;
    final UUID id;
    final EnumSet<Feed> filters;
    String name;
    int x,y,width=560,height=340;
    String monitor="";
    Layout(int number) {
        id=UUID.randomUUID();
        name="Console "+number;
        x=y=64+24*(number%8);
        filters=EnumSet.of(Feed.HIT,Feed.HURT,Feed.INCOMING,Feed.OUTGOING,Feed.KILL);
    }
    private Layout(UUID id,Properties p){
        this.id=id;
        name=p.getProperty(id+".name","Console").strip();
        monitor=p.getProperty(id+".monitor","");
        x=number(p,"x",64); y=number(p,"y",64);
        width=number(p,"w",560); height=number(p,"h",340);
        filters=EnumSet.noneOf(Feed.class);
        for(String key:p.getProperty(id+".feeds","").split(",")){
            try{filters.add(Feed.valueOf(key));}catch(IllegalArgumentException retired){}
        }
    }
    private int number(Properties p,String suffix,int fallback){
        try{return Integer.parseInt(p.getProperty(id+"."+suffix));}
        catch(NumberFormatException invalid){return fallback;}
    }
    static List<Layout> read(Path path) throws IOException {
        if(!Files.isRegularFile(path))return List.of();
        if(Files.size(path)>262144)throw new IOException("Console layout is too large");
        Properties p=new Properties();
        try(var in=Files.newInputStream(path)){p.load(in);}
        Map<UUID,Layout> layouts=new LinkedHashMap<>();
        for(String key:p.getProperty("open","").split(",")){
            if(layouts.size()>=MAX_WINDOWS)break;
            try{UUID id=UUID.fromString(key); layouts.putIfAbsent(id,new Layout(id,p));}
            catch(IllegalArgumentException invalid){}
        }
        return List.copyOf(layouts.values());
    }
    static void write(Path path,List<Layout> layouts) throws IOException {
        Files.createDirectories(path.getParent());
        Properties p=new Properties();
        p.setProperty("open",String.join(",",layouts.stream().map(l->l.id.toString()).toList()));
        for(Layout l:layouts){
            String key=l.id+".";
            p.setProperty(key+"name",l.name); p.setProperty(key+"monitor",l.monitor);
            p.setProperty(key+"x",""+l.x); p.setProperty(key+"y",""+l.y);
            p.setProperty(key+"w",""+l.width); p.setProperty(key+"h",""+l.height);
            p.setProperty(key+"feeds",String.join(",",l.filters.stream().map(Enum::name).toList()));
        }
        Path stage=Files.createTempFile(path.getParent(),"console", ".tmp");
        try{
            try(var out=Files.newOutputStream(stage)){p.store(out,"Cosmic Console 1");}
            try{Files.move(stage,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
            catch(AtomicMoveNotSupportedException e){Files.move(stage,path,StandardCopyOption.REPLACE_EXISTING);}
        }finally{Files.deleteIfExists(stage);}
    }
}
