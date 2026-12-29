package dev.zombiecraft;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

public final class ModEffects {
    public static Holder<MobEffect> INFECTION;

    private static class Infection extends MobEffect {
        Infection() {
            super(MobEffectCategory.HARMFUL, 0x3F6B1E);
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
            return duration % 80 == 0;
        }

        @Override
        public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
            if (entity.getHealth() > 2f) entity.hurtServer(level, level.damageSources().magic(), 1f);
            return true;
        }
    }

    public static void init() {
        INFECTION = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, ZombieCraft.id("infection"), new Infection());
    }
}
