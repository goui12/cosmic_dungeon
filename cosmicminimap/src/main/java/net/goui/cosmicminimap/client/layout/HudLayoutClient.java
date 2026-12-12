package net.goui.cosmicminimap.client.layout;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Path;
import java.util.UUID;
import net.goui.cosmicdungeon.client.screen.D1PartyHud;
import net.goui.cosmicdungeon.client.screen.HudPanelPlacement;
import net.goui.cosmicdungeon.client.screen.settings.MinimapSettingsEntry;
import net.goui.cosmicdungeon.client.screen.skills.SharedInventoryLayout.Rect;
import net.goui.cosmicdungeon.client.screen.skills.SkillsPanelClient;
import net.goui.cosmicdungeon.playerclass.api.ClassData;
import net.goui.cosmicminimap.client.MapViewport;
import net.goui.cosmicminimap.client.MapClientSession;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.loading.FMLPaths;

@EventBusSubscriber(modid = "cosmicminimap", value = Dist.CLIENT)
public final class HudLayoutClient implements HudPanelPlacement.Layout, MapClientSession.CornerPreferenceStore {
    static final HudLayoutClient INSTANCE = new HudLayoutClient();
    private UUID user;
    private Path path;
    private SavedMapLayout saved;
    private boolean writable;
    private Boolean cornerVisible;
    private boolean players, mercenaries;
    private int lastWidth, lastHeight;
    private String lastClass;
    private Rect lastGroup, lastSkills, lastPalette;
    private MapLayout.Panels cached;
    private HudLayoutClient() {}

    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MinimapSettingsEntry.register(MapLayoutScreen::new);
            HudPanelPlacement.install(INSTANCE);
            MapViewport.install(INSTANCE::viewport);
            MapClientSession.installCornerPreferences(INSTANCE);
        });
    }

    private void load() {
        var id = Minecraft.getInstance().getUser().getProfileId();
        if (id.equals(user)) return;
        user = id;
        path = FMLPaths.CONFIGDIR.get().resolve("cosmicminimap/layout").resolve(id + ".properties");
        saved = null; cached = null; writable = true; cornerVisible=null; players=true; mercenaries=true;
        try {
            var stored = SavedMapLayout.Preferences.read(path);
            saved = stored.layout(); cornerVisible=stored.visible();
            players = stored.players(); mercenaries = stored.mercenaries();
        }
        catch (IOException ex) {writable = false; LogUtils.getLogger().warn("Could not read minimap layout",ex);}
    }

    public static boolean playerDots() { INSTANCE.load(); return INSTANCE.players; }
    public static boolean mercenaryDots() { INSTANCE.load(); return INSTANCE.mercenaries; }

    boolean round() {load(); return saved != null && saved.round();}
    boolean writable() {load(); return writable;}

    @Override public boolean visible(boolean previous) {
        load(); return cornerVisible == null ? previous : cornerVisible;
    }

    @Override public void setVisible(boolean enabled) {
        load();
        try { write(saved,enabled,players,mercenaries); }
        catch (IOException ex) { LogUtils.getLogger().warn("Could not save minimap visibility",ex); }
    }

    private void write(SavedMapLayout layout,boolean enabled,boolean playerDots,boolean mercenaryDots) throws IOException {
        if (!writable) throw new IOException("Cannot overwrite an unreadable layout");
        var next = new SavedMapLayout.Preferences(layout,enabled,playerDots,mercenaryDots);
        if (next.equals(new SavedMapLayout.Preferences(saved,cornerVisible,players,mercenaries))) return;
        next.save(path);
        saved=layout; cornerVisible=enabled; players=playerDots; mercenaries=mercenaryDots; cached=null;
    }

    void save(MapLayout.Panels panels,int w,int h,boolean round,boolean enabled,
              boolean playerDots,boolean mercenaryDots) throws IOException {
        load();
        write(SavedMapLayout.capture(panels,w,h,round),enabled,playerDots,mercenaryDots);
    }

    private MapViewport preferred(int w,int h) {
        if (saved != null) return saved.map(w,h);
        int size = Math.min(Math.min(w,h), Math.max(24, Math.min(128, Math.min(w,h)/3)));
        return new MapViewport(Math.max(0,w-size-8),Math.min(8,h-size),size,size,false);
    }

    private MapLayout.Panels resolve(int w,int h,Rect group,Rect skills,Rect palette) {
        var target = preferred(w,h);
        var map = new Rect(target.x(),target.y(),target.width(),target.height());
        var groupTarget = saved == null ? group : saved.group(group,w,h);
        for (;;) {
            var found = MapLayout.fit(map,groupTarget,skills,palette,w,h);
            if (found != null) return found;
            // When another GUI scale or a larger party fills the screen, reduce only the map.
            int mw = Math.max(Math.min(24,w),map.width()-8), mh = Math.max(Math.min(24,h),map.height()-8);
            if (mw == map.width() && mh == map.height()) return null;
            map = new Rect(Math.clamp(target.x(),0,w-mw),Math.clamp(target.y(),0,h-mh),mw,mh);
        }
    }

    MapLayout.Panels editor(int w,int h,Rect group,SkillsPanelClient.LayoutPreview skills) {
        load();
        return resolve(w,h,group,skills.bounds(),skills.palette());
    }

    private MapLayout.Panels runtime(int w,int h,Rect group,Rect skills,Rect palette) {
        load();
        if (saved == null) return null;
        var player = Minecraft.getInstance().player;
        String id = player == null ? "" : ClassData.getClassId(player);
        if (cached != null && lastWidth == w && lastHeight == h && id.equals(lastClass) && group.equals(lastGroup)
                && (skills == null || skills.equals(lastSkills) && palette.equals(lastPalette))) return cached;
        if (skills == null) {
            var preview = SkillsPanelClient.preview(w,h);
            skills=preview.bounds(); palette=preview.palette();
        }
        lastWidth=w; lastHeight=h; lastClass=id; lastGroup=group; lastSkills=skills; lastPalette=palette;
        cached=resolve(w,h,group,skills,palette);
        return cached;
    }

    private MapViewport viewport(int w,int h) {
        var panels=runtime(w,h,D1PartyHud.naturalWorldBounds(w,h),null,null);
        if (panels==null) return preferred(w,h);
        var r=panels.map();
        return new MapViewport(r.x(),r.y(),r.width(),r.height(),saved.round());
    }

    @Override public Rect group(int w,int h,Rect base) {
        var panels=runtime(w,h,base,null,null);
        return panels==null ? base : panels.group();
    }

    @Override public Rect skills(int w,int h,Rect base,Rect palette) {
        var panels=runtime(w,h,D1PartyHud.naturalWorldBounds(w,h),base,palette);
        return panels==null ? base : panels.skills();
    }
}
