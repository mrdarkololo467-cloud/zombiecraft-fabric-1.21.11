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
    TOXIC(0.24, 22, 3, 0, 1.0, 10, 0, false),
    SPLITTER(0.24, 26, 4, 0, 1.2, 9, 1, false),
    LEAPER(0.29, 18, 4, 0, 0.95, 10, 0, false),
    THROWER(0.22, 24, 3, 2, 1.1, 9, 1, false),
    LEECH(0.27, 22, 4, 0, 1.0, 9, 2, false),
    STALKER(0.3, 16, 4, 0, 1.0, 8, 3, false),
    WEBBER(0.25, 20, 3, 0, 0.95, 9, 1, false),
    REGENERATOR(0.23, 34, 4, 0, 1.1, 8, 3, false),
    SPARK(0.26, 22, 3, 2, 1.0, 7, 5, false),
    SHADOW(0.26, 20, 4, 0, 1.05, 8, 3, false),
    GLUTTON(0.2, 44, 4, 0, 1.35, 8, 2, false),
    QUAKER(0.21, 50, 6, 6, 1.35, 6, 6, false),
    SHIELDER(0.21, 34, 5, 8, 1.15, 8, 4, false),
    LURKER(0.27, 20, 4, 0, 0.9, 7, 4, false),
    WEAKENER(0.24, 22, 3, 0, 1.0, 8, 4, false),
    JAMMER(0.25, 24, 3, 4, 1.0, 6, 6, false),
    SPIKED(0.22, 32, 5, 6, 1.1, 7, 5, false),
    BERSERKER(0.26, 30, 6, 0, 1.15, 7, 5, false),
    CHARGER(0.23, 36, 6, 4, 1.25, 8, 3, false),
    DIZZY(0.25, 20, 3, 0, 1.0, 7, 4, false),
    WITHERED(0.25, 26, 5, 0, 1.1, 6, 8, false),
    MAGNET(0.22, 30, 4, 4, 1.1, 6, 6, false),
    SWARMER(0.23, 30, 3, 0, 1.15, 6, 5, false),
    FLOATER(0.24, 22, 3, 0, 1.0, 6, 7, false),
    IGNITER(0.23, 24, 4, 2, 1.0, 8, 4, false),
    REVIVER(0.25, 24, 4, 2, 1.0, 7, 6, false),
    WARLORD(0.24, 50, 7, 10, 1.3, 4, 9, false),
    ICEMAN(0.23, 28, 4, 6, 1.05, 7, 3, false),
    JUGGERNAUT(0.19, 90, 10, 14, 1.6, 3, 10, false),
    PLAGUE(0.24, 30, 4, 2, 1.1, 6, 7, false),
    MARINE(0.24, 28, 4, 6, 1.0, 7, 2, false),
    RAIDER(0.24, 30, 4, 4, 1.05, 6, 3, false),
    HARPOONER(0.23, 26, 4, 2, 1.0, 6, 2, false),
    DIVER(0.27, 28, 6, 4, 1.0, 7, 1, false),
    BOMBARDIER(0.22, 30, 3, 6, 1.05, 5, 4, false),
    DEMOLISHER(0.25, 30, 3, 4, 1.15, 5, 3, false),
    GENERAL(0.22, 440, 8, 14, 1.7, 0, 0, true),
    SLAUGHTERER(0.25, 300, 12, 10, 1.9, 0, 0, true),
    DOCTOR(0.27, 360, 7, 8, 1.6, 0, 0, true),
    MOTHER(0.21, 340, 9, 8, 1.9, 0, 0, true),
    KING(0.26, 600, 14, 16, 2.0, 0, 0, true),
    HAMMER(0.23, 420, 13, 16, 1.8, 0, 0, true),
    ARACHNE(0.3, 460, 10, 8, 1.7, 0, 0, true),
    ICELORD(0.24, 500, 11, 14, 1.8, 0, 0, true),
    INFERNO(0.25, 540, 13, 12, 1.9, 0, 0, true),
    DRAGON(0.28, 800, 15, 14, 2.6, 0, 0, true);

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

    /** These swim after their prey and carry a weapon. */
    public boolean swimmer() {
        return this == MARINE || this == RAIDER || this == HARPOONER || this == DIVER || this == BOMBARDIER;
    }

    public String id() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
