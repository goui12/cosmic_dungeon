package net.goui.cosmicminimap.client.layout;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import net.goui.cosmicdungeon.client.screen.skills.SharedInventoryLayout.Rect;
import net.goui.cosmicminimap.client.MapViewport;

/** Proportional size and free-space anchors preserve all four screen edges across GUI scales. */
record SavedMapLayout(double x, double y, double width, double height, double groupX, double groupY, boolean round) {
    SavedMapLayout {
        for (double n : new double[]{x,y,width,height,groupX,groupY}) {
            if (!Double.isFinite(n) || n < 0 || n > 1) throw new IllegalArgumentException("Invalid layout coordinate");
        }
        if (width == 0 || height == 0) throw new IllegalArgumentException("Empty minimap");
    }

    static SavedMapLayout capture(MapLayout.Panels panels, int w, int h, boolean round) {
        Rect m = panels.map(), g = panels.group();
        return new SavedMapLayout(ratio(m.x(),w-m.width()),ratio(m.y(),h-m.height()),
                ratio(m.width(),w),ratio(m.height(),h),ratio(g.x(),w-g.width()),ratio(g.y(),h-g.height()),round);
    }

    private static double ratio(int a, int b) {return b <= 0 ? 0 : Math.clamp((double)a/b,0,1);}
    private static int scale(double fraction, int extent) {return (int)Math.round(fraction * Math.max(0, extent));}

    MapViewport map(int w, int h) {
        int mw = Math.clamp(scale(width,w),Math.min(24,w),w), mh = Math.clamp(scale(height,h),Math.min(24,h),h);
        return new MapViewport(scale(x,w-mw),scale(y,h-mh),mw,mh,round);
    }

    Rect group(Rect base,int w,int h) {
        return MapLayout.at(base, scale(groupX,w-base.width()), scale(groupY,h-base.height()));
    }

    record Preferences(SavedMapLayout layout, Boolean visible) {
        static Preferences read(Path path) throws IOException {
            if (!Files.exists(path)) return new Preferences(null,null);
            var props = new Properties();
            if (Files.size(path) > 4096) throw new IOException("Oversized minimap layout");
            try (var reader = Files.newBufferedReader(path)) {props.load(reader);}
            if (!"1".equals(props.getProperty("version"))) throw new IOException("Unknown layout version");
            try {
                Boolean visible = props.containsKey("visible") ? flag(props,"visible") : null;
                var layout = props.containsKey("width") ? new SavedMapLayout(value(props,"x"),value(props,"y"),
                        value(props,"width"),value(props,"height"),value(props,"groupX"),value(props,"groupY"),
                        flag(props,"round")) : null;
                return new Preferences(layout,visible);
            } catch (RuntimeException ex) {throw new IOException("Invalid saved minimap layout",ex);}
        }

        private static boolean flag(Properties props,String key) {
            String value=props.getProperty(key);
            if (!"true".equals(value) && !"false".equals(value)) throw new IllegalArgumentException("Invalid "+key);
            return Boolean.parseBoolean(value);
        }
        private static double value(Properties p,String key) {return Double.parseDouble(p.getProperty(key));}

        void save(Path path) throws IOException {
            Files.createDirectories(path.getParent());
            var temp = Files.createTempFile(path.getParent(),"layout-",".tmp");
            try {
                String content = "version=1\n" + (visible == null ? "" : "visible="+visible+"\n");
                if (layout!=null) content += "x="+layout.x+"\ny="+layout.y+"\nwidth="+layout.width+"\nheight="+layout.height
                        +"\ngroupX="+layout.groupX+"\ngroupY="+layout.groupY+"\nround="+layout.round+"\n";
                Files.writeString(temp,content);
                try {Files.move(temp,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
                catch (AtomicMoveNotSupportedException ex) {Files.move(temp,path,StandardCopyOption.REPLACE_EXISTING);}
            } finally {Files.deleteIfExists(temp);}
        }
    }
}
