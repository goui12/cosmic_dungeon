package net.goui.cosmicdungeon.spawner.editor;

import net.goui.cosmicdungeon.block.entity.SpawnerTraits;
import net.goui.cosmicdungeon.block.entity.CosmicSpawnerBlockEntity;
import net.goui.cosmicdungeon.block.entity.SpawnerMobScale;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;

/** Field-specific edits on a detached server snapshot; no authored stacks or weighted potentials rebuilt. */
public final class SpawnerEditorConfig {
    private SpawnerEditorConfig() {}
    private static CompoundTag child(CompoundTag t,String k){return t.getCompound(k).orElseGet(CompoundTag::new);}
    public static SpawnerEditorDraft read(CosmicSpawnerBlockEntity be,CompoundTag data){
        var preset=be.getSpawnerPreset();var entity=child(child(data,"SpawnData"),"entity");
        var flags=child(child(data,"SpawnerPreset"),"entityFlags");
        var value = net.goui.cosmicdungeon.block.entity.CosmicSpawnerPreset.effectiveName(preset, entity);
        String name = value == null || value.getString().isBlank() ? "" : value.getString();
        boolean captain=preset!=null&&preset.isIllagerCaptainVariant();
        return new SpawnerEditorDraft(be.getSpawnerEntityId(),name,captain,be.isBossOneShot(),
                be.getSpawnerMobCap(),be.getSpawnerMinSpawnDelay(),be.getSpawnerMaxSpawnDelay(),
                flag(flags,entity,"Silent",false),flag(flags,entity,"NoAI",false),
                flag(flags,entity,"Invulnerable",false),flag(flags,entity,"PersistenceRequired",captain),
                flag(flags,entity,"CustomNameVisible",false),SpawnerMobScale.read(data), SpawnerTraits.read(data));
    }
    private static boolean flag(CompoundTag f,CompoundTag e,String k,boolean fallback){
        return f.getBoolean(k).orElseGet(()->e.getBooleanOr(k,fallback));
    }
    public static CompoundTag comparable(CompoundTag source){
        return comparable(source, null);
    }
    public static CompoundTag comparable(CompoundTag source,CosmicSpawnerBlockEntity owner){
        var result=source.copy();result.remove("Delay");result.remove("CosmicSpawnBlocked");
        // Ignore only a current value provably produced by selecting an unchanged authored potential.
        // Arbitrary SpawnData edits, all potentials/weights, presets, unknown fields and limits remain conflicts.
        if(owner!=null&&source.get("SpawnData") instanceof CompoundTag selected
                &&source.get("SpawnPotentials") instanceof net.minecraft.nbt.ListTag choices){
            for(var value:choices){
                if(!(value instanceof CompoundTag row)||!(row.get("data") instanceof CompoundTag data))continue;
                var decoded=net.minecraft.world.level.SpawnData.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE,data).result();
                if(decoded.isEmpty())continue;
                var encoded=net.minecraft.world.level.SpawnData.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE,
                        owner.selectedSpawnData(decoded.get())).result();
                if(encoded.isPresent()&&selected.equals(encoded.get())){result.remove("SpawnData");break;}
            }
        }
        return result;
    }
    public static CompoundTag patch(CompoundTag source,SpawnerEditorDraft before,SpawnerEditorDraft after){
        if(!after.error().isEmpty())throw new IllegalArgumentException(after.error());
        var out=source.copy();
        if(before.boss()!=after.boss()){out.putBoolean("BossOneShot",after.boss());if(after.boss())out.putBoolean("BossHasSpawned",false);}
        if (!before.traits().equals(after.traits())) after.traits().write(out);
        if (before.mobScale() != after.mobScale()) SpawnerMobScale.write(out, after.mobScale());
        if (after.boss()) out.putInt("SpawnerMobCap", 1);
        else if (before.cap() != after.cap() || before.boss()) out.putInt("SpawnerMobCap", net.goui.cosmicdungeon.block.entity.SpawnerCap.resolve(false, after.cap()));
        if(before.minDelay()!=after.minDelay())out.putInt("MinSpawnDelay",after.minDelay());
        if(before.maxDelay()!=after.maxDelay())out.putInt("MaxSpawnDelay",after.maxDelay());
        boolean entityChanged=!before.entityId().equals(after.entityId());
        boolean nameChanged=!before.name().equals(after.name());
        boolean traits=entityChanged||nameChanged||before.captain()!=after.captain()||
                before.silent()!=after.silent()||before.noAi()!=after.noAi()||
                before.invulnerable()!=after.invulnerable()||before.persistent()!=after.persistent()||
                before.nameVisible()!=after.nameVisible();
        if(!traits)return out;
        var preset=preset(out,after.entityId());
        var spawn=child(out,"SpawnData");var entity=child(spawn,"entity");
        if(entityChanged){
            out.putString("SpawnerEntityId",after.entityId());preset.putString("entityType",after.entityId());
            entity.putString("id",after.entityId());
        }
        if (nameChanged) setName(preset, entity, after.name());
        if(before.captain()!=after.captain()){
            preset.putBoolean("illagerCaptainVariant",after.captain());preset.putBoolean("captainOverride",true);
        }
        var flags=child(preset,"entityFlags");
        if(before.captain()!=after.captain()) flags.putBoolean("PersistenceRequired",after.persistent());
        put(flags,entity,"Silent",before.silent(),after.silent());
        put(flags,entity,"NoAI",before.noAi(),after.noAi());
        put(flags,entity,"Invulnerable",before.invulnerable(),after.invulnerable());
        put(flags,entity,"PersistenceRequired",before.persistent(),after.persistent());
        put(flags,entity,"CustomNameVisible",before.nameVisible(),after.nameVisible());
        if(!flags.isEmpty())preset.put("entityFlags",flags);
        if(entityChanged||nameChanged){spawn.put("entity",entity);out.put("SpawnData",spawn);}
        out.put("SpawnerPreset",preset);return out;
    }
    public static CompoundTag rename(CompoundTag source, String name) {
        if (name.length() > SpawnerEditorDraft.MAX_NAME) throw new IllegalArgumentException("Mob name is too long.");
        var out = source.copy();
        var preset = preset(out, out.getStringOr("SpawnerEntityId", "none"));
        var spawn = child(out, "SpawnData");
        var entity = child(spawn, "entity");
        setName(preset, entity, name);
        spawn.put("entity", entity);
        out.put("SpawnData", spawn);
        out.put("SpawnerPreset", preset);
        return out;
    }

    private static void setName(CompoundTag preset, CompoundTag entity, String value) {
        preset.putBoolean("nameOverride", true);
        if (value.isBlank()) {
            preset.remove("customName");
            entity.remove("CustomName");
        } else {
            var component = Component.literal(value);
            preset.store("customName", ComponentSerialization.flatRestrictedCodec(8192), component);
            entity.store("CustomName", ComponentSerialization.CODEC, component);
        }
    }

    static CompoundTag preset(CompoundTag out,String entityId){
        var preset=child(out,"SpawnerPreset");
        if(!out.contains("SpawnerPreset")){
            preset.putInt("presetVersion",net.goui.cosmicdungeon.block.entity.CosmicSpawnerPreset.PRESET_VERSION);preset.putInt("equipmentMask",0);preset.putInt("dropMask",0);
            preset.putBoolean("intrinsicDropsOverride",false);preset.putString("entityType",entityId);
        }
        return preset;
    }
    private static void put(CompoundTag flags,CompoundTag entity,String key,boolean old,boolean value){
        if(old!=value){flags.putBoolean(key,value);entity.putBoolean(key,value);}
    }
}
