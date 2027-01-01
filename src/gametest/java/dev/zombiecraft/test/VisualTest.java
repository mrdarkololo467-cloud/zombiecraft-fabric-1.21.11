package dev.zombiecraft.test;

import net.minecraft.client.CameraType;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Takes screenshots of the guns and zombies so they can be checked without a player. */
public class VisualTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            TestServerContext server = world.getServer();
            world.getClientWorld().waitForChunksRender();
            server.runCommand("gamemode creative @a");
            server.runCommand("time set 6000");
            server.runCommand("fill -12 99 -4 12 99 20 minecraft:stone_bricks");
            server.runCommand("fill -12 100 -4 12 108 20 minecraft:air");
            server.runCommand("tp @a 0 100 0 0 5");
            context.waitTicks(60);

            for (String gun : new String[]{"m4", "ak", "pistol", "shotgun", "sniper", "smg", "revolver", "minigun", "rpg"}) {
                server.runCommand("item replace entity @a weapon.mainhand with zombiecraftj:" + gun);
                context.waitTicks(20);
                context.takeScreenshot("gun_" + gun);
                context.getInput().holdKey(options -> options.keyUse);
                context.waitTicks(15);
                context.takeScreenshot("gun_" + gun + "_aim");
                context.getInput().releaseKey(options -> options.keyUse);
                context.waitTicks(20);
                context.getInput().holdKey(options -> options.keyAttack);
                context.waitTicks(1);
                context.takeScreenshot("gun_" + gun + "_fire");
                context.getInput().releaseKey(options -> options.keyAttack);
                context.waitTicks(50);
                server.runCommand("tp @a 0 100 0 0 5");
            }
            String[] names = {"ak", "pistol", "shotgun", "rpg", "revolver"};
            int[] sizes = {30, 12, 8, 1, 6};
            int[] lengths = {46, 30, 56, 50, 50};
            for (int i = 0; i < names.length; i++) {
                server.runCommand("item replace entity @a weapon.mainhand with zombiecraftj:" + names[i] + "[damage=" + sizes[i] + "]");
                context.waitTicks(20);
                context.getInput().holdKey(options -> options.keyAttack);
                context.waitTicks(2);
                context.getInput().releaseKey(options -> options.keyAttack);
                context.waitTicks(lengths[i] * 32 / 100);
                context.takeScreenshot("reload_" + names[i] + "_1");
                context.waitTicks(lengths[i] * 32 / 100);
                context.takeScreenshot("reload_" + names[i] + "_2");
                context.waitTicks(lengths[i]);
            }
            server.runCommand("item replace entity @a hotbar.1 with zombiecraftj:backpack");
            server.runCommand("item replace entity @a hotbar.2 with zombiecraftj:katana");
            server.runCommand("item replace entity @a hotbar.3 with zombiecraftj:grenade");
            server.runCommand("item replace entity @a weapon.mainhand with zombiecraftj:ak");
            context.waitTicks(10);
            context.takeScreenshot("hotbar");
            server.runCommand("item replace entity @a weapon.mainhand with minecraft:air");
            server.runCommand("kill @e[type=!player]");
            server.runCommand("summon zombiecraftj:runner 6.0 100 7.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f]}");
            server.runCommand("summon zombiecraftj:crawler 4.0 100 7.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f]}");
            server.runCommand("summon zombiecraftj:spitter 2.0 100 7.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f]}");
            server.runCommand("summon zombiecraftj:hunter 0.0 100 7.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f]}");
            server.runCommand("summon zombiecraftj:mimic -2.0 100 7.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f]}");
            server.runCommand("summon zombiecraftj:bomber -4.0 100 7.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f]}");
            server.runCommand("summon zombiecraftj:burning -6.0 100 7.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f]}");
            context.waitTicks(30);
            context.takeScreenshot("zombies_1");
            server.runCommand("kill @e[type=!player]");
            server.runCommand("summon zombiecraftj:bloater 6.0 100 7.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f]}");
            server.runCommand("summon zombiecraftj:brute 4.0 100 7.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f]}");
            server.runCommand("summon zombiecraftj:puller 2.0 100 7.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f]}");
            server.runCommand("summon zombiecraftj:frost 0.0 100 7.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f]}");
            server.runCommand("summon zombiecraftj:armored -2.0 100 7.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f]}");
            server.runCommand("summon zombiecraftj:screamer -4.0 100 7.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f]}");
            server.runCommand("summon zombiecraftj:nurse -6.0 100 7.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f]}");
            context.waitTicks(30);
            context.takeScreenshot("zombies_2");
            server.runCommand("kill @e[type=!player]");
            server.runCommand("summon zombiecraftj:ghost 6.0 100 7.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f]}");
            server.runCommand("summon zombiecraftj:butcher 4.0 100 7.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f]}");
            server.runCommand("summon zombiecraftj:general 2.0 100 7.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f]}");
            server.runCommand("summon zombiecraftj:slaughterer 0.0 100 7.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f]}");
            server.runCommand("summon zombiecraftj:doctor -2.0 100 7.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f]}");
            server.runCommand("summon zombiecraftj:mother -4.0 100 7.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f]}");
            server.runCommand("summon zombiecraftj:king -6.0 100 7.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f]}");
            context.waitTicks(30);
            context.takeScreenshot("zombies_3");
            String[] fresh = {"toxic","splitter","leaper","thrower","leech","stalker","webber","regenerator","spark","shadow","glutton","quaker","shielder","lurker","weakener","jammer","spiked","berserker","charger","dizzy","withered","magnet","swarmer","floater","igniter","reviver","warlord","iceman","juggernaut","plague"};
            for (int page = 0; page < 3; page++) {
                server.runCommand("kill @e[type=!player]");
                context.waitTicks(30);
                for (int i = 0; i < 10; i++) {
                    server.runCommand("summon zombiecraftj:" + fresh[page * 10 + i] + " " + (6.75 - i * 1.5) + " 100 " + (8 + i % 2 * 2)
                            + " {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f]}");
                }
                context.waitTicks(30);
                context.takeScreenshot("new_" + page);
            }
            server.runCommand("kill @e[type=!player]");
            server.runCommand("tp @a 0 100 0 0 10");
            server.runCommand("item replace entity @a weapon.mainhand with zombiecraftj:ak");
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            context.waitTicks(30);
            context.takeScreenshot("third_front");
            server.runCommand("tp @a 0 100 0 90 10");
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            context.waitTicks(30);
            context.takeScreenshot("third_back");
            context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
            server.runCommand("item replace entity @a weapon.mainhand with minecraft:air");
            server.runCommand("tp @a 0 100 0 0 12");
            server.runCommand("summon zombiecraftj:turret 0 100 4 {Rotation:[200f,0f]}");
            context.waitTicks(30);
            context.takeScreenshot("turret");
            server.runCommand("kill @e[type=!player]");
            // each boss on its own, seen from the front and a little to the side
            String[] bosses = {"slaughterer", "mother", "doctor", "hammer", "general", "arachne", "icelord", "inferno", "king", "dragon"};
            for (String boss : bosses) {
                server.runCommand("kill @e[type=!player]");
                context.waitTicks(30);
                server.runCommand("tp @a 0 101 0 0 0");
                boolean big = boss.equals("dragon");
                server.runCommand("summon zombiecraftj:" + boss + " 0 100 " + (big ? 12 : 6.5)
                        + " {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[" + (big ? 130 : 155) + "f,0f]}");
                context.waitTicks(30);
                context.takeScreenshot("boss_" + boss);
            }
            server.runCommand("kill @e[type=!player]");
            context.waitTicks(30);
            server.runCommand("tp @a 0 100 0 0 8");
            // armour and tools on zombies
            server.runCommand("tp @a 0 100 0 0 8");
            String[] gear = {"leather", "chainmail", "iron", "diamond", "netherite"};
            String[] tools = {"wooden_sword", "stone_axe", "iron_pickaxe", "diamond_sword", "netherite_axe"};
            for (int i = 0; i < 5; i++) {
                server.runCommand("summon minecraft:zombie " + (4 - i * 2) + " 100 6 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f],equipment:{head:{id:'minecraft:"
                        + gear[i] + "_helmet'},chest:{id:'minecraft:" + gear[i] + "_chestplate'},mainhand:{id:'minecraft:" + tools[i] + "'}}}");
            }
            context.waitTicks(50);
            context.takeScreenshot("gear");
            server.runCommand("kill @e[type=!player]");
            context.waitTicks(7);
            context.takeScreenshot("anim_death");
            context.waitTicks(30);
            server.runCommand("summon minecraft:zombie 1.5 100 5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[150f,0f]}");
            server.runCommand("summon zombiecraftj:king -2 100 8 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f]}");
            context.waitTicks(5);
            server.runOnServer(s -> {
                for (var e : s.overworld().getAllEntities()) {
                    if (e.getType() == net.minecraft.world.entity.EntityType.ZOMBIE) e.setPose(net.minecraft.world.entity.Pose.EMERGING);
                    else if (e instanceof dev.zombiecraft.ModZombie) e.setPose(net.minecraft.world.entity.Pose.ROARING);
                }
            });
            context.waitTicks(12);
            context.takeScreenshot("anim_moves");
            server.runCommand("kill @e[type=!player]");
            context.waitTicks(30);
            // vein mining: sneak and dig into a vein of five
            server.runCommand("fill -1 100 2 1 101 2 minecraft:iron_ore");
            server.runCommand("gamemode survival @a");
            // blasts leave holes in the test floor: a fall must not end the run
            server.runCommand("effect give @a minecraft:resistance infinite 4 true");
            server.runCommand("item replace entity @a weapon.mainhand with minecraft:iron_pickaxe");
            server.runCommand("tp @a 0 100 0 0 15");
            context.waitTicks(30);
            context.takeScreenshot("vein_before");
            context.getInput().holdKey(options -> options.keyShift);
            context.waitTicks(5);
            context.getInput().holdKey(options -> options.keyAttack);
            context.waitTicks(50);
            context.getInput().releaseKey(options -> options.keyAttack);
            context.getInput().releaseKey(options -> options.keyShift);
            context.takeScreenshot("vein_after");
            server.runCommand("gamemode creative @a");
            server.runCommand("kill @e[type=!player]");
            server.runCommand("time set " + (24000 * 9 + 15000));
            context.waitTicks(60);
            context.takeScreenshot("bloodmoon");
            server.runCommand("time set 6000");
            server.runCommand("kill @e[type=!player]");
            context.waitTicks(30);
            context.runOnClient(client -> {
                if (client.player.isDeadOrDying()) client.player.respawn();
            });
            context.setScreen(() -> null);
            server.runCommand("gamemode creative @a");
            context.waitTicks(20);
            // both tanks from outside, then from the driver's and the gunner's seat
            server.runCommand("fill -12 99 -2 12 99 24 minecraft:stone");
            server.runCommand("fill -12 100 -2 12 106 24 minecraft:air");
            server.runCommand("tp @a 0 100 0 0 10");
            server.runCommand("summon zombiecraftj:tank -2.5 100 7 {Rotation:[140f,0f],NoAI:1b}");
            server.runCommand("summon zombiecraftj:amphibious_tank 3 100 9 {Rotation:[225f,0f],NoAI:1b}");
            context.waitTicks(40);
            context.takeScreenshot("tank_both");
            server.runCommand("kill @e[type=zombiecraftj:amphibious_tank]");
            server.runCommand("ride @p mount @e[type=zombiecraftj:tank,limit=1]");
            context.waitTicks(30);
            context.takeScreenshot("tank_driver");
            context.getInput().holdKeyFor(options -> options.keyUp, 50);
            context.takeScreenshot("tank_moved");
            context.getInput().holdKeyFor(options -> options.keyAttack, 3);
            context.waitTicks(3);
            context.takeScreenshot("tank_shell");
            context.waitTicks(40);
            context.getInput().pressKey(options -> options.keyTogglePerspective);
            context.waitTicks(15);
            context.takeScreenshot("tank_third");
            context.getInput().pressKey(options -> options.keyTogglePerspective);
            context.getInput().pressKey(options -> options.keyTogglePerspective);
            context.getInput().holdKeyFor(options -> options.keyJump, 4);
            context.waitTicks(30);
            context.takeScreenshot("tank_gunner");
            context.getInput().holdKeyFor(options -> options.keyAttack, 12);
            context.takeScreenshot("tank_mg");
            context.getInput().pressKey(options -> options.keyInventory);
            context.waitTicks(20);
            context.takeScreenshot("tank_storage");
            context.setScreen(() -> null);
            context.waitTicks(10);
            server.runCommand("ride @p dismount");
            server.runCommand("kill @e[type=!player]");
            context.waitTicks(30);
            // the new zombies, then what a demolisher leaves behind
            server.runCommand("fill -14 99 -4 14 99 26 minecraft:dirt");
            server.runCommand("fill -14 95 -4 14 98 26 minecraft:dirt");
            server.runCommand("fill -14 100 -4 14 108 26 minecraft:air");
            server.runCommand("tp @a 0 100 0 0 8");
            String[] armed = {"marine", "raider", "harpooner", "diver", "bombardier", "demolisher"};
            for (int i = 0; i < armed.length; i++) {
                server.runCommand("summon zombiecraftj:" + armed[i] + " " + (i - 2.5) * 1.6 + " 100 6 {NoAI:1b,Rotation:[180f,0f]}");
            }
            context.waitTicks(40);
            context.takeScreenshot("zombies_swimmers");
            server.runCommand("kill @e[type=!player]");
            server.runCommand("tp @a 0 103 -2 0 25");
            server.runCommand("summon zombiecraftj:demolisher 0 100 10");
            server.runCommand("gamemode survival @a");
            // blasts leave holes in the test floor: a fall must not end the run
            server.runCommand("effect give @a minecraft:resistance infinite 4 true");
            server.runCommand("effect give @a minecraft:resistance 60 4 true");
            server.runCommand("tp @a 0 100 7.5 0 25");
            context.waitTicks(90);
            server.runCommand("gamemode creative @a");
            server.runCommand("tp @a 0 106 2 0 45");
            context.waitTicks(20);
            context.takeScreenshot("demolisher_crater");
            // the amphibious tank should sit on the water, not under it
            server.runCommand("kill @e[type=!player]");
            server.runCommand("fill -6 96 4 6 99 16 minecraft:water");
            server.runCommand("tp @a 0 103 0 0 25");
            server.runCommand("summon zombiecraftj:amphibious_tank 0 100 10 {Rotation:[120f,0f]}");
            context.waitTicks(60);
            context.takeScreenshot("tank_water");
            server.runCommand("kill @e[type=!player]");
            // the recipe list beside a crafting table
            server.runCommand("fill -6 96 4 6 99 16 minecraft:dirt");
            server.runCommand("tp @a 0 100 0 0 45");
            server.runCommand("setblock 0 100 2 minecraft:crafting_table");
            context.waitTicks(20);
            context.getInput().holdKeyFor(options -> options.keyUse, 3);
            context.waitTicks(20);
            context.takeScreenshot("recipes");
            context.setScreen(() -> null);
            context.setScreen(() -> new dev.zombiecraft.client.LanguageScreen());
            context.waitTicks(10);
            context.takeScreenshot("language");
            context.setScreen(() -> null);
            context.waitTicks(10);
            // a training post: learn the whirl, then use it among zombies and watch from behind
            server.runCommand("kill @e[type=!player]");
            server.runCommand("fill -8 96 -4 8 99 16 minecraft:stone");
            server.runCommand("fill -8 100 -4 8 106 16 minecraft:air");
            server.runCommand("item replace entity @a weapon.mainhand with zombiecraftj:katana");
            server.runCommand("setblock 0 100 2 zombiecraftj:training_post[style=0]");
            server.runCommand("tp @a 0 100 0 0 35");
            context.waitTicks(20);
            context.getInput().holdKeyFor(options -> options.keyUse, 3);
            context.waitTicks(40);
            context.takeScreenshot("dojo_learn");
            server.runCommand("setblock 0 100 2 minecraft:air");
            server.runCommand("tp @a 0 100 4 0 10");
            for (int i = 0; i < 4; i++) {
                server.runCommand("summon zombiecraftj:runner " + (i - 1.5) * 1.5 + " 100 7 {NoAI:1b}");
            }
            context.waitTicks(20);
            context.getInput().holdKey(options -> options.keyShift);
            context.waitTicks(5);
            context.getInput().holdKeyFor(options -> options.keyUse, 2);
            context.waitTicks(3);
            context.takeScreenshot("sword_whirl");
            context.getInput().releaseKey(options -> options.keyShift);
            context.waitTicks(70);
            context.getInput().pressKey(options -> options.keyTogglePerspective);
            context.getInput().holdKey(options -> options.keyShift);
            context.waitTicks(5);
            context.getInput().holdKeyFor(options -> options.keyUse, 2);
            context.waitTicks(4);
            context.takeScreenshot("sword_whirl_third");
            context.getInput().releaseKey(options -> options.keyShift);
            context.getInput().pressKey(options -> options.keyTogglePerspective);
            context.getInput().pressKey(options -> options.keyTogglePerspective);
            // every new ruin, set out a few at a time and photographed from above
            String[] ruins = {"cottage", "brick_house", "stone_house", "manor", "black_manor", "white_villa", "pharmacy", "gun_shop", "grocery", "hardware_store", "bookstore", "apartments", "office_tower", "broken_hotel", "dark_tower", "sand_pyramid", "black_pyramid", "ziggurat", "sand_ziggurat", "bio_dome", "quarantine_dome", "bunker_dome", "snow_igloo", "red_pagoda", "jade_pagoda", "lighthouse", "signal_tower", "windmill", "old_mill", "shipwreck", "ghost_ship", "crashed_airliner", "crashed_bomber", "dead_train", "army_train", "refugee_tents", "army_tents", "medic_tents", "stone_fort", "wood_fort", "black_fort", "giant_statue", "golden_idol", "old_mine", "deep_mine", "wheat_greenhouse", "mushroom_greenhouse", "empty_pool", "stone_circle", "black_circle", "colosseum", "fight_pit", "radio_mast", "phone_mast", "satellite_dish", "meteor_site", "amethyst_meteor", "flesh_nest", "bone_nest", "parking_lot", "army_motor_pool", "playground", "broken_aqueduct", "plaza_fountain", "motel", "old_cinema", "grain_silos", "fuel_tanks", "broken_bridge", "castle_keep", "black_keep", "obelisk", "white_monument", "tower_crane", "dojo_wind", "arena_wind", "dojo_lightning", "peak_lightning", "peak_sky", "dojo_sky", "arena_wave", "peak_wave", "peak_guard", "arena_guard"};
            server.runCommand("gamemode spectator @a");
            for (int page = 0; page * 6 < ruins.length; page++) {
                int px = 400 + page * 160;
                server.runCommand("tp @a " + px + " 150 0");
                context.waitTicks(40);
                for (int i = 0; i < 6 && page * 6 + i < ruins.length; i++) {
                    server.runCommand("place template zombiecraftj:" + ruins[page * 6 + i] + " " + (px - 48 + i % 3 * 34) + " 100 " + (10 + i / 3 * 36));
                }
                server.runCommand("tp @a " + px + " 138 -14 0 47");
                context.waitTicks(60);
                context.takeScreenshot("ruins_" + page);
            }
            server.runCommand("gamemode creative @a");
            // the upgrade station: open it, buy a few levels for a gun
            server.runCommand("setblock 0 100 2 zombiecraftj:upgrade_station");
            server.runCommand("item replace entity @a weapon.mainhand with minecraft:air");
            server.runCommand("tp @a 0.5 100 0 0 30");
            context.waitTicks(20);
            context.takeScreenshot("station_block");
            context.getInput().pressKey(options -> options.keyUse);
            context.waitTicks(20);
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().get(0);
                var menu = player.containerMenu;
                menu.getSlot(0).set(new net.minecraft.world.item.ItemStack(dev.zombiecraft.ModItems.get("ak")));
                for (int id : new int[]{2, 2, 2, 3, 5}) menu.clickMenuButton(player, id);
            });
            context.waitTicks(20);
            context.takeScreenshot("station_menu");
            context.runOnClient(client -> client.player.closeContainer());
            server.runCommand("setblock 0 100 2 minecraft:air");
            context.waitTicks(10);
            String[] items = {"canned_beans", "energy_drink", "pizza_slice", "burger", "medkit", "receiver", "motor", "auto_turret", "warlord_spawn_egg"};
            for (int i = 0; i < 9; i++) server.runCommand("item replace entity @a hotbar." + i + " with zombiecraftj:" + items[i]);
            context.waitTicks(20);
            context.takeScreenshot("items_hotbar");
        }
        // a normal world, to look at the ground, the trees and the wrecks
        try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).create()) {
            TestServerContext server = world.getServer();
            world.getClientWorld().waitForChunksRender();
            server.runCommand("gamemode spectator @a");
            server.runCommand("time set 6000");
            server.runCommand("execute as @a at @s run tp @s ~ 110 ~ 0 25");
            context.waitTicks(100);
            world.getClientWorld().waitForChunksRender();
            context.takeScreenshot("world_1");
            server.runCommand("execute as @a at @s run tp @s ~60 95 ~60 135 20");
            context.waitTicks(100);
            world.getClientWorld().waitForChunksRender();
            context.takeScreenshot("world_2");
            // at eye level on the ground
            server.runCommand("execute as @a at @s positioned over motion_blocking_no_leaves run tp @s ~ ~3 ~ 0 8");
            context.waitTicks(80);
            world.getClientWorld().waitForChunksRender();
            context.takeScreenshot("ground_1");
            server.runCommand("execute as @a at @s run fill ~-12 ~-4 ~4 ~12 ~-4 ~22 minecraft:coarse_dirt");
            server.runCommand("execute as @a at @s run fill ~-12 ~-3 ~4 ~12 ~6 ~22 minecraft:air");
            server.runCommand("execute as @a at @s run place template zombiecraftj:police_911 ~-9 ~-4 ~9");
            server.runCommand("execute as @a at @s run tp @s ~ ~1 ~-2 0 10");
            context.waitTicks(60);
            context.takeScreenshot("world_911");
        }
    }
}
