package dev.zombiecraft;

import net.minecraft.core.Holder;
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
        int blasts = rocket ? 2 : 4;
        // the rocket is 30% stronger than it used to be; both blast with the RPG recording instead of the vanilla boom
        for (int i = 0; i < blasts; i++) {
            level.explode(getOwner(), null, null, x + (i % 2) * 1.5 - 0.75, y + 0.2, z + (i / 2) * 1.5 - 0.75,
                    rocket ? 5.2f : 4.5f, false, Level.ExplosionInteraction.TNT, ParticleTypes.EXPLOSION,
                    ParticleTypes.EXPLOSION_EMITTER, WeightedList.of(), Holder.direct(ModSounds.get("bigboom")));
        }
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y + 1, z, 4, 1.5, 1, 1.5, 0);
        level.playSound(null, x, y, z, ModSounds.get("bigboom"), SoundSource.PLAYERS, 6f, 1f);
        Director.noise(level, x, y, z, 80);
    }
}
