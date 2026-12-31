package dev.zombiecraft;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** The green message every player gets when joining. */
public final class Welcome {
    private static final String[] LINES = {
            "§a§l☣ أهلاً بيك بعالم ZombieCraft ☣",
            "§aالعالم خرب، والزومبي يطلع بالصبح والليل.",
            "§aكل 5 أيام تزيد الصعوبه لحد يوم 100، وكل 10 أيام ليلة الدم ويطلع زعيم.",
            "§aشفت + يسار (تكسير) بالبيكاكس على الخام = يكسر العرق كله.",
            "§aالسلاح: يسار = رمي، يمين = تصويب، والتلقيم تلقائي.",
            "§aدوّر بالسيارات والبنايات على الأكل والمعدات.",
            "§aاصنع القطع أول، ومنها السلاح والرشاش الأوتوماتيكي.",
            "§aاصنع آلة التطوير وطوّر أسلحتك من I لحد V.",
            "§a/zombiecraft max 40  ← إذا اللعبه تعلك قلل العدد، و /zombiecraft auto يرجعه."};

    public static void send(ServerPlayer player) {
        for (String line : LINES) player.sendSystemMessage(Component.literal(line));
    }
}
