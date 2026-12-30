package dev.zombiecraft;

import java.util.Map;

/** Generated: first person placement and reload timing for every gun. */
public final class GunViews {
    public record View(float hipY, float aimY, float aimZ, float scale, float muzzleY, float muzzleZ, int style, int reload, float gripZ, boolean twoHands) {
    }

    public static final Map<String, View> ALL = Map.ofEntries(
            Map.entry("m4", new View(3.4f, 5.69f, 1.0f, 0.85f, 7.8f, -13.6f, 0, 44, 10.5f, true)),
            Map.entry("ak", new View(3.4f, 5.94f, 1.0f, 0.85f, 7.6f, -11.6f, 0, 46, 10f, true)),
            Map.entry("smg", new View(3.4f, 5.35f, 1.0f, 0.85f, 7.8f, -4.2f, 0, 38, 9.5f, true)),
            Map.entry("shotgun", new View(3.4f, 7.13f, -5.0f, 0.85f, 8.3f, -13.2f, 1, 56, 10.5f, true)),
            Map.entry("sniper", new View(3.4f, 5.69f, 1.0f, 0.85f, 8f, -15.8f, 0, 52, 10.5f, true)),
            Map.entry("pistol", new View(3.4f, 6.62f, 1.0f, 0.85f, 8.5f, 1.6f, 0, 30, 10f, false)),
            Map.entry("silenced_pistol", new View(3.4f, 6.62f, 1.0f, 0.85f, 8.4f, -5f, 0, 30, 10f, false)),
            Map.entry("revolver", new View(3.4f, 6.45f, 0.0f, 0.85f, 8.8f, -1.3f, 1, 50, 11f, false)),
            Map.entry("minigun", new View(1.5f, 2.9f, -4.0f, 0.7f, 7f, -14.4f, 0, 80, 13f, true)),
            Map.entry("rpg", new View(1.5f, 5.66f, -7.0f, 0.7f, 9f, -15.8f, 2, 50, 11f, true)));

    private GunViews() {
    }
}
