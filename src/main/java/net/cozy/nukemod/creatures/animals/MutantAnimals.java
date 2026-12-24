package net.cozy.nukemod.creatures.animals;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.creatures.CreatureTypes;
import net.cozy.nukemod.entities.ModEntities;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

/** The peaceful mutant farm animals. {@link AnimalMutation} puts them in place of the normal ones. */
@Mod.EventBusSubscriber(modid = NukeMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class MutantAnimals {

    public static final RegistryObject<EntityType<MutantCow>> COW = animal("mutant_cow", MutantCow::new, 0.9f, 1.4f);
    public static final RegistryObject<EntityType<MutantSheep>> SHEEP = animal("mutant_sheep", MutantSheep::new, 0.9f, 1.3f);
    public static final RegistryObject<EntityType<MutantPig>> PIG = animal("mutant_pig", MutantPig::new, 0.9f, 0.9f);
    public static final RegistryObject<EntityType<MutantChicken>> CHICKEN = animal("mutant_chicken", MutantChicken::new, 0.4f, 0.7f);

    public static final RegistryObject<EntityType<ThrownRadEgg>> THROWN_RAD_EGG = ModEntities.ENTITY_TYPES.register("rad_egg",
            () -> EntityType.Builder.<ThrownRadEgg>of(ThrownRadEgg::new, MobCategory.MISC).sized(0.25f, 0.25f)
                    .clientTrackingRange(4).updateInterval(10).build("rad_egg"));

    private MutantAnimals() {
    }

    /** Loads this class, which registers everything in it. */
    public static void register() {
        CreatureTypes.egg("mutant_cow", COW, 0x4A4632, 0x9BE03A);
        CreatureTypes.egg("mutant_sheep", SHEEP, 0x8A8C78, 0x9BE03A);
        CreatureTypes.egg("mutant_pig", PIG, 0xB98A78, 0x9BE03A);
        CreatureTypes.egg("mutant_chicken", CHICKEN, 0xB4B49A, 0x9BE03A);
    }

    private static <T extends Entity> RegistryObject<EntityType<T>> animal(String name, EntityType.EntityFactory<T> factory,
                                                                            float width, float height) {
        return ModEntities.ENTITY_TYPES.register(name, () -> EntityType.Builder.of(factory, MobCategory.CREATURE)
                .sized(width, height).clientTrackingRange(10).build(name));
    }

    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(COW.get(), Cow.createAttributes().build());
        event.put(SHEEP.get(), Sheep.createAttributes().build());
        event.put(PIG.get(), Pig.createAttributes().build());
        event.put(CHICKEN.get(), Chicken.createAttributes().build());
    }
}
