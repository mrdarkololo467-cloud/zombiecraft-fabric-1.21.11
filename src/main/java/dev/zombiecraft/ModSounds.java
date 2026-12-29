package dev.zombiecraft;

import net.minecraft.sounds.SoundEvent;

public final class ModSounds {
    public static SoundEvent get(String name) {
        return SoundEvent.createVariableRangeEvent(ZombieCraft.id(name));
    }
}
