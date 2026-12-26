package net.cozy.nukemod.creatures;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.entities.ModEntities;
import net.cozy.nukemod.guide.WastelandGuide;
import net.cozy.nukemod.settlers.Survivor;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * The wasteland's creatures, their spawn eggs and spawn rules. Where they spawn and how often is
 * set in data/nukemod/forge/biome_modifier/wasteland_creatures.json and in the ruin structures.
 */
@Mod.EventBusSubscriber(modid = NukeMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class CreatureTypes {

    private static final DeferredRegister<EntityType<?>> TYPES = ModEntities.ENTITY_TYPES;
    private static final DeferredRegister<Item> EGGS = DeferredRegister.create(ForgeRegistries.ITEMS, NukeMod.MOD_ID);

    public static final RegistryObject<EntityType<RadroachEntity>> RADROACH = TYPES.register("radroach",
            () -> EntityType.Builder.of(RadroachEntity::new, MobCategory.MONSTER).sized(0.6f, 0.35f).clientTrackingRange(8).build("radroach"));
    public static final RegistryObject<EntityType<MutantHoundEntity>> MUTANT_HOUND = TYPES.register("mutant_hound",
            () -> EntityType.Builder.of(MutantHoundEntity::new, MobCategory.MONSTER).sized(0.7f, 0.85f).clientTrackingRange(10).build("mutant_hound"));
    public static final RegistryObject<EntityType<GlowingOneEntity>> GLOWING_ONE = TYPES.register("glowing_one",
            () -> EntityType.Builder.of(GlowingOneEntity::new, MobCategory.MONSTER).sized(0.6f, 1.95f).clientTrackingRange(10).build("glowing_one"));
    public static final RegistryObject<EntityType<WastelandRaider>> RAIDER = TYPES.register("raider",
            () -> EntityType.Builder.of(WastelandRaider::new, MobCategory.MONSTER).sized(0.6f, 1.95f).clientTrackingRange(10).build("raider"));
    public static final RegistryObject<EntityType<GlassScorpionEntity>> GLASS_SCORPION = TYPES.register("glass_scorpion",
            () -> EntityType.Builder.of(GlassScorpionEntity::new, MobCategory.MONSTER).sized(1.3f, 0.9f).clientTrackingRange(10).build("glass_scorpion"));
    public static final RegistryObject<EntityType<BogLurkerEntity>> BOG_LURKER = TYPES.register("bog_lurker",
            () -> EntityType.Builder.of(BogLurkerEntity::new, MobCategory.MONSTER).sized(1.4f, 1.1f).clientTrackingRange(10).build("bog_lurker"));
    public static final RegistryObject<EntityType<CinderGhoulEntity>> CINDER_GHOUL = TYPES.register("cinder_ghoul",
            () -> EntityType.Builder.of(CinderGhoulEntity::new, MobCategory.MONSTER).sized(0.6f, 1.95f).fireImmune().clientTrackingRange(10).build("cinder_ghoul"));
    public static final RegistryObject<EntityType<MoleRatEntity>> MOLE_RAT = TYPES.register("mole_rat",
            () -> EntityType.Builder.of(MoleRatEntity::new, MobCategory.MONSTER).sized(0.8f, 0.7f).clientTrackingRange(8).build("mole_rat"));
    public static final RegistryObject<EntityType<CaveGhoulEntity>> CAVE_GHOUL = TYPES.register("cave_ghoul",
            () -> EntityType.Builder.of(CaveGhoulEntity::new, MobCategory.MONSTER).sized(0.6f, 1.95f).clientTrackingRange(10).build("cave_ghoul"));
    public static final RegistryObject<EntityType<DreadclawEntity>> DREADCLAW = TYPES.register("dreadclaw",
            () -> EntityType.Builder.of(DreadclawEntity::new, MobCategory.MONSTER).sized(1.4f, 2.8f).clientTrackingRange(10).build("dreadclaw"));
    public static final RegistryObject<EntityType<SewerGatorEntity>> SEWER_GATOR = TYPES.register("sewer_gator",
            () -> EntityType.Builder.of(SewerGatorEntity::new, MobCategory.MONSTER).sized(1.2f, 0.8f).clientTrackingRange(10).build("sewer_gator"));
    public static final RegistryObject<EntityType<SentryBotEntity>> SENTRY_BOT = TYPES.register("sentry_bot",
            () -> EntityType.Builder.of(SentryBotEntity::new, MobCategory.MONSTER).sized(0.95f, 1.85f).clientTrackingRange(8).build("sentry_bot"));
    public static final RegistryObject<EntityType<CraneEntity>> CRANE = TYPES.register("silas_crane",
            () -> EntityType.Builder.of(CraneEntity::new, MobCategory.MONSTER).sized(1.2f, 2.8f).fireImmune().clientTrackingRange(12).build("silas_crane"));
    public static final RegistryObject<EntityType<SuperMutantEntity>> SUPER_MUTANT = TYPES.register("super_mutant",
            () -> EntityType.Builder.of(SuperMutantEntity::new, MobCategory.MONSTER).sized(1.1f, 2.5f).clientTrackingRange(10).build("super_mutant"));
    public static final RegistryObject<EntityType<MutantBomberEntity>> MUTANT_BOMBER = TYPES.register("mutant_bomber",
            () -> EntityType.Builder.of(MutantBomberEntity::new, MobCategory.MONSTER).sized(1.1f, 2.5f).clientTrackingRange(10).build("mutant_bomber"));
    public static final RegistryObject<EntityType<MutantBehemothEntity>> MUTANT_BEHEMOTH = TYPES.register("mutant_behemoth",
            () -> EntityType.Builder.of(MutantBehemothEntity::new, MobCategory.MONSTER).sized(2.4f, 4.9f).clientTrackingRange(12).build("mutant_behemoth"));
    public static final RegistryObject<EntityType<Survivor>> SURVIVOR = TYPES.register("survivor",
            () -> EntityType.Builder.<Survivor>of(Survivor::new, MobCategory.MISC).sized(0.6f, 1.95f).clientTrackingRange(10).build("survivor"));
    public static final RegistryObject<EntityType<WastelandGuide>> GUIDE = TYPES.register("guide",
            () -> EntityType.Builder.of(WastelandGuide::new, MobCategory.MISC).sized(0.6f, 1.95f).fireImmune().noSave().clientTrackingRange(10).build("guide"));

    static {
        egg("smart_zombie", ModEntities.SMART_ZOMBIE, 0x5C4A3A, 0xD8C83A);
        egg("radroach", RADROACH, 0x5A2E14, 0xB07040);
        egg("mutant_hound", MUTANT_HOUND, 0x5E564E, 0xB02020);
        egg("glowing_one", GLOWING_ONE, 0x6E8A2A, 0xCCFF44);
        egg("raider", RAIDER, 0x3B2A1E, 0xA02020);
        egg("glass_scorpion", GLASS_SCORPION, 0x685434, 0x60D67C);
        egg("bog_lurker", BOG_LURKER, 0x5C623A, 0xBEFF3C);
        egg("cinder_ghoul", CINDER_GHOUL, 0x1E1A18, 0xFF7A1E);
        egg("mole_rat", MOLE_RAT, 0xC4927F, 0x8C4A44);
        egg("cave_ghoul", CAVE_GHOUL, 0x9A9094, 0xB07878);
        egg("dreadclaw", DREADCLAW, 0x68563C, 0xFAAA1E);
        egg("sewer_gator", SEWER_GATOR, 0x4A5C3A, 0xBEF03C);
        egg("sentry_bot", SENTRY_BOT, 0xCDD4DC, 0x3460BE);
        egg("silas_crane", CRANE, 0xE2B034, 0x1E1C20);
        egg("super_mutant", SUPER_MUTANT, 0x7E8E48, 0x4A3424);
        egg("mutant_bomber", MUTANT_BOMBER, 0x969646, 0xB02C20);
        egg("mutant_behemoth", MUTANT_BEHEMOTH, 0x687C46, 0xB22C22);
        egg("survivor", SURVIVOR, 0x6B5A3E, 0x4F9A5A);
        egg("guide", GUIDE, 0x22304E, 0xB02A2E);
    }

    private CreatureTypes() {
    }

    public static void register(IEventBus eventBus) {
        EGGS.register(eventBus);
    }

    public static void egg(String name, RegistryObject<? extends EntityType<? extends net.minecraft.world.entity.Mob>> type,
                            int background, int spots) {
        EGGS.register(name + "_spawn_egg", () -> new ForgeSpawnEggItem(type, background, spots, new Item.Properties()));
    }

    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(RADROACH.get(), RadroachEntity.createAttributes().build());
        event.put(MUTANT_HOUND.get(), MutantHoundEntity.createAttributes().build());
        event.put(GLOWING_ONE.get(), GlowingOneEntity.createAttributes().build());
        event.put(RAIDER.get(), WastelandRaider.createAttributes().build());
        event.put(GLASS_SCORPION.get(), GlassScorpionEntity.createAttributes().build());
        event.put(BOG_LURKER.get(), BogLurkerEntity.createAttributes().build());
        event.put(CINDER_GHOUL.get(), CinderGhoulEntity.createAttributes().build());
        event.put(MOLE_RAT.get(), MoleRatEntity.createAttributes().build());
        event.put(CAVE_GHOUL.get(), CaveGhoulEntity.createAttributes().build());
        event.put(DREADCLAW.get(), DreadclawEntity.createAttributes().build());
        event.put(SEWER_GATOR.get(), SewerGatorEntity.createAttributes().build());
        event.put(SENTRY_BOT.get(), SentryBotEntity.createAttributes().build());
        event.put(CRANE.get(), CraneEntity.createAttributes().build());
        event.put(SUPER_MUTANT.get(), SuperMutantEntity.createAttributes().build());
        event.put(MUTANT_BOMBER.get(), MutantBomberEntity.createAttributes().build());
        event.put(MUTANT_BEHEMOTH.get(), MutantBehemothEntity.createAttributes().build());
        event.put(SURVIVOR.get(), Survivor.createAttributes().build());
        event.put(GUIDE.get(), WastelandGuide.createAttributes().build());
    }

    @SubscribeEvent
    public static void onSpawnPlacements(SpawnPlacementRegisterEvent event) {
        event.register(RADROACH.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                RadroachEntity::canSpawn, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(MUTANT_HOUND.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(GLOWING_ONE.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(RAIDER.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WastelandRaider::canSpawn, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(GLASS_SCORPION.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                RegionSpawning.rule(GlassScorpionEntity.class), SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(BOG_LURKER.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                RegionSpawning.rule(BogLurkerEntity.class), SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(CINDER_GHOUL.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                RegionSpawning.rule(CinderGhoulEntity.class), SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(MOLE_RAT.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                UndergroundSpawning.rule(MoleRatEntity.class, 60, 32), SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(CAVE_GHOUL.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                UndergroundSpawning.rule(CaveGhoulEntity.class, 50, 40), SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(DREADCLAW.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                UndergroundSpawning.rule(DreadclawEntity.class, 20, 96), SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(SEWER_GATOR.get(), SpawnPlacements.Type.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(SENTRY_BOT.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(SUPER_MUTANT.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                SuperMutantEntity::canSpawn, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(MUTANT_BOMBER.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                SuperMutantEntity::canSpawn, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(MUTANT_BEHEMOTH.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                SuperMutantEntity::canSpawn, SpawnPlacementRegisterEvent.Operation.REPLACE);
    }

    @SubscribeEvent
    public static void onCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            EGGS.getEntries().forEach(event::accept);
        }
    }
}
