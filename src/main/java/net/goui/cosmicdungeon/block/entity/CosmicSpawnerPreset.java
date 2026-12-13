package net.goui.cosmicdungeon.block.entity;

import com.mojang.logging.LogUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.monster.PatrollingMonster;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import org.slf4j.Logger;

public final class CosmicSpawnerPreset {
    private static final Logger LOGGER = LogUtils.getLogger();
    public static final int PRESET_VERSION = 6;
    public static final int LEGACY_1_5_0_PRESET_VERSION = 2;
    public static final String LEGACY_INTRINSIC_DROPS_KEY = "intrinsicDrops";
    public static final String INTRINSIC_DROP_RULES_KEY = "intrinsicDropRules";
    public static final ResourceLocation ILLAGER_CAPTAIN_ID = ResourceLocation.withDefaultNamespace("illager_captain");

    public enum Slot { MAINHAND(EquipmentSlot.MAINHAND,"mainhand"),OFFHAND(EquipmentSlot.OFFHAND,"offhand"),HEAD(EquipmentSlot.HEAD,"head"),CHEST(EquipmentSlot.CHEST,"chest"),LEGS(EquipmentSlot.LEGS,"legs"),FEET(EquipmentSlot.FEET,"feet");
        public final EquipmentSlot equipmentSlot; public final String id; Slot(EquipmentSlot s,String id){this.equipmentSlot=s;this.id=id;} public static Slot fromId(String id){for(var s:values()) if(s.id.equals(id)) return s; return null;}}
    private ResourceLocation entityTypeId = ResourceLocation.withDefaultNamespace("pig");
    private Component customName; private boolean illagerCaptainVariant;
    private int savedVersion = PRESET_VERSION, equipmentMask = 63, dropMask = 63;
    private net.minecraft.nbt.CompoundTag unknown = new net.minecraft.nbt.CompoundTag();
    // Unsupported schemas are opaque: no v5 field coercion may change their next chunk save.
    private net.minecraft.nbt.CompoundTag futurePayload;
    // Untouched old presets retain every original component/tag, even values unknown to this reader.
    private net.minecraft.nbt.CompoundTag preservedPayload;
    private boolean preservedUnchanged=true;
    private CompoundTag lootSnapshot;
    public int savedVersion(){return savedVersion;}
    public boolean needsDevelopmentUpgrade(){return savedVersion<PRESET_VERSION;}
    public void upgradeDevelopmentData(){
        if(!needsDevelopmentUpgrade())return;
        if(preservedPayload!=null) {
            preservedPayload = migrateGear(preservedPayload, legacyNativeEquipment);
            preservedPayload.putInt("presetVersion",PRESET_VERSION);
        }
        savedVersion=PRESET_VERSION;
    }
    private void edited(String... keys){
        lootSnapshot = null;
        if (preservedUnchanged && preservedPayload != null && savedVersion < PRESET_VERSION) {
            preservedPayload = migrateGear(preservedPayload, legacyNativeEquipment);
            savedVersion = PRESET_VERSION;
        }
        preservedUnchanged=false;
        if(preservedPayload!=null){preservedPayload.remove("presetVersion");for(String key:keys)preservedPayload.remove(key);}
    }
    public boolean isFutureVersion() { return futurePayload != null; }
    private net.minecraft.nbt.CompoundTag entityFlags = new net.minecraft.nbt.CompoundTag();
    private final Map<String,net.minecraft.nbt.CompoundTag> unknownRules = new HashMap<>();
    private final Map<String,net.minecraft.nbt.CompoundTag> rawRules = new HashMap<>();
    private final Map<String,IntrinsicDropRule> originalRules = new HashMap<>();
    private static java.util.Set<String> knownKeys() {
        var keys = new java.util.HashSet<>(java.util.Set.of("presetVersion","entityType","customName",
                "illagerCaptainVariant","equipmentMask","dropMask","entityFlags","nameOverride","captainOverride","intrinsicDropsOverride",LEGACY_INTRINSIC_DROPS_KEY,INTRINSIC_DROP_RULES_KEY));
        for (var slot : Slot.values()) { keys.add("eq_"+slot.id); keys.add("drop_"+slot.id); }
        return keys;
    }
    public boolean entityFlag(String key, boolean fallback) { return entityFlags.getBooleanOr(key,fallback); }

    private final EnumMap<Slot, ItemStack> equipment = new EnumMap<>(Slot.class); private final EnumMap<Slot, Float> dropChances = new EnumMap<>(Slot.class);
    private boolean nameOverride, captainOverride, intrinsicDropsOverride=true;
    private final Map<String, IntrinsicDropRule> intrinsicDropRules = new LinkedHashMap<>();

    /**
     * Lossless configured intrinsic drop rule. Each rule is one independent roll
     * for one item stack. The id is stable save data so chat buttons can target
     * duplicate item rows safely after /spawner info refreshes.
     */
    public record IntrinsicDropRule(String id, ResourceLocation itemId, float chance, int count, Kind kind, CompoundTag template) {
        public IntrinsicDropRule(String id, ResourceLocation itemId, float chance, int count, Kind kind) {
            this(id, itemId, chance, count, kind, new CompoundTag());
        }
        @Override public CompoundTag template() { return template.copy(); }
        public static final int MIN_COUNT = 1;
        public static final int MAX_COUNT = 64;

        public IntrinsicDropRule {
            template = template.copy();
            id = sanitizeRuleId(id);
            chance = clampChance(chance);
            count = clampCount(count);
            kind = kind == null ? Kind.UNKNOWN_CONFIGURED : kind;
        }

        public IntrinsicDropRule withChance(float newChance) { return new IntrinsicDropRule(id, itemId, newChance, count, kind, template); }
        public IntrinsicDropRule withCount(int newCount) { return new IntrinsicDropRule(id, itemId, chance, newCount, kind, template); }

        public enum Kind {
            UNKNOWN_CONFIGURED,
            DEFAULT_OVERRIDE,
            CUSTOM_ADDITION
        }
    }
    public CosmicSpawnerPreset(){for(var s:Slot.values()){equipment.put(s,ItemStack.EMPTY); dropChances.put(s,0.0F);}}
    public ResourceLocation getEntityTypeId(){return entityTypeId;} public void setEntityTypeId(ResourceLocation id){edited("entityType","illagerCaptainVariant");this.entityTypeId=id; this.illagerCaptainVariant = false;}
    public boolean isIllagerCaptainVariant(){return illagerCaptainVariant;}
    public ResourceLocation getDisplayEntityTypeId(){return illagerCaptainVariant ? ILLAGER_CAPTAIN_ID : entityTypeId;}
    public void setIllagerCaptainVariant(){edited("entityType","illagerCaptainVariant");this.entityTypeId=ResourceLocation.withDefaultNamespace("pillager"); this.illagerCaptainVariant=true;}
    public void setCustomName(Component n) {
        edited("customName", "nameOverride");
        nameOverride = true;
        customName = n;
    }
    public Component getCustomName() { return customName; }
    public static Component effectiveName(CosmicSpawnerPreset preset, CompoundTag entity) {
        if (preset != null && (preset.customName != null || preset.nameOverride)) return preset.customName;
        return entity.read("CustomName", ComponentSerialization.CODEC).orElse(null);
    }
    public static CosmicSpawnerPreset equipmentOverlay() {
        var preset = new CosmicSpawnerPreset();
        preset.equipmentMask = preset.dropMask = 0;
        preset.intrinsicDropsOverride = false;
        return preset;
    }

    boolean overridesEquipment(Slot slot) { return (equipmentMask & (1 << slot.ordinal())) != 0; }

    public ItemStack getEquipment(Slot s){return equipment.get(s);} public void setEquipment(Slot s, ItemStack st){edited("eq_"+s.id,"equipmentMask","dropMask");equipment.put(s,st.copy());equipmentMask |= 1 << s.ordinal();dropMask |= 1 << s.ordinal();} public float getDropChance(Slot s){return dropChances.get(s);} public void setDropChance(Slot s,float f){edited("drop_"+s.id,"dropMask");dropChances.put(s,Math.max(0f,Math.min(1f,f)));dropMask |= 1 << s.ordinal();}
    public void setEquipmentLoot(Slot slot, float chance, net.minecraft.core.HolderLookup.Provider registries) {
        var stack = getEquipment(slot);
        String id = "legacy_gear_" + slot.id;
        if (stack.isEmpty()) {
            removeConfiguredIntrinsicDropRule(id);
            return;
        }
        edited(INTRINSIC_DROP_RULES_KEY, LEGACY_INTRINSIC_DROPS_KEY, "intrinsicDropsOverride");
        intrinsicDropsOverride = true;
        var itemId = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
        intrinsicDropRules.put(id, new IntrinsicDropRule(id, itemId, chance, stack.getCount(),
                IntrinsicDropRule.Kind.CUSTOM_ADDITION, SpawnerLootStack.encode(stack,registries)));
    }
    /** Empty return means a new editable entry. Existing identical rolls retain their authored chances. */
    public java.util.Optional<Float> addHeldDrop(ItemStack held, net.minecraft.core.HolderLookup.Provider registries) {
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(held.getItem());
        for (var row : getConfiguredIntrinsicDropRules(item)) {
            var sample = SpawnerLootStack.resolve(item,row.template(),registries);
            if (ItemStack.isSameItemSameComponents(sample,held)) return java.util.Optional.of(row.chance());
        }
        if (intrinsicDropRules.size()>=net.goui.cosmicdungeon.spawner.editor.SpawnerLootDraft.MAX_RULES)
            throw new IllegalArgumentException("The drop table is full.");
        var template=SpawnerLootStack.encode(held,registries);
        if (template.sizeInBytes()>32768 || SpawnerLootStack.resolve(item,template,registries).isEmpty())
            throw new IllegalArgumentException("The held item is too large or cannot be saved.");
        var id=nextRuleId();
        var row=new IntrinsicDropRule(id,item,0,1,IntrinsicDropRule.Kind.CUSTOM_ADDITION,template);
        edited(INTRINSIC_DROP_RULES_KEY,LEGACY_INTRINSIC_DROPS_KEY,"intrinsicDropsOverride");
        intrinsicDropsOverride=true;
        intrinsicDropRules.put(id,row);
        return java.util.Optional.empty();
    }

    public float equipmentLootChance(Slot slot) {
        var rule = intrinsicDropRules.get("legacy_gear_" + slot.id);
        return rule == null ? 0 : rule.chance();
    }
    public Map<ResourceLocation, Float> getIntrinsicDropChances(){
        Map<ResourceLocation, Float> chances = new HashMap<>();
        intrinsicDropRules.values().forEach(rule -> chances.putIfAbsent(rule.itemId(), rule.chance()));
        return java.util.Collections.unmodifiableMap(chances);
    }
    public Map<String, IntrinsicDropRule> getConfiguredIntrinsicDropRules(){ return java.util.Collections.unmodifiableMap(intrinsicDropRules); }
    public List<IntrinsicDropRule> getConfiguredIntrinsicDropRuleList(){ return List.copyOf(intrinsicDropRules.values()); }
    public List<IntrinsicDropRule> getConfiguredIntrinsicDropRules(ResourceLocation itemId){ return intrinsicDropRules.values().stream().filter(r -> r.itemId().equals(itemId)).toList(); }
    public IntrinsicDropRule getConfiguredIntrinsicDropRule(String ruleId){ return intrinsicDropRules.get(ruleId); }
    public void setIntrinsicDropChance(ResourceLocation itemId, float chance){ upsertConfiguredIntrinsicDropRule(itemId, chance, 1, IntrinsicDropRule.Kind.UNKNOWN_CONFIGURED); }
    public IntrinsicDropRule upsertConfiguredIntrinsicDropRule(ResourceLocation itemId, float chance, int count, IntrinsicDropRule.Kind kind){
        if (itemId == null) return null;
        edited(INTRINSIC_DROP_RULES_KEY,LEGACY_INTRINSIC_DROPS_KEY,"intrinsicDropsOverride");intrinsicDropsOverride=true;
        int safeCount = clampCount(count);
        for (IntrinsicDropRule rule : intrinsicDropRules.values()) {
            if (rule.itemId().equals(itemId) && rule.count() == safeCount) {
                IntrinsicDropRule updated = new IntrinsicDropRule(rule.id(), itemId, chance, safeCount, kind, rule.template());
                intrinsicDropRules.put(rule.id(), updated);
                return updated;
            }
        }
        return addConfiguredIntrinsicDropRule(itemId, chance, safeCount, kind);
    }
    public IntrinsicDropRule addConfiguredIntrinsicDropRule(ResourceLocation itemId, float chance, int count, IntrinsicDropRule.Kind kind){
        if (itemId == null) return null;
        edited(INTRINSIC_DROP_RULES_KEY,LEGACY_INTRINSIC_DROPS_KEY,"intrinsicDropsOverride");intrinsicDropsOverride=true;
        String id = nextRuleId();
        IntrinsicDropRule rule = new IntrinsicDropRule(id, itemId, chance, count, kind);
        intrinsicDropRules.put(id, rule);
        return rule;
    }
    public void setConfiguredIntrinsicDropRule(ResourceLocation itemId, float chance, IntrinsicDropRule.Kind kind){ upsertConfiguredIntrinsicDropRule(itemId, chance, 1, kind); }
    public boolean removeConfiguredIntrinsicDropRule(String ruleId){ boolean removed=intrinsicDropRules.remove(ruleId)!=null; if(removed){edited(INTRINSIC_DROP_RULES_KEY,LEGACY_INTRINSIC_DROPS_KEY,"intrinsicDropsOverride");intrinsicDropsOverride=true;} return removed; }
    public boolean adjustIntrinsicDropRuleChance(String ruleId, float delta){ IntrinsicDropRule r=intrinsicDropRules.get(ruleId); if(r==null)return false; edited(INTRINSIC_DROP_RULES_KEY,LEGACY_INTRINSIC_DROPS_KEY,"intrinsicDropsOverride");intrinsicDropsOverride=true; intrinsicDropRules.put(ruleId, r.withChance(r.chance()+delta)); return true; }
    public boolean adjustIntrinsicDropRuleCount(String ruleId, int delta){ IntrinsicDropRule r=intrinsicDropRules.get(ruleId); if(r==null)return false; edited(INTRINSIC_DROP_RULES_KEY,LEGACY_INTRINSIC_DROPS_KEY,"intrinsicDropsOverride");intrinsicDropsOverride=true; intrinsicDropRules.put(ruleId, r.withCount(r.count()+delta)); return true; }
    public void resetIntrinsicDropRuleToDefault(ResourceLocation itemId){ clearIntrinsicDropChance(itemId); }
    public void clearIntrinsicDropChance(ResourceLocation itemId){ edited(INTRINSIC_DROP_RULES_KEY,LEGACY_INTRINSIC_DROPS_KEY,"intrinsicDropsOverride");intrinsicDropsOverride=true; intrinsicDropRules.values().removeIf(rule -> rule.itemId().equals(itemId)); }
    public static int clampCount(int count) { return Math.max(IntrinsicDropRule.MIN_COUNT, Math.min(IntrinsicDropRule.MAX_COUNT, count)); }
    private String nextRuleId(){ int i=1; while(intrinsicDropRules.containsKey("r"+i)) i++; return "r"+i; }
    private static String sanitizeRuleId(String id) { return id == null || id.isBlank() ? "r" + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 8) : id.replaceAll("[^A-Za-z0-9_-]", "_"); }
    private static float clampChance(float chance) { return Math.max(0f, Math.min(1f, chance)); }

    public void save(ValueOutput out){
        if (futurePayload != null) { SpawnerTagFields.write(futurePayload, out); return; }
        if (preservedPayload != null && preservedUnchanged) { SpawnerTagFields.write(preservedPayload, out); return; }
        SpawnerTagFields.write(unknown,out);
        out.putBoolean("nameOverride",nameOverride);out.putBoolean("captainOverride",captainOverride);out.putBoolean("intrinsicDropsOverride",intrinsicDropsOverride);
        out.putInt("equipmentMask",equipmentMask);out.putInt("dropMask",dropMask);
        if (!entityFlags.isEmpty()) out.store("entityFlags",net.minecraft.nbt.CompoundTag.CODEC,entityFlags);
        out.putInt("presetVersion", Math.max(savedVersion,PRESET_VERSION)); out.putString("entityType", entityTypeId.toString());
        if(customName!=null) out.store("customName", ComponentSerialization.flatRestrictedCodec(8192), customName);
        out.putBoolean("illagerCaptainVariant", illagerCaptainVariant);
        for (var s: Slot.values()) {
            ItemStack st=equipment.get(s); if(!st.isEmpty()) out.store("eq_"+s.id, ItemStack.CODEC, st);
            out.putFloat("drop_"+s.id, dropChances.get(s));
        }
        var rules = out.child(INTRINSIC_DROP_RULES_KEY);
        var legacyIntrinsic = out.child(LEGACY_INTRINSIC_DROPS_KEY);
        for (var e : intrinsicDropRules.entrySet()) {
            IntrinsicDropRule rule = e.getValue();
            var ruleOut = rules.child(e.getKey());
            if(rule.equals(originalRules.get(e.getKey()))&&rawRules.containsKey(e.getKey())){
                SpawnerTagFields.write(rawRules.get(e.getKey()),ruleOut);legacyIntrinsic.putFloat(rule.itemId().toString(),rule.chance());continue;
            }
            SpawnerTagFields.write(unknownRules.getOrDefault(e.getKey(),new net.minecraft.nbt.CompoundTag()),ruleOut);
            if (!rule.template().isEmpty()) ruleOut.store("stack", CompoundTag.CODEC, rule.template());
            ruleOut.putString("id", rule.id());
            ruleOut.putString("item", rule.itemId().toString());
            ruleOut.putFloat("chance", rule.chance());
            ruleOut.putInt("count", rule.count());
            ruleOut.putString("kind", rule.kind().name());
            // Compatibility-only legacy mirror: cannot represent duplicate item rules.
            legacyIntrinsic.putFloat(rule.itemId().toString(), rule.chance());
        }
        // An edit replaces only its owned fields. Keep opaque equipment/components and other authored keys.
        if(preservedPayload!=null)SpawnerTagFields.write(preservedPayload,out);
    }
    private CompoundTag legacyNativeEquipment = new CompoundTag();
    public static CosmicSpawnerPreset load(ValueInput in) { return load(in, new CompoundTag()); }
    static CosmicSpawnerPreset load(ValueInput in, CompoundTag nativeEquipment){
        CosmicSpawnerPreset p=new CosmicSpawnerPreset();
        int presetVersion = in.getIntOr("presetVersion", LEGACY_1_5_0_PRESET_VERSION);
        if (presetVersion > PRESET_VERSION) {
            p.savedVersion = presetVersion;
            p.futurePayload = SpawnerTagFields.unknown(in, java.util.Set.of());
            return p;
        }
        p.nameOverride=in.getBooleanOr("nameOverride",false);p.captainOverride=in.getBooleanOr("captainOverride",false);
        p.intrinsicDropsOverride=in.getBooleanOr("intrinsicDropsOverride",true);
        p.savedVersion=presetVersion; p.equipmentMask=in.getIntOr("equipmentMask",63)&63;p.dropMask=in.getIntOr("dropMask",63)&63;
        p.unknown=SpawnerTagFields.unknown(in,knownKeys());
        p.entityFlags=in.read("entityFlags",net.minecraft.nbt.CompoundTag.CODEC).orElseGet(net.minecraft.nbt.CompoundTag::new);
        ResourceLocation rl=ResourceLocation.tryParse(in.getStringOr("entityType","minecraft:pig")); if(rl!=null) p.entityTypeId=rl;
        p.customName=in.read("customName", ComponentSerialization.flatRestrictedCodec(8192)).orElse(null);
        p.illagerCaptainVariant=in.getBooleanOr("illagerCaptainVariant",false);
        for (var s: Slot.values()) {
            p.equipment.put(s, in.read("eq_"+s.id, ItemStack.CODEC).orElse(ItemStack.EMPTY));
            p.dropChances.put(s, Math.max(0f,Math.min(1f,in.getFloatOr("drop_"+s.id,0.0f))));
        }
        var original = SpawnerTagFields.unknown(in,java.util.Set.of());
        ValueInput loot = in;
        if (presetVersion < PRESET_VERSION) {
            loot = net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,
                    in.lookup(), migrateGear(original,nativeEquipment));
        }
        loot.child(INTRINSIC_DROP_RULES_KEY).ifPresent(child -> loadIntrinsicDropRules(child, p));
        loot.child(LEGACY_INTRINSIC_DROPS_KEY).ifPresent(child -> loadLegacyIntrinsicDrops(child, p));
        p.preservedPayload = original;
        p.legacyNativeEquipment = nativeEquipment;
        p.preservedUnchanged=true;
        return p;
    }
    /** Legacy saves retain their raw representation until a development upgrade or an explicit edit. */
    public static CompoundTag migrateGear(CompoundTag source, CompoundTag nativeEquipment) {
        if (source.getIntOr("presetVersion", 2) >= PRESET_VERSION) return source.copy();
        var out = source.copy();
        var rows = out.getCompoundOrEmpty(INTRINSIC_DROP_RULES_KEY).copy();
        boolean firstGear = true;
        int equipmentMask = out.getIntOr("equipmentMask", 63);
        int dropMask = out.getIntOr("dropMask", 63);
        for (var slot : Slot.values()) {
            int bit = 1 << slot.ordinal();
            float chance = out.getFloatOr("drop_" + slot.id, 0);
            if ((dropMask & bit) == 0 || !(chance > 0) || !Float.isFinite(chance)) continue;
            var stack = (equipmentMask & bit) != 0 ? out.getCompoundOrEmpty("eq_" + slot.id) : nativeEquipment.getCompoundOrEmpty(slot.id);
            var item = ResourceLocation.tryParse(stack.getStringOr("id", ""));
            if (item == null || item.getPath().equals("air")) continue;
            if (firstGear) {
                materializeLegacyDrops(rows, out.getCompoundOrEmpty(LEGACY_INTRINSIC_DROPS_KEY));
                firstGear = false;
            }
            String id = "legacy_gear_" + slot.id;
            while (rows.contains(id)) id += "_";
            var row = new CompoundTag();
            row.putString("id", id); row.putString("item", item.toString());
            row.putFloat("chance", clampChance(chance)); row.putInt("count", clampCount(stack.getIntOr("count", 1)));
            row.putString("kind", IntrinsicDropRule.Kind.CUSTOM_ADDITION.name());
            row.put("stack", stack.copy());
            rows.put(id, row);
        }
        if (!rows.isEmpty()) out.put(INTRINSIC_DROP_RULES_KEY, rows);
        out.putInt("presetVersion", PRESET_VERSION);
        return out;
    }

    /** A gear roll and a map-only intrinsic roll can award the very same item independently. */
    private static void materializeLegacyDrops(CompoundTag rows, CompoundTag legacy) {
        if (legacy.isEmpty()) return;
        var represented = new java.util.HashSet<ResourceLocation>();
        var usedIds = new java.util.HashSet<String>(rows.keySet());
        for (String key : rows.keySet()) {
            if (!(rows.get(key) instanceof CompoundTag row)) continue;
            var item = ResourceLocation.tryParse(row.getStringOr("item", key));
            if (item != null) represented.add(item);
            if (row.contains("id")) usedIds.add(sanitizeRuleId(row.getStringOr("id", key)));
        }
        int next = 1;
        for (String key : legacy.keySet().stream().sorted().toList()) {
            var item = ResourceLocation.tryParse(key);
            if (item == null || !represented.add(item)) continue;
            String id;
            do { id = "legacy_intrinsic_" + next++; } while (!usedIds.add(id));
            var row = new CompoundTag();
            row.putString("id", id);
            row.putString("item", item.toString());
            row.putFloat("chance", clampChance(legacy.getFloatOr(key, 1)));
            row.putInt("count", 1);
            row.putString("kind", IntrinsicDropRule.Kind.UNKNOWN_CONFIGURED.name());
            rows.put(id, row);
        }
    }

    private static void loadIntrinsicDropRules(ValueInput child, CosmicSpawnerPreset preset) {
        try {
            for (String key : child.keySet()) {
                child.child(key).ifPresent(ruleIn -> {
                    ResourceLocation itemId = ResourceLocation.tryParse(ruleIn.getStringOr("item", key));
                    if (itemId == null) return;
                    String ruleId = ruleIn.getStringOr("id", ResourceLocation.tryParse(key) != null ? preset.nextRuleId() : key);
                    float chance = ruleIn.getFloatOr("chance", 1.0f);
                    int count = ruleIn.getIntOr("count", 1);
                    IntrinsicDropRule.Kind kind = parseRuleKind(ruleIn.getStringOr("kind", IntrinsicDropRule.Kind.UNKNOWN_CONFIGURED.name()));
                    IntrinsicDropRule rule = new IntrinsicDropRule(ruleId, itemId, chance, count, kind, ruleIn.read("stack", CompoundTag.CODEC).orElseGet(CompoundTag::new));
                    preset.intrinsicDropRules.put(rule.id(), rule);
                    preset.originalRules.put(rule.id(),rule);
                    preset.rawRules.put(rule.id(),SpawnerTagFields.unknown(ruleIn,java.util.Set.of()));
                    preset.unknownRules.put(rule.id(),SpawnerTagFields.unknown(ruleIn,java.util.Set.of("id","item","chance","count","kind","stack")));
                });
            }
        } catch (NoSuchElementException ignored) {
            // Malformed or non-compound intrinsicDropRules data can appear in edited saves.
        }
    }

    private static IntrinsicDropRule.Kind parseRuleKind(String name) {
        try {
            return IntrinsicDropRule.Kind.valueOf(name);
        } catch (IllegalArgumentException ignored) {
            return IntrinsicDropRule.Kind.UNKNOWN_CONFIGURED;
        }
    }

    private static void loadLegacyIntrinsicDrops(ValueInput child, CosmicSpawnerPreset preset) {
        try {
            for (String key : child.keySet()) {
                ResourceLocation id = ResourceLocation.tryParse(key);
                if (id != null) {
                    if (preset.getConfiguredIntrinsicDropRules(id).isEmpty()) preset.addConfiguredIntrinsicDropRule(id, child.getFloatOr(key, 1.0f), 1, IntrinsicDropRule.Kind.UNKNOWN_CONFIGURED);
                }
            }
        } catch (NoSuchElementException ignored) {
            // Malformed or non-compound intrinsicDrops data can appear in older/edited saves.
            // Ignore it so a bad tag cannot crash client/server when syncing block entity data.
        }
    }

    void applyLoot(Entity entity) {
        if (isFutureVersion()) return;
        if (lootSnapshot == null) lootSnapshot = CosmicSpawnerEntityIntrinsicDropData.snapshot(intrinsicDropRules);
        CosmicSpawnerEntityIntrinsicDropData.install(entity, lootSnapshot);
    }

    public void applyToEntity(Entity entity) {
        if (futurePayload != null) return; // Unknown semantics must not clear or replace authored mob data.
        applyLoot(entity);
        if (customName != null || nameOverride) entity.setCustomName(customName);

        if (entity instanceof Mob mob) {
            if(captainOverride && !illagerCaptainVariant && mob instanceof PatrollingMonster patrol) patrol.setPatrolLeader(false);
            if (illagerCaptainVariant) {
                applyIllagerCaptainVariant(mob);
            }

            equip(mob, illagerCaptainVariant);
        }
        if (entityFlags.contains("Silent")) entity.setSilent(entityFlags.getBooleanOr("Silent",false));
        if (entityFlags.contains("Invulnerable")) entity.setInvulnerable(entityFlags.getBooleanOr("Invulnerable",false));
        if (entityFlags.contains("CustomNameVisible")) entity.setCustomNameVisible(entityFlags.getBooleanOr("CustomNameVisible",false));
        if (entity instanceof Mob mob) {
            if (entityFlags.contains("NoAI")) mob.setNoAi(entityFlags.getBooleanOr("NoAI",false));
            if (entityFlags.contains("PersistenceRequired"))
                ((net.goui.cosmicdungeon.mixin.MobPersistenceAccess)mob).cosmicdungeon$persistence(entityFlags.getBooleanOr("PersistenceRequired",false));
        }
    }

    /** Weighted root variants share the authored gear and name but keep their species-specific flags. */
    public void applyWeightedEquipment(Entity entity, boolean root) {
        if (!root || futurePayload != null || !(entity instanceof Mob mob)) return;
        if (customName != null || nameOverride) mob.setCustomName(customName);
        equip(mob, false);
    }

    private void equip(Mob mob, boolean captain) {
        boolean handEquipmentChanged = false;
        for (var s : Slot.values()) {
            if ((equipmentMask & (1 << s.ordinal())) == 0) {
                if ((dropMask & (1 << s.ordinal())) != 0) mob.setDropChance(s.equipmentSlot,getDropChance(s));
                continue;
            }
            ItemStack desired = equipment.get(s);
            if (captain && s == Slot.HEAD && desired.isEmpty()) {
                continue;
            }
            if (!ItemStack.matches(mob.getItemBySlot(s.equipmentSlot), desired)) {
                mob.setItemSlot(s.equipmentSlot, desired.copy());
                if (s == Slot.MAINHAND || s == Slot.OFFHAND) {
                    handEquipmentChanged = true;
                }
            }
            if ((dropMask & (1 << s.ordinal())) != 0) mob.setDropChance(s.equipmentSlot, getDropChance(s));
        }

        if (handEquipmentChanged) {
            reassessWeaponGoalIfPresent(mob);
        }
    }

    private static void applyIllagerCaptainVariant(Mob mob) {
        if (mob instanceof PatrollingMonster patrollingMonster) {
            patrollingMonster.setPatrolLeader(true);
        }
        if (mob instanceof Raider raider) {
            raider.setCanJoinRaid(true);
        }
        mob.setItemSlot(EquipmentSlot.HEAD, Raid.getOminousBannerInstance(mob.level().registryAccess().lookupOrThrow(Registries.BANNER_PATTERN)));
        mob.setDropChance(EquipmentSlot.HEAD, 2.0F);
        mob.setPersistenceRequired();
    }

    private static void reassessWeaponGoalIfPresent(Mob mob) {
        try {
            var method = mob.getClass().getMethod("reassessWeaponGoal");
            method.invoke(mob);
        } catch (ReflectiveOperationException ignored) {
            // Most mobs do not swap AI goals when weapons change. Skeleton-family mobs do,
            // and their public reassessWeaponGoal method is called here when available.
        }
    }
}
