package net.cozy.nukemod.creatures.animals;

import net.cozy.nukemod.wasteland.plants.WastelandPlants;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

/** Behaves like a chicken, but lays rad eggs, drops rad chicken and only breeds with its own kind. */
public class MutantChicken extends Chicken {

    public MutantChicken(EntityType<? extends MutantChicken> type, Level level) {
        super(type, level);
    }

    @Override
    public void aiStep() {
        // Lays just before the normal chicken code would, so that never drops a clean egg
        if (!level().isClientSide && isAlive() && !isBaby() && !isChickenJockey() && eggTime <= 1) {
            playSound(SoundEvents.CHICKEN_EGG, 1.0f, (random.nextFloat() - random.nextFloat()) * 0.2f + 1.0f);
            spawnAtLocation(RadFoods.RAD_EGG.get());
            gameEvent(GameEvent.ENTITY_PLACE);
            eggTime = random.nextInt(6000) + 6000;
        }
        super.aiStep();
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new TemptGoal(this, 1.1, Ingredient.of(WastelandPlants.RAZORGRAIN_SEEDS.get()), false));
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return super.isFood(stack) || stack.is(WastelandPlants.RAZORGRAIN_SEEDS.get());
    }

    @Override
    public Chicken getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return MutantAnimals.CHICKEN.get().create(level);
    }
}
