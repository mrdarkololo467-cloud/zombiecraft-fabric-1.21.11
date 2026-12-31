package dev.zombiecraft;

import com.mojang.serialization.Codec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Remembers which boss already came, so a restart does not bring it twice. */
public class BossDays extends SavedData {
    private static final Codec<BossDays> CODEC = Codec.INT.xmap(BossDays::new, d -> d.last);
    private static final SavedDataType<BossDays> TYPE = new SavedDataType<>("zombiecraftj_bosses", () -> new BossDays(0), CODEC, null);
    private int last;

    private BossDays(int last) {
        this.last = last;
    }

    /** True once for every new boss number. */
    public static boolean claim(ServerLevel level, int number) {
        BossDays data = level.getDataStorage().computeIfAbsent(TYPE);
        if (number <= data.last) return false;
        data.last = number;
        data.setDirty();
        return true;
    }
}
