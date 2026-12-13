package net.goui.cosmicdungeon.block.entity;

import java.util.*;
import net.goui.cosmicdungeon.CosmicDungeonMod;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Optional per-block overrides. Only new roots receive them, before dungeon difficulty scales health. */
@EventBusSubscriber(modid = CosmicDungeonMod.MOD_ID)
public record SpawnerTraits(double health, double armor, double damage, double speed, List<Buff> buffs, EncounterSettings encounter) {
    public SpawnerTraits(double health, double armor, double damage, double speed, List<Buff> buffs) {
        this(health, armor, damage, speed, buffs, EncounterSettings.DEFAULT);
    }
    public SpawnerTraits withEncounter(EncounterSettings value) {
        return new SpawnerTraits(health, armor, damage, speed, buffs, value);
    }
    public static final String KEY = "CosmicSpawnTraits";
    private static final String DAMAGE = "cosmicdungeon:spawn_damage_factor";
    private static final ResourceLocation WOLF_HP = ResourceLocation.fromNamespaceAndPath("cosmicdungeon", "spawn_wolf_health");
    private static final ResourceLocation SPEED = ResourceLocation.fromNamespaceAndPath("cosmicdungeon", "spawn_speed");
    public static final int MAX_BUFFS = 64;
    public static final SpawnerTraits DEFAULT = new SpawnerTraits(0, -1, 1, 1, List.of());
    public record Buff(String id, int level, int seconds) {}
    public SpawnerTraits { buffs = List.copyOf(buffs); }

    public String error() {
        if (health != 0 && !(health >= 1 && health <= 1024)) return "Base HP must be 1–1024 or blank.";
        if (armor != -1 && !(armor >= 0 && armor <= 30)) return "Base armor must be 0–30 or blank.";
        if (!(speed >= 0 && speed <= 100 && damage >= 0 && damage <= 100)) return "Multipliers must be 0–100.";
        if (buffs.size() > MAX_BUFFS) return "Too many buffs.";
        var seen = new HashSet<ResourceLocation>();
        for (var b : buffs) {
            var id = ResourceLocation.tryParse(b.id);
            if (id == null || b.id.length() > 256 || !seen.add(id)) return "Invalid or duplicate buff.";
            var effect = BuiltInRegistries.MOB_EFFECT.getOptional(id).orElse(null);
            if (effect == null || effect.getCategory() != MobEffectCategory.BENEFICIAL) return "Choose a positive effect.";
            if (b.level < 1 || b.level > 10) return "Enter a buff level from 1 to 10.";
            if (b.seconds < 0 || b.seconds > 86400 || effect.isInstantenous() && b.seconds != 0)
                return "Duration must be 1–86400 seconds or until death. Instant effects fire once.";
        }
        return encounter.error(buffs);
    }

    private static int integer(CompoundTag t, String key) {
        double n = t.getDoubleOr(key, Double.NaN);
        if (n != (int)n) throw new IllegalArgumentException(KEY);
        return (int)n;
    }

    public static SpawnerTraits read(CompoundTag block) {
        if (!block.contains(KEY)) return DEFAULT;
        if (!(block.get(KEY) instanceof CompoundTag t)) throw new IllegalArgumentException(KEY);
        int version = integer(t, "version");
        if ((version != 1 && version != 2) || t.size() != (version == 1 ? 6 : 7)
                || version == 2 && !(t.get("encounter") instanceof CompoundTag) || !(t.get("buffs") instanceof ListTag list) || list.size() > MAX_BUFFS)
            throw new IllegalArgumentException(KEY);
        var buffs = new ArrayList<Buff>();
        for (var entry : list) {
            if (!(entry instanceof CompoundTag b) || b.size() != 3) throw new IllegalArgumentException(KEY);
            buffs.add(new Buff(b.getStringOr("id", ""), integer(b, "level"), integer(b, "seconds")));
        }
        var result = new SpawnerTraits(t.getDoubleOr("health", Double.NaN), t.getDoubleOr("armor", Double.NaN),
                t.getDoubleOr("damage", Double.NaN), t.getDoubleOr("speed", Double.NaN), buffs,
                version == 1 ? EncounterSettings.DEFAULT : EncounterSettings.read((CompoundTag)t.get("encounter")));
        if (!result.error().isEmpty()) throw new IllegalArgumentException(KEY);
        return result;
    }

    public void write(CompoundTag block) {
        if (equals(DEFAULT)) { block.remove(KEY); return; }
        String error = error();
        if (!error.isEmpty()) throw new IllegalArgumentException(error);
        var tag = new CompoundTag();
        boolean extended = !encounter.equals(EncounterSettings.DEFAULT);
        tag.putInt("version", extended ? 2 : 1);
        if (extended) tag.put("encounter", encounter.save());
        tag.putDouble("health", health);
        tag.putDouble("armor", armor);
        tag.putDouble("damage", damage);
        tag.putDouble("speed", speed);
        var list = new ListTag();
        for (var b : buffs) {
            var effect = new CompoundTag();
            effect.putString("id", b.id);
            effect.putInt("level", b.level);
            effect.putInt("seconds", b.seconds);
            list.add(effect);
        }
        tag.put("buffs", list);
        block.put(KEY, tag);
    }

    public void applyFresh(ServerLevel level, Entity entity) {
        if (!(entity instanceof LivingEntity mob)) return;
        var movement = mob.getAttribute(Attributes.MOVEMENT_SPEED);
        if (movement != null) {
            movement.removeModifier(SPEED);
            if (speed != 1) movement.addPermanentModifier(new AttributeModifier(SPEED, speed - 1,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        if (damage != 1) mob.getPersistentData().putDouble(DAMAGE, damage);
        else mob.getPersistentData().remove(DAMAGE);
        var hp = mob.getAttribute(Attributes.MAX_HEALTH);
        if (health > 0 && hp != null) {
            if (mob instanceof net.minecraft.world.entity.animal.wolf.Wolf wolf && !wolf.isTame()) {
                // Untamed wolves restore their species base after loading attributes. Keep the
                // chosen difference in a single native modifier so loading never resets current HP.
                double wildBase = DefaultAttributes.getSupplier(EntityType.WOLF).getBaseValue(Attributes.MAX_HEALTH);
                hp.setBaseValue(wildBase);
                hp.addOrReplacePermanentModifier(new AttributeModifier(WOLF_HP, health - wildBase, AttributeModifier.Operation.ADD_VALUE));
            } else hp.setBaseValue(health);
        }
        if (armor >= 0 && mob.getAttribute(Attributes.ARMOR) != null)
            mob.getAttribute(Attributes.ARMOR).setBaseValue(armor);
        EncounterRuntime.initialize(mob, this);
        for (var b : buffs) {
            if (encounter.conditional(b.id)) continue;
            var effect = BuiltInRegistries.MOB_EFFECT.get(ResourceLocation.parse(b.id)).orElseThrow();
            if (effect.value().isInstantenous()) {
                if (!mob.isInvertedHealAndHarm()) effect.value().applyInstantenousEffect(level, null, null, mob, b.level - 1, 1);
            } else mob.addEffect(new MobEffectInstance(effect, b.seconds == 0 ? MobEffectInstance.INFINITE_DURATION
                    : b.seconds * 20, b.level - 1));
        }
        if (health > 0) mob.setHealth(mob.getMaxHealth());
    }

    /** Both melee and projectiles use the source mob, with no second multiplier on ATTACK_DAMAGE. */
    @SubscribeEvent
    public static void incoming(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof Mob source && source.level() instanceof ServerLevel) {
            double factor = source.getPersistentData().getDoubleOr(DAMAGE, 1);
            if (factor != 1 && factor >= 0 && factor <= 100) event.setAmount((float)(event.getAmount() * factor));
        }
    }
}
