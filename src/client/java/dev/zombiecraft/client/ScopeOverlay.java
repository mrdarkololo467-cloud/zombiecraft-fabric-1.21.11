package dev.zombiecraft.client;

import dev.zombiecraft.ZombieCraft;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.gui.GuiGraphics;

/** The black sniper scope with its crosshair. */
public final class ScopeOverlay {
    public static void init() {
        HudElementRegistry.addLast(ZombieCraft.id("scope"), (graphics, delta) -> {
            if (GunAnim.scoped()) draw(graphics);
        });
    }

    private static void draw(GuiGraphics g) {
        int w = g.guiWidth();
        int h = g.guiHeight();
        int cx = w / 2;
        int cy = h / 2;
        int r = (int) (h * 0.46f);
        g.fill(0, 0, w, cy - r, 0xFF000000);
        g.fill(0, cy + r, w, h, 0xFF000000);
        for (int dy = -r; dy < r; dy++) {
            int half = (int) Math.sqrt((double) r * r - (double) dy * dy);
            g.fill(0, cy + dy, cx - half, cy + dy + 1, 0xFF000000);
            g.fill(cx + half, cy + dy, w, cy + dy + 1, 0xFF000000);
        }
        g.fill(cx - r, cy, cx - 6, cy + 1, 0xFF101010);
        g.fill(cx + 6, cy, cx + r, cy + 1, 0xFF101010);
        g.fill(cx, cy - r, cx + 1, cy - 6, 0xFF101010);
        g.fill(cx, cy + 6, cx + 1, cy + r, 0xFF101010);
        g.fill(cx, cy, cx + 1, cy + 1, 0xFFFF2020);
        for (int i = 1; i <= 3; i++) g.fill(cx - 4, cy + i * 12, cx + 5, cy + i * 12 + 1, 0xFF101010);
    }
}
