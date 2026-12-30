package dev.zombiecraft;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** The special powers of the thirty extra zombies. */
public final class Abilities {
    private static void effect(LivingEntity who, Holder<MobEffect> effect, int ticks, int level) {
        who.addEffect(new MobEffectInstance(effect, ticks, level));
    }

    private static void sound(ModZombie z, SoundEvent sound, float pitch) {
        z.level().playSound(null, z.getX(), z.getY(), z.getZ(), sound, SoundSource.HOSTILE, 1.2f, pitch);
    }

    private static void puff(ServerLevel level, ParticleOptions particle, LivingEntity at, int count, double spread) {
        level.sendParticles(particle, at.getX(), at.getY() + 1, at.getZ(), count, spread, 0.6, spread, 0.02);
    }

    private static void line(ServerLevel level, ParticleOptions particle, LivingEntity from, LivingEntity to) {
        Vec3 a = from.getEyePosition();
        Vec3 step = to.getEyePosition().subtract(a).scale(1.0 / 16);
        for (int i = 1; i < 16; i++) {
            Vec3 p = a.add(step.scale(i));
            level.sendParticles(particle, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }

    private static void launch(LivingEntity who, Vec3 velocity) {
        who.setDeltaMovement(velocity);
        who.hurtMarked = true;
    }

    private static boolean moveNear(ServerLevel level, ModZombie z, Vec3 wanted) {
        BlockPos pos = BlockPos.containing(wanted);
        for (int dy = 2; dy >= -3; dy--) {
            BlockPos p = pos.above(dy);
            if (level.getBlockState(p).getCollisionShape(level, p).isEmpty()
                    && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()
                    && !level.getBlockState(p.below()).getCollisionShape(level, p.below()).isEmpty()) {
                z.teleportTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
                return true;
            }
        }
        return false;
    }

    private static void summon(ServerLevel level, ModZombie from, Kind kind, int count, String tag) {
        for (int i = 0; i < count; i++) {
            ModZombie z = ModEntities.TYPES.get(kind).create(level, EntitySpawnReason.MOB_SUMMONED);
            if (z == null) continue;
            z.setPos(from.getX() + level.getRandom().nextFloat() - 0.5, from.getY(), from.getZ() + level.getRandom().nextFloat() - 0.5);
            if (tag != null) z.addTag(tag);
            level.addFreshEntity(z);
        }
    }

    private static boolean crowded(ServerLevel level, ModZombie z) {
        return level.getEntitiesOfClass(Zombie.class, z.getBoundingBox().inflate(20)).size() > 25;
    }

    /** Powers that need no cooldown. */
    public static void always(ServerLevel level, ModZombie z, LivingEntity target, double d) {
        switch (z.kind()) {
            case STALKER -> {
                if (z.tickCount % 10 == 0 && d > 6) effect(z, MobEffects.INVISIBILITY, 20, 0);
            }
            case BERSERKER -> {
                if (z.tickCount % 20 == 0 && z.getHealth() < z.getMaxHealth() / 2) {
                    effect(z, MobEffects.SPEED, 40, 1);
                    effect(z, MobEffects.STRENGTH, 40, 1);
                    puff(level, ParticleTypes.ANGRY_VILLAGER, z, 3, 0.4);
                }
            }
            case REGENERATOR -> {
                if (z.tickCount % 20 == 0 && z.getHealth() < z.getMaxHealth() && !z.isOnFire()) {
                    z.heal(3f);
                    puff(level, ParticleTypes.HAPPY_VILLAGER, z, 4, 0.4);
                }
            }
            case PLAGUE -> {
                if (z.tickCount % 20 == 0) {
                    puff(level, ParticleTypes.SPORE_BLOSSOM_AIR, z, 30, 2.0);
                    if (d < 4 && !target.hasEffect(ModEffects.INFECTION)) effect(target, ModEffects.INFECTION, 1800, 0);
                }
            }
            default -> {
            }
        }
    }

    /** Uses a power if it can, and returns how long to wait before the next one. */
    public static int use(ServerLevel level, ModZombie z, LivingEntity target, double d, boolean sees) {
        Vec3 towards = target.position().subtract(z.position()).normalize();
        switch (z.kind()) {
            case LEAPER -> {
                if (z.onGround() && d > 3 && d < 14) {
                    launch(z, new Vec3(towards.x * 1.2, 0.65, towards.z * 1.2));
                    sound(z, SoundEvents.SLIME_JUMP, 0.6f);
                    return 60;
                }
            }
            case CHARGER -> {
                if (z.onGround() && sees && d > 4 && d < 16) {
                    launch(z, new Vec3(towards.x * 1.8, 0.2, towards.z * 1.8));
                    sound(z, SoundEvents.RAVAGER_ROAR, 1.3f);
                    return 100;
                }
            }
            case THROWER -> {
                if (sees && d > 5 && d < 22) {
                    line(level, ParticleTypes.CLOUD, z, target);
                    target.hurtServer(level, level.damageSources().mobAttack(z), 4f);
                    sound(z, SoundEvents.STONE_BREAK, 0.7f);
                    return 70;
                }
            }
            case WEBBER -> {
                if (sees && d > 3 && d < 12) {
                    line(level, ParticleTypes.SNOWFLAKE, z, target);
                    effect(target, MobEffects.SLOWNESS, 60, 2);
                    sound(z, SoundEvents.SPIDER_AMBIENT, 0.8f);
                    return 120;
                }
            }
            case SPARK -> {
                if (sees && d > 2 && d < 12) {
                    line(level, ParticleTypes.ELECTRIC_SPARK, z, target);
                    puff(level, ParticleTypes.ELECTRIC_SPARK, target, 30, 0.5);
                    target.hurtServer(level, level.damageSources().lightningBolt(), 5f);
                    sound(z, SoundEvents.TRIDENT_THUNDER.value(), 1.8f);
                    return 110;
                }
            }
            case SHADOW -> {
                if (sees && d < 10) {
                    effect(target, MobEffects.DARKNESS, 100, 0);
                    puff(level, ParticleTypes.SQUID_INK, z, 25, 1.0);
                    return 200;
                }
            }
            case GLUTTON -> {
                if (d < 6 && target instanceof ServerPlayer) {
                    effect(target, MobEffects.HUNGER, 200, 2);
                    sound(z, SoundEvents.PLAYER_BURP, 0.6f);
                    return 160;
                }
            }
            case QUAKER -> {
                if (z.onGround() && d < 6) {
                    for (LivingEntity near : level.getEntitiesOfClass(ServerPlayer.class, z.getBoundingBox().inflate(6))) {
                        launch(near, new Vec3(0, 0.8, 0));
                        near.hurtServer(level, level.damageSources().mobAttack(z), 4f);
                    }
                    puff(level, ParticleTypes.EXPLOSION, z, 8, 2.5);
                    sound(z, SoundEvents.GENERIC_EXPLODE.value(), 0.6f);
                    return 140;
                }
            }
            case LURKER -> {
                if (d > 6 && d < 24) {
                    Vec3 look = target.getViewVector(1f);
                    puff(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, z, 10, 0.3);
                    if (moveNear(level, z, target.position().subtract(look.x * 2.5, 0, look.z * 2.5))) sound(z, SoundEvents.GRAVEL_BREAK, 0.6f);
                    return 160;
                }
            }
            case WEAKENER -> {
                if (sees && d < 10) {
                    line(level, ParticleTypes.WITCH, z, target);
                    effect(target, MobEffects.WEAKNESS, 120, 1);
                    effect(target, MobEffects.MINING_FATIGUE, 120, 0);
                    return 160;
                }
            }
            case JAMMER -> {
                if (sees && d < 16 && target instanceof ServerPlayer player) {
                    ItemStack held = player.getMainHandItem();
                    if (held.getItem() instanceof GunItem) {
                        line(level, ParticleTypes.SCULK_SOUL, z, target);
                        player.getCooldowns().addCooldown(held, 40);
                        sound(z, SoundEvents.BEACON_DEACTIVATE, 1.6f);
                        return 140;
                    }
                }
            }
            case DIZZY -> {
                if (sees && d < 10) {
                    line(level, ParticleTypes.WITCH, z, target);
                    effect(target, MobEffects.NAUSEA, 140, 0);
                    return 220;
                }
            }
            case MAGNET -> {
                if (d < 14) {
                    for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, z.getBoundingBox().inflate(14))) {
                        Vec3 pull = z.position().subtract(player.position()).normalize();
                        launch(player, new Vec3(pull.x * 0.8, 0.3, pull.z * 0.8));
                        line(level, ParticleTypes.PORTAL, z, player);
                    }
                    sound(z, SoundEvents.BEACON_ACTIVATE, 0.6f);
                    return 130;
                }
            }
            case SWARMER -> {
                if (d < 20 && !crowded(level, z)) {
                    summon(level, z, Kind.CRAWLER, 2, null);
                    puff(level, ParticleTypes.POOF, z, 20, 0.8);
                    return 220;
                }
            }
            case FLOATER -> {
                if (sees && d < 12) {
                    line(level, ParticleTypes.END_ROD, z, target);
                    effect(target, MobEffects.LEVITATION, 30, 1);
                    return 160;
                }
            }
            case IGNITER -> {
                if (sees && d > 3 && d < 14) {
                    line(level, ParticleTypes.FLAME, z, target);
                    target.igniteForSeconds(4);
                    sound(z, SoundEvents.BLAZE_SHOOT, 0.9f);
                    return 110;
                }
            }
            case WARLORD -> {
                for (Zombie other : level.getEntitiesOfClass(Zombie.class, z.getBoundingBox().inflate(14))) {
                    effect(other, MobEffects.RESISTANCE, 160, 0);
                    effect(other, MobEffects.STRENGTH, 160, 0);
                    other.setTarget(target);
                }
                puff(level, ParticleTypes.TOTEM_OF_UNDYING, z, 30, 1.5);
                sound(z, SoundEvents.RAVAGER_ROAR, 0.7f);
                return 160;
            }
            case ICEMAN -> {
                if (sees && d < 11) {
                    line(level, ParticleTypes.SNOWFLAKE, z, target);
                    effect(target, MobEffects.SLOWNESS, 80, 1);
                    target.setTicksFrozen(target.getTicksRequiredToFreeze() + 60);
                    return 110;
                }
            }
            default -> {
            }
        }
        return 0;
    }

    public static void init() {
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            if (blocked || !(entity.level() instanceof ServerLevel level)) return;
            // our zombie bit somebody
            if (source.getDirectEntity() instanceof ModZombie z) {
                if (z.kind() == Kind.LEECH) {
                    z.heal(Math.max(4f, taken * 2f));
                    puff(level, ParticleTypes.DAMAGE_INDICATOR, z, 6, 0.3);
                }
                if (z.kind() == Kind.WITHERED) effect(entity, MobEffects.WITHER, 80, 0);
            }
            // somebody hit a spiked zombie from close up
            if (entity instanceof ModZombie z && z.kind() == Kind.SPIKED && source.getDirectEntity() instanceof ServerPlayer player) {
                player.hurtServer(level, level.damageSources().thorns(z), 3f);
            }
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!(entity instanceof ModZombie z) || !(z.level() instanceof ServerLevel level)) return;
            if (z.kind() == Kind.TOXIC) {
                puff(level, ParticleTypes.ITEM_SLIME, z, 80, 2.0);
                for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, z.getBoundingBox().inflate(4))) {
                    effect(player, MobEffects.POISON, 100, 0);
                }
                sound(z, SoundEvents.SLIME_SQUISH, 0.6f);
            }
            if (z.kind() == Kind.SPLITTER) summon(level, z, Kind.RUNNER, 2, null);
            if (z.kind() == Kind.REVIVER && !z.getTags().contains("zc_risen")) {
                summon(level, z, Kind.REVIVER, 1, "zc_risen");
                puff(level, ParticleTypes.SOUL, z, 20, 0.5);
            }
        });
    }

    private Abilities() {
    }
}
