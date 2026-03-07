package net.cozy.nukemod.item.custom;

import net.cozy.nukemod.block.UraniumBlocks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.Map;

public class ChiselItem extends Item {

    private static final Map<Block, Block> CHISELABLE_BLOCKS_MAP = Map.of(
            Blocks.STONE, Blocks.STONE_BRICKS,
            Blocks.END_STONE, Blocks.END_STONE_BRICKS,
            Blocks.DEEPSLATE, Blocks.DEEPSLATE_BRICKS,

            UraniumBlocks.URANIUM_BLOCK.get(), UraniumBlocks.URANIUM_BRICK_BLOCK.get()
    );

    private static final Map<Block, Block> UNCHISELABLE_BLOCKS_MAP = Map.of(
            Blocks.STONE_BRICKS, Blocks.STONE,
            Blocks.END_STONE_BRICKS, Blocks.END_STONE,
            Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE,
            UraniumBlocks.URANIUM_BRICK_BLOCK.get(), UraniumBlocks.URANIUM_BLOCK.get()
    );

    // Constructor for the ChiselItem, which takes in item properties and passes them to the superclass constructor
    public ChiselItem(Properties pProperties) {
        super(pProperties);
    }


    @Override
    public InteractionResult useOn(UseOnContext pContext) {
        Level level = pContext.getLevel();
        Block clickedBlock = level.getBlockState(pContext.getClickedPos()).getBlock();

        if (CHISELABLE_BLOCKS_MAP.containsKey(clickedBlock)) {
            Block chiseledBlock = CHISELABLE_BLOCKS_MAP.get(clickedBlock);
            if (!level.isClientSide()) {
                level.setBlock(pContext.getClickedPos(), chiseledBlock.defaultBlockState(), 3);

                // Damage the chisel (server side). Use the 1.20.1 signature: hurtAndBreak(int, LivingEntity, Consumer)
                if (pContext.getPlayer() instanceof ServerPlayer serverPlayer) {
                    pContext.getItemInHand().hurtAndBreak(1, serverPlayer, p -> {
                    });
                }
                level.playSound(null, pContext.getClickedPos(), SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS);
            }
            return InteractionResult.SUCCESS;
        }
        else if(UNCHISELABLE_BLOCKS_MAP.containsKey(clickedBlock)) {
            Block unchiseledBlock = UNCHISELABLE_BLOCKS_MAP.get(clickedBlock);
            if (!level.isClientSide()) {
                level.setBlock(pContext.getClickedPos(), unchiseledBlock.defaultBlockState(), 3);

                // Damage the chisel (server side). Use the 1.20.1 signature: hurtAndBreak(int, LivingEntity, Consumer)
                if (pContext.getPlayer() instanceof ServerPlayer serverPlayer) {
                    pContext.getItemInHand().hurtAndBreak(1, serverPlayer, p -> {
                    });
                }
            }
            return InteractionResult.SUCCESS;
        }

        return super.useOn(pContext);
    }

}

