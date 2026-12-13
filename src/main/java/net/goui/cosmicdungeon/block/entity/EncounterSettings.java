package net.goui.cosmicdungeon.block.entity;

import com.mojang.brigadier.StringReader;
import java.util.*;
import net.minecraft.commands.arguments.ParticleArgument;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectCategory;

/** Optional v2 fields. Absent Trace inherits the normal reward, including authored overrides. */
public record EncounterSettings(long trace, String particle, List<Debuff> debuffs, List<Rule> rules) {
    public static final EncounterSettings DEFAULT = new EncounterSettings(-1, "", List.of(), List.of());
    public static final int LIMIT = 32;
    public EncounterSettings {
        debuffs = List.copyOf(debuffs);
        rules = List.copyOf(rules);
    }
    public EncounterSettings withTrace(long n) { return new EncounterSettings(n, particle, debuffs, rules); }
    public EncounterSettings withParticle(String id) { return new EncounterSettings(trace, id, debuffs, rules); }
    public String traceLabel() { return trace < 0 ? "Default" : Long.toString(trace); }
    public enum Condition {
        HEALTH("Mob health"), TARGET("Target health"), MISSING("Mob health missing");
        public final String label;
        Condition(String label) { this.label = label; }
    }
    public enum Operator {
        LT("<"), LE("≤"), EQ("="), NE("≠"), GE("≥"), GT(">");
        public final String symbol;
        Operator(String symbol) { this.symbol = symbol; }
        public boolean matches(int a, int b) {
            return switch (this) {
                case LT -> a < b; case LE -> a <= b; case EQ -> a == b;
                case NE -> a != b; case GE -> a >= b; case GT -> a > b;
            };
        }
    }
    public enum Mode {
        LIFE("Once per life"), EDGE("Once per crossing"), REPEAT("Repeat while true");
        public final String label;
        Mode(String label) { this.label = label; }
    }
    public record Debuff(String id, int level, int seconds, int cooldown, boolean area, int range) {}
    public record Rule(Condition condition, Operator operator, int percent, String id, Mode mode, int cooldown) {
        public boolean matches(int health, int target) {
            if (condition == Condition.TARGET && target < 0) return false;
            return operator.matches(switch (condition) {
                case HEALTH -> health; case TARGET -> target; case MISSING -> 100 - health;
            }, percent);
        }
    }
    public boolean conditional(String id) {
        return rules.stream().anyMatch(r -> r.id.equals(id));
    }
    public static ParticleOptions parse(String value, HolderLookup.Provider registries) {
        if (value.isEmpty()) return null;
        if (value.length() > 1024 || value.chars().filter(c -> c == '{' || c == '[').count() > 48)
            throw new IllegalArgumentException("Particle data is too complex.");
        try {
            var reader = new StringReader(value);
            var result = ParticleArgument.readParticle(reader, registries);
            if (!reader.canRead()) return result;
        } catch (Exception ignored) {}
        throw new IllegalArgumentException("Unknown particle or invalid parameters. Check color, block state or item data.");
    }
    public String error(List<SpawnerTraits.Buff> buffs) {
        if (trace < -1) return "Enter whole, nonnegative Trace or leave blank.";
        if (particle.length() > 1024) return "Particle data exceeds 1024 characters.";
        if (!particle.isEmpty()) {
            var id = ResourceLocation.tryParse(particle.split("[{]", 2)[0]);
            if (id == null || !BuiltInRegistries.PARTICLE_TYPE.containsKey(id)) return "Unknown particle.";
        }
        if (debuffs.size() > LIMIT || rules.size() > LIMIT) return "Up to 32 debuffs and 32 rules.";
        var ids = new HashSet<String>();
        for (var b : buffs) ids.add(b.id());
        for (var d : debuffs) {
            var key = ResourceLocation.tryParse(d.id);
            if (key == null || !key.toString().equals(d.id) || d.id.length() > 256 || !ids.add(d.id))
                return "Invalid or duplicate debuff.";
            var effect = BuiltInRegistries.MOB_EFFECT.getOptional(key).orElse(null);
            if (effect == null || effect.getCategory() != MobEffectCategory.HARMFUL) return "Choose a negative effect.";
            if (d.level < 1 || d.level > 10 || d.range < 1 || d.range > 64) return "Level 1–10, range 1–64.";
            if (d.cooldown < 1 || d.cooldown > 86400) return "Cooldown must be 1–86400 seconds.";
            if (effect.isInstantenous() ? d.seconds != 0 : d.seconds < 1 || d.seconds > 86400)
                return "Use 1–86400 seconds or zero for instant effects.";
        }
        var cooldowns = new HashMap<String,Integer>();
        for (var r : rules) {
            if (!ids.contains(r.id)) return "Missing effect " + r.id + ". Edit the trigger or enable its effect.";
            if (r.percent < 0 || r.percent > 100) return "Enter a percentage from 0 to 100.";
            if (r.cooldown < 1 || r.cooldown > 86400) return "Cooldown must be 1–86400 seconds.";
            if (!cooldowns.computeIfAbsent(r.id, k -> r.cooldown).equals(r.cooldown))
                return "Use the same cooldown for each trigger on this effect.";
        }
        return "";
    }

    public CompoundTag save() {
        var t = new CompoundTag();
        if (trace >= 0) t.putLong("trace", trace);
        t.putString("particle", particle);
        var negative = new ListTag();
        for (var d : debuffs) {
            var n = new CompoundTag();
            n.putString("id", d.id); n.putInt("level", d.level); n.putInt("seconds", d.seconds);
            n.putInt("cooldown", d.cooldown); n.putBoolean("area", d.area); n.putInt("range", d.range);
            negative.add(n);
        }
        t.put("debuffs", negative);
        var triggers = new ListTag();
        for (var r : rules) {
            var n = new CompoundTag();
            n.putString("condition", r.condition.name()); n.putString("op", r.operator.name());
            n.putInt("percent", r.percent); n.putString("id", r.id);
            n.putString("mode", r.mode.name()); n.putInt("cooldown", r.cooldown);
            triggers.add(n);
        }
        t.put("rules", triggers);
        return t;
    }

    public static EncounterSettings read(CompoundTag t) {
        if (!(t.get("debuffs") instanceof ListTag neg) || !(t.get("rules") instanceof ListTag triggers)
                || neg.size() > LIMIT || triggers.size() > LIMIT) throw new IllegalArgumentException("Encounter lists");
        var ds = new ArrayList<Debuff>();
        var rs = new ArrayList<Rule>();
        for (var item : neg) {
            if (!(item instanceof CompoundTag n)) throw new IllegalArgumentException("Debuff");
            ds.add(new Debuff(n.getStringOr("id", ""), n.getIntOr("level", 0), n.getIntOr("seconds", 0),
                    n.getIntOr("cooldown", 0), n.getBooleanOr("area", false), n.getIntOr("range", 0)));
        }
        for (var item : triggers) {
            if (!(item instanceof CompoundTag n)) throw new IllegalArgumentException("Trigger");
            rs.add(new Rule(Condition.valueOf(n.getStringOr("condition","")), Operator.valueOf(n.getStringOr("op","")),
                    n.getIntOr("percent",-1), n.getStringOr("id",""), Mode.valueOf(n.getStringOr("mode","")), n.getIntOr("cooldown",0)));
        }
        var result = new EncounterSettings(t.getLongOr("trace", -1), t.getStringOr("particle",""), ds, rs);
        // Reject unknown fields, wrong numeric types, fractions and explicitly negative Trace.
        if (!t.equals(result.save())) throw new IllegalArgumentException("Unsupported encounter data");
        return result;
    }
}
