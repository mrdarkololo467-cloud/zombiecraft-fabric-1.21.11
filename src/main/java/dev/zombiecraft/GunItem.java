package dev.zombiecraft;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Magazine = durability bar. Hold use to fire, sneak + use (or empty) to reload. */
public class GunItem extends Item {
    public record Spec(float damage, int delay, int pellets, float spread, int range, float recoil, String sound, String ammo, int noise) {
    }

    private final Spec spec;

    public GunItem(Spec spec, Properties properties) {
        super(properties);
        this.spec = spec;
    }

    public Spec spec() {
        return spec;
    }

    /** Semi automatic guns need a new click for every shot. */
    public boolean automatic() {
        return spec.delay() <= 4;
    }

    public float zoom() {
        if (spec.sound().equals("sniper")) return 0.35f;
        if (spec.ammo().equals("ammo_ak")) return 0.6f;
        return 0.75f;
    }

    public static boolean isEmpty(ItemStack gun) {
        return gun.getDamageValue() >= gun.getMaxDamage() - 1;
    }

    // ammo changes must not replay the equip animation on every shot
    @Override
    public boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand, ItemStack oldStack, ItemStack newStack) {
        return !oldStack.is(newStack.getItem());
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.NONE;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return 72000;
    }

    /** Right click only aims. */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    /** Called on the server when the attack button is pressed. */
    public static void trigger(ServerPlayer player) {
        ItemStack gun = player.getMainHandItem();
        if (!(gun.getItem() instanceof GunItem item) || player.isSpectator() || player.getCooldowns().isOnCooldown(gun)) return;
        if (!(player.level() instanceof ServerLevel level)) return;
        if (isEmpty(gun)) {
            item.reload(level, player, gun);
            return;
        }
        item.fire(level, player);
        if (!player.isCreative()) gun.setDamageValue(gun.getDamageValue() + 1);
        if (isEmpty(gun)) item.reload(level, player, gun);
        else player.getCooldowns().addCooldown(gun, item.spec.delay());
    }

    // the last durability point is never used, so a magazine of N rounds has durability N + 1
    private void reload(ServerLevel level, Player player, ItemStack gun) {
        int need = gun.getDamageValue();
        Item ammo = ModItems.get(spec.ammo());
        int got = 0;
        if (player.isCreative()) {
            got = need;
        } else {
            got = player.getInventory().clearOrCountMatchingItems(s -> s.is(ammo), need, player.inventoryMenu.getCraftSlots());
            if (got < need) got += BackpackItem.takeFromPacks(player, ammo, need - got);
        }
        if (got <= 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.get("empty"), SoundSource.PLAYERS, 1f, 1f);
            player.getCooldowns().addCooldown(gun, 10);
            return;
        }
        gun.setDamageValue(need - got);
        String name = BuiltInRegistries.ITEM.getKey(this).getPath();
        GunViews.View view = GunViews.ALL.get(name);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.get("reload_" + name), SoundSource.PLAYERS, 1.5f, 1f);
        player.getCooldowns().addCooldown(gun, view.reload());
        if (player instanceof ServerPlayer server) ServerPlayNetworking.send(server, new ReloadPayload(view.reload()));
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack gun, int remaining) {
        // laser dot while aiming a rifle
        if (level instanceof ServerLevel server && user instanceof Player player && remaining % 2 == 0
                && (spec.ammo().equals("ammo_ak") || spec.ammo().equals("ammo_smg"))) {
            Vec3 from = player.getEyePosition();
            HitResult hit = server.clip(new ClipContext(from, from.add(player.getViewVector(1f).scale(48)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (hit.getType() != HitResult.Type.MISS) {
                Vec3 p = hit.getLocation();
                server.sendParticles(new DustParticleOptions(0xFF1010, 0.5f), p.x, p.y, p.z, 1, 0, 0, 0, 0);
            }
        }
    }

    private void fire(ServerLevel level, Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1f);
        Vec3 side = look.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 muzzle = eye.add(look.scale(1.3)).add(side.scale(0.25)).add(0, -0.2, 0);

        level.sendParticles(ParticleTypes.SMALL_FLAME, muzzle.x, muzzle.y, muzzle.z, 6, 0.03, 0.03, 0.03, 0.02);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, muzzle.x, muzzle.y, muzzle.z, 5, 0.05, 0.05, 0.05, 0.3);
        level.sendParticles(ParticleTypes.SMOKE, muzzle.x, muzzle.y, muzzle.z, 3, 0.02, 0.05, 0.02, 0.01);
        String sound = Caves.inCave(level, player.blockPosition()) ? spec.sound() + "_echo" : spec.sound();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.get(sound), SoundSource.PLAYERS, 3f, 1f);
        if (player instanceof ServerPlayer shooter) Director.heat(shooter, 1);
        Director.noise(level, player.getX(), player.getY(), player.getZ(), spec.noise());

        if (spec.ammo().equals("ammo_rpg")) {
            Grenade rocket = new Grenade(player, level, new ItemStack(ModItems.get("rocket")));
            rocket.shootFromRotation(player, player.getXRot(), player.getYRot(), 0f, 2.5f, 0f);
            level.addFreshEntity(rocket);
            return;
        }
        for (int i = 0; i < spec.pellets(); i++) {
            Vec3 dir = look.add(aimed(random(level), player), aimed(random(level), player), aimed(random(level), player)).normalize();
            shoot(level, player, eye, dir, muzzle);
        }
    }

    private double random(ServerLevel level) {
        return level.getRandom().nextGaussian() * spec.spread();
    }

    private static double aimed(double value, Player player) {
        return player.isUsingItem() ? value * 0.35 : value;
    }

    private void shoot(ServerLevel level, Player player, Vec3 from, Vec3 dir, Vec3 muzzle) {
        Vec3 to = from.add(dir.scale(spec.range()));
        HitResult wall = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (wall.getType() != HitResult.Type.MISS) to = wall.getLocation();

        LivingEntity target = null;
        Vec3 point = to;
        double best = from.distanceToSqr(to);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1.0),
                e -> e != player && e.isAlive())) {
            Vec3 hit = entity.getBoundingBox().inflate(0.15).clip(from, to).orElse(null);
            if (hit != null && from.distanceToSqr(hit) < best) {
                best = from.distanceToSqr(hit);
                target = entity;
                point = hit;
            }
        }
        Vec3 step = point.subtract(muzzle).scale(1.0 / 10);
        for (int i = 2; i < 10; i++) {
            Vec3 p = muzzle.add(step.scale(i));
            level.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
        if (target == null) {
            level.sendParticles(ParticleTypes.POOF, point.x, point.y, point.z, 4, 0.05, 0.05, 0.05, 0.02);
            return;
        }
        boolean head = point.y > target.getEyeY() - 0.25 * target.getScale();
        float damage = spec.damage() * (head ? 2f : 1f);
        if (head && target instanceof net.minecraft.world.entity.monster.zombie.Zombie zombie) Siege.knockHelmet(level, zombie, dir);
        target.invulnerableTime = 0;
        target.hurtServer(level, level.damageSources().playerAttack(player), damage);
        level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, point.x, point.y, point.z, head ? 10 : 3, 0.1, 0.1, 0.1, 0.1);
        if (head && player instanceof ServerPlayer shooter) level.playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(), SoundEvents.ARROW_HIT_PLAYER, SoundSource.PLAYERS, 0.5f, 1.6f);
    }
}
