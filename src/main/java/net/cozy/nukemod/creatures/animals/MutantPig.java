package net.cozy.nukemod.creatures.animals;

import net.cozy.nukemod.wasteland.plants.WastelandPlants;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

/** Behaves like a pig, but drops rad pork and only breeds with its own kind. */
public class MutantPig extends Pig {

    public MutantPig(EntityType<? extends MutantPig> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new TemptGoal(this, 1.1, Ingredient.of(WastelandPlants.TATO.get()), false));
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return super.isFood(stack) || stack.is(WastelandPlants.TATO.get());
    }

    @Override
    public Pig getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return MutantAnimals.PIG.get().create(level);
    }
}
