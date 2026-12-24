package net.cozy.nukemod.datagen;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.block.UraniumBlocks;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.cozy.nukemod.wasteland.plants.MutfruitBushBlock;
import net.cozy.nukemod.wasteland.plants.WastelandPlants;
import net.cozy.nukemod.wasteland.caves.GlowThreadsBlock;
import net.cozy.nukemod.wasteland.caves.IrradiatedCaves;
import net.cozy.nukemod.wasteland.regions.RegionBlocks;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.cozy.nukemod.reactor.ReactorBlock;
import net.cozy.nukemod.reactor.ReactorTypes;
import net.minecraft.data.PackOutput;

import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.model.generators.BlockModelBuilder;
import net.minecraftforge.client.model.generators.BlockStateProvider;
import net.minecraftforge.client.model.generators.ConfiguredModel;
import net.minecraftforge.client.model.generators.ModelFile;
import net.minecraftforge.client.model.generators.MultiPartBlockStateBuilder;
import net.minecraftforge.common.data.ExistingFileHelper;
import net.minecraftforge.registries.RegistryObject;

import java.util.Collections;
import java.util.List;

// This class is responsible for generating block states and models for our mod's blocks
public class ModBlockStateProvider extends BlockStateProvider {
    public ModBlockStateProvider(PackOutput output, ExistingFileHelper helper) {
        super(output, NukeMod.MOD_ID, helper);
    }

    @Override
    protected void registerStatesAndModels() {
        blockWithItem(UraniumBlocks.URANIUM_BLOCK);
        blockWithItem(UraniumBlocks.URANIUM_BRICK_BLOCK);
        blockWithItem(UraniumBlocks.RADIOACTIVE_URANIUM_ORE);

        // Ores
        blockWithItem(UraniumBlocks.URANIUM_ORE);
        blockWithItem(UraniumBlocks.URANIUM_DEEPSLATE_ORE);

        WastelandMaterials.BLOCKS.getEntries().stream().filter(block -> block != WastelandMaterials.ASH).forEach(this::blockWithItem);
        simpleBlockWithItem(WastelandMaterials.ASH.get(), models().withExistingParent("ash", mcLoc("block/snow_height2"))
                .texture("texture", modLoc("block/ash")).texture("particle", modLoc("block/ash")));

        reactor();
        regions();
        plants();
        caves();
    }

    private void caves() {
        veined(IrradiatedCaves.STONE, "stone");
        veined(IrradiatedCaves.DEEPSLATE, "deepslate");
        blockWithItem(IrradiatedCaves.CRYSTAL_BLOCK);
        directionalBlock(IrradiatedCaves.CRYSTAL.get(), models().cross("rad_crystal", modLoc("block/rad_crystal")).renderType("cutout"));
        getVariantBuilder(IrradiatedCaves.GLOW_THREADS.get()).forAllStates(state -> {
            String name = state.getValue(GlowThreadsBlock.TIP) ? "glow_threads_tip" : "glow_threads";
            return ConfiguredModel.builder().modelFile(models().cross(name, modLoc("block/" + name)).renderType("cutout")).build();
        });
        for (String flat : List.of("rad_crystal", "glow_threads_tip")) {
            itemModels().withExistingParent(flat.replace("_tip", ""), mcLoc("item/generated")).texture("layer0", modLoc("block/" + flat));
        }
    }

    // Ordinary rock with glowing cracks. Three kinds, each turned four ways, so they don't repeat.
    private void veined(RegistryObject<Block> block, String rock) {
        String name = block.getId().getPath();
        int[] weights = {3, 2, 1}, glow = {9, 12, 15};
        ConfiguredModel.Builder<?> all = ConfiguredModel.builder();
        for (int i = 0; i < 3; i++) {
            ModelFile model = veined(i == 0 ? name : name + "_" + i, rock, "irradiated_veins_" + i, glow[i]);
            for (int turn = 0; turn < 4; turn++) {
                all = all.modelFile(model).rotationY(turn * 90).weight(weights[i]);
                if (i < 2 || turn < 3) all = all.nextModel();
            }
        }
        getVariantBuilder(block.get()).partialState().setModels(all.build());
        simpleBlockItem(block.get(), models().getExistingFile(modLoc("block/" + name + "_2")));
    }

    private ModelFile veined(String name, String rock, String veins, int glow) {
        BlockModelBuilder model = models().withExistingParent(name, mcLoc("block/block")).renderType("cutout")
                .texture("particle", mcLoc("block/" + rock)).texture("rock", mcLoc("block/" + rock)).texture("veins", modLoc("block/" + veins));
        model.element().allFaces((side, face) -> face.texture("#rock").cullface(side)).end();
        model.element().shade(false).allFaces((side, face) -> face.texture("#veins").cullface(side).emissivity(glow, glow).ao(false)).end();
        return model;
    }

    private void plants() {
        simpleBlock(WastelandPlants.GLOWING_MUSHROOM.get(), models().cross("glowing_mushroom", modLoc("block/glowing_mushroom")).renderType("cutout"));
        mushroomBlock(WastelandPlants.MUSHROOM_CAP);
        mushroomBlock(WastelandPlants.MUSHROOM_STEM);
        stages(WastelandPlants.RAZORGRAIN_CROP, CropBlock.AGE, true);
        stages(WastelandPlants.TATO_CROP, CropBlock.AGE, true);
        stages(WastelandPlants.MUTFRUIT_BUSH, MutfruitBushBlock.AGE, false);
    }

    // Four pictures, however many ages there are. The last one is only for ripe plants.
    private void stages(RegistryObject<Block> plant, IntegerProperty age, boolean crop) {
        int ripe = Collections.max(age.getPossibleValues());
        getVariantBuilder(plant.get()).forAllStates(state -> {
            int stage = state.getValue(age) * 3 / ripe;
            String name = plant.getId().getPath() + "_stage" + stage;
            ResourceLocation texture = modLoc("block/" + name);
            ModelFile model = crop ? models().crop(name, texture).renderType("cutout") : models().cross(name, texture).renderType("cutout");
            return ConfiguredModel.builder().modelFile(model).build();
        });
    }

    // Skin on the outside of a giant mushroom, flesh where it was cut
    private void mushroomBlock(RegistryObject<Block> block) {
        String name = block.getId().getPath();
        ModelFile skin = face(name, "block/" + name), flesh = face("glowing_mushroom_inside", "block/glowing_mushroom_inside");
        MultiPartBlockStateBuilder parts = getMultipartBuilder(block.get());
        for (Direction side : Direction.values()) {
            int x = side == Direction.UP ? 270 : side == Direction.DOWN ? 90 : 0;
            int y = side.getAxis().isVertical() ? 0 : ((int) side.toYRot() + 180) % 360;
            BooleanProperty property = PipeBlock.PROPERTY_BY_DIRECTION.get(side);
            parts.part().modelFile(skin).rotationX(x).rotationY(y).uvLock(true).addModel().condition(property, true).end();
            parts.part().modelFile(flesh).rotationX(x).rotationY(y).addModel().condition(property, false).end();
        }
        simpleBlockItem(block.get(), models().cubeAll(name + "_inventory", modLoc("block/" + name)));
    }

    private ModelFile face(String name, String texture) {
        return models().singleTexture(name, mcLoc("block/template_single_face"), modLoc(texture));
    }

    private void regions() {
        blockWithItem(RegionBlocks.GLASSED_SAND);
        blockWithItem(RegionBlocks.TOXIC_SLUDGE);
        blockWithItem(RegionBlocks.CHARRED_SOIL);
        ResourceLocation bark = modLoc("block/charred_log");
        pillar(RegionBlocks.CHARRED_LOG, bark, modLoc("block/charred_log_top"));
        pillar(RegionBlocks.CHARRED_WOOD, bark, bark);
        pillar(RegionBlocks.SMOLDERING_LOG, modLoc("block/smoldering_log"), modLoc("block/smoldering_log_top"));
        pillar(RegionBlocks.WASTE_BARREL, modLoc("block/waste_barrel_side"), modLoc("block/waste_barrel_top"));
        fenceBlock((FenceBlock) RegionBlocks.CHARRED_FENCE.get(), bark);
        simpleBlockItem(RegionBlocks.CHARRED_FENCE.get(), models().fenceInventory("charred_fence_inventory", bark));
    }

    private void pillar(RegistryObject<Block> block, ResourceLocation side, ResourceLocation end) {
        axisBlock((RotatedPillarBlock) block.get(), side, end);
        simpleBlockItem(block.get(), models().getExistingFile(block.getId()));
    }

    private void reactor() {
        ModelFile off = reactorModel("breeder_reactor", "front");
        ModelFile running = reactorModel("breeder_reactor_on", "front_on");
        ModelFile overheating = reactorModel("breeder_reactor_hot", "front_hot");
        horizontalBlock(ReactorTypes.REACTOR.get(), state -> state.getValue(ReactorBlock.OVERHEATING) ? overheating
                : state.getValue(ReactorBlock.LIT) ? running : off);
        simpleBlockItem(ReactorTypes.REACTOR.get(), off);
    }

    private ModelFile reactorModel(String name, String front) {
        return models().orientable(name, modLoc("block/breeder_reactor_side"), modLoc("block/breeder_reactor_" + front),
                modLoc("block/breeder_reactor_top"));
    }

    // Helper method to generate block states and models for a block that drops itself
    public void blockWithItem(RegistryObject<Block> blockRegistryObject) {
        simpleBlockWithItem(blockRegistryObject.get(), cubeAll(blockRegistryObject.get()));
    }

}
