package net.cozy.nukemod.wasteland;

import com.mojang.serialization.Codec;
import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.wasteland.ruins.RuinPiece;
import net.cozy.nukemod.wasteland.ruins.RuinsStructure;
import net.minecraft.core.registries.Registries;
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

    private WastelandWorldgen() {
    }

    public static void register(IEventBus eventBus) {
        FEATURES.register(eventBus);
        MODIFIERS.register(eventBus);
        STRUCTURES.register(eventBus);
        PIECES.register(eventBus);
    }
}
