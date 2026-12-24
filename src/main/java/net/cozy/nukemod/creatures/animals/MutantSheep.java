package net.cozy.nukemod.creatures.animals;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.cozy.nukemod.wasteland.plants.WastelandPlants;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;

/** Behaves like a sheep, but drops rad mutton, only breeds with its own kind, and has sickly wool. */
public class MutantSheep extends Sheep {

    private static final DyeColor[] WOOL = {DyeColor.LIGHT_GRAY, DyeColor.LIGHT_GRAY, DyeColor.GRAY,
            DyeColor.BROWN, DyeColor.GREEN, DyeColor.LIME};

    public MutantSheep(EntityType<? extends MutantSheep> type, Level level) {
        super(type, level);
    }

    static DyeColor randomWool(RandomSource random) {
        return WOOL[random.nextInt(WOOL.length)];
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        setColor(randomWool(level.getRandom()));
        return result;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new TemptGoal(this, 1.1, Ingredient.of(WastelandPlants.RAZORGRAIN.get()), false));
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return super.isFood(stack) || stack.is(WastelandPlants.RAZORGRAIN.get());
    }

    @Override
    public Sheep getBreedOffspring(ServerLevel level, AgeableMob partner) {
        MutantSheep lamb = MutantAnimals.SHEEP.get().create(level);
        if (lamb != null) lamb.setColor(random.nextBoolean() ? getColor() : ((Sheep) partner).getColor());
        return lamb;
    }

    // The normal sheep's tables, one per wool color, would drop clean mutton
    @Override
    public ResourceLocation getDefaultLootTable() {
        return getType().getDefaultLootTable();
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean hitByPlayer) {
        super.dropCustomDeathLoot(source, looting, hitByPlayer);
        if (!isSheared()) {
            spawnAtLocation(ForgeRegistries.ITEMS.getValue(new ResourceLocation(getColor().getName() + "_wool")));
        }
    }
}
