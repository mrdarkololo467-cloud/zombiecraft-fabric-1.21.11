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
