package dev.zombiecraft;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;

/** Grenade, molotov and rocket: the carried item decides what happens. */
public class Grenade extends ThrowableItemProjectile {
    public Grenade(EntityType<? extends Grenade> type, Level level) {
        super(type, level);
    }

    public Grenade(LivingEntity owner, Level level, ItemStack stack) {
        super(ModEntities.GRENADE, owner, level, stack);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.get("grenade");
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
            if (tickCount > 120) detonate(server);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level() instanceof ServerLevel server) detonate(server);
    }

    private void detonate(ServerLevel level) {
        if (isRemoved()) return;
        double x = getX(), y = getY(), z = getZ();
        boolean molotov = getItem().is(ModItems.get("molotov"));
        boolean rocket = getItem().is(ModItems.get("rocket"));
        discard();
        if (molotov) {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(4.5))) {
                e.igniteForSeconds(8);
            }
            for (int i = -2; i <= 2; i++) {
                for (int j = -2; j <= 2; j++) {
                    var pos = blockPosition().offset(i, 0, j);
                    if (level.getBlockState(pos).isAir() && level.getBlockState(pos.below()).isSolidRender()) {
                        level.setBlockAndUpdate(pos, Blocks.FIRE.defaultBlockState());
                    }
                }
            }
            level.sendParticles(ParticleTypes.FLAME, x, y + 0.5, z, 180, 2, 0.5, 2, 0.05);
            return;
        }
        if (getItem().is(ModItems.get("frag_grenade"))) {
            frag(level, x, y, z);
            return;
        }
        if (getItem().is(ModItems.get("cryo_grenade"))) {
            cloud(level, x, y, z, ParticleTypes.SNOWFLAKE, MobEffects.SLOWNESS, 5, 6f);
            return;
        }
        if (getItem().is(ModItems.get("toxic_grenade"))) {
            // poison does nothing to the dead, so this one withers them
            cloud(level, x, y, z, ParticleTypes.SNEEZE, MobEffects.WITHER, 2, 4f);
            return;
        }
        if (getItem().is(ModItems.get("bomblet"))) {
            level.explode(getOwner(), x, y + 0.2, z, 3.0f, Level.ExplosionInteraction.TNT);
            return;
        }
        // a grenade thrown by a zombie hurts but leaves the blocks alone
        if (getOwner() instanceof Zombie) {
            level.explode(getOwner(), x, y + 0.2, z, 2.6f, false, Level.ExplosionInteraction.NONE);
            level.playSound(null, x, y, z, ModSounds.get("bigboom"), SoundSource.HOSTILE, 3f, 1.1f);
            return;
        }
        if (getItem().is(ModItems.get("cluster_grenade"))) {
            for (int i = 0; i < 7; i++) {
                Grenade small = new Grenade(ModEntities.GRENADE, level);
                small.setOwner(getOwner());
                small.setItem(new ItemStack(ModItems.get("bomblet")));
                small.setPos(x, y + 1.2, z);
                double angle = i * Math.PI * 2 / 7;
                small.setDeltaMovement(Math.cos(angle) * 0.42, 0.45 + level.getRandom().nextDouble() * 0.2, Math.sin(angle) * 0.42);
                level.addFreshEntity(small);
            }
        }
        boolean heavy = getItem().is(ModItems.get("heavy_grenade"));
        int blasts = rocket ? 2 : heavy ? 5 : getItem().is(ModItems.get("cluster_grenade")) ? 1 : 4;
        // the rocket is 30% stronger than it used to be; both blast with the RPG recording instead of the vanilla boom
        for (int i = 0; i < blasts; i++) {
            level.explode(getOwner(), null, null, x + (i % 2) * 1.5 - 0.75, y + 0.2, z + (i / 2) * 1.5 - 0.75,
                    rocket ? 5.2f : heavy ? 6.5f : 4.5f, false, Level.ExplosionInteraction.TNT, ParticleTypes.EXPLOSION,
                    ParticleTypes.EXPLOSION_EMITTER, WeightedList.of(), Holder.direct(ModSounds.get("bigboom")));
        }
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y + 1, z, 4, 1.5, 1, 1.5, 0);
        level.playSound(null, x, y, z, ModSounds.get("bigboom"), SoundSource.PLAYERS, 6f, 1f);
        Director.noise(level, x, y, z, 80);
    }

    /** Steel splinters: everything in sight within twelve blocks is cut, the ground stays whole. */
    private void frag(ServerLevel level, double x, double y, double z) {
        Vec3 centre = new Vec3(x, y + 0.5, z);
        level.explode(getOwner(), x, y + 0.2, z, 2.5f, false, Level.ExplosionInteraction.NONE);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(12))) {
            double d = Math.sqrt(e.distanceToSqr(centre));
            boolean open = level.clip(new ClipContext(centre, e.getEyePosition(), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
            if (d > 12 || !open) continue;
            e.invulnerableTime = 0;
            e.hurtServer(level, level.damageSources().explosion(this, getOwner()), (float) (40 * (1 - d / 14)));
        }
        level.sendParticles(ParticleTypes.CRIT, x, y + 0.8, z, 400, 0.4, 0.4, 0.4, 1.4);
        level.playSound(null, x, y, z, ModSounds.get("bigboom"), SoundSource.PLAYERS, 5f, 1.35f);
        Director.noise(level, x, y, z, 64);
    }

    private void cloud(ServerLevel level, double x, double y, double z, ParticleOptions particle,
                       Holder<MobEffect> effect, int strength, float damage) {
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(8))) {
            if (e.distanceToSqr(x, y, z) > 64) continue;
            e.invulnerableTime = 0;
            e.hurtServer(level, level.damageSources().magic(), damage);
            e.addEffect(new MobEffectInstance(effect, 200, strength));
            if (effect == MobEffects.SLOWNESS) e.setTicksFrozen(300);
        }
        level.sendParticles(particle, x, y + 1, z, 600, 3.5, 1.2, 3.5, 0.02);
        level.playSound(null, x, y, z, ModSounds.get("bigboom"), SoundSource.PLAYERS, 2f, 1.7f);
        Director.noise(level, x, y, z, 32);
    }
}
