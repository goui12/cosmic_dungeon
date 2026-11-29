package net.goui.cosmicminimap.client;

/** North is screen-up. Foreshortening and the elevation offset keep stacked stairs legible. */
final class MapProjection {
    final int x,y,width,height;
    final boolean round;
    final double anchorX, anchorV, scale;
    MapProjection(int x,int y,int width,int height,boolean round,double anchorX,double anchorV,double scale) {
        this.x=x; this.y=y; this.width=width; this.height=height; this.round=round;
        this.anchorX=anchorX; this.anchorV=anchorV; this.scale=scale;
    }
    static double vertical(double z, double h) { return .86*z - .45*h; }
    int px(double worldX) { return x + width/2 + (int)Math.round((worldX-anchorX)*scale); }
    int py(double worldZ,double h) { return y + height/2 + (int)Math.round((vertical(worldZ,h)-anchorV)*scale); }
    int minChunkX() { return (int)Math.floor(anchorX - width*.5/scale - 2) >> 4; }
    int maxChunkX() { return (int)Math.floor(anchorX + width*.5/scale + 2) >> 4; }
    int minChunkZ(int h) { return (int)Math.floor((anchorV-height*.5/scale+.45*h)/.86 - 2) >> 4; }
    int maxChunkZ(int h) { return (int)Math.floor((anchorV+height*.5/scale+.45*h)/.86 + 2) >> 4; }
    boolean contains(int sx, int sy) {
        if (sx<x || sy<y || sx>=x+width || sy>=y+height) return false;
        if (!round) return true;
        double dx = (sx+.5-x-width*.5)/(width*.5), dy=(sy+.5-y-height*.5)/(height*.5);
        return dx*dx+dy*dy <= 1;
    }
    int horizontalRadius(int sy) {
        double dy=(sy+.5-y-height*.5)/(height*.5);
        return (int)Math.floor(width*.5*Math.sqrt(Math.max(0,1-dy*dy)));
    }
    int verticalRadius(int sx) {
        double dx=(sx+.5-x-width*.5)/(width*.5);
        return (int)Math.floor(height*.5*Math.sqrt(Math.max(0,1-dx*dx)));
    }
}
