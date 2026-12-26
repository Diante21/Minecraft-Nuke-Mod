# Nuke Mod: test commands

Every command for testing the mod, grouped by feature. Turn on cheats when you create the world, press **T** in the game and paste one command at a time.

**Make a new world first.** New places only appear in land that hasn't been explored yet.

## Contents

- [Handy basics](#handy-basics)
- [Find places](#find-places)
- [Regions and caves](#regions-and-caves)
- [Radiation](#radiation)
- [Rad storms](#rad-storms)
- [Creatures](#creatures)
- [Your guide](#your-guide)
- [Main quest and boss](#main-quest-and-boss)
- [Nuclear launch](#nuclear-launch)
- [Weapons](#weapons)
- [Armor](#armor)
- [Power armor](#power-armor)
- [Breeder reactor (makes plutonium)](#breeder-reactor-makes-plutonium)
- [Ores, materials and tools](#ores-materials-and-tools)
- [Plants and food](#plants-and-food)
- [Building blocks](#building-blocks)
- [Loot chests](#loot-chests)
- [Quest achievements](#quest-achievements)

## Handy basics

| What it does | Command |
|---|---|
| Creative mode | `/gamemode creative` |
| Survival mode (needed for radiation and fights) | `/gamemode survival` |
| Spectator mode (fly through walls) | `/gamemode spectator` |
| Make it day | `/time set day` |
| Make it night | `/time set midnight` |
| Stop time | `/gamerule doDaylightCycle false` |
| Clear the weather | `/weather clear` |
| Keep items when you die | `/gamerule keepInventory true` |
| Stop natural spawning | `/gamerule doMobSpawning false` |
| See in the dark | `/effect give @s minecraft:night_vision infinite 0 true` |
| Can't be hurt | `/effect give @s minecraft:resistance infinite 4 true` |
| Heal | `/effect give @s minecraft:instant_health 1 10` |
| Remove all effects | `/effect clear @s` |
| Remove nearby creatures (not players) | `/kill @e[type=!player,distance=..40]` |

Press **F3** to see your coordinates. Creatures ignore you in creative, so fight in survival.

## Find places

Run the command, click the green coordinates in the answer, then press Enter to teleport. You may land inside the ground, so use `/gamemode spectator` first. The game can freeze for up to half a minute while it searches, so just wait.

| Place | Command | Note |
|---|---|---|
| Ruined city | `/locate structure nukemod:ruined_city` | Metro and sewers are underneath |
| Ruined neighborhood | `/locate structure nukemod:ruined_neighborhood` |  |
| Settlement | `/locate structure nukemod:settlement` | Traders and guards |
| Raider camp | `/locate structure nukemod:raider_camp` |  |
| Vault | `/locate structure nukemod:vault` | Underground |
| Military base | `/locate structure nukemod:military_base` | Has a missile silo |
| Power plant | `/locate structure nukemod:power_plant` |  |
| Radio tower | `/locate structure nukemod:radio_tower` |  |
| Motel | `/locate structure nukemod:motel` |  |
| Diner | `/locate structure nukemod:diner` |  |
| Crashed plane | `/locate structure nukemod:crashed_plane` |  |
| Train wreck | `/locate structure nukemod:train_wreck` |  |
| Broken highway | `/locate structure nukemod:broken_highway` | A single piece of highway |
| Small Aurelian lab | `/locate structure nukemod:aurelian_lab` | Underground |
| Small Korvathi lab | `/locate structure nukemod:korvathi_lab` | Underground |
| Main Aurelian lab | `/locate structure nukemod:aurelian_main_lab` | Needs the Aurelian Keycard |
| Main Korvathi lab | `/locate structure nukemod:korvathi_main_lab` | Needs the Korvathi Keycard |
| Crane Tower | `/locate structure nukemod:crane_tower` | The boss is on the top floor |

**Metro and sewers** have no command of their own. Find a ruined city and look for the metro entrance or a manhole. **Highways** connect the cities, so follow a road out of one.

## Regions and caves

| Region | Command |
|---|---|
| Glassed Desert | `/locate biome nukemod:glassed_desert` |
| Toxic Swamp | `/locate biome nukemod:toxic_swamp` |
| Burned Forest | `/locate biome nukemod:burned_forest` |
| Irradiated Caves | `/locate biome nukemod:irradiated_caves` |

The irradiated caves are deep underground, so teleport there in spectator mode.

## Radiation

Radiation only works in survival. Sickness gets worse every 200 rads, and 1000 is the most you can have.

| What it does | Command |
|---|---|
| Show your rads | `/radiation get` |
| Set 0 rads | `/radiation set @s 0` |
| Set 200 rads | `/radiation set @s 200` |
| Set 400 rads | `/radiation set @s 400` |
| Set 600 rads | `/radiation set @s 600` |
| Set 800 rads | `/radiation set @s 800` |
| Add 100 rads | `/radiation add @s 100` |
| Remove 100 rads | `/radiation add @s -100` |

| Item | Command |
|---|---|
| RadAway | `/give @s nukemod:radaway 8` |
| Rad-X | `/give @s nukemod:rad_x 8` |
| Lazarus Serum | `/give @s nukemod:lazarus_serum 4` |

**Wear a hazmat suit:**

```
/item replace entity @s armor.head with nukemod:hazmat_helmet
/item replace entity @s armor.chest with nukemod:hazmat_chestplate
/item replace entity @s armor.legs with nukemod:hazmat_leggings
/item replace entity @s armor.feet with nukemod:hazmat_boots
```

## Rad storms

Stand in the open in survival to feel it, then get under a roof.

| What it does | Command |
|---|---|
| Warning now, storm in one minute | `/radstorm warn` |
| Start a storm now | `/radstorm start` |
| Stop the storm | `/radstorm stop` |
| When is the next one? | `/radstorm when` |

## Creatures

**Ghouls**

| Creature | Spawn one | Get its egg |
|---|---|---|
| Smart Zombie | `/summon nukemod:smart_zombie ~ ~ ~5` | `/give @s nukemod:smart_zombie_spawn_egg` |
| Glowing One | `/summon nukemod:glowing_one ~ ~ ~5` | `/give @s nukemod:glowing_one_spawn_egg` |
| Cinder Ghoul | `/summon nukemod:cinder_ghoul ~ ~ ~5` | `/give @s nukemod:cinder_ghoul_spawn_egg` |
| Cave Ghoul | `/summon nukemod:cave_ghoul ~ ~ ~5` | `/give @s nukemod:cave_ghoul_spawn_egg` |

**Wasteland creatures**

| Creature | Spawn one | Get its egg |
|---|---|---|
| Radroach | `/summon nukemod:radroach ~ ~ ~5` | `/give @s nukemod:radroach_spawn_egg` |
| Mutant Hound | `/summon nukemod:mutant_hound ~ ~ ~5` | `/give @s nukemod:mutant_hound_spawn_egg` |
| Glass Scorpion | `/summon nukemod:glass_scorpion ~ ~ ~5` | `/give @s nukemod:glass_scorpion_spawn_egg` |
| Bog Lurker | `/summon nukemod:bog_lurker ~ ~ ~5` | `/give @s nukemod:bog_lurker_spawn_egg` |

**Underground**

| Creature | Spawn one | Get its egg |
|---|---|---|
| Mole Rat | `/summon nukemod:mole_rat ~ ~ ~5` | `/give @s nukemod:mole_rat_spawn_egg` |
| Dreadclaw | `/summon nukemod:dreadclaw ~ ~ ~5` | `/give @s nukemod:dreadclaw_spawn_egg` |
| Sewer Gator | `/summon nukemod:sewer_gator ~ ~ ~5` | `/give @s nukemod:sewer_gator_spawn_egg` |

**Super mutants**

| Creature | Spawn one | Get its egg |
|---|---|---|
| Super Mutant | `/summon nukemod:super_mutant ~ ~ ~5` | `/give @s nukemod:super_mutant_spawn_egg` |
| Mutant Bomber | `/summon nukemod:mutant_bomber ~ ~ ~5` | `/give @s nukemod:mutant_bomber_spawn_egg` |
| Mutant Behemoth | `/summon nukemod:mutant_behemoth ~ ~ ~5` | `/give @s nukemod:mutant_behemoth_spawn_egg` |

**Mutant animals**

| Creature | Spawn one | Get its egg |
|---|---|---|
| Mutant Cow | `/summon nukemod:mutant_cow ~ ~ ~5` | `/give @s nukemod:mutant_cow_spawn_egg` |
| Mutant Sheep | `/summon nukemod:mutant_sheep ~ ~ ~5` | `/give @s nukemod:mutant_sheep_spawn_egg` |
| Mutant Pig | `/summon nukemod:mutant_pig ~ ~ ~5` | `/give @s nukemod:mutant_pig_spawn_egg` |
| Mutant Chicken | `/summon nukemod:mutant_chicken ~ ~ ~5` | `/give @s nukemod:mutant_chicken_spawn_egg` |

**People and robots**

| Creature | Spawn one | Get its egg |
|---|---|---|
| Charlie Kirk | `/summon nukemod:guide ~ ~ ~5` | `/give @s nukemod:guide_spawn_egg` |
| Raider | `/summon nukemod:raider ~ ~ ~5` | `/give @s nukemod:raider_spawn_egg` |
| Survivor | `/summon nukemod:survivor ~ ~ ~5` | `/give @s nukemod:survivor_spawn_egg` |
| Sentry Bot | `/summon nukemod:sentry_bot ~ ~ ~5` | `/give @s nukemod:sentry_bot_spawn_egg` |
| Silas Crane | `/summon nukemod:silas_crane ~ ~ ~5` | `/give @s nukemod:silas_crane_spawn_egg` |

**Special versions**

| What | Command |
|---|---|
| Old, giant sewer gator | `/summon nukemod:sewer_gator ~ ~ ~5 {Old:1b}` |
| Aurelian robot | `/summon nukemod:sentry_bot ~ ~ ~5 {Nation:"aurelia"}` |
| Korvathi robot | `/summon nukemod:sentry_bot ~ ~ ~5 {Nation:"korvath"}` |
| Cranewell robot | `/summon nukemod:sentry_bot ~ ~ ~5 {Nation:"cranewell"}` |
| Settlement cook | `/summon nukemod:survivor ~ ~ ~5 {Role:"COOK"}` |
| Settlement doctor | `/summon nukemod:survivor ~ ~ ~5 {Role:"DOCTOR"}` |
| Settlement arms dealer | `/summon nukemod:survivor ~ ~ ~5 {Role:"ARMS_DEALER"}` |
| Settlement scavenger | `/summon nukemod:survivor ~ ~ ~5 {Role:"SCAVENGER"}` |
| Settlement guard | `/summon nukemod:survivor ~ ~ ~5 {Role:"GUARD"}` |
| Settlement settler | `/summon nukemod:survivor ~ ~ ~5 {Role:"SETTLER"}` |

## Your guide

Charlie Kirk meets you when you first spawn and follows you from at least 3 blocks away. Right-click him from a few blocks away for a tip. Nothing can hurt him. These commands work without cheats.

| What it does | Command |
|---|---|
| Send him away | `/guide dismiss` |
| Bring him back | `/guide call` |

## Main quest and boss

The normal order is: small lab → keycard → main lab → launch key → Crane Tower → boss. Skip any step by giving yourself its item.

| Item | Command |
|---|---|
| Lab Tracker | `/give @s nukemod:lab_tracker` |
| Aurelian Keycard | `/give @s nukemod:aurelian_keycard` |
| Korvathi Keycard | `/give @s nukemod:korvathi_keycard` |
| Aurelian Launch Key | `/give @s nukemod:aurelian_launch_key` |
| Korvathi Launch Key | `/give @s nukemod:korvathi_launch_key` |

- **Lab Tracker:** right-click to search, and sneak + right-click to change the signal. It can take about ten seconds to find something.
- **Keycard:** right-click the card reader next to the iron door. Robots of that country leave you alone while you hold it, so put it away to fight them.
- **Launch keys:** use both on the desk on the top floor of Crane Tower, and Silas Crane appears.

**Build the boss switches anywhere.** Put them within 6 blocks of each other:

| Item | Command |
|---|---|
| Aurelian Key Switch | `/give @s nukemod:aurelian_key_switch` |
| Korvathi Key Switch | `/give @s nukemod:korvathi_key_switch` |
| Aurelian Card Reader | `/give @s nukemod:aurelian_card_reader` |
| Korvathi Card Reader | `/give @s nukemod:korvathi_card_reader` |

**Get the story books** (a random one, or a certain one):

| Books | Command |
|---|---|
| Random Aurelian book | `/loot give @s loot nukemod:lore/aurelia` |
| Random Korvathi book | `/loot give @s loot nukemod:lore/korvath` |
| Aurelian book 1 | `/loot give @s loot nukemod:lore/aurelia_1` |
| Aurelian book 2 | `/loot give @s loot nukemod:lore/aurelia_2` |
| Aurelian book 3 | `/loot give @s loot nukemod:lore/aurelia_3` |
| Aurelian book 4 | `/loot give @s loot nukemod:lore/aurelia_4` |
| Aurelian book 5 | `/loot give @s loot nukemod:lore/aurelia_5` |
| Korvathi book 1 | `/loot give @s loot nukemod:lore/korvath_1` |
| Korvathi book 2 | `/loot give @s loot nukemod:lore/korvath_2` |
| Korvathi book 3 | `/loot give @s loot nukemod:lore/korvath_3` |
| Korvathi book 4 | `/loot give @s loot nukemod:lore/korvath_4` |
| Korvathi book 5 | `/loot give @s loot nukemod:lore/korvath_5` |
| Cranewell book 1 | `/loot give @s loot nukemod:lore/cranewell_1` |
| Cranewell book 2 | `/loot give @s loot nukemod:lore/cranewell_2` |
| Cranewell book 3 | `/loot give @s loot nukemod:lore/cranewell_3` |
| Cranewell book 4 | `/loot give @s loot nukemod:lore/cranewell_4` |

## Nuclear launch

After Silas Crane dies, the middle of his desk opens into a launch console. Carry both launch keys and a warhead, right-click the console, type in the target and press Launch twice. The missile takes 30 seconds.

| Item | Command |
|---|---|
| Launch Console | `/give @s nukemod:launch_console` |
| Aurelian Launch Key | `/give @s nukemod:aurelian_launch_key` |
| Korvathi Launch Key | `/give @s nukemod:korvathi_launch_key` |
| Nuclear Warhead | `/give @s nukemod:nuclear_warhead 4` |

**Skip the console** (stay at least 130 blocks from the target to be safe):

| What it does | Command |
|---|---|
| Hit a spot 200 blocks from you in 30 seconds | `/nuke ~200 ~` |
| The same, but in 10 seconds | `/nuke ~200 ~ 10` |
| Hit certain coordinates (X, then Z) | `/nuke 1000 -500` |
| Hit the spot where you stand | `/nuke ~ ~` |

**Materials for one warhead** (lead in the corners, plutonium above and beside the TNT, uranium block below):

```
/give @s nukemod:lead_ingot 4
/give @s nukemod:plutonium_ingot 3
/give @s nukemod:uranium_block
/give @s minecraft:tnt
```

**Settings** are in `run/config/nukemod-common.toml`: `enabled`, `breaksBlocks` and `radius` under `[launch]`.

## Weapons

| Item | Command |
|---|---|
| Arc Rifle | `/give @s nukemod:arc_rifle` |
| Hammerfall Launcher | `/give @s nukemod:hammerfall_launcher` |
| Hostile Takeover | `/give @s nukemod:hostile_takeover` |
| Energy Cell | `/give @s nukemod:energy_cell 64` |
| Mini Nuke | `/give @s nukemod:mini_nuke 16` |
| Dreadclaw Gauntlet | `/give @s nukemod:dreadclaw_gauntlet` |
| Scrap Machete | `/give @s nukemod:scrap_machete` |
| Scrap Axe | `/give @s nukemod:scrap_axe` |
| Uranium Sword | `/give @s nukemod:uranium_sword` |
| Uranium Axe | `/give @s nukemod:uranium_axe` |
| Plutonium Sword | `/give @s nukemod:plutonium_sword` |
| Plutonium Axe | `/give @s nukemod:plutonium_axe` |
| Trinitite Arrow | `/give @s nukemod:trinitite_arrow 64` |

The Arc Rifle and Hostile Takeover use energy cells. The Hammerfall Launcher uses mini nukes. Trinitite arrows need a bow: `/give @s minecraft:bow`

| Item | Command |
|---|---|
| Goliath Serum | `/give @s nukemod:goliath_serum 4` |

## Armor

| Item | Command |
|---|---|
| Hazmat Hood | `/give @s nukemod:hazmat_helmet` |
| Hazmat Jacket | `/give @s nukemod:hazmat_chestplate` |
| Hazmat Trousers | `/give @s nukemod:hazmat_leggings` |
| Hazmat Boots | `/give @s nukemod:hazmat_boots` |
| Scrap Helmet | `/give @s nukemod:scrap_helmet` |
| Scrap Chestplate | `/give @s nukemod:scrap_chestplate` |
| Scrap Leggings | `/give @s nukemod:scrap_leggings` |
| Scrap Boots | `/give @s nukemod:scrap_boots` |
| Trinitite Helmet | `/give @s nukemod:trinitite_helmet` |
| Trinitite Chestplate | `/give @s nukemod:trinitite_chestplate` |
| Trinitite Leggings | `/give @s nukemod:trinitite_leggings` |
| Trinitite Boots | `/give @s nukemod:trinitite_boots` |
| Uranium Helmet | `/give @s nukemod:uranium_helmet` |
| Uranium Chestplate | `/give @s nukemod:uranium_chestplate` |
| Uranium Leggings | `/give @s nukemod:uranium_leggings` |
| Uranium Boots | `/give @s nukemod:uranium_boots` |
| Plutonium Helmet | `/give @s nukemod:plutonium_helmet` |
| Plutonium Chestplate | `/give @s nukemod:plutonium_chestplate` |
| Plutonium Leggings | `/give @s nukemod:plutonium_leggings` |
| Plutonium Boots | `/give @s nukemod:plutonium_boots` |

A full set blocks this much radiation: uranium 60%, hazmat and trinitite 80%, plutonium 88%, power armor 96%.

**Wear a full set:**

```
/item replace entity @s armor.head with nukemod:uranium_helmet
/item replace entity @s armor.chest with nukemod:uranium_chestplate
/item replace entity @s armor.legs with nukemod:uranium_leggings
/item replace entity @s armor.feet with nukemod:uranium_boots
```

```
/item replace entity @s armor.head with nukemod:plutonium_helmet
/item replace entity @s armor.chest with nukemod:plutonium_chestplate
/item replace entity @s armor.legs with nukemod:plutonium_leggings
/item replace entity @s armor.feet with nukemod:plutonium_boots
```

## Power armor

Wrecks stand in the command post of every military base and in the weapon lab of both main labs. Right-click one with 16 scrap metal, 8 lead ingots and 4 plutonium ingots to repair it, then right-click it to climb in. Press **G** to climb out. Test it in survival, because it needs no power in creative.

| What it does | Command |
|---|---|
| A working suit | `/summon nukemod:power_armor_suit ~ ~ ~2` |
| A wreck to repair | `/summon nukemod:power_armor_suit ~ ~ ~2 {Wrecked:1b}` |

| Item | Command |
|---|---|
| Energy Cell | `/give @s nukemod:energy_cell 16` |
| Scrap Metal | `/give @s nukemod:scrap_metal 16` |
| Lead Ingot | `/give @s nukemod:lead_ingot 8` |
| Plutonium Ingot | `/give @s nukemod:plutonium_ingot 4` |
| Power Armor Helmet | `/give @s nukemod:power_armor_helmet` |
| Power Armor Chestplate | `/give @s nukemod:power_armor_chestplate` |
| Power Armor Leggings | `/give @s nukemod:power_armor_leggings` |
| Power Armor Boots | `/give @s nukemod:power_armor_boots` |

**Try the landing.** Climb in with an energy cell, then jump from 30 blocks up next to some ghouls:

```
/summon nukemod:smart_zombie ~2 ~ ~
/tp @s ~ ~30 ~
```

## Breeder reactor (makes plutonium)

Put in 4 uranium, 1 graphite and a water bucket, then wait one minute. If the water runs out while it is working, it melts down after 30 seconds and explodes. A redstone signal stops it after the current batch.

| Item | Command |
|---|---|
| Breeder Reactor | `/give @s nukemod:breeder_reactor` |
| Uranium Ingot | `/give @s nukemod:uranium_ingot 64` |
| Graphite | `/give @s nukemod:graphite 16` |

```
/give @s minecraft:water_bucket
/give @s minecraft:lever
```

## Ores, materials and tools

| Item | Command |
|---|---|
| Uranium Ore | `/give @s nukemod:uranium_ore 16` |
| Uranium Deepslate Ore | `/give @s nukemod:uranium_deepslate_ore 16` |
| Radioactive Uranium Ore | `/give @s nukemod:radioactive_uranium_ore 16` |
| Lead Ore | `/give @s nukemod:lead_ore 16` |
| Deepslate Lead Ore | `/give @s nukemod:deepslate_lead_ore 16` |
| Raw Uranium | `/give @s nukemod:raw_uranium 16` |
| Raw Plutonium | `/give @s nukemod:raw_plutonium 16` |
| Plutonium Ingot | `/give @s nukemod:plutonium_ingot 16` |
| Raw Lead | `/give @s nukemod:raw_lead 16` |
| Lead Ingot | `/give @s nukemod:lead_ingot 64` |
| Scrap Metal | `/give @s nukemod:scrap_metal 64` |
| Trinitite Shard | `/give @s nukemod:trinitite_shard 64` |
| Rad Crystal Shard | `/give @s nukemod:rad_crystal_shard 16` |
| Dreadclaw Talon | `/give @s nukemod:dreadclaw_talon 16` |
| Uranium Chisel | `/give @s nukemod:uranium_chisel` |
| Uranium Shovel | `/give @s nukemod:uranium_shovel` |
| Plutonium Shovel | `/give @s nukemod:plutonium_shovel` |
| Scrap Pickaxe | `/give @s nukemod:scrap_pickaxe` |

## Plants and food

| Item | Command |
|---|---|
| Glowing Mushroom | `/give @s nukemod:glowing_mushroom 16` |
| Razorgrain Seeds | `/give @s nukemod:razorgrain_seeds 16` |
| Razorgrain | `/give @s nukemod:razorgrain 16` |
| Tato | `/give @s nukemod:tato 16` |
| Mutfruit | `/give @s nukemod:mutfruit 16` |
| Baked Tato | `/give @s nukemod:baked_tato 16` |
| Razorgrain Bread | `/give @s nukemod:razorgrain_bread 16` |
| Wasteland Stew | `/give @s nukemod:wasteland_stew` |
| Rad Egg | `/give @s nukemod:rad_egg 16` |
| Raw Rad Beef | `/give @s nukemod:rad_beef 16` |
| Cooked Rad Beef | `/give @s nukemod:cooked_rad_beef 16` |
| Raw Rad Mutton | `/give @s nukemod:rad_mutton 16` |
| Cooked Rad Mutton | `/give @s nukemod:cooked_rad_mutton 16` |
| Raw Rad Pork | `/give @s nukemod:rad_pork 16` |
| Cooked Rad Pork | `/give @s nukemod:cooked_rad_pork 16` |
| Raw Rad Chicken | `/give @s nukemod:rad_chicken 16` |
| Cooked Rad Chicken | `/give @s nukemod:cooked_rad_chicken 16` |
| Raw Lurker Meat | `/give @s nukemod:lurker_meat 16` |
| Cooked Lurker Meat | `/give @s nukemod:cooked_lurker_meat 16` |
| Mole Rat Meat | `/give @s nukemod:mole_rat_meat 16` |
| Cooked Mole Rat Meat | `/give @s nukemod:cooked_mole_rat_meat 16` |
| Gator Meat | `/give @s nukemod:gator_meat 16` |
| Cooked Gator Meat | `/give @s nukemod:cooked_gator_meat 16` |

Make crops grow quickly:

```
/gamerule randomTickSpeed 300
```

Set it back to normal afterwards:

```
/gamerule randomTickSpeed 3
```

## Building blocks

| Item | Command |
|---|---|
| Ash | `/give @s nukemod:ash 16` |
| Charred Fence | `/give @s nukemod:charred_fence 16` |
| Charred Log | `/give @s nukemod:charred_log 16` |
| Charred Soil | `/give @s nukemod:charred_soil 16` |
| Charred Wood | `/give @s nukemod:charred_wood 16` |
| Glassed Sand | `/give @s nukemod:glassed_sand 16` |
| Glow Threads | `/give @s nukemod:glow_threads 16` |
| Glowing Mushroom Block | `/give @s nukemod:glowing_mushroom_cap 16` |
| Glowing Mushroom Stem | `/give @s nukemod:glowing_mushroom_stem 16` |
| Block of Graphite | `/give @s nukemod:graphite_block 16` |
| Irradiated Deepslate | `/give @s nukemod:irradiated_deepslate 16` |
| Irradiated Stone | `/give @s nukemod:irradiated_stone 16` |
| Block of Lead | `/give @s nukemod:lead_block 16` |
| Rad Crystal | `/give @s nukemod:rad_crystal 16` |
| Block of Rad Crystal | `/give @s nukemod:rad_crystal_block 16` |
| Scrap Heap | `/give @s nukemod:scrap_heap 16` |
| Smoldering Log | `/give @s nukemod:smoldering_log 16` |
| Toxic Sludge | `/give @s nukemod:toxic_sludge 16` |
| Trinitite | `/give @s nukemod:trinitite 16` |
| Trinitite Lamp | `/give @s nukemod:trinitite_lamp 16` |
| Uranium Block | `/give @s nukemod:uranium_block 16` |
| Uranium Brick Block | `/give @s nukemod:uranium_brick_block 16` |
| Waste Barrel | `/give @s nukemod:waste_barrel 16` |

## Loot chests

Gives you what one chest of that kind can hold. Run it again for a new roll.

| Chest | Command |
|---|---|
| Aurelian armory | `/loot give @s loot nukemod:chests/aurelian_armory` |
| Aurelian main lab | `/loot give @s loot nukemod:chests/aurelian_main_lab` |
| Aurelian office | `/loot give @s loot nukemod:chests/aurelian_office` |
| Burned cabin | `/loot give @s loot nukemod:chests/burned_cabin` |
| Crane office | `/loot give @s loot nukemod:chests/crane_office` |
| Crane security | `/loot give @s loot nukemod:chests/crane_security` |
| Crane treasury | `/loot give @s loot nukemod:chests/crane_treasury` |
| Crashed plane | `/loot give @s loot nukemod:chests/crashed_plane` |
| Ground zero | `/loot give @s loot nukemod:chests/ground_zero` |
| Highway wreck | `/loot give @s loot nukemod:chests/highway_wreck` |
| Korvathi armory | `/loot give @s loot nukemod:chests/korvathi_armory` |
| Korvathi main lab | `/loot give @s loot nukemod:chests/korvathi_main_lab` |
| Korvathi office | `/loot give @s loot nukemod:chests/korvathi_office` |
| Lab supplies | `/loot give @s loot nukemod:chests/lab_supplies` |
| Metro stash | `/loot give @s loot nukemod:chests/metro_stash` |
| Metro station | `/loot give @s loot nukemod:chests/metro_station` |
| Military base | `/loot give @s loot nukemod:chests/military_base` |
| Missile silo | `/loot give @s loot nukemod:chests/missile_silo` |
| Motel | `/loot give @s loot nukemod:chests/motel` |
| Power plant | `/loot give @s loot nukemod:chests/power_plant` |
| Prospector camp | `/loot give @s loot nukemod:chests/prospector_camp` |
| Radio tower | `/loot give @s loot nukemod:chests/radio_tower` |
| Raider camp | `/loot give @s loot nukemod:chests/raider_camp` |
| Reactor core | `/loot give @s loot nukemod:chests/reactor_core` |
| Ruined city | `/loot give @s loot nukemod:chests/ruined_city` |
| Ruined house | `/loot give @s loot nukemod:chests/ruined_house` |
| Sewer cache | `/loot give @s loot nukemod:chests/sewer_cache` |
| Sewer stash | `/loot give @s loot nukemod:chests/sewer_stash` |
| Test bunker | `/loot give @s loot nukemod:chests/test_bunker` |
| Train wreck | `/loot give @s loot nukemod:chests/train_wreck` |
| Vault armory | `/loot give @s loot nukemod:chests/vault_armory` |
| Vault overseer | `/loot give @s loot nukemod:chests/vault_overseer` |
| Vault supplies | `/loot give @s loot nukemod:chests/vault_supplies` |
| Waste dump | `/loot give @s loot nukemod:chests/waste_dump` |

## Quest achievements

| What it does | Command |
|---|---|
| Reset the quest achievements | `/advancement revoke @s from nukemod:war/signal` |
| Give "Signs of War" | `/advancement grant @s only nukemod:war/signal` |
| Give "Security Clearance" | `/advancement grant @s only nukemod:war/keycard` |
| Give "Mutual Understanding" | `/advancement grant @s only nukemod:war/launch_keys` |
| Give "Bankrupt" | `/advancement grant @s only nukemod:war/bankrupt` |
| Give "The Third Finger" | `/advancement grant @s only nukemod:war/launch` |
| Give "Walking Tank" | `/advancement grant @s only nukemod:war/power_armor` |
