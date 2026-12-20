package net.goui.cosmicdungeon.gametest;

import com.mojang.serialization.Lifecycle;
import java.util.Set;
import java.util.stream.Stream;
import net.goui.cosmicdungeon.dungeon.DungeonInstanceGameTests;
import net.goui.cosmicdungeon.trade.TradeFinalizationGameTests;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestInstance;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.RegistryOps;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

/** Exercises the actual registry element codec used during client configuration. */
public final class GameTestSerializationTest {
    private int checks;

    @org.junit.jupiter.api.Test
    public void registryPayloadRoundTrips() throws Exception {
        var environments = new MappedRegistry<TestEnvironmentDefinition>(Registries.TEST_ENVIRONMENT, Lifecycle.stable());
        var tests = new MappedRegistry<GameTestInstance>(Registries.TEST_INSTANCE, Lifecycle.stable());
        var event = new RegisterGameTestsEvent(environments, tests);
        // Use the real suites without requiring a mod event bus or opening a client/server.
        for (Class<?> owner : new Class<?>[]{TradeFinalizationGameTests.class, DungeonInstanceGameTests.class}) {
            var field = owner.getDeclaredField("SUITE");
            field.setAccessible(true);
            var registration = FunctionGameTestSuite.class.getDeclaredMethod("registerTests", RegisterGameTestsEvent.class);
            registration.setAccessible(true);
            registration.invoke(field.get(null), event);
        }
        var expected = Set.of("brewing_pouches", "initial_dungeon_doors", "rf_chunk_unload", "rf_level_isolation", "developer_xray_access", "watson_marker_authoring", "watson_flag_pad_party",
                "tutorial_personal_milestones", "tutorial_villager_scope", "watson_tutorial_outcome_rewards",
                "rift_destination_teleport", "mercenary_antifarm_thresholds","mercenary_antifarm_damagepaths","mercenary_antifarm_persistence","mercenary_antifarm_healing","mercenary_antifarm_participation","mercenary_antifarm_effect_persistence", "signature_player_persistence", "signature_mercenary_compatibility", "trade_ownership_balance","trade_cancel_disconnect","ownership_drop_paths","ownership_pickup","ownership_death_drops","trade_finalization/item_only", "trade_finalization/currency_only",
                "trade_finalization/mixed", "trade_finalization/full_inventory", "trade_finalization/capacity_limit",
                "slot_mapping", "legacy_run_codec", "farrows_chop_target_codec", "inventory_escrow_codec",
                "startup_plan_one_player", "startup_plan_four_players", "startup_plan_six_players",
                "startup_plan_duplicate_classes", "startup_definition_integrity", "startup_plan_party_counts",
                "startup_plan_blank_entry", "class_selector_ready_eligibility", "startup_plan_rejects_none", "natural_armor_drop_policy", "mercenary_recovery", "mercenary_skills_lifecycle", "mercenary_skills_effects", "mercenary_potion_stock", "mercenary_potion_attribution", "mercenary_wolf_progression", "mercenary_firework_persistence", "pyroclast_rocket_explosion", "pyroclast_rocket_denial", "melee_haste_mercenary","melee_haste_wolf","final_skill_presentation","final_skill_progression","final_skill_provenance","class_buff_recipients","class_buff_strength_defense","class_buff_cleanse_refund","class_buff_persistence_authority","class_buff_mercenaries","charged_player_lightning", "charged_player_smite", "charged_skill_persistence", "mercenary_lightning_persistence", "mercenary_lightning_combat", "mercenary_judicator_combat", "mercenary_judicator_progression", "mercenary_resurrection_eligibility", "mercenary_resurrection_respawn", "party_trade_start", "party_trade_completed", "party_trade_full_inventory", "party_trade_outsider_recovery", "allied_wolf_damage", "allied_wolf_projectiles", "allied_wolf_potions", "cosmic_spawner_player", "cosmic_spawner_mercenary", "cosmic_spawner_warning", "dragoon_portable_anvil", "venefex_splash_poison", "venefex_throwable_harm", "d1_retired_saved_stacks", "spawner_editor_sessions", "spawner_editor_access", "spawner_editor_flags", "spawner_equipment_apply", "spawner_equipment_validation", "spawner_loot_drafts", "spawner_wither_sight", "spawner_loot_outcomes", "spawner_preset_library", "party_health_player", "party_health_mercenary", "party_resource_eligibility", "party_resource_persistence", "party_inspection_access", "party_inspection_counters", "metrics_attribution", "metrics_lifecycle", "shared_resource_recovery", "shared_resource_guards", "potion_recipe_transactions", "potion_fuel_recovery", "potion_palette_cursor", "potion_palette_recovery", "potion_palette_actions", "potion_palette_lifecycle", "integration_parties", "integration_finalization", "integration_palette_sync", "bogatyr_integration_cost", "stack_menu_lifecycle", "stack_consumption_lifecycle", "stack_custody_lifecycle", "death_inventory_lifecycle", "death_inventory_pickup", "class_resource_tag_recycling", "class_resource_lifecycle_persistence", "supply_requests_consent_bulk", "supply_requests_save_recovery", "theurgist_potion_splash_safety", "theurgist_potion_cloud_attribution", "theurgist_crafting", "theurgist_player_resurrection", "theurgist_revival_recovery", "bogatyr_native_breeding", "bogatyr_retired_commands", "bogatyr_command_save_recovery", "bogatyr_run_retirement", "spawner_independent_owners", "spawner_development_migration", "wolf_spawn_diagnostics", "loot_native_smelting", "loot_production_guards", "mob_reward_registry", "mob_reward_death_split_replay", "mob_reward_eligibility_overrides", "bow_rocket_loading", "ammo_selection", "crossbow_ammo_loading", "spawner_weapon_interactions", "bogatyr_repeated_admission", "bogatyr_duplicate_identity", "mercenary_wolf_scheduler", "bogatyr_recall_stay", "bogatyr_patrol_defense", "bogatyr_pack_persistence", "bogatyr_legacy_modes", "bogatyr_late_load_epoch", "bogatyr_unknown_anchor", "bogatyr_owner_threat_memory", "bogatyr_native_work_scaling", "bogatyr_feed_priority_cap", "bogatyr_feed_noop_stock", "bogatyr_feed_paired", "bogatyr_feed_canceled_heal", "bogatyr_feed_authority", "bogatyr_stay_birth", "bogatyr_stay_timeout_reload", "set_c_supply_crafting_cap", "set_c_resurrection_resource_death");
        require(tests.keySet().stream().map(id -> id.getPath()).collect(java.util.stream.Collectors.toSet()).equals(expected),
                "Every existing test ID remains registered");
        require(environments.size() == 2, "Both test environments remain registered");
        var lookup = HolderLookup.Provider.create(Stream.of(environments));
        var ops = RegistryOps.create(NbtOps.INSTANCE, lookup);
        for (var id : tests.keySet()) {
            var test = tests.getValue(id);
            require(net.minecraft.core.registries.BuiltInRegistries.TEST_FUNCTION.getValue(id) != null,
                    "Executable test function registered for " + id);
            require(test instanceof FunctionGameTestInstance, "Native instance for " + id);
            var encoded = GameTestInstance.DIRECT_CODEC.encodeStart(ops, test).getOrThrow();
            var decoded = GameTestInstance.DIRECT_CODEC.parse(ops, encoded).getOrThrow();
            require(GameTestInstance.DIRECT_CODEC.encodeStart(ops, decoded).getOrThrow().equals(encoded),
                    "Registry payload round trip for " + id);
            require(decoded.structure().equals(test.structure()) && decoded.maxTicks() == (id.getPath().equals("rf_chunk_unload") ? 420 : 20)
                    && decoded.setupTicks() == 0 && decoded.required()
                    && decoded.batch().equals(test.batch()), "Test metadata retained for " + id);
            require(((net.minecraft.nbt.CompoundTag) encoded).getString("function").orElseThrow().equals(id.toString()),
                    "Registered function identity retained for " + id);
        }
        var oldBrokenInstance = new IncompatibleTestInstance(new net.minecraft.gametest.framework.TestData<>(
                environments.listElements().findFirst().orElseThrow(),
                net.minecraft.resources.ResourceLocation.withDefaultNamespace("empty"),
                20, 0, true, net.minecraft.world.level.block.Rotation.NONE));
        org.junit.jupiter.api.Assertions.assertThrows(ClassCastException.class,
                () -> GameTestInstance.DIRECT_CODEC.encodeStart(ops, oldBrokenInstance).getOrThrow());
        checks++;
        System.out.println("GameTest serialization: " + checks + " checks passed.");
    }

    private void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
        checks++;
    }
    private static final class IncompatibleTestInstance extends GameTestInstance {
        private IncompatibleTestInstance(net.minecraft.gametest.framework.TestData<
                net.minecraft.core.Holder<TestEnvironmentDefinition>> data) {
            super(data);
        }

        @Override
        public void run(net.minecraft.gametest.framework.GameTestHelper helper) {
            throw new AssertionError("The serialization fixture must never execute as gameplay");
        }

        @Override
        public com.mojang.serialization.MapCodec<? extends GameTestInstance> codec() {
            return FunctionGameTestInstance.CODEC;
        }

        @Override
        protected net.minecraft.network.chat.MutableComponent typeDescription() {
            return net.minecraft.network.chat.Component.literal("incompatible codec regression fixture");
        }
    }

}
