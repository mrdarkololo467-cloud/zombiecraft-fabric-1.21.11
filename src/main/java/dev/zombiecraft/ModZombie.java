package dev.zombiecraft;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class ModZombie extends Zombie {
    private int cooldown = 60;
    private int fuse = -1;
    private int act = 0;
    private int rest = 100;
    private final ServerBossEvent bossBar;

    public ModZombie(EntityType<? extends Zombie> type, Level level) {
        super(type, level);
        this.bossBar = kind().boss ? new ServerBossEvent(type.getDescription(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS) : null;
    }

    public Kind kind() {
        return ModEntities.kindOf(getType());
    }

    public static AttributeSupplier.Builder attributes(Kind k) {
        return Zombie.createAttributes()
                .add(Attributes.MOVEMENT_SPEED, k.speed)
                .add(Attributes.MAX_HEALTH, k.health * (k.boss ? 1.5 : 1.7))
                .add(Attributes.ATTACK_DAMAGE, k.damage)
                .add(Attributes.ARMOR, k.armor)
                .add(Attributes.SCALE, k.scale)
                .add(Attributes.FOLLOW_RANGE, k.boss ? 64 : 40)
                .add(Attributes.KNOCKBACK_RESISTANCE, k.boss ? 0.9 : 0.0);
    }

    @Override
    protected boolean convertsInWater() {
        return false;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (bossBar != null) bossBar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        if (bossBar != null) bossBar.removePlayer(player);
    }

    private void sound(ServerLevel level, String name, float volume, float pitch) {
        level.playSound(null, getX(), getY(), getZ(), ModSounds.get(name), SoundSource.HOSTILE, volume, pitch);
    }

    private void summon(ServerLevel level, Kind k, int count) {
        if (level.getEntitiesOfClass(Zombie.class, getBoundingBox().inflate(20)).size() > 14) return;
        for (int i = 0; i < count; i++) {
            ModZombie z = ModEntities.TYPES.get(k).create(level, EntitySpawnReason.MOB_SUMMONED);
            if (z == null) continue;
            z.setPos(getX() + random.nextInt(3) - 1, getY(), getZ() + random.nextInt(3) - 1);
            level.addFreshEntity(z);
        }
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        Kind k = kind();
        if (bossBar != null) bossBar.setProgress(Math.max(0f, getHealth() / getMaxHealth()));
        if (cooldown > 0) cooldown--;

        LivingEntity target = getTarget();
        if (k.boss && bossMove(level, target)) return;
        if (fuse >= 0) {
            tickFuse(level);
            return;
        }
        if (target == null) return;
        double d = distanceTo(target);
        Abilities.always(level, this, target, d);

        if (k == Kind.BOMBER && d < 3.5) {
            fuse = 80;
            sound(level, "fuse", 2f, 1f);
        }
        if (k == Kind.BURNING && d < 2) target.igniteForSeconds(3);
        if (k == Kind.GHOST && tickCount % 20 == 0 && d > 5) addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, false, false));
        if (cooldown > 0) return;

        boolean sees = hasLineOfSight(target);
        switch (k) {
            case SPITTER -> {
                if (sees && d > 3 && d < 12) {
                    trail(level, target, true);
                    target.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0));
                    sound(level, "spit", 1.5f, 1f);
                    cooldown = 80;
                }
            }
            case HUNTER, CRAWLER -> {
                if (onGround() && d > 3 && d < 10) {
                    Vec3 v = target.position().subtract(position()).normalize();
                    setDeltaMovement(v.x * 0.9, 0.5, v.z * 0.9);
                    sound(level, "scream", 0.6f, 1.4f);
                    cooldown = 90;
                }
            }
            case PULLER -> {
                if (sees && d > 4 && d < 14) {
                    Vec3 v = position().subtract(target.position()).normalize();
                    target.setDeltaMovement(v.x * 1.1, 0.35, v.z * 1.1);
                    target.hurtMarked = true;
                    trail(level, target, false);
                    sound(level, "spit", 1.5f, 0.6f);
                    cooldown = 110;
                }
            }
            case FROST -> {
                if (d < 4) {
                    target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1));
                    cooldown = 40;
                }
            }
            case SCREAMER -> {
                if (d < 16) {
                    sound(level, "scream", 3f, 1f);
                    for (Zombie z : level.getEntitiesOfClass(Zombie.class, getBoundingBox().inflate(32))) {
                        z.setTarget(target);
                        z.addEffect(new MobEffectInstance(MobEffects.SPEED, 160, 0));
                    }
                    cooldown = 260;
                }
            }
            case NURSE, DOCTOR -> {
                for (Zombie z : level.getEntitiesOfClass(Zombie.class, getBoundingBox().inflate(10))) {
                    z.heal(k.boss ? 8f : 5f);
                    if (k == Kind.DOCTOR) z.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 200, 0));
                }
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1, getZ(), 25, 3, 1, 3, 0);
                if (k == Kind.DOCTOR) {
                    summon(level, random.nextBoolean() ? Kind.BOMBER : Kind.SPITTER, 1);
                    if (sees) target.addEffect(new MobEffectInstance(ModEffects.INFECTION, 1200, 0));
                }
                cooldown = 140;
            }
            case GENERAL -> {
                if (sees && d < 30) {
                    for (int i = 0; i < 8; i++) {
                        if (random.nextFloat() < 0.35f) target.hurtServer(level, level.damageSources().mobAttack(this), 2f);
                    }
                    trail(level, target, false);
                    sound(level, "heavy", 3f, 1f);
                    cooldown = tickCount % 200 < 80 ? 3 : 60;
                }
            }
            case SLAUGHTERER -> {
                if (sees && d > 5 && d < 18) {
                    Vec3 v = position().subtract(target.position()).normalize();
                    target.setDeltaMovement(v.x * 1.4, 0.4, v.z * 1.4);
                    target.hurtMarked = true;
                    sound(level, "roar", 3f, 1.2f);
                    cooldown = 100;
                }
            }
            case MOTHER -> {
                summon(level, Kind.CRAWLER, 3);
                sound(level, "roar", 3f, 1.4f);
                cooldown = 180;
            }
            case KING -> {
                if (getHealth() < getMaxHealth() / 2) addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 1));
                summon(level, getHealth() < getMaxHealth() / 2 ? Kind.BRUTE : Kind.RUNNER, 2);
                sound(level, "roar", 3f, 0.7f);
                cooldown = 200;
            }
            default -> {
                int wait = Abilities.use(level, this, target, d, sees);
                if (wait > 0) cooldown = wait;
            }
        }
    }

    /** Bosses stop to roar, or raise both arms and smash the ground. */
    private boolean bossMove(ServerLevel level, LivingEntity target) {
        if (act > 0) {
            act--;
            getNavigation().stop();
            if (act == 12 && getPose() == Pose.SHOOTING) {
                for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(5))) {
                    player.hurtServer(level, level.damageSources().mobAttack(this), 6f);
                    player.setDeltaMovement(player.getDeltaMovement().add(0, 0.6, 0));
                    player.hurtMarked = true;
                }
                level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.3, getZ(), 14, 2.5, 0.2, 2.5, 0);
                sound(level, "bigboom", 2f, 0.8f);
            }
            if (act == 0) setPose(Pose.STANDING);
            return true;
        }
        if (rest > 0) rest--;
        if (target == null || rest > 0) return false;
        if (distanceTo(target) < 4.5) {
            setPose(Pose.SHOOTING);
            act = 30;
            rest = 160;
        } else {
            setPose(Pose.ROARING);
            sound(level, "roar", 3f, 0.9f);
            act = 30;
            rest = 300;
        }
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        // the shielder soaks up most of every hit unless it burns
        if (kind() == Kind.SHIELDER && !source.is(DamageTypeTags.IS_FIRE)) amount *= 0.45f;
        return super.hurtServer(level, source, amount);
    }

    private void trail(ServerLevel level, LivingEntity target, boolean slime) {
        Vec3 a = getEyePosition();
        Vec3 step = target.getEyePosition().subtract(a).scale(1.0 / 16);
        for (int i = 1; i < 16; i++) {
            Vec3 p = a.add(step.scale(i));
            level.sendParticles(slime ? ParticleTypes.ITEM_SLIME : ParticleTypes.CRIT, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }

    private void tickFuse(ServerLevel level) {
        fuse--;
        getNavigation().stop();
        if (fuse % 10 == 0) sound(level, "beep", 2f, 1f + (80 - fuse) / 80f);
        level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 2.1, getZ(), 4, 0.1, 0.1, 0.1, 0.01);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1, getZ(), 3, 0.3, 0.5, 0.3, 0.01);
        if (fuse == 0) {
            double x = getX(), y = getY(), z = getZ();
            discard();
            level.explode(this, x, y + 0.5, z, 4.0f, Level.ExplosionInteraction.MOB);
            sound(level, "bigboom", 5f, 1f);
        }
    }

    public BlockPos feet() {
        return blockPosition();
    }
}
