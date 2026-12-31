package dev.zombiecraft.client;

import dev.zombiecraft.Director;
import dev.zombiecraft.ZombieCraft;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

/** The day, the clock and the difficulty in the top left corner. */
public final class DayHud {
    public static void init() {
        HudElementRegistry.addLast(ZombieCraft.id("day"), (graphics, delta) -> {
            Minecraft client = Minecraft.getInstance();
            Level level = client.level;
            if (level == null || client.options.hideGui || client.getDebugOverlay().showDebugScreen()) return;
            long day = Director.day(level);
            long clock = level.getDayTime() % 24000;
            // tick 0 is six in the morning
            String time = String.format("%02d:%02d", (clock / 1000 + 6) % 24, clock % 1000 * 60 / 1000);
            boolean night = clock >= 13000 && clock < 23000;
            Component top = Component.translatable("zombiecraftj.hud.day", day, time);
            Component bottom = Component.translatable("zombiecraftj.hud.level", Director.tier(level), 10 - day % 10);
            if (day % 10 == 0) bottom = Component.translatable("zombiecraftj.hud.blood", Director.tier(level));
            int width = Math.max(client.font.width(top), client.font.width(bottom)) + 8;
            graphics.fill(3, 3, 3 + width, 27, 0x90000000);
            graphics.fill(3, 3, 5, 27, night ? 0xFFB00000 : 0xFFE0A000);
            graphics.drawString(client.font, top, 8, 6, night ? 0xFFFF7070 : 0xFFFFE9A0);
            graphics.drawString(client.font, bottom, 8, 17, 0xFFBBBBBB);
        });
    }

    private DayHud() {
    }
}
