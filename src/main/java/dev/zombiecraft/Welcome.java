package dev.zombiecraft;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** The green message every player gets when joining. */
public final class Welcome {
    public static void send(ServerPlayer player) {
        for (int i = 0; i < 9; i++) player.sendSystemMessage(Component.translatable("zombiecraftj.welcome." + i));
    }
}
