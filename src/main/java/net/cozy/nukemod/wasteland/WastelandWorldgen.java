package net.cozy.nukemod.wasteland;

import com.mojang.serialization.Codec;
import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.wasteland.caves.IrradiatedCaves;
import net.cozy.nukemod.wasteland.plants.WastelandPlants;
import net.cozy.nukemod.wasteland.regions.RegionBiomeSource;
import net.cozy.nukemod.wasteland.regions.RegionBlocks;
import net.cozy.nukemod.wasteland.regions.RegionDetailFeature;
import net.cozy.nukemod.wasteland.regions.RegionGroundFeature;
import net.cozy.nukemod.wasteland.ruins.HighwayFeature;
import net.cozy.nukemod.wasteland.ruins.LandmarkPiece;
import net.cozy.nukemod.wasteland.ruins.LandmarkStructure;
import net.cozy.nukemod.wasteland.ruins.MetroPiece;
import net.cozy.nukemod.wasteland.ruins.SewerPiece;
import net.cozy.nukemod.wasteland.ruins.RegionSiteFeature;
import net.cozy.nukemod.wasteland.ruins.RuinPiece;
import net.cozy.nukemod.wasteland.ruins.RuinsStructure;
import net.cozy.nukemod.wasteland.ruins.SettlementPathPiece;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.common.world.BiomeModifier;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Registers everything that changes how new land is generated. */
public final class WastelandWorldgen {

    private static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(ForgeRegistries.FEATURES, NukeMod.MOD_ID);
    private static final DeferredRegister<Codec<? extends BiomeModifier>> MODIFIERS =
            DeferredRegister.create(ForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS, NukeMod.MOD_ID);

    public static final RegistryObject<DeadTreeFeature> DEAD_TREE =
            FEATURES.register("dead_tree", DeadTreeFeature::new);
    public static final RegistryObject<ScorchedGroundFeature> SCORCHED_GROUND =
            FEATURES.register("scorched_ground", ScorchedGroundFeature::new);

    public static final RegistryObject<CraterFeature> CRATER =
            FEATURES.register("crater", CraterFeature::new);
    public static final RegistryObject<HighwayFeature> HIGHWAY =
            FEATURES.register("highway", HighwayFeature::new);

    public static final RegistryObject<RegionGroundFeature> REGION_GROUND = FEATURES.register("region_ground", RegionGroundFeature::new);
    public static final RegistryObject<RegionDetailFeature> REGION_DETAILS = FEATURES.register("region_details", RegionDetailFeature::new);
    public static final RegistryObject<RegionSiteFeature> REGION_SITE = FEATURES.register("region_site", RegionSiteFeature::new);

    private static final DeferredRegister<Codec<? extends BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, NukeMod.MOD_ID);
    public static final RegistryObject<Codec<RegionBiomeSource>> REGIONS = BIOME_SOURCES.register("regions", () -> RegionBiomeSource.CODEC);

    public static final RegistryObject<Codec<DeadVegetationBiomeModifier>> DEAD_VEGETATION =
            MODIFIERS.register("dead_vegetation", () -> DeadVegetationBiomeModifier.CODEC);

    private static final DeferredRegister<StructureType<?>> STRUCTURES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, NukeMod.MOD_ID);
    private static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, NukeMod.MOD_ID);

    public static final RegistryObject<StructureType<RuinsStructure>> RUINS =
            STRUCTURES.register("ruins", () -> () -> RuinsStructure.CODEC);
    public static final RegistryObject<StructurePieceType> RUIN_PIECE =
            PIECES.register("ruin", () -> (StructurePieceType.ContextlessType) RuinPiece::new);

    public static final RegistryObject<StructurePieceType> METRO_PIECE =
            PIECES.register("metro", () -> (StructurePieceType.ContextlessType) MetroPiece::new);
    public static final RegistryObject<StructurePieceType> SEWER_PIECE =
            PIECES.register("sewer", () -> (StructurePieceType.ContextlessType) SewerPiece::new);

    public static final RegistryObject<StructureType<LandmarkStructure>> LANDMARK =
            STRUCTURES.register("landmark", () -> () -> LandmarkStructure.CODEC);
    public static final RegistryObject<StructurePieceType> LANDMARK_PIECE =
            PIECES.register("landmark", () -> (StructurePieceType.ContextlessType) LandmarkPiece::new);
    public static final RegistryObject<StructurePieceType> SETTLEMENT_PATH_PIECE =
            PIECES.register("settlement_path", () -> (StructurePieceType.ContextlessType) SettlementPathPiece::new);

    private WastelandWorldgen() {
    }

    public static void register(IEventBus eventBus) {
        FEATURES.register(eventBus);
        BIOME_SOURCES.register(eventBus);
        RegionBlocks.register(eventBus);
        IrradiatedCaves.register(eventBus);
        WastelandPlants.register(eventBus);
        MODIFIERS.register(eventBus);
        STRUCTURES.register(eventBus);
        PIECES.register(eventBus);
    }
}
