package dev.zombiecraft.client;

import dev.zombiecraft.Director;
import dev.zombiecraft.ZombieCraft;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;

/** A pulsing red tint while the blood moon is up. */
public final class BloodMoon {
    public static void init() {
        HudElementRegistry.addFirst(ZombieCraft.id("blood_moon"), (graphics, delta) -> {
            Level level = Minecraft.getInstance().level;
            if (level == null || level.dimension() != Level.OVERWORLD || !Director.bloodMoon(level)) return;
            int alpha = 0x28 + (int) (10 * Math.sin(level.getGameTime() * 0.08));
            graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), alpha << 24 | 0x900000);
        });
    }

    private BloodMoon() {
    }
}
