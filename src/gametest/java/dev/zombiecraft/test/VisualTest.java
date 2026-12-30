package dev.zombiecraft.test;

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
            server.runCommand("execute as @a at @s run place template zombiecraftj:police_911 ~-9 ~-12 ~6");
            server.runCommand("execute as @a at @s run tp @s ~ ~-8 ~-2 0 12");
            context.waitTicks(40);
            context.takeScreenshot("world_911");
        }
    }
}
