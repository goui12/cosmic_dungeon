package net.goui.cosmicdungeon.dungeon;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.goui.cosmicdungeon.CosmicDungeonMod;
import net.goui.cosmicdungeon.gametest.FunctionGameTestSuite;
import net.neoforged.bus.api.IEventBus;
import net.goui.cosmicdungeon.block.custom.ClassSelectorTeleportUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class DungeonInstanceGameTests {
    private static final ResourceLocation ENVIRONMENT = id("dungeon_instances");

    private DungeonInstanceGameTests() {}

    private static final FunctionGameTestSuite SUITE = createSuite();

    public static void register(IEventBus eventBus) {
        SUITE.register(eventBus);
    }

    private static FunctionGameTestSuite createSuite() {
        var suite = new FunctionGameTestSuite(ENVIRONMENT);
        suite.add(id("signature_player_persistence"),net.goui.cosmicdungeon.playerclass.skill.SignatureSkillGameTests::playerPersistence);
        suite.add(id("signature_mercenary_compatibility"),net.goui.cosmicdungeon.playerclass.skill.SignatureSkillGameTests::mercenaryCompatibility);
        suite.add(id("developer_xray_access"), net.goui.cosmicdungeon.command.DeveloperViewGameTests::xrayAccess);
        suite.add(id("watson_marker_authoring"), net.goui.cosmicdungeon.dungeon.d1.WatsonMarkerGameTests::authoring);
        suite.add(id("watson_flag_pad_party"), net.goui.cosmicdungeon.playerclass.d1.WatsonPartyGameTests::flagPads);
        suite.add(id("tutorial_personal_milestones"), net.goui.cosmicdungeon.achievement.tutorial.TutorialGameTests::personalMilestones);
        suite.add(id("tutorial_villager_scope"), net.goui.cosmicdungeon.achievement.tutorial.TutorialGameTests::villagerScope);
        suite.add(id("watson_tutorial_outcome_rewards"), net.goui.cosmicdungeon.playerclass.d1.WatsonTutorialGameTests::rewardRecovery);
        suite.add(id("rift_destination_teleport"), net.goui.cosmicdungeon.command.RiftDestinationGameTests::teleport);
        suite.add(id("rf_chunk_unload"), net.goui.cosmicdungeon.redstone.rf.RfGameTests::chunkUnload, 420);
        suite.add(id("rf_level_isolation"), net.goui.cosmicdungeon.redstone.rf.RfLevelIsolationGameTest::run);
        suite.add(id("slot_mapping"), DungeonInstanceGameTests::slotMapping);
        suite.add(id("legacy_run_codec"), DungeonInstanceGameTests::legacyRunCodec);
        suite.add(id("farrows_chop_target_codec"), DungeonInstanceGameTests::farrowsChopTargetCodec);
        suite.add(id("inventory_escrow_codec"), DungeonInstanceGameTests::inventoryEscrowCodec);
        suite.add(id("startup_plan_one_player"), DungeonInstanceGameTests::startupPlanOnePlayer);
        suite.add(id("startup_plan_four_players"), DungeonInstanceGameTests::startupPlanFourPlayers);
        suite.add(id("startup_plan_six_players"), DungeonInstanceGameTests::startupPlanSixPlayers);
        suite.add(id("startup_plan_duplicate_classes"), DungeonInstanceGameTests::startupPlanDuplicateClasses);
        suite.add(id("startup_definition_integrity"), DungeonInstanceGameTests::startupDefinitionIntegrity);
        suite.add(id("startup_plan_party_counts"), DungeonInstanceGameTests::startupPlanPartyCounts);
        suite.add(id("startup_plan_blank_entry"), DungeonInstanceGameTests::startupPlanBlankEntry);
        suite.add(id("class_selector_ready_eligibility"), DungeonInstanceGameTests::classSelectorReadyEligibility);
        suite.add(id("startup_plan_rejects_none"), DungeonInstanceGameTests::startupPlanRejectsNone);
        suite.add(id("natural_armor_drop_policy"), net.goui.cosmicdungeon.gametest.WolfEquipmentGameTests::naturalArmor);
        suite.add(id("mercenary_recovery"),net.goui.cosmicdungeon.mercenary.MercenaryRecoveryGameTests::recovery);
        suite.add(id("mercenary_skills_lifecycle"),net.goui.cosmicdungeon.mercenary.MercenarySkillsGameTests::lifecycle);
        suite.add(id("mercenary_skills_effects"),net.goui.cosmicdungeon.mercenary.MercenarySkillsGameTests::effects);
        suite.add(id("mercenary_potion_stock"),net.goui.cosmicdungeon.mercenary.MercenaryPotionGameTests::freeStock);
        suite.add(id("mercenary_potion_attribution"),net.goui.cosmicdungeon.mercenary.MercenaryPotionGameTests::attribution);
        suite.add(id("mercenary_wolf_progression"),net.goui.cosmicdungeon.mercenary.MercenaryWolfGameTests::progression);
        suite.add(id("mercenary_firework_persistence"),net.goui.cosmicdungeon.mercenary.MercenaryFireworkGameTests::persistence);
        suite.add(id("pyroclast_rocket_explosion"),net.goui.cosmicdungeon.playerclass.d1.D1RocketGameTests::explosion);
        suite.add(id("pyroclast_rocket_denial"),net.goui.cosmicdungeon.playerclass.d1.D1RocketGameTests::denied);
        suite.add(id("melee_haste_mercenary"),net.goui.cosmicdungeon.playerclass.skill.MeleeHasteGameTests::mercenary);
        suite.add(id("melee_haste_wolf"),net.goui.cosmicdungeon.playerclass.skill.MeleeHasteGameTests::wolf);
        suite.add(id("mercenary_antifarm_thresholds"),net.goui.cosmicdungeon.mercenary.MercenaryAntiFarmingGameTests::thresholds);
        suite.add(id("mercenary_antifarm_damagepaths"),net.goui.cosmicdungeon.mercenary.MercenaryAntiFarmingGameTests::damagePaths);
        suite.add(id("mercenary_antifarm_persistence"),net.goui.cosmicdungeon.mercenary.MercenaryAntiFarmingGameTests::persistence);
        suite.add(id("mercenary_antifarm_effect_persistence"),net.goui.cosmicdungeon.mercenary.MercenaryAntiFarmingGameTests::effectPersistence);
        suite.add(id("mercenary_antifarm_healing"),net.goui.cosmicdungeon.mercenary.MercenaryAntiFarmingGameTests::healing);
        suite.add(id("mercenary_antifarm_participation"),net.goui.cosmicdungeon.mercenary.MercenaryAntiFarmingGameTests::participation);
        suite.add(id("final_skill_presentation"),net.goui.cosmicdungeon.playerclass.skill.FinalSkillIntegrationGameTests::presentation);
        suite.add(id("final_skill_progression"),net.goui.cosmicdungeon.playerclass.skill.FinalSkillIntegrationGameTests::progression);
        suite.add(id("final_skill_provenance"),net.goui.cosmicdungeon.playerclass.skill.FinalSkillIntegrationGameTests::provenance);
        suite.add(id("class_buff_recipients"),net.goui.cosmicdungeon.playerclass.skill.ClassBuffGameTests::recipients);
        suite.add(id("class_buff_strength_defense"),net.goui.cosmicdungeon.playerclass.skill.ClassBuffGameTests::strengthAndDefense);
        suite.add(id("class_buff_cleanse_refund"),net.goui.cosmicdungeon.playerclass.skill.ClassBuffGameTests::cleanseAndRefund);
        suite.add(id("class_buff_persistence_authority"),net.goui.cosmicdungeon.playerclass.skill.ClassBuffGameTests::persistenceAndAuthority);
        suite.add(id("class_buff_mercenaries"),net.goui.cosmicdungeon.playerclass.skill.ClassBuffGameTests::mercenaries);
        suite.add(id("charged_player_lightning"),net.goui.cosmicdungeon.playerclass.skill.ChargedClassGameTests::lightning);
        suite.add(id("charged_player_smite"),net.goui.cosmicdungeon.playerclass.skill.ChargedClassGameTests::smite);
        suite.add(id("charged_skill_persistence"),net.goui.cosmicdungeon.playerclass.skill.ChargedClassGameTests::persistence);
        suite.add(id("mercenary_lightning_persistence"),net.goui.cosmicdungeon.mercenary.MercenaryLightningGameTests::persistence);
        suite.add(id("mercenary_lightning_combat"),net.goui.cosmicdungeon.mercenary.MercenaryLightningGameTests::combat);
        suite.add(id("mercenary_judicator_combat"),net.goui.cosmicdungeon.mercenary.MercenaryJudicatorGameTests::combat);
        suite.add(id("mercenary_judicator_progression"),net.goui.cosmicdungeon.mercenary.MercenaryJudicatorGameTests::progression);
        suite.add(id("mercenary_resurrection_eligibility"),net.goui.cosmicdungeon.mercenary.MercenaryResurrectionGameTests::eligibility);
        suite.add(id("mercenary_resurrection_respawn"),net.goui.cosmicdungeon.mercenary.MercenaryResurrectionGameTests::respawn);
        suite.add(id("trade_ownership_balance"),net.goui.cosmicdungeon.npc.tamsin.PartyTradeGameTests::ownershipAndBalance);
        suite.add(id("trade_cancel_disconnect"),net.goui.cosmicdungeon.npc.tamsin.PartyTradeGameTests::cancelAndDisconnect);
        suite.add(id("ownership_drop_paths"),net.goui.cosmicdungeon.item.identity.OwnershipDropGameTests::dropPaths);
        suite.add(id("ownership_pickup"),net.goui.cosmicdungeon.item.identity.OwnershipDropGameTests::ownerPickup);
        suite.add(id("ownership_death_drops"),net.goui.cosmicdungeon.item.identity.OwnershipDropGameTests::deathDrops);
        suite.add(id("party_trade_start"),net.goui.cosmicdungeon.npc.tamsin.PartyTradeGameTests::start);
        suite.add(id("party_trade_completed"),net.goui.cosmicdungeon.npc.tamsin.PartyTradeGameTests::completed);
        suite.add(id("party_trade_full_inventory"),net.goui.cosmicdungeon.npc.tamsin.PartyTradeGameTests::fullInventory);
        suite.add(id("party_trade_outsider_recovery"),net.goui.cosmicdungeon.npc.tamsin.PartyTradeGameTests::outsiderRecoveryHold);
        suite.add(id("allied_wolf_damage"),net.goui.cosmicdungeon.mercenary.AlliedWolfGameTests::damage);
        suite.add(id("allied_wolf_projectiles"),net.goui.cosmicdungeon.mercenary.AlliedWolfGameTests::projectiles);
        suite.add(id("allied_wolf_potions"),net.goui.cosmicdungeon.mercenary.AlliedWolfGameTests::potions);
        suite.add(id("cosmic_spawner_player"),net.goui.cosmicdungeon.playerclass.d1.CosmicSpawnerGameTests::player);
        suite.add(id("cosmic_spawner_mercenary"),net.goui.cosmicdungeon.playerclass.d1.CosmicSpawnerGameTests::mercenary);
        suite.add(id("cosmic_spawner_warning"),net.goui.cosmicdungeon.playerclass.d1.CosmicSpawnerGameTests::warning);
        suite.add(id("dragoon_portable_anvil"), net.goui.cosmicdungeon.playerclass.d1.DragoonAnvilGameTests::repair);
        suite.add(id("venefex_splash_poison"), net.goui.cosmicdungeon.playerclass.skill.VenefexCombatGameTests::splashPoison);
        suite.add(id("venefex_throwable_harm"), h -> net.goui.cosmicdungeon.playerclass.skill.VenefexCombatGameTests.throwableHarm(h,net.goui.cosmicdungeon.potion.ModPotions.THROWABLE_HARM_ID));
        suite.add(id("d1_retired_saved_stacks"), net.goui.cosmicdungeon.item.RetiredStackGameTests::legacy);
        suite.add(id("spawner_editor_sessions"),net.goui.cosmicdungeon.playerclass.d1.SpawnerEditorGameTests::sessions);
        suite.add(id("spawner_editor_access"),net.goui.cosmicdungeon.playerclass.d1.SpawnerEditorGameTests::access);
        suite.add(id("spawner_editor_flags"),net.goui.cosmicdungeon.playerclass.d1.SpawnerEditorGameTests::flags);
        suite.add(id("spawner_equipment_apply"),net.goui.cosmicdungeon.playerclass.d1.SpawnerEquipmentGameTests::applyAndPreserve);
        suite.add(id("spawner_equipment_validation"),net.goui.cosmicdungeon.playerclass.d1.SpawnerEquipmentGameTests::validation);
        suite.add(id("spawner_loot_drafts"),net.goui.cosmicdungeon.playerclass.d1.SpawnerLootGameTests::drafts);
        suite.add(id("spawner_wither_sight"), net.goui.cosmicdungeon.playerclass.d1.SpawnerLootGameTests::witherSight);
        suite.add(id("spawner_loot_outcomes"),net.goui.cosmicdungeon.playerclass.d1.SpawnerLootGameTests::outcomes);
        suite.add(id("spawner_preset_library"),net.goui.cosmicdungeon.playerclass.d1.SpawnerLootGameTests::library);
        suite.add(id("party_health_player"),net.goui.cosmicdungeon.npc.tamsin.PartyHealthGameTests::player);
        suite.add(id("party_health_mercenary"),net.goui.cosmicdungeon.npc.tamsin.PartyHealthGameTests::mercenary);
        suite.add(id("party_resource_eligibility"),net.goui.cosmicdungeon.npc.tamsin.GroupResourceConsentGameTests::eligibility);
        suite.add(id("party_resource_persistence"),net.goui.cosmicdungeon.npc.tamsin.GroupResourceConsentGameTests::persistence);
        suite.add(id("party_inspection_access"),net.goui.cosmicdungeon.npc.tamsin.PartyInspectionGameTests::access);
        suite.add(id("party_inspection_counters"),net.goui.cosmicdungeon.npc.tamsin.PartyInspectionGameTests::counters);
        suite.add(id("metrics_attribution"),net.goui.cosmicdungeon.dungeon.metrics.RunMetricsGameTests::attribution);
        suite.add(id("metrics_lifecycle"),net.goui.cosmicdungeon.dungeon.metrics.RunMetricsGameTests::lifecycle);
        suite.add(id("shared_resource_recovery"),net.goui.cosmicdungeon.crafting.SharedResourceGameTests::recovery);
        suite.add(id("shared_resource_guards"),net.goui.cosmicdungeon.crafting.SharedResourceGameTests::guards);
        suite.add(id("brewing_pouches"),net.goui.cosmicdungeon.crafting.PotionCraftingGameTests::brewingPouches);
        suite.add(id("initial_dungeon_doors"),net.goui.cosmicdungeon.door.InstanceDoorGameTests::initialDoors);
        suite.add(id("potion_recipe_transactions"),net.goui.cosmicdungeon.crafting.PotionCraftingGameTests::transactions);
        suite.add(id("potion_fuel_recovery"),net.goui.cosmicdungeon.crafting.PotionCraftingGameTests::recovery);
        suite.add(id("potion_palette_cursor"),net.goui.cosmicdungeon.crafting.PotionCraftingGameTests::paletteCursor);
        suite.add(id("potion_palette_recovery"),net.goui.cosmicdungeon.crafting.PotionCraftingGameTests::paletteRecovery);
        suite.add(id("potion_palette_actions"),net.goui.cosmicdungeon.crafting.PotionCraftingGameTests::paletteActions);
        suite.add(id("potion_palette_lifecycle"),net.goui.cosmicdungeon.crafting.PotionCraftingGameTests::paletteLifecycle);
        suite.add(id("integration_parties"),net.goui.cosmicdungeon.crafting.PotionCraftingGameTests::integrationParties);
        suite.add(id("integration_finalization"),net.goui.cosmicdungeon.crafting.PotionCraftingGameTests::integrationFinalization);
        suite.add(id("integration_palette_sync"),net.goui.cosmicdungeon.crafting.PotionCraftingGameTests::integrationSync);
        suite.add(id("bogatyr_integration_cost"),net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrIntegrationGameTests::packWorkloads);
        suite.add(id("stack_menu_lifecycle"),net.goui.cosmicdungeon.crafting.PotionStackGameTests::menu);
        suite.add(id("stack_consumption_lifecycle"),net.goui.cosmicdungeon.crafting.PotionStackGameTests::consumption);
        suite.add(id("stack_custody_lifecycle"),net.goui.cosmicdungeon.crafting.PotionStackGameTests::custody);
        suite.add(id("death_inventory_lifecycle"),DeathInventoryGameTests::lifecycle);
        suite.add(id("death_inventory_pickup"),DeathInventoryGameTests::pickup);
        suite.add(id("class_resource_tag_recycling"),net.goui.cosmicdungeon.playerclass.resource.ClassResourceGameTests::generatedTagsAndRecycleGuards);
        suite.add(id("class_resource_lifecycle_persistence"),net.goui.cosmicdungeon.playerclass.resource.ClassResourceGameTests::persistenceDeathAndOnlineLifecycle);
        suite.add(id("supply_requests_consent_bulk"),net.goui.cosmicdungeon.playerclass.resource.SupplyRequestGameTests::consentAndBulk);
        suite.add(id("supply_requests_save_recovery"),net.goui.cosmicdungeon.playerclass.resource.SupplyRequestGameTests::saveRecovery);
        suite.add(id("theurgist_potion_splash_safety"),net.goui.cosmicdungeon.playerclass.theurgist.TheurgistPotionGameTests::splashSafety);
        suite.add(id("theurgist_potion_cloud_attribution"),net.goui.cosmicdungeon.playerclass.theurgist.TheurgistPotionGameTests::cloudAttribution);
        suite.add(id("theurgist_crafting"),net.goui.cosmicdungeon.playerclass.theurgist.TheurgistActionGameTests::crafting);
        suite.add(id("theurgist_player_resurrection"),net.goui.cosmicdungeon.playerclass.theurgist.TheurgistActionGameTests::resurrection);
        suite.add(id("theurgist_revival_recovery"),net.goui.cosmicdungeon.playerclass.theurgist.TheurgistActionGameTests::recovery);
        suite.add(id("bogatyr_native_breeding"),net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrPatrolGameTests::nativeBreeding);
        suite.add(id("bogatyr_retired_commands"),net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrPatrolGameTests::retiredCommands);
        suite.add(id("bogatyr_command_save_recovery"),net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrCommandGameTests::commandSaveRecovery);
        suite.add(id("bogatyr_run_retirement"),net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrCommandGameTests::runRetirement);
        suite.add(id("spawner_independent_owners"),net.goui.cosmicdungeon.playerclass.d1.SpawnerOwnerGameTests::independent);
        suite.add(id("spawner_development_migration"),net.goui.cosmicdungeon.playerclass.d1.SpawnerMigrationGameTests::contexts);
        suite.add(id("wolf_spawn_diagnostics"),net.goui.cosmicdungeon.playerclass.bogatyr.WolfDiagnosticGameTests::admission);
        suite.add(id("loot_native_smelting"),net.goui.cosmicdungeon.playerclass.d1.LootSmeltingGameTests::loot);
        suite.add(id("loot_production_guards"),net.goui.cosmicdungeon.playerclass.d1.LootSmeltingGameTests::production);
        suite.add(id("mob_reward_registry"),net.goui.cosmicdungeon.playerclass.d1.MobRewardGameTests::coverage);
        suite.add(id("mob_reward_death_split_replay"),net.goui.cosmicdungeon.playerclass.d1.MobRewardGameTests::deathAndReplay);
        suite.add(id("mob_reward_eligibility_overrides"),net.goui.cosmicdungeon.playerclass.d1.MobRewardGameTests::eligibilityAndOverrides);
        suite.add(id("bow_rocket_loading"),net.goui.cosmicdungeon.playerclass.d1.BowRocketGameTests::loading);
        suite.add(id("ammo_selection"),net.goui.cosmicdungeon.playerclass.d1.AmmoSelectionGameTests::selection);
        suite.add(id("crossbow_ammo_loading"),net.goui.cosmicdungeon.playerclass.d1.AmmoSelectionGameTests::crossbows);
        suite.add(id("spawner_weapon_interactions"),net.goui.cosmicdungeon.playerclass.d1.SpawnerWeaponGameTests::interactions);
        suite.add(id("bogatyr_repeated_admission"),net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrAdmissionGameTests::repeatedAdmission);
        suite.add(id("bogatyr_duplicate_identity"),net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrAdmissionGameTests::duplicateIdentity);
        suite.add(id("mercenary_wolf_scheduler"),net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrAdmissionGameTests::mercenaryScheduler);
        suite.add(id("bogatyr_recall_stay"),net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrPatrolGameTests::recallStay);
        suite.add(id("bogatyr_patrol_defense"),net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrPatrolGameTests::patrolDefense);
        suite.add(id("bogatyr_pack_persistence"),net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrPatrolGameTests::modePersistence);
        suite.add(id("bogatyr_legacy_modes"),net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrPatrolGameTests::legacyModes);
        suite.add(id("bogatyr_late_load_epoch"),net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrPatrolGameTests::lateLoadEpoch);
        suite.add(id("bogatyr_unknown_anchor"),net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrPatrolGameTests::unknownAnchor);
        suite.add(id("bogatyr_owner_threat_memory"),net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrPatrolGameTests::ownerThreatMemory);
        suite.add(id("bogatyr_native_work_scaling"),net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrPatrolGameTests::workScaling);
        suite.add(id("bogatyr_feed_priority_cap"),net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrFeedGameTests::priorityCap);
        suite.add(id("bogatyr_feed_noop_stock"),net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrFeedGameTests::noOpAndLimited);
        suite.add(id("bogatyr_feed_paired"),net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrFeedGameTests::pairedFeeding);
        suite.add(id("bogatyr_feed_canceled_heal"),net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrFeedGameTests::canceledHeal);
        suite.add(id("bogatyr_feed_authority"),net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrFeedGameTests::actionAuthority);
        suite.add(id("bogatyr_stay_birth"),net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrFeedGameTests::stayBirth);
        suite.add(id("bogatyr_stay_timeout_reload"),net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrFeedGameTests::allyTimeoutReload);
        suite.add(id("set_c_supply_crafting_cap"),net.goui.cosmicdungeon.playerclass.resource.SupplyRequestGameTests::craftingAndCapIntegration);
        suite.add(id("set_c_resurrection_resource_death"),net.goui.cosmicdungeon.playerclass.theurgist.TheurgistActionGameTests::resourceDeathIntegration);
        return suite;
    }

    private static void slotMapping(GameTestHelper helper) {
        var mapping = DungeonInstanceSlots.mapping(DungeonDefinitions.DUNGEON_1, 10);
        helper.assertTrue(mapping.get(DungeonDefinitions.DUNGEON_1.primaryDimension()).equals(DungeonInstanceSlots.primary(10)),
                net.minecraft.network.chat.Component.literal("primary template did not map to slot primary"));
        helper.assertTrue(mapping.get(DungeonDefinitions.DUNGEON_1.dimensions().get(1)).equals(DungeonInstanceSlots.nether(10)),
                net.minecraft.network.chat.Component.literal("linked Nether template did not map to the same logical slot"));
        helper.assertTrue(DungeonInstanceSlots.slotOf(DungeonInstanceSlots.nether(10)).orElse(-1) == 10,
                net.minecraft.network.chat.Component.literal("slot id was not recovered from physical Nether dimension"));
        helper.succeed();
    }

    private static void legacyRunCodec(GameTestHelper helper) {
        String json = """
                {"run_id":1,"dungeon_id":"dungeon_1","selector_dimension":"minecraft:overworld",
                "selector_pos":0,"dungeon_dimension_ids":["cosmicdungeon:dungeon_1"],"state":"ACTIVE",
                "ordered_players":[]}
                """;
        DungeonRunRegistryData.RunRecord decoded = DungeonRunRegistryData.RunRecord.CODEC
                .parse(JsonOps.INSTANCE, JsonParser.parseString(json)).result().orElse(null);
        helper.assertTrue(decoded != null, net.minecraft.network.chat.Component.literal("legacy run record did not decode"));
        helper.assertTrue(decoded.instanceSlot() == 0, net.minecraft.network.chat.Component.literal("legacy run did not receive the migration sentinel slot"));
        helper.succeed();
    }

    private static void farrowsChopTargetCodec(GameTestHelper helper) {
        DungeonReturnTarget expected = new DungeonReturnTarget(UUID.fromString("00000000-0000-0000-0000-000000000001"),
                42L, DungeonInstanceSlots.primary(3).location().toString(), 1.25D, 64.0D, -7.5D, 90.0F, 12.0F);
        var encoded = DungeonReturnTarget.CODEC.encodeStart(JsonOps.INSTANCE, expected).result().orElse(null);
        DungeonReturnTarget decoded = encoded == null ? null
                : DungeonReturnTarget.CODEC.parse(JsonOps.INSTANCE, encoded).result().orElse(null);
        helper.assertTrue(expected.equals(decoded), net.minecraft.network.chat.Component.literal("Farrow's Chop return target did not round-trip"));
        helper.succeed();
    }

    private static void inventoryEscrowCodec(GameTestHelper helper) {
        CompoundTag dungeon = new CompoundTag();
        dungeon.putString("marker", "dungeon");
        CompoundTag outside = new CompoundTag();
        outside.putString("marker", "outside");
        DungeonInventoryEscrowData.Entry expected = new DungeonInventoryEscrowData.Entry(42L,
                UUID.fromString("00000000-0000-0000-0000-000000000002"), dungeon, outside, true);
        var encoded = DungeonInventoryEscrowData.Entry.CODEC.encodeStart(NbtOps.INSTANCE, expected).result().orElse(null);
        DungeonInventoryEscrowData.Entry decoded = encoded == null ? null
                : DungeonInventoryEscrowData.Entry.CODEC.parse(NbtOps.INSTANCE, encoded).result().orElse(null);
        helper.assertTrue(decoded != null && decoded.runId() == expected.runId()
                        && decoded.playerId().equals(expected.playerId()) && decoded.outsideActive()
                        && "dungeon".equals(decoded.dungeonInventory().getString("marker").orElse(""))
                        && "outside".equals(decoded.outsideInventory().getString("marker").orElse("")),
                net.minecraft.network.chat.Component.literal("inventory escrow did not round-trip"));
        helper.succeed();
    }

    private static void startupPlanOnePlayer(GameTestHelper helper) {
        var plan = DungeonStartupSchematicPlan.buildPlan(List.of("pyroclast"));
        assertPlanSize(helper, plan);
        Set<String> groups = new HashSet<>();
        Set<String> blankFiles = new HashSet<>();
        int blankRequests = 0;
        for (var request : plan.requests()) {
            groups.add(request.groupId());
            if (request.logicalSlot() == 1) {
                assertTest(helper, "pyroclast".equals(request.classId()), "one-player slot 1 class changed");
            } else {
                assertTest(helper, DungeonStartupSchematicPlan.BLANK_SLOT_CLASS.equals(request.classId()),
                        "unoccupied one-player slot was not blank");
            }
            if (DungeonStartupSchematicPlan.BLANK_SLOT_CLASS.equals(request.classId())) {
                blankRequests++;
                blankFiles.add(request.schematicFilename());
            }
        }
        assertTest(helper, groups.size() == 6, "one-player plan did not contain six groups");
        assertTest(helper, blankRequests == 30, "one-player plan did not contain 30 blank requests");
        assertTest(helper, blankFiles.equals(Set.of(
                "d1_blankslot.schem", "d1_b1_blankslot.schem", "d1_b2_blankslot.schem",
                "d1_b3_blankslot.schem", "d1_b4_blankslot.schem", "d1_b5_blankslot.schem")),
                "blank-slot filenames did not match all six group prefixes");
        helper.succeed();
    }

    private static void startupPlanFourPlayers(GameTestHelper helper) {
        List<String> classes = List.of("theurgist", "dragoon", "theurgist", "bogatyr");
        var plan = DungeonStartupSchematicPlan.buildPlan(classes);
        assertPlanSize(helper, plan);
        int blanks = 0;
        for (var request : plan.requests()) {
            String expected = request.logicalSlot() <= classes.size()
                    ? classes.get(request.logicalSlot() - 1) : DungeonStartupSchematicPlan.BLANK_SLOT_CLASS;
            assertTest(helper, expected.equals(request.classId()), "four-player class order changed");
            if (DungeonStartupSchematicPlan.BLANK_SLOT_CLASS.equals(request.classId())) blanks++;
        }
        assertTest(helper, blanks == 12, "four-player plan did not contain 12 blank requests");
        helper.succeed();
    }

    private static void startupPlanSixPlayers(GameTestHelper helper) {
        List<String> classes = List.of("pyroclast", "theurgist", "dragoon", "bogatyr", "judicator", "venefex");
        var plan = DungeonStartupSchematicPlan.buildPlan(classes);
        assertPlanSize(helper, plan);
        for (var request : plan.requests()) {
            assertTest(helper, classes.get(request.logicalSlot() - 1).equals(request.classId()),
                    "six-player class order changed");
            assertTest(helper, !DungeonStartupSchematicPlan.BLANK_SLOT_CLASS.equals(request.classId()),
                    "six-player plan unexpectedly used blankslot");
        }
        helper.succeed();
    }

    private static void startupPlanDuplicateClasses(GameTestHelper helper) {
        var plan = DungeonStartupSchematicPlan.buildPlan(List.of(
                "pyroclast", "pyroclast", "pyroclast", "pyroclast", "pyroclast", "pyroclast"));
        assertPlanSize(helper, plan);
        for (int slot = 1; slot <= 6; slot++) {
            int logicalSlot = slot;
            long count = plan.requests().stream().filter(request -> request.logicalSlot() == logicalSlot).count();
            assertTest(helper, count == 6, "duplicate class removed a logical slot request");
        }
        helper.succeed();
    }

    private static void startupDefinitionIntegrity(GameTestHelper helper) {
        List<String> expectedGroups = List.of(
                "d1_start", "d1_b1_chests", "d1_b2_chests",
                "d1_b3_chests", "d1_b4_chests", "d1_b5_chests");
        int[][][] expected = {
                {{694, -59, 65, 0}, {701, -59, 65, 0}, {708, -59, 65, 0},
                        {703, -59, 71, 180}, {696, -59, 71, 180}, {689, -59, 71, 180}},
                {{638, -60, 59, 180}, {638, -59, 59, 180}, {638, -58, 59, 180},
                        {639, -60, 59, 180}, {639, -59, 59, 180}, {639, -58, 59, 180}},
                {{625, -20, 103, 90}, {625, -19, 103, 90}, {625, -18, 103, 90},
                        {625, -20, 102, 90}, {625, -19, 102, 90}, {625, -18, 102, 90}},
                {{627, -1, 116, 180}, {627, 0, 116, 180}, {627, 1, 116, 180},
                        {628, -1, 116, 180}, {628, 0, 116, 180}, {628, 1, 116, 180}},
                {{621, 22, 70, 0}, {613, 22, 70, 0}, {606, 22, 70, 0},
                        {608, 22, 69, 180}, {615, 22, 69, 180}, {622, 22, 69, 180}},
                {{1645, 72, 4210, 270}, {1645, 73, 4210, 270}, {1645, 74, 4210, 270},
                        {1645, 72, 4211, 270}, {1645, 73, 4211, 270}, {1645, 74, 4211, 270}}
        };
        var groups = DungeonStartupSchematicPlan.groups();
        assertTest(helper, groups.size() == 6, "startup definition did not contain six groups");
        Set<net.minecraft.core.BlockPos> destinations = new HashSet<>();
        for (int groupIndex = 0; groupIndex < groups.size(); groupIndex++) {
            var group = groups.get(groupIndex);
            assertTest(helper, expectedGroups.get(groupIndex).equals(group.id()), "startup group order changed");
            assertTest(helper, group.placements().size() == 6, "startup group did not contain six placements");
            for (int slotIndex = 0; slotIndex < 6; slotIndex++) {
                var placement = group.placements().get(slotIndex);
                int[] row = expected[groupIndex][slotIndex];
                assertTest(helper, placement.logicalSlot() == slotIndex + 1, "logical slots were not 1 through 6");
                assertTest(helper, placement.destination().equals(new net.minecraft.core.BlockPos(row[0], row[1], row[2])),
                        "startup destination changed");
                assertTest(helper, placement.rotationDegrees() == row[3], "startup rotation changed");
                assertTest(helper, destinations.add(placement.destination()), "startup destinations were not unique");
            }
        }
        var plan = DungeonStartupSchematicPlan.buildPlan(List.of("pyroclast"));
        assertPlanSize(helper, plan);
        assertTest(helper, plan.requests().stream().allMatch(request -> request.pasteAir()
                        && request.schematicFilename().endsWith(".schem") && request.destination() != null),
                "startup requests did not preserve air, filename, or destination contracts");
        helper.succeed();
    }

    private static void startupPlanPartyCounts(GameTestHelper helper) {
        assertRejected(helper, null, "null party classes were accepted");
        assertRejected(helper, List.of(), "empty party classes were accepted");
        assertRejected(helper, List.of("a", "b", "c", "d", "e", "f", "g"),
                "oversized party classes were silently truncated");
        helper.succeed();
    }

    private static void startupPlanBlankEntry(GameTestHelper helper) {
        var withNull = DungeonStartupSchematicPlan.buildPlan(java.util.Arrays.asList("pyroclast", null));
        var withBlank = DungeonStartupSchematicPlan.buildPlan(List.of("pyroclast", "  "));
        assertPlanSize(helper, withNull);
        assertPlanSize(helper, withBlank);
        assertTest(helper, DungeonStartupSchematicPlan.BLANK_SLOT_CLASS.equals(withNull.normalizedClassSlots().get(1)),
                "null class entry did not normalize to blankslot");
        assertTest(helper, DungeonStartupSchematicPlan.BLANK_SLOT_CLASS.equals(withBlank.normalizedClassSlots().get(1)),
                "blank class entry did not normalize to blankslot");
        helper.succeed();
    }

    private static void classSelectorReadyEligibility(GameTestHelper helper) {
        assertTest(helper, !ClassSelectorTeleportUtil.isReadyEligibleClass(null), "null class was ready-eligible");
        assertTest(helper, !ClassSelectorTeleportUtil.isReadyEligibleClass(""), "blank class was ready-eligible");
        assertTest(helper, !ClassSelectorTeleportUtil.isReadyEligibleClass("none"), "none class was ready-eligible");
        assertTest(helper, !ClassSelectorTeleportUtil.isReadyEligibleClass("unknown"), "unknown class was ready-eligible");
        assertTest(helper, !ClassSelectorTeleportUtil.isReadyEligibleClass("deadeye"), "disabled class was ready-eligible");
        assertTest(helper, ClassSelectorTeleportUtil.isReadyEligibleClass("pyroclast"),
                "playable class was not ready-eligible");
        helper.succeed();
    }

    private static void startupPlanRejectsNone(GameTestHelper helper) {
        assertRejected(helper, List.of("none"), "none class was accepted by startup planning");
        for (int partySize = 1; partySize <= DungeonStartupSchematicPlan.LOGICAL_SLOT_COUNT; partySize++) {
            List<String> classes = java.util.Collections.nCopies(partySize, "pyroclast");
            var plan = DungeonStartupSchematicPlan.buildPlan(classes);
            assertPlanSize(helper, plan);
            assertTest(helper, plan.requests().stream()
                            .noneMatch(request -> request.schematicFilename().endsWith("_none.schem")),
                    "valid startup plan contained a none schematic");
            long blanks = plan.normalizedClassSlots().stream()
                    .filter(DungeonStartupSchematicPlan.BLANK_SLOT_CLASS::equals).count();
            assertTest(helper, blanks == DungeonStartupSchematicPlan.LOGICAL_SLOT_COUNT - partySize,
                    "one-to-six-player blankslot behavior changed");
        }
        helper.succeed();
    }

    private static void assertPlanSize(GameTestHelper helper,
                                       DungeonStartupSchematicPlan.StartupPastePlan plan) {
        assertTest(helper, plan.requests().size() == DungeonStartupSchematicPlan.EXPECTED_OPERATION_COUNT,
                "startup plan did not contain 36 requests");
        for (var group : DungeonStartupSchematicPlan.groups()) {
            long count = plan.requests().stream().filter(request -> request.groupId().equals(group.id())).count();
            assertTest(helper, count == 6, "startup plan group did not contain six requests");
        }
    }

    private static void assertRejected(GameTestHelper helper, List<String> classes, String message) {
        boolean rejected = false;
        try {
            DungeonStartupSchematicPlan.buildPlan(classes);
        } catch (IllegalArgumentException expected) {
            rejected = true;
        }
        assertTest(helper, rejected, message);
    }

    private static void assertTest(GameTestHelper helper, boolean condition, String message) {
        helper.assertTrue(condition, net.minecraft.network.chat.Component.literal(message));
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(CosmicDungeonMod.MOD_ID, path);
    }

}
