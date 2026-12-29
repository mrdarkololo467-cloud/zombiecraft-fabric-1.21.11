package dev.zombiecraft;

public enum Kind {
    //      speed  health damage armor scale  weight minTier boss
    RUNNER(0.32, 16, 3, 0, 1.0, 40, 0, false),
    CRAWLER(0.28, 12, 3, 0, 0.55, 25, 0, false),
    SPITTER(0.23, 20, 3, 2, 1.0, 20, 1, false),
    HUNTER(0.28, 22, 4, 0, 1.0, 18, 2, false),
    MIMIC(0.27, 24, 5, 2, 1.0, 10, 2, false),
    BOMBER(0.27, 18, 2, 0, 1.05, 14, 2, false),
    BURNING(0.25, 22, 4, 0, 1.0, 14, 3, false),
    BLOATER(0.19, 30, 3, 0, 1.15, 14, 3, false),
    BRUTE(0.20, 60, 8, 10, 1.4, 10, 4, false),
    PULLER(0.23, 24, 4, 2, 1.1, 10, 4, false),
    FROST(0.23, 26, 4, 6, 1.0, 12, 5, false),
    ARMORED(0.21, 34, 5, 18, 1.1, 10, 5, false),
    SCREAMER(0.25, 20, 2, 0, 1.0, 8, 6, false),
    NURSE(0.24, 26, 3, 2, 1.0, 8, 7, false),
    GHOST(0.28, 14, 4, 0, 1.0, 7, 8, false),
    BUTCHER(0.24, 45, 9, 8, 1.2, 7, 9, false),
    GENERAL(0.23, 300, 8, 14, 1.35, 0, 0, true),
    SLAUGHTERER(0.25, 350, 12, 10, 1.7, 0, 0, true),
    DOCTOR(0.27, 260, 7, 8, 1.2, 0, 0, true),
    MOTHER(0.20, 320, 9, 8, 1.8, 0, 0, true),
    KING(0.26, 500, 14, 16, 1.8, 0, 0, true);

    public final double speed, health, damage, armor, scale;
    public final int weight, minTier;
    public final boolean boss;

    Kind(double speed, double health, double damage, double armor, double scale, int weight, int minTier, boolean boss) {
        this.speed = speed;
        this.health = health;
        this.damage = damage;
        this.armor = armor;
        this.scale = scale;
        this.weight = weight;
        this.minTier = minTier;
        this.boss = boss;
    }

    public String id() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
