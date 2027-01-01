package dev.zombiecraft.client;

import dev.zombiecraft.Caves;
import dev.zombiecraft.FirePayload;
import dev.zombiecraft.GunItem;
import dev.zombiecraft.ModSounds;
import dev.zombiecraft.Upgrade;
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
    private static float climb;
    private static float settle;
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
        if (player == null || client.level == null) return;
        boolean down = client.screen == null && (client.options.keyAttack.isDown() || clicked);
        clicked = false;
        ItemStack held = player.getMainHandItem();
        if (wait > 0) wait--;
        if (down && !TankControls.armed(player) && held.getItem() instanceof GunItem gun && (gun.automatic() || !wasDown)) {
            ClientPlayNetworking.send(FirePayload.INSTANCE);
            if (wait == 0 && !player.getCooldowns().isOnCooldown(held) && !GunItem.isEmpty(held)) {
                float steady = 1f - 0.15f * Upgrade.STABILITY.level(held);
                float force = gun.spec().recoil() * steady * (GunAnim.aiming() ? 1.1f : 1.45f);
                climb += force;
                player.setYRot(player.getYRot() + (player.getRandom().nextFloat() - 0.5f) * force * 0.7f);
                GunAnim.shot(gun.spec().recoil() * steady);
                wait = gun.spec().delay();
            }
        }
        wasDown = down;

        kick(player);
        GunAnim.tick(player);
        echo(client, player);
    }

    /** The view jumps up with a shot, then partly settles back. */
    private static void kick(LocalPlayer player) {
        if (climb > 0.01f) {
            float step = climb * 0.65f;
            climb -= step;
            settle += step * 0.4f;
            player.setXRot(Math.max(-90f, player.getXRot() - step));
        }
        if (settle > 0.01f) {
            float step = settle * 0.18f;
            settle -= step;
            player.setXRot(Math.min(90f, player.getXRot() + step));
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
