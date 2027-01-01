package dev.zombiecraft;

import java.util.Comparator;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A four seat tank. Seat 0 drives and fires the cannon, seat 1 has the machine gun on the turret,
 * seats 2 and 3 lean out of the side hatches and use their own weapons.
 */
public class TankEntity extends Mob implements HasCustomInventoryScreen {
    public static final int SEATS = 4;
    /**
     * Where each rider sits (left, up, forward). The first two sit in hatches on the turret and turn with it,
     * so neither of them ever has the turret in the way; the other two sit at the sides of the hull.
     */
    private static final double[][] SEAT_AT = {
            {0.42, 1.72, 0.05},
            {-0.31, 1.78, -0.48},
            {1.28, 0.78, -0.95},
            {-1.28, 0.78, -0.95}};

    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Integer>[] SEAT = new EntityDataAccessor[SEATS];

    static {
        for (int i = 0; i < SEATS; i++) SEAT[i] = SynchedEntityData.defineId(TankEntity.class, EntityDataSerializers.INT);
    }

    private final SimpleContainer storage = new SimpleContainer(TankMenu.SLOTS);
    private float throttle;
    private int cannonWait;
    private int gunWait;
    private Vec3 lastPosition;

    public TankEntity(EntityType<? extends Mob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes(boolean amphibious) {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, amphibious ? 450 : 600)
                .add(Attributes.ARMOR, 20)
                .add(Attributes.ARMOR_TOUGHNESS, 10)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.STEP_HEIGHT, 1.25)
                .add(Attributes.SAFE_FALL_DISTANCE, 20)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1);
    }

    public boolean amphibious() {
        return getType() == ModEntities.AMPHIBIOUS_TANK;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        for (EntityDataAccessor<Integer> seat : SEAT) builder.define(seat, -1);
    }

    // ---- seats

    /** The seat of a rider, or -1. */
    public int seatOf(Entity passenger) {
        for (int i = 0; i < SEATS; i++) {
            if (entityData.get(SEAT[i]) == passenger.getId()) return i;
        }
        return -1;
    }

    public Entity rider(int seat) {
        int id = entityData.get(SEAT[seat]);
        if (id < 0) return null;
        for (Entity passenger : getPassengers()) {
            if (passenger.getId() == id) return passenger;
        }
        return null;
    }

    private int freeSeat(int after) {
        for (int k = 1; k <= SEATS; k++) {
            int seat = Math.floorMod(after + k, SEATS);
            if (rider(seat) == null) return seat;
        }
        return -1;
    }

    /** Moves the rider on to the next empty seat. */
    public void switchSeat(Player player) {
        int from = seatOf(player);
        if (from < 0) return;
        int to = freeSeat(from);
        if (to < 0) return;
        entityData.set(SEAT[from], -1);
        entityData.set(SEAT[to], player.getId());
        player.displayClientMessage(Component.translatable("zombiecraftj.tank.seat" + to), true);
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().size() < SEATS && passenger instanceof Player;
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        if (!level().isClientSide() && seatOf(passenger) < 0) {
            int seat = freeSeat(-1);
            if (seat >= 0) entityData.set(SEAT[seat], passenger.getId());
        }
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        int seat = seatOf(passenger);
        if (!level().isClientSide() && seat >= 0) entityData.set(SEAT[seat], -1);
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        int seat = seatOf(passenger);
        if (seat < 0) seat = Math.max(0, getPassengers().indexOf(passenger));
        seat = Math.min(seat, SEATS - 1);
        double[] at = SEAT_AT[seat];
        Vec3 offset = new Vec3(at[0], at[1], at[2]);
        if (seat >= 2) return offset.yRot(-getYRot() * Mth.DEG_TO_RAD);
        Entity driver = rider(0);
        float turret = driver == null ? getYRot() : driver.getYRot();
        // the turret ring sits a quarter of a block behind the middle of the hull
        return offset.yRot(-turret * Mth.DEG_TO_RAD).add(new Vec3(0, 0, -0.25).yRot(-getYRot() * Mth.DEG_TO_RAD));
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return rider(0) instanceof Player driver ? driver : null;
    }

    // ---- driving

    @Override
    protected void tickRidden(Player driver, Vec3 input) {
        super.tickRidden(driver, input);
        // the hull swings smoothly round to where the driver looks, and only while moving
        if (Math.abs(throttle) > 0.05f || driver.xxa != 0) {
            float wanted = driver.getYRot() - driver.xxa * 60f * (throttle < 0 ? -1 : 1);
            float yaw = getYRot() + Mth.clamp(Mth.wrapDegrees(wanted - getYRot()), -3.5f, 3.5f);
            setYRot(yaw);
            yRotO = yaw;
            yBodyRot = yaw;
            yHeadRot = yaw;
        }
    }

    @Override
    protected Vec3 getRiddenInput(Player driver, Vec3 input) {
        float wanted = driver.zza > 0 ? 1f : driver.zza < 0 ? -0.6f : driver.xxa != 0 ? 0.4f : 0f;
        throttle += (wanted - throttle) * 0.09f;
        if (wanted == 0f && Math.abs(throttle) < 0.02f) throttle = 0f;
        return new Vec3(0, 0, throttle);
    }

    @Override
    protected float getRiddenSpeed(Player driver) {
        float speed = (float) getAttributeValue(Attributes.MOVEMENT_SPEED);
        return isInWater() ? speed * (amphibious() ? 1.1f : 0.35f) : speed;
    }

    @Override
    public boolean canStandOnFluid(FluidState fluid) {
        return amphibious() && fluid.is(net.minecraft.tags.FluidTags.WATER);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity other) {
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        yBodyRot = getYRot();
        yHeadRot = getYRot();
        // float back up if it ended up under the surface
        if (amphibious() && isInWater() && getFluidHeight(net.minecraft.tags.FluidTags.WATER) > 0.45) {
            Vec3 move = getDeltaMovement();
            setDeltaMovement(move.x, Math.min(0.2, move.y + 0.08), move.z);
        }
        if (cannonWait > 0) cannonWait--;
        if (gunWait > 0) gunWait--;
        if (level() instanceof ServerLevel level) serverEffects(level);
    }

    private Vec3 local(double x, double y, double z) {
        return position().add(new Vec3(x, y, z).yRot(-getYRot() * Mth.DEG_TO_RAD));
    }

    // smoke, embers and running over zombies
    private void serverEffects(ServerLevel level) {
        double moved = lastPosition == null ? 0 : position().subtract(lastPosition).horizontalDistance();
        lastPosition = position();
        if (getPassengers().isEmpty()) return;
        if (tickCount % (moved > 0.03 ? 2 : 8) == 0) {
            for (double side : new double[]{-0.8, 0.8}) {
                Vec3 pipe = local(side, 1.55, -1.75);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, pipe.x, pipe.y, pipe.z, 2, 0.05, 0.15, 0.05, 0.01);
                if (moved > 0.03) level.sendParticles(ParticleTypes.FLAME, pipe.x, pipe.y, pipe.z, 3, 0.04, 0.08, 0.04, 0.02);
            }
        }
        if (amphibious() && isInWater() && moved > 0.03) {
            Vec3 wake = local(0, 0.3, -2.0);
            level.sendParticles(ParticleTypes.SPLASH, wake.x, wake.y, wake.z, 20, 0.8, 0.1, 0.4, 0.1);
        }
        if (moved < 0.08) return;
        for (Zombie zombie : level.getEntitiesOfClass(Zombie.class, getBoundingBox().inflate(0.5), Zombie::isAlive)) {
            if (zombie instanceof ModZombie m && m.kind().boss) continue;
            zombie.hurtServer(level, level.damageSources().generic(), (float) (moved * 60));
            Vec3 away = zombie.position().subtract(position()).normalize();
            zombie.setDeltaMovement(away.x * 0.9, 0.45, away.z * 0.9);
        }
    }

    // ---- weapons

    private int find(net.minecraft.world.item.Item item) {
        for (int i = 0; i < storage.getContainerSize(); i++) {
            if (storage.getItem(i).is(item)) return i;
        }
        return -1;
    }

    private int count(net.minecraft.world.item.Item item) {
        int total = 0;
        for (ItemStack stack : storage) if (stack.is(item)) total += stack.getCount();
        return total;
    }

    /** Takes one round from the storage, or else from the pockets of the shooter. */
    private boolean take(Player player, String ammo) {
        if (player.isCreative()) return true;
        net.minecraft.world.item.Item item = ModItems.get(ammo);
        int slot = find(item);
        if (slot >= 0) {
            storage.removeItem(slot, 1);
            return true;
        }
        return player.getInventory().clearOrCountMatchingItems(s -> s.is(item), 1, player.inventoryMenu.getCraftSlots()) > 0;
    }

    /** The attack button of the driver or the gunner. */
    public void fire(ServerLevel level, Player player) {
        int seat = seatOf(player);
        if (seat == 0) cannon(level, player);
        else if (seat == 1) machineGun(level, player);
    }

    private void cannon(ServerLevel level, Player player) {
        if (cannonWait > 0) return;
        if (!take(player, "ammo_shell")) {
            player.displayClientMessage(Component.translatable("zombiecraftj.tank.noshells"), true);
            cannonWait = 20;
            return;
        }
        cannonWait = 45;
        Vec3 look = player.getViewVector(1f);
        Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
        Vec3 muzzle = position().add(0, 1.35, 0).add(flat.scale(2.9)).add(0, look.y * 2.9, 0);
        Grenade shell = new Grenade(player, level, new ItemStack(ModItems.get("rocket")));
        shell.setPos(muzzle.x, muzzle.y, muzzle.z);
        shell.shoot(look.x, look.y + 0.015, look.z, 3.6f, 0f);
        level.addFreshEntity(shell);
        level.sendParticles(ParticleTypes.EXPLOSION, muzzle.x, muzzle.y, muzzle.z, 2, 0.1, 0.1, 0.1, 0);
        level.sendParticles(ParticleTypes.FLAME, muzzle.x, muzzle.y, muzzle.z, 60, 0.2, 0.2, 0.2, 0.12);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, muzzle.x, muzzle.y, muzzle.z, 30, 0.3, 0.3, 0.3, 0.05);
        level.playSound(null, getX(), getY() + 1, getZ(), ModSounds.get("rpg"), SoundSource.PLAYERS, 5f, 0.75f);
        Director.noise(level, getX(), getY(), getZ(), 80);
        if (!player.isCreative()) {
            player.displayClientMessage(Component.translatable("zombiecraftj.tank.shells", count(ModItems.get("ammo_shell"))), true);
        }
    }

    private void machineGun(ServerLevel level, Player player) {
        if (gunWait > 0) return;
        if (!take(player, "ammo_turret")) {
            player.displayClientMessage(Component.translatable("zombiecraftj.tank.norounds"), true);
            gunWait = 20;
            return;
        }
        gunWait = 2;
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1f).add(level.getRandom().nextGaussian() * 0.012,
                level.getRandom().nextGaussian() * 0.012, level.getRandom().nextGaussian() * 0.012).normalize();
        Vec3 end = eye.add(look.scale(72));
        HitResult wall = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (wall.getType() != HitResult.Type.MISS) end = wall.getLocation();
        Vec3 to = end;
        LivingEntity hit = level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(eye, to).inflate(1.0),
                        e -> e.isAlive() && e != this && !(e instanceof Player) && e.getBoundingBox().inflate(0.15).clip(eye, to).isPresent())
                .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(eye))).orElse(null);
        double length = hit == null ? eye.distanceTo(to) : Math.sqrt(hit.distanceToSqr(eye));
        for (double d = 2; d < length; d += 1.2) {
            Vec3 p = eye.add(look.scale(d)).add(0, -0.3 * Math.max(0, 1 - d / 8), 0);
            level.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
        Vec3 muzzle = eye.add(look.scale(1.4)).add(0, -0.4, 0);
        level.sendParticles(ParticleTypes.SMALL_FLAME, muzzle.x, muzzle.y, muzzle.z, 6, 0.04, 0.04, 0.04, 0.03);
        level.playSound(null, getX(), getY() + 2, getZ(), ModSounds.get("heavy"), SoundSource.PLAYERS, 2.5f, 0.85f);
        if (hit != null) {
            hit.invulnerableTime = 0;
            hit.hurtServer(level, level.damageSources().playerAttack(player), 13f);
        }
    }

    // ---- boarding, storage and damage

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        ItemStack held = player.getMainHandItem();
        if (held.is(Items.IRON_INGOT) && getHealth() < getMaxHealth()) {
            heal(30);
            held.consume(1, player);
            player.displayClientMessage(Component.translatable("zombiecraftj.tank.health", (int) getHealth(), (int) getMaxHealth()), true);
        } else if (player.isShiftKeyDown()) {
            openCustomInventoryScreen(player);
        } else {
            player.startRiding(this);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void openCustomInventoryScreen(Player player) {
        if (level().isClientSide()) return;
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new TankMenu(id, inventory, storage, this),
                Component.translatable(getType().getDescriptionId())));
    }

    /** Empties the storage and drops the tank as an item. */
    private void dropStorage(ServerLevel level) {
        for (int i = 0; i < storage.getContainerSize(); i++) {
            if (!storage.getItem(i).isEmpty()) spawnAtLocation(level, storage.removeItemNoUpdate(i));
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.is(DamageTypes.GENERIC_KILL)) return super.hurtServer(level, source, amount);
        if (source.getEntity() instanceof Player player) {
            // friends cannot shoot it up; crouch and punch with an empty hand to pack it away
            if (source.getDirectEntity() == player && player.isShiftKeyDown() && player.getMainHandItem().isEmpty()
                    && getPassengers().isEmpty()) {
                dropStorage(level);
                spawnAtLocation(level, new ItemStack(ModItems.get(amphibious() ? "amphibious_tank" : "tank")));
                discard();
            }
            return false;
        }
        if (source.is(DamageTypes.FALL) || source.is(DamageTypes.DROWN) || source.is(DamageTypes.IN_WALL)) return false;
        if (source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION)) amount *= 0.3f;
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && rider(0) instanceof Player driver) {
            driver.displayClientMessage(Component.translatable("zombiecraftj.tank.health", (int) getHealth(), (int) getMaxHealth()), true);
        }
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        if (level() instanceof ServerLevel level) {
            dropStorage(level);
            ejectPassengers();
            level.explode(this, getX(), getY() + 1, getZ(), 3f, Level.ExplosionInteraction.NONE);
        }
        super.die(source);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        ContainerHelper.saveAllItems(output, storage.getItems());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        NonNullList<ItemStack> items = NonNullList.withSize(TankMenu.SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        for (int i = 0; i < items.size(); i++) storage.setItem(i, items.get(i));
    }
}
