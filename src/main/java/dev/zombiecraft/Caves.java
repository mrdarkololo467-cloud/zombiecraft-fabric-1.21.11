package dev.zombiecraft;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public final class Caves {
    public static boolean inCave(Level level, BlockPos pos) {
        return pos.getY() < level.getSeaLevel() + 6 && !level.canSeeSky(pos.above());
    }
}
