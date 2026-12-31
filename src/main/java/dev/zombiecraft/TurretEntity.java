package dev.zombiecraft;

import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** A two block high automatic gun. It cannot be broken and shoots zombies while it has ammo. */
public class TurretEntity extends Mob {
    private static final int RANGE = 32;
    private final SimpleContainer ammo = new SimpleContainer(TurretMenu.SLOTS);
    private Zombie target;
    private int upgrade;

    public void setUpgrade(int level) {
        upgrade = level;
    }

    public TurretEntity(EntityType<? extends Mob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 100)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
            }
        };
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return source.is(DamageTypes.GENERIC_KILL) && super.hurtServer(level, source, amount);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity other) {
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!(level() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown() && player.getMainHandItem().isEmpty()) {
            for (int i = 0; i < ammo.getContainerSize(); i++) {
                if (!ammo.getItem(i).isEmpty()) spawnAtLocation(level, ammo.removeItemNoUpdate(i));
            }
            ItemStack item = new ItemStack(ModItems.get("auto_turret"));
            for (int i = 0; i < upgrade; i++) Upgrade.TURRET.apply(level, item);
            spawnAtLocation(level, item);
            discard();
        } else {
            player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new TurretMenu(id, inventory, ammo, this),
                    Component.translatable("entity.zombiecraftj.turret")));
        }
        return InteractionResult.SUCCESS;
    }

    private int nextRound() {
        for (int i = 0; i < ammo.getContainerSize(); i++) {
            if (!ammo.getItem(i).isEmpty()) return i;
        }
        return -1;
    }

    private Zombie findTarget(ServerLevel level) {
        Zombie best = null;
        int range = RANGE + 4 * upgrade;
        double near = range * range;
        for (Zombie zombie : level.getEntitiesOfClass(Zombie.class, getBoundingBox().inflate(range), Zombie::isAlive)) {
            double d = distanceToSqr(zombie);
            if (d < near && hasLineOfSight(zombie)) {
                near = d;
                best = zombie;
            }
        }
        return best;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        if (tickCount % 10 == 0 || target != null && !target.isAlive()) target = findTarget(level);
        int slot = nextRound();
        if (target == null || slot < 0) return;

        Vec3 from = position().add(0, 1.6, 0);
        Vec3 aim = target.position().add(0, target.getBbHeight() * 0.7, 0).subtract(from);
        float yaw = (float) Math.toDegrees(Math.atan2(-aim.x, aim.z));
        setYHeadRot(yaw);
        setXRot((float) -Math.toDegrees(Math.atan2(aim.y, Math.sqrt(aim.x * aim.x + aim.z * aim.z))));
        if (tickCount % (upgrade >= 3 ? 2 : 3) != 0) return;
        if (!hasLineOfSight(target)) {
            target = null;
            return;
        }

        ammo.removeItem(slot, 1);
        Vec3 dir = aim.normalize();
        Vec3 muzzle = from.add(dir.scale(1.2));
        level.sendParticles(ParticleTypes.SMALL_FLAME, muzzle.x, muzzle.y, muzzle.z, 8, 0.05, 0.05, 0.05, 0.03);
        level.sendParticles(ParticleTypes.SMOKE, muzzle.x, muzzle.y, muzzle.z, 3, 0.05, 0.05, 0.05, 0.01);
        double length = aim.length();
        for (double d = 1.5; d < length; d += 0.8) {
            Vec3 p = from.add(dir.scale(d));
            level.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
        level.playSound(null, getX(), getY() + 1.5, getZ(), ModSounds.get("heavy"), SoundSource.BLOCKS, 1.4f, 1.15f);
        // generic damage, so the horde does not turn on the turret itself
        target.invulnerableTime = 0;
        target.hurtServer(level, level.damageSources().generic(), 10f + 2f * upgrade);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("zc_upgrade", upgrade);
        ContainerHelper.saveAllItems(output, ammo.getItems());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        upgrade = input.getIntOr("zc_upgrade", 0);
        NonNullList<ItemStack> items = NonNullList.withSize(TurretMenu.SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        for (int i = 0; i < items.size(); i++) ammo.setItem(i, items.get(i));
    }
}
