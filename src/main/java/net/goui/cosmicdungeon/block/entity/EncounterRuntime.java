package net.goui.cosmicdungeon.block.entity;

import com.mojang.serialization.Codec;
import java.util.*;
import java.util.function.Supplier;
import net.goui.cosmicdungeon.CosmicDungeonMod;
import net.goui.cosmicdungeon.auth.AccessPolicy;
import net.goui.cosmicdungeon.dungeon.*;
import net.goui.cosmicdungeon.economy.D1MobRewardRules;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.registries.*;
import static net.goui.cosmicdungeon.block.entity.EncounterSettings.*;

/** One snapshot per spawned root. No block lookup, so one-shot removal cannot change a living encounter. */
@EventBusSubscriber(modid = CosmicDungeonMod.MOD_ID)
public final class EncounterRuntime {
    private static final String LOGIC = "cosmicdungeon:encounter";
    private static final DeferredRegister<AttachmentType<?>> TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, CosmicDungeonMod.MOD_ID);
    public static final Supplier<AttachmentType<String>> PARTICLE = TYPES.register("spawner_particle", () ->
            AttachmentType.builder(() -> "").serialize(Codec.STRING.fieldOf("id")).sync(ByteBufCodecs.STRING_UTF8).build());
    public static void register(IEventBus bus) { TYPES.register(bus); }

    static void initialize(LivingEntity entity, SpawnerTraits traits) {
        var settings = traits.encounter();
        var data = entity.getPersistentData();
        if (settings.trace() >= 0) {
            data.remove(D1MobRewardRules.CATEGORY);
            data.putLong(D1MobRewardRules.TRACE, settings.trace());
        }
        if (!settings.particle().isEmpty()) entity.setData(PARTICLE.get(), settings.particle());
        if (settings.rules().isEmpty() && settings.debuffs().isEmpty()) return;
        var state = new CompoundTag();
        traits.write(state);
        data.put(LOGIC, state);
        entity.addTag(LOGIC);
    }

    // The value must never retain the entity. Only marked, loaded mobs incur evaluation.
    private static final Map<Mob, Optional<EncounterRuntime>> CACHE = new WeakHashMap<>();
    private final CompoundTag state;
    private final EncounterSettings settings;
    private final Map<String,SpawnerTraits.Buff> buffs = new HashMap<>();
    private final Map<String,Debuff> negative = new HashMap<>();
    private final List<Debuff> automatic;
    private boolean casting;

    private EncounterRuntime(CompoundTag state) {
        this.state = state;
        var traits = SpawnerTraits.read(state);
        settings = traits.encounter();
        traits.buffs().forEach(b -> buffs.put(b.id(), b));
        settings.debuffs().forEach(d -> negative.put(d.id(), d));
        automatic = settings.debuffs().stream().filter(d -> !settings.conditional(d.id())).toList();
    }

    @SubscribeEvent public static void tick(EntityTickEvent.Post e) { evaluate(e.getEntity()); }
    @SubscribeEvent public static void hit(LivingDamageEvent.Post e) { evaluate(e.getEntity()); }
    static void evaluate(Entity entity) {
        if (!(entity instanceof Mob mob) || !(mob.level() instanceof ServerLevel level)
                || !mob.getTags().contains(LOGIC) || !mob.isAlive()) return;
        var runtime = CACHE.computeIfAbsent(mob, key -> {
            if (!(key.getPersistentData().get(LOGIC) instanceof CompoundTag tag)) return Optional.empty();
            try { return Optional.of(new EncounterRuntime(tag)); }
            catch (IllegalArgumentException invalid) { return Optional.empty(); }
        }).orElse(null);
        if (runtime == null || runtime.casting) return;
        runtime.casting = true;
        try { runtime.check(mob, level, level.getGameTime()); }
        finally { runtime.casting = false; }
    }
    private static int percent(LivingEntity who) {
        return Math.clamp(Math.round(100F * who.getHealth() / who.getMaxHealth()), 0, 100);
    }
    private static boolean eligible(Mob mob, ServerLevel level, ServerPlayer p, int range) {
        if (p.level() != level || p.hasDisconnected() || !p.isAlive() || p.isCreative() || p.isSpectator()
                || p.distanceToSqr(mob) > range * range || mob.isAlliedTo(p) || AccessPolicy.isDeveloper(p)) return false;
        return DungeonRunRegistryData.get(level.getServer()).findRunForInstanceDimension(level.dimension())
                .filter(r -> r.stateEnum() == DungeonRunState.ACTIVE && r.containsPlayer(p.getUUID())).isPresent()
                && mob.hasLineOfSight(p);
    }
    private void check(Mob mob, ServerLevel level, long now) {
        var target = mob.getTarget() instanceof ServerPlayer p ? p : null;
        int health = percent(mob);
        int targetHp = -1;
        boolean checked = false;
        for (int i = 0; i < settings.rules().size(); i++) {
            var rule = settings.rules().get(i);
            String key = "rule" + i;
            boolean fired = state.getBooleanOr(key, false);
            if (rule.mode() == Mode.LIFE && fired) continue;
            var d = negative.get(rule.id());
            if (rule.condition() == Condition.TARGET && !checked) {
                checked = true;
                if (target != null && eligible(mob, level, target, 64)) targetHp = percent(target);
            }
            boolean matches = rule.matches(health, targetHp);
            if (rule.mode() == Mode.EDGE) {
                if (matches == fired) continue;
                state.putBoolean(key, matches);
            }
            if (!matches || !ready(rule.id(), now)) continue;
            boolean applied = d == null ? buff(level, mob, buffs.get(rule.id())) : cast(level, mob, target, d);
            if (!applied) continue;
            if (rule.mode() == Mode.LIFE) state.putBoolean(key, true);
            delay(rule.id(), now, d == null ? rule.cooldown() : d.cooldown());
            if (!mob.isAlive()) return;
        }
        // Stagger periodic casts. A targetless mob never spends a cooldown.
        if ((now + mob.getId()) % 5 == 0) for (var d : automatic) {
            if (ready(d.id(), now) && cast(level, mob, target, d)) delay(d.id(), now, d.cooldown());
        }
    }
    private boolean ready(String id, long now) { return state.getLongOr("next/" + id, 0) <= now; }
    private void delay(String id, long now, int seconds) { state.putLong("next/" + id, now + seconds * 20L); }
    private static boolean buff(ServerLevel level, Mob mob, SpawnerTraits.Buff b) {
        var effect = BuiltInRegistries.MOB_EFFECT.get(ResourceLocation.parse(b.id())).orElseThrow();
        if (effect.value().isInstantenous()) {
            if (mob.isInvertedHealAndHarm()) return false;
            effect.value().applyInstantenousEffect(level, mob, mob, mob, b.level() - 1, 1);
        } else mob.addEffect(new MobEffectInstance(effect,
                b.seconds() == 0 ? MobEffectInstance.INFINITE_DURATION : b.seconds() * 20, b.level() - 1), mob);
        return true;
    }
    private static boolean cast(ServerLevel level, Mob mob, ServerPlayer target, Debuff d) {
        if (!d.area() && target == null) return false;
        boolean cast = false;
        for (var p : d.area() ? level.players() : List.of(target)) {
            if (!eligible(mob, level, p, d.range())) continue;
            var effect = BuiltInRegistries.MOB_EFFECT.get(ResourceLocation.parse(d.id())).orElseThrow();
            if (effect.value().isInstantenous())
                effect.value().applyInstantenousEffect(level, mob, mob, p, d.level() - 1, 1);
            else p.addEffect(new MobEffectInstance(effect, d.seconds() * 20, d.level() - 1), mob);
            cast = true;
        }
        return cast;
    }
}
