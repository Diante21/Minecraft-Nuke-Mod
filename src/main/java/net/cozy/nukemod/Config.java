package net.cozy.nukemod;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

// An example config class. This is not required, but it's a good idea to have one to keep your config organized.
// Demonstrates how to use Forge's config APIs
@Mod.EventBusSubscriber(modid = NukeMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class Config
{
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    private static final ForgeConfigSpec.BooleanValue LOG_DIRT_BLOCK = BUILDER
            .comment("Whether to log the dirt block on common setup")
            .define("logDirtBlock", true);

    private static final ForgeConfigSpec.IntValue MAGIC_NUMBER = BUILDER
            .comment("A magic number")
            .defineInRange("magicNumber", 42, 0, Integer.MAX_VALUE);

    public static final ForgeConfigSpec.ConfigValue<String> MAGIC_NUMBER_INTRODUCTION = BUILDER
            .comment("What you want the introduction message to be for the magic number")

            .define("magicNumberIntroduction", "The magic number is... ");

    // a list of strings that are treated as resource locations for items
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> ITEM_STRINGS = BUILDER
            .comment("A list of items to log on common setup.")
            .defineListAllowEmpty("items", List.of("minecraft:iron_ingot"), Config::validateItemName);

    private static final ForgeConfigSpec.BooleanValue RADIATION_ENABLED = BUILDER
            .comment("Whether players build up radiation in survival")
            .define("radiation.enabled", true);

    private static final ForgeConfigSpec.DoubleValue RADIATION_RATE = BUILDER
            .comment("How fast radiation builds up. 1 is normal, 0.5 is half as fast, 2 is twice as fast")
            .defineInRange("radiation.rate", 1.0, 0.0, 10.0);

    private static final ForgeConfigSpec.DoubleValue NORMAL_ANIMAL_CHANCE = BUILDER
            .comment("Chance that a herd of cows, sheep, pigs or chickens spawns normal instead of mutated")
            .defineInRange("animals.normalChance", 0.06, 0.0, 1.0);

    private static final ForgeConfigSpec.BooleanValue REACTOR_MELTDOWN = BUILDER
            .comment("Whether a breeder reactor explodes when it runs out of water. If not, it only loses the batch")
            .define("reactor.meltdown", true);

    private static final ForgeConfigSpec.BooleanValue STORMS_ENABLED = BUILDER
            .comment("Whether rad storms come by themselves. The /radstorm command always works")
            .define("storm.enabled", true);

    private static final ForgeConfigSpec.DoubleValue STORM_DAYS = BUILDER
            .comment("Average number of Minecraft days between rad storms")
            .defineInRange("storm.days", 3.0, 0.05, 1000.0);

    private static final ForgeConfigSpec.BooleanValue LAUNCH_ENABLED = BUILDER
            .comment("Whether players can launch nuclear missiles. The /nuke command always works")
            .define("launch.enabled", true);

    private static final ForgeConfigSpec.BooleanValue LAUNCH_BREAKS_BLOCKS = BUILDER
            .comment("Whether nuclear missiles destroy blocks. If not, they only hurt and irradiate")
            .define("launch.breaksBlocks", true);

    private static final ForgeConfigSpec.IntValue LAUNCH_RADIUS = BUILDER
            .comment("Radius of a nuclear missile's crater in blocks. The land burns a little over twice as far")
            .defineInRange("launch.radius", 32, 8, 64);

    private static final ForgeConfigSpec.BooleanValue GUIDE_ENABLED = BUILDER
            .comment("Whether a guide meets every player and follows them around")
            .define("guide.enabled", true);

    static final ForgeConfigSpec SPEC = BUILDER.build();

    public static boolean logDirtBlock;
    public static int magicNumber;
    public static String magicNumberIntroduction;
    public static Set<Item> items;
    public static boolean radiationEnabled = true;
    public static double radiationRate = 1.0;
    public static double normalAnimalChance = 0.06;
    public static boolean reactorMeltdown = true;
    public static boolean stormsEnabled = true;
    public static double stormDays = 3;
    public static boolean launchEnabled = true;
    public static boolean launchBreaksBlocks = true;
    public static int launchRadius = 32;
    public static boolean guideEnabled = true;

    private static boolean validateItemName(final Object obj)
    {
        return obj instanceof final String itemName && ForgeRegistries.ITEMS.containsKey(new ResourceLocation(itemName));
    }

    @SubscribeEvent
    static void onLoad(final ModConfigEvent event)
    {
        logDirtBlock = LOG_DIRT_BLOCK.get();
        magicNumber = MAGIC_NUMBER.get();
        magicNumberIntroduction = MAGIC_NUMBER_INTRODUCTION.get();
        radiationEnabled = RADIATION_ENABLED.get();
        radiationRate = RADIATION_RATE.get();
        normalAnimalChance = NORMAL_ANIMAL_CHANCE.get();
        reactorMeltdown = REACTOR_MELTDOWN.get();
        stormsEnabled = STORMS_ENABLED.get();
        stormDays = STORM_DAYS.get();
        launchEnabled = LAUNCH_ENABLED.get();
        launchBreaksBlocks = LAUNCH_BREAKS_BLOCKS.get();
        launchRadius = LAUNCH_RADIUS.get();
        guideEnabled = GUIDE_ENABLED.get();

        // convert the list of strings into a set of items
        items = ITEM_STRINGS.get().stream()
                .map(itemName -> ForgeRegistries.ITEMS.getValue(new ResourceLocation(itemName)))
                .collect(Collectors.toSet());
    }
}
