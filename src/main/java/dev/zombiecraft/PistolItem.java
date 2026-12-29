package dev.zombiecraft;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class PistolItem extends Item {
    private static final SoundEvent SHOT = SoundEvent.createVariableRangeEvent(ZombieCraft.id("pistol"));

    public PistolItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack gun = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            if (!player.isCreative() && player.getInventory().clearOrCountMatchingItems(
                    stack -> stack.is(ZombieCraft.PISTOL_AMMO), 1, player.inventoryMenu.getCraftSlots()) == 0) {
                return InteractionResult.FAIL;
            }
            shoot(server, player);
            player.getCooldowns().addCooldown(gun, 6);
        }
        return InteractionResult.CONSUME;
    }

    private void shoot(ServerLevel level, Player player) {
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getViewVector(1.0f).scale(60));
        HitResult wall = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (wall.getType() != HitResult.Type.MISS) {
            to = wall.getLocation();
        }

        LivingEntity target = null;
        double best = from.distanceToSqr(to);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1.0),
                e -> e != player && e.isAlive())) {
            Vec3 hit = entity.getBoundingBox().inflate(0.2).clip(from, to).orElse(null);
            if (hit != null && from.distanceToSqr(hit) < best) {
                best = from.distanceToSqr(hit);
                target = entity;
            }
        }

        level.playSound(null, player.getX(), player.getY(), player.getZ(), SHOT, SoundSource.PLAYERS, 3.0f, 1.0f);
        if (target != null) {
            target.hurtServer(level, level.damageSources().playerAttack(player), 8.0f);
            level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, target.getX(), target.getY(0.6), target.getZ(), 4, 0.2, 0.2, 0.2, 0.1);
        }
    }
}
