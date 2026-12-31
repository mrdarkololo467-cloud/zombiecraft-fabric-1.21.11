package dev.zombiecraft;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** The fight of one boss: roars, its own attacks, and rage below half health. */
public final class BossAI {
    private enum Move { NONE, ROAR, SLAM, SHOOT, BREATH, FLY, DIVE }

    private final ModZombie boss;
    private Move move = Move.NONE;
    private int ticks;
    private int cooldown = 60;
    private int special = 100;
    private boolean enraged;
    private boolean met;

    BossAI(ModZombie boss) {
        this.boss = boss;
    }

    private void roar(ServerLevel level) {
        level.playSound(null, boss.getX(), boss.getY(), boss.getZ(), ModSounds.get("boss_" + boss.kind().id()), SoundSource.HOSTILE, 6f, 1f);
        start(Move.ROAR, Pose.ROARING, 30);
    }

    private void start(Move next, Pose pose, int length) {
        move = next;
        ticks = length;
        boss.setPose(pose);
        boss.getNavigation().stop();
    }

    private void stop() {
        move = Move.NONE;
        boss.setNoGravity(false);
        boss.setPose(Pose.STANDING);
    }

    private static void effect(LivingEntity who, Holder<MobEffect> effect, int ticks, int level) {
        who.addEffect(new MobEffectInstance(effect, ticks, level));
    }

    private void line(ServerLevel level, ParticleOptions particle, Vec3 to) {
        Vec3 from = boss.getEyePosition();
        Vec3 step = to.subtract(from).scale(1.0 / 24);
        for (int i = 2; i < 24; i++) {
            Vec3 p = from.add(step.scale(i));
            level.sendParticles(particle, p.x, p.y, p.z, 2, 0.08, 0.08, 0.08, 0);
        }
    }

    private void summon(ServerLevel level, Kind kind, int count) {
        if (level.getEntitiesOfClass(Zombie.class, boss.getBoundingBox().inflate(24)).size() > 25) return;
        for (int i = 0; i < count; i++) {
            ModZombie z = ModEntities.TYPES.get(kind).create(level, EntitySpawnReason.MOB_SUMMONED);
            if (z == null) continue;
            z.setPos(boss.getX() + boss.getRandom().nextInt(5) - 2, boss.getY(), boss.getZ() + boss.getRandom().nextInt(5) - 2);
            level.addFreshEntity(z);
            z.setTarget(boss.getTarget());
        }
    }

    private Iterable<ServerPlayer> near(ServerLevel level, double range) {
        return level.getEntitiesOfClass(ServerPlayer.class, boss.getBoundingBox().inflate(range), p -> !p.isCreative() && !p.isSpectator());
    }

    private void hit(ServerLevel level, LivingEntity target, float damage) {
        target.hurtServer(level, level.damageSources().mobAttack(boss), damage);
    }

    private void launch(LivingEntity who, double x, double y, double z) {
        who.setDeltaMovement(x, y, z);
        who.hurtMarked = true;
    }

    /** Returns true while the boss is busy with a move and should not walk. */
    boolean tick(ServerLevel level, LivingEntity target) {
        Kind kind = boss.kind();
        boss.fallDistance = 0;
        if (target != null && !met) {
            met = true;
            roar(level);
        }
        if (!enraged && boss.getHealth() < boss.getMaxHealth() / 2) {
            enraged = true;
            effect(boss, MobEffects.SPEED, -1, 0);
            boss.setNoGravity(false);
            roar(level);
        }
        if (move != Move.NONE) return run(level, target);
        if (target == null) return false;

        if (cooldown > 0) cooldown--;
        if (special > 0) special--;
        double d = boss.distanceTo(target);
        boolean sees = boss.hasLineOfSight(target);
        Vec3 towards = target.position().subtract(boss.position()).normalize();
        float rage = enraged ? 0.6f : 1f;

        // spiders go straight up walls
        if (kind == Kind.ARACHNE && boss.horizontalCollision) {
            Vec3 v = boss.getDeltaMovement();
            boss.setDeltaMovement(v.x, 0.3, v.z);
        }
        // anyone within reach of a big boss gets a ground smash now and then
        if (special == 0 && d < 3 + kind.scale * 1.5 && kind != Kind.DOCTOR && kind != Kind.GENERAL) {
            special = (int) (170 * rage);
            start(Move.SLAM, Pose.SHOOTING, 30);
            return true;
        }
        if (cooldown > 0) return false;

        switch (kind) {
            case SLAUGHTERER -> {
                if (sees && d > 6 && d < 20) {
                    // the hook drags you in
                    line(level, ParticleTypes.CRIT, target.getEyePosition());
                    launch(target, -towards.x * 1.6, 0.45, -towards.z * 1.6);
                    hit(level, target, 4f);
                    cooldown = (int) (100 * rage);
                }
            }
            case MOTHER -> {
                summon(level, Kind.CRAWLER, enraged ? 5 : 3);
                if (sees && d < 14) {
                    line(level, ParticleTypes.ITEM_SLIME, target.getEyePosition());
                    effect(target, MobEffects.POISON, 100, 1);
                }
                cooldown = (int) (180 * rage);
            }
            case DOCTOR -> {
                for (Zombie z : level.getEntitiesOfClass(Zombie.class, boss.getBoundingBox().inflate(14))) {
                    z.heal(z == boss ? 4f : 10f);
                    effect(z, MobEffects.STRENGTH, 200, 0);
                }
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, boss.getX(), boss.getY() + 2, boss.getZ(), 30, 4, 1.5, 4, 0);
                summon(level, boss.getRandom().nextBoolean() ? Kind.BOMBER : Kind.SPITTER, 1);
                if (sees && d < 18) {
                    line(level, ParticleTypes.HAPPY_VILLAGER, target.getEyePosition());
                    effect(target, MobEffects.POISON, 100, 1);
                    effect(target, ModEffects.INFECTION, 1200, 0);
                }
                cooldown = (int) (140 * rage);
            }
            case HAMMER -> {
                if (boss.onGround() && d > 5 && d < 18) {
                    // a leap that ends in a smash
                    launch(boss, towards.x * d * 0.11, 0.8, towards.z * d * 0.11);
                    special = 14;
                    cooldown = (int) (130 * rage);
                }
            }
            case GENERAL -> {
                if (sees && d < 36) {
                    start(Move.SHOOT, Pose.SPIN_ATTACK, enraged ? 120 : 80);
                    cooldown = 0;
                }
            }
            case ARACHNE -> {
                if (sees && d < 16) {
                    line(level, ParticleTypes.SNOWFLAKE, target.getEyePosition());
                    effect(target, MobEffects.SLOWNESS, 70, 3);
                    summon(level, Kind.WEBBER, 1);
                }
                if (boss.onGround() && d > 4) launch(boss, towards.x * 1.4, 0.6, towards.z * 1.4);
                cooldown = (int) (120 * rage);
            }
            case ICELORD -> {
                if (sees && d < 20) {
                    line(level, ParticleTypes.SNOWFLAKE, target.getEyePosition());
                    hit(level, target, 7f);
                }
                for (ServerPlayer p : near(level, 9)) {
                    effect(p, MobEffects.SLOWNESS, 80, 2);
                    effect(p, MobEffects.MINING_FATIGUE, 80, 1);
                    p.setTicksFrozen(p.getTicksRequiredToFreeze() + 100);
                }
                level.sendParticles(ParticleTypes.SNOWFLAKE, boss.getX(), boss.getY() + 2, boss.getZ(), 250, 6, 2, 6, 0.05);
                cooldown = (int) (100 * rage);
            }
            case INFERNO -> {
                if (sees && d < 24) {
                    line(level, ParticleTypes.FLAME, target.getEyePosition());
                    hit(level, target, 6f);
                    target.igniteForSeconds(5);
                    level.sendParticles(ParticleTypes.EXPLOSION, target.getX(), target.getY() + 1, target.getZ(), 3, 0.5, 0.5, 0.5, 0);
                }
                for (ServerPlayer p : near(level, 6)) p.igniteForSeconds(3);
                level.sendParticles(ParticleTypes.LAVA, boss.getX(), boss.getY() + 1, boss.getZ(), 30, 3, 0.5, 3, 0);
                cooldown = (int) (80 * rage);
            }
            case KING -> {
                summon(level, enraged ? Kind.BRUTE : Kind.ARMORED, 2);
                if (boss.onGround() && d > 5) launch(boss, towards.x * 1.3, 0.7, towards.z * 1.3);
                if (sees && d < 20) {
                    line(level, ParticleTypes.PORTAL, target.getEyePosition());
                    effect(target, MobEffects.WITHER, 80, 1);
                    effect(target, MobEffects.DARKNESS, 100, 0);
                }
                cooldown = (int) (160 * rage);
            }
            case DRAGON -> {
                boss.setNoGravity(true);
                start(Move.FLY, Pose.LONG_JUMPING, 100);
                cooldown = (int) (90 * rage);
            }
            default -> cooldown = 100;
        }
        return move != Move.NONE;
    }

    private boolean run(ServerLevel level, LivingEntity target) {
        ticks--;
        boss.getNavigation().stop();
        if (target != null) boss.getLookControl().setLookAt(target, 30f, 30f);
        switch (move) {
            case SLAM -> {
                if (ticks == 12) {
                    double range = 3 + boss.kind().scale * 2;
                    for (ServerPlayer p : near(level, range)) {
                        hit(level, p, 9f);
                        launch(p, p.getDeltaMovement().x, 0.75, p.getDeltaMovement().z);
                    }
                    level.sendParticles(ParticleTypes.EXPLOSION, boss.getX(), boss.getY() + 0.3, boss.getZ(), 20, range / 2, 0.2, range / 2, 0);
                    level.playSound(null, boss.getX(), boss.getY(), boss.getZ(), ModSounds.get("bigboom"), SoundSource.HOSTILE, 2f, 0.8f);
                }
            }
            case SHOOT -> {
                if (target != null && ticks % 3 == 0) {
                    float yaw = (float) Math.toDegrees(Math.atan2(boss.getX() - target.getX(), target.getZ() - boss.getZ()));
                    boss.setYRot(yaw);
                    boss.setYBodyRot(yaw);
                    boss.setYHeadRot(yaw);
                    line(level, ParticleTypes.CRIT, target.getEyePosition());
                    level.playSound(null, boss.getX(), boss.getY(), boss.getZ(), ModSounds.get("heavy"), SoundSource.HOSTILE, 3f, 1f);
                    // walls stop the bullets, and many of them miss
                    if (boss.hasLineOfSight(target) && boss.getRandom().nextFloat() < 0.55f) {
                        target.invulnerableTime = 0;
                        hit(level, target, 2.5f);
                    }
                }
                if (ticks == 0) {
                    // the gun overheats: the time to hit back
                    cooldown = 90;
                    level.sendParticles(ParticleTypes.LARGE_SMOKE, boss.getX(), boss.getY() + 2, boss.getZ(), 40, 0.8, 0.5, 0.8, 0.02);
                }
            }
            case FLY -> {
                if (target != null) {
                    double angle = boss.tickCount * 0.05;
                    Vec3 wanted = target.position().add(Math.cos(angle) * 11, 8, Math.sin(angle) * 11);
                    Vec3 v = wanted.subtract(boss.position()).normalize().scale(0.55);
                    boss.setDeltaMovement(v);
                    float yaw = (float) Math.toDegrees(Math.atan2(boss.getX() - target.getX(), target.getZ() - boss.getZ()));
                    boss.setYRot(yaw);
                    boss.setYBodyRot(yaw);
                    boss.setYHeadRot(yaw);
                }
                if (ticks == 0) {
                    if (target != null && boss.getRandom().nextBoolean()) {
                        start(Move.BREATH, Pose.SPIN_ATTACK, 50);
                        boss.setNoGravity(true);
                        boss.setDeltaMovement(Vec3.ZERO);
                    } else {
                        start(Move.DIVE, Pose.LONG_JUMPING, 40);
                    }
                    return true;
                }
            }
            case BREATH -> {
                boss.setDeltaMovement(Vec3.ZERO);
                if (target != null && ticks % 5 == 0) {
                    line(level, new DustParticleOptions(0x66FF22, 2.5f), target.position().add(0, 1, 0));
                    level.sendParticles(ParticleTypes.SNEEZE, target.getX(), target.getY() + 1, target.getZ(), 30, 1.5, 0.7, 1.5, 0.05);
                    for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, target.getBoundingBox().inflate(3),
                            q -> !q.isCreative() && boss.hasLineOfSight(q))) {
                        hit(level, p, 3f);
                        effect(p, MobEffects.POISON, 60, 1);
                    }
                }
            }
            case DIVE -> {
                boss.setNoGravity(false);
                if (target != null) {
                    Vec3 v = target.position().subtract(boss.position()).normalize().scale(0.9);
                    boss.setDeltaMovement(v);
                    if (boss.distanceTo(target) < 4.5 && target instanceof ServerPlayer) {
                        hit(level, target, 14f);
                        launch(target, v.x, 0.8, v.z);
                        ticks = 0;
                    }
                }
                if (ticks == 0 || boss.onGround() && ticks < 30) {
                    stop();
                    if (boss.getRandom().nextFloat() < 0.5f) summon(level, Kind.RUNNER, 3);
                    return false;
                }
            }
            default -> {
            }
        }
        if (ticks <= 0) stop();
        return move != Move.NONE;
    }

    // ---- arrival every ten days ----

    private static final Kind[] ORDER = {Kind.SLAUGHTERER, Kind.MOTHER, Kind.DOCTOR, Kind.HAMMER, Kind.GENERAL,
            Kind.ARACHNE, Kind.ICELORD, Kind.INFERNO, Kind.KING, Kind.DRAGON};

    /** number counts from 1: day 10 is the first boss; after day 100 they come back stronger. */
    public static void arrive(ServerLevel level, ServerPlayer player, int number) {
        Kind kind = ORDER[(number - 1) % ORDER.length];
        ModZombie z = ModEntities.TYPES.get(kind).create(level, EntitySpawnReason.MOB_SUMMONED);
        if (z == null) return;
        double angle = level.getRandom().nextDouble() * Math.PI * 2;
        int x = (int) Math.floor(player.getX() + Math.cos(angle) * 18);
        int zz = (int) Math.floor(player.getZ() + Math.sin(angle) * 18);
        BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, zz), zz);
        z.setPos(pos.getX() + 0.5, pos.getY() + (kind == Kind.DRAGON ? 10 : 0), pos.getZ() + 0.5);
        int cycle = (number - 1) / ORDER.length;
        if (cycle > 0) z.addTag("zc_cycle_" + Math.min(cycle, 5));
        level.addFreshEntity(z);
        if (kind != Kind.DRAGON) Siege.emerge(level, z);
        if (!player.isCreative()) z.setTarget(player);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.get("boss_" + kind.id()), SoundSource.HOSTILE, 2f, 1f);
    }
}
