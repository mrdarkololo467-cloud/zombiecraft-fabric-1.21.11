package dev.zombiecraft.client;

import dev.zombiecraft.TankEntity;
import dev.zombiecraft.TankPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/** Attack fires the tank weapons, jump moves to the next seat. */
public final class TankControls {
    private static boolean clicked;
    private static boolean jumped;
    private static boolean aboard;

    /** True when the attack button belongs to the tank and not to the held item. */
    public static boolean armed(LocalPlayer player) {
        if (!(player.getVehicle() instanceof TankEntity tank)) return false;
        int seat = tank.seatOf(player);
        return seat == 0 || seat == 1;
    }

    public static void init() {
        ClientPreAttackCallback.EVENT.register((client, player, clicks) -> {
            if (!armed(player)) return false;
            if (clicks > 0) clicked = true;
            return true;
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            LocalPlayer player = client.player;
            if (player == null) return;
            boolean riding = player.getVehicle() instanceof TankEntity;
            if (riding && !aboard) player.displayClientMessage(Component.translatable("zombiecraftj.tank.help"), false);
            aboard = riding;
            boolean tapped = false;
            while (client.options.keyJump.consumeClick()) tapped = true;
            boolean jump = client.screen == null && (client.options.keyJump.isDown() || tapped);
            if (riding && jump && !jumped) ClientPlayNetworking.send(new TankPayload(true));
            jumped = jump;
            boolean down = client.screen == null && (client.options.keyAttack.isDown() || clicked);
            clicked = false;
            if (down && armed(player)) ClientPlayNetworking.send(new TankPayload(false));
        });
    }

    private TankControls() {
    }
}
