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
    private final BossAI ai;
    private final ServerBossEvent bossBar;

    public ModZombie(EntityType<? extends Zombie> type, Level level) {
        super(type, level);
        this.ai = kind().boss ? new BossAI(this) : null;
        this.bossBar = kind().boss ? new ServerBossEvent(type.getDescription(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS) : null;
        if (!level.isClientSide()) arm();
    }

    private void arm() {
        net.minecraft.world.item.Item weapon = switch (kind()) {
            case MARINE -> ModItems.get("ak");
            case RAIDER -> ModItems.get("shotgun");
            case HARPOONER -> net.minecraft.world.item.Items.TRIDENT;
            case DIVER -> ModItems.get("machete");
            case BOMBARDIER -> ModItems.get("grenade");
            default -> null;
        };
        if (weapon == null) return;
        setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(weapon));
        setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND, 0.03f);
    }

    // swimmers head straight for their prey through the water instead of sinking
    private void swim() {
        setSprinting(isUnderWater());
        if (!isInWater()) return;
        LivingEntity prey = getTarget();
        Vec3 move = getDeltaMovement();
        if (prey == null) {
            setDeltaMovement(move.x, Math.min(0.08, move.y + 0.02), move.z);
            return;
        }
        Vec3 way = prey.getEyePosition().subtract(getEyePosition()).normalize();
        double power = kind() == Kind.DIVER ? 0.06 : 0.045;
        double top = kind() == Kind.DIVER ? 0.34 : 0.24;
        Vec3 next = move.add(way.scale(power));
        if (next.length() > top) next = next.normalize().scale(top);
        setDeltaMovement(next);
        getLookControl().setLookAt(prey);
    }

    /** One bullet from a zombie: it can miss, more so from far away. */
    private void bullet(ServerLevel level, LivingEntity target, float damage) {
        trail(level, target, false);
        if (random.nextFloat() > Math.min(0.5f, distanceTo(target) / 50f)) {
            target.invulnerableTime = 0;
            target.hurtServer(level, level.damageSources().mobAttack(this), damage);
        }
    }

    public Kind kind() {
        return ModEntities.kindOf(getType());
    }

    public static AttributeSupplier.Builder attributes(Kind k) {
        return Zombie.createAttributes()
                .add(Attributes.MOVEMENT_SPEED, k.speed)
                .add(Attributes.MAX_HEALTH, Math.min(1024, k.health * (k.boss ? 1.5 : 1.7)))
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
        if (k.swimmer()) swim();
        if (bossBar != null) bossBar.setProgress(Math.max(0f, getHealth() / getMaxHealth()));
        if (cooldown > 0) cooldown--;

        LivingEntity target = getTarget();
        if (ai != null) {
            ai.tick(level, target);
            return;
        }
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
        if (k == Kind.DEMOLISHER && d < 4) {
            fuse = 60;
            sound(level, "fuse", 3f, 0.7f);
        }
        if (k == Kind.BURNING && d < 2) target.igniteForSeconds(3);
        if (k == Kind.GHOST && tickCount % 20 == 0 && d > 5) addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, false, false));
        if (cooldown > 0) return;

        boolean sees = hasLineOfSight(target);
        switch (k) {
            case MARINE -> {
                if (sees && d > 3 && d < 24) {
                    for (int i = 0; i < 3; i++) bullet(level, target, 2.5f);
                    sound(level, "ak", 2f, 1f);
                    cooldown = 60;
                }
            }
            case RAIDER -> {
                if (sees && d < 9) {
                    for (int i = 0; i < 4; i++) bullet(level, target, 2f);
                    sound(level, "shotgun", 2f, 1f);
                    cooldown = 70;
                }
            }
            case HARPOONER -> {
                if (sees && d > 4 && d < 20) {
                    bullet(level, target, 5f);
                    Vec3 pull = position().subtract(target.position()).normalize();
                    target.setDeltaMovement(pull.x * 0.7, 0.2, pull.z * 0.7);
                    target.hurtMarked = true;
                    sound(level, "spit", 1.5f, 0.5f);
                    cooldown = 100;
                }
            }
            case BOMBARDIER -> {
                if (sees && d > 6 && d < 20) {
                    Grenade grenade = new Grenade(this, level, new net.minecraft.world.item.ItemStack(ModItems.get("grenade")));
                    Vec3 way = target.position().subtract(getEyePosition());
                    grenade.shoot(way.x, way.y + way.horizontalDistance() * 0.22, way.z, 1.0f, 4f);
                    level.addFreshEntity(grenade);
                    sound(level, "pin", 2f, 1f);
                    cooldown = 160;
                }
            }
            case DIVER, DEMOLISHER -> {
            }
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
            case NURSE -> {
                for (Zombie z : level.getEntitiesOfClass(Zombie.class, getBoundingBox().inflate(10))) z.heal(5f);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1, getZ(), 25, 3, 1, 3, 0);
                cooldown = 140;
            }
            default -> {
                int wait = Abilities.use(level, this, target, d, sees);
                if (wait > 0) cooldown = wait;
            }
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        // the shielder soaks up most of every hit unless it burns
        if (kind() == Kind.SHIELDER && !source.is(DamageTypeTags.IS_FIRE)) amount *= 0.45f;
        if (kind().boss && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) amount *= bossSoak();
        return super.hurtServer(level, source, amount);
    }

    private float bossSoak() {
        var health = getAttribute(Attributes.MAX_HEALTH);
        var tier = health.getModifier(ZombieCraft.id("tier"));
        double wanted = kind().health * 7.5 * (1 + (tier == null ? 0 : tier.amount()));
        for (int i = 1; i <= 5; i++) if (getTags().contains("zc_cycle_" + i)) wanted *= 1 + 0.5 * i;
        return (float) Math.min(1.0, getMaxHealth() / wanted);
    }

    @Override
    public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
        return !kind().boss && super.causeFallDamage(distance, multiplier, source);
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
        if (kind() == Kind.DEMOLISHER && fuse % 4 == 0) level.sendParticles(ParticleTypes.LAVA, getX(), getY() + 1.5, getZ(), 3, 0.2, 0.3, 0.2, 0);
        level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 2.1, getZ(), 4, 0.1, 0.1, 0.1, 0.01);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1, getZ(), 3, 0.3, 0.5, 0.3, 0.01);
        if (fuse == 0) {
            double x = getX(), y = getY(), z = getZ();
            Kind kind = kind();
            discard();
            if (kind == Kind.DEMOLISHER) {
                // the power of five blocks of TNT: it tears the ground open as well as hurting
                for (int i = 0; i < 5; i++) {
                    double angle = i * Math.PI * 2 / 5;
                    level.explode(null, x + Math.cos(angle) * 1.2, y + 0.5, z + Math.sin(angle) * 1.2, 4.0f, Level.ExplosionInteraction.TNT);
                }
            } else {
                level.explode(this, x, y + 0.5, z, 4.0f, Level.ExplosionInteraction.MOB);
            }
            sound(level, "bigboom", 5f, 1f);
        }
    }

    public BlockPos feet() {
        return blockPosition();
    }
}
