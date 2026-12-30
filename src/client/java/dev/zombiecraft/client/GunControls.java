package dev.zombiecraft.client;

import dev.zombiecraft.Caves;
import dev.zombiecraft.FirePayload;
import dev.zombiecraft.GunItem;
import dev.zombiecraft.ModSounds;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/** Left click fires, right click aims (zoom), and footsteps echo in caves. */
public final class GunControls {
    private static boolean clicked;
    private static boolean wasDown;
    private static int wait;
    private static int normalFov = -1;
    private static double walked;
    private static int echoIn = -1;

    public static void init() {
        // a gun never punches or breaks blocks
        ClientPreAttackCallback.EVENT.register((client, player, clicks) -> {
            if (!(player.getMainHandItem().getItem() instanceof GunItem)) return false;
            if (clicks > 0) clicked = true;
            return true;
        });
        ClientTickEvents.END_CLIENT_TICK.register(GunControls::tick);
    }

    private static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null || client.level == null) {
            restore(client);
            return;
        }
        boolean down = client.screen == null && (client.options.keyAttack.isDown() || clicked);
        clicked = false;
        ItemStack held = player.getMainHandItem();
        if (wait > 0) wait--;
        if (down && held.getItem() instanceof GunItem gun && (gun.automatic() || !wasDown)) {
            ClientPlayNetworking.send(FirePayload.INSTANCE);
            if (wait == 0 && !player.getCooldowns().isOnCooldown(held) && !GunItem.isEmpty(held)) {
                player.setXRot(player.getXRot() - gun.spec().recoil());
                wait = gun.spec().delay();
            }
        }
        wasDown = down;

        ItemStack using = player.getUseItem();
        if (client.screen == null && player.isUsingItem() && using.getItem() instanceof GunItem gun) {
            if (normalFov < 0) normalFov = client.options.fov().get();
            client.options.fov().set(Math.max(30, (int) (normalFov * gun.zoom())));
        } else {
            restore(client);
        }
        echo(client, player);
    }

    private static void restore(Minecraft client) {
        if (normalFov >= 0) {
            client.options.fov().set(normalFov);
            normalFov = -1;
        }
    }

    private static void echo(Minecraft client, LocalPlayer player) {
        if (echoIn >= 0 && echoIn-- == 0) {
            client.level.playLocalSound(player.getX(), player.getY(), player.getZ(), ModSounds.get("step_echo"),
                    SoundSource.PLAYERS, 0.35f, 0.9f, false);
        }
        if (!player.onGround() || player.isShiftKeyDown() || !Caves.inCave(client.level, player.blockPosition())) return;
        walked += Math.sqrt(player.getDeltaMovement().horizontalDistanceSqr());
        if (walked > 2.2) {
            walked = 0;
            echoIn = 4;
        }
    }
}
