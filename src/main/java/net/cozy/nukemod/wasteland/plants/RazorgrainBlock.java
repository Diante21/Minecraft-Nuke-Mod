package net.cozy.nukemod.wasteland.plants;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Grain with blades. Once ripe it cuts players and monsters who walk through it without leggings. */
public class RazorgrainBlock extends MutatedCropBlock {

    private static final float DAMAGE = 1;

    public RazorgrainBlock(Properties properties) {
        super(properties, () -> WastelandPlants.RAZORGRAIN_SEEDS.get());
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        super.entityInside(state, level, pos, entity);
        if (level.isClientSide || !isMaxAge(state) || !(entity instanceof Player || entity instanceof Enemy)) return;
        boolean moved = Math.abs(entity.getX() - entity.xOld) > 0.003 || Math.abs(entity.getZ() - entity.zOld) > 0.003;
        if (moved && ((LivingEntity) entity).getItemBySlot(EquipmentSlot.LEGS).isEmpty()) {
            entity.hurt(new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                    .getHolderOrThrow(WastelandPlants.RAZORGRAIN_CUT)), DAMAGE);
        }
    }
}
