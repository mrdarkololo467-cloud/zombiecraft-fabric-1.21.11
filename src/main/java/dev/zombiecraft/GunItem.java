package dev.zombiecraft;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack gun = player.getItemInHand(hand);
        if (gun.getDamageValue() >= gun.getMaxDamage() - 1 || (player.isShiftKeyDown() && gun.getDamageValue() > 0)) {
            if (level instanceof ServerLevel) reload(level, player, gun);
            return InteractionResult.CONSUME;
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    // the last durability point is never used, so a magazine of N rounds has durability N + 1
    private void reload(Level level, Player player, ItemStack gun) {
        int need = gun.getDamageValue();
        Item ammo = ModItems.get(spec.ammo());
        int got = player.isCreative() ? need : player.getInventory().clearOrCountMatchingItems(
                s -> s.is(ammo), need, player.inventoryMenu.getCraftSlots());
        if (got <= 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.get("empty"), SoundSource.PLAYERS, 1f, 1f);
            player.getCooldowns().addCooldown(gun, 10);
            return;
        }
        gun.setDamageValue(need - got);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.get("reload"), SoundSource.PLAYERS, 1.5f, 1f);
        player.getCooldowns().addCooldown(gun, 30);
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack gun, int remaining) {
        if (!(user instanceof Player player)) return;
        if ((getUseDuration(gun, user) - remaining) % spec.delay() != 0) return;
        if (player.getCooldowns().isOnCooldown(gun)) return;
        if (gun.getDamageValue() >= gun.getMaxDamage() - 1) {
            player.stopUsingItem();
            return;
        }
        if (level instanceof ServerLevel server) {
            fire(server, player);
            if (!player.isCreative()) gun.setDamageValue(gun.getDamageValue() + 1);
            if (spec.delay() > 4) player.getCooldowns().addCooldown(gun, spec.delay());
        } else {
            player.setXRot(player.getXRot() - spec.recoil());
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
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.get(spec.sound()), SoundSource.PLAYERS, 3f, 1f);
        Director.noise(level, player.getX(), player.getY(), player.getZ(), spec.noise());

        if (spec.ammo().equals("ammo_rpg")) {
            Grenade rocket = new Grenade(player, level, new ItemStack(ModItems.get("rocket")));
            rocket.shootFromRotation(player, player.getXRot(), player.getYRot(), 0f, 2.5f, 0f);
            level.addFreshEntity(rocket);
            return;
        }
        for (int i = 0; i < spec.pellets(); i++) {
            Vec3 dir = look.add(random(level), random(level), random(level)).normalize();
            shoot(level, player, eye, dir, muzzle);
        }
    }

    private double random(ServerLevel level) {
        return level.getRandom().nextGaussian() * spec.spread();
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
        target.invulnerableTime = 0;
        target.hurtServer(level, level.damageSources().playerAttack(player), damage);
        level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, point.x, point.y, point.z, head ? 10 : 3, 0.1, 0.1, 0.1, 0.1);
        if (head) player.displayClientMessage(Component.literal("§cHEADSHOT"), true);
    }
}
