package dev.zombiecraft;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** How zombies get at you: hearing, hunting animals, breaking in and climbing over each other. */
public final class Siege {
    private static final TagKey<Block> BREAKABLE = TagKey.create(Registries.BLOCK, ZombieCraft.id("breakable"));
    private static final int EMERGE_TICKS = 30;

    private record Breaking(BlockPos pos, int done) {
    }

    private record Heard(Vec3 at, int until) {
    }

    private static final Map<Zombie, Breaking> breaking = new HashMap<>();
    private static final Map<Zombie, Heard> heard = new HashMap<>();
    private static final Map<Zombie, Integer> climbing = new HashMap<>();
    private static final Map<Zombie, Integer> emerging = new HashMap<>();
    private static final Map<ItemEntity, Integer> flying = new HashMap<>();
    private static int now;

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            now = server.getTickCount();
            tick();
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            breaking.clear();
            heard.clear();
            climbing.clear();
            emerging.clear();
            flying.clear();
        });
    }

    /** New zombies claw their way out of the ground. */
    public static void emerge(ServerLevel level, Zombie z) {
        z.setPose(Pose.EMERGING);
        emerging.put(z, now + EMERGE_TICKS);
        dirt(level, z, 40);
        level.playSound(null, z.getX(), z.getY(), z.getZ(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 1.2f, 0.6f);
    }

    private static void dirt(ServerLevel level, Zombie z, int count) {
        BlockState under = level.getBlockState(z.blockPosition().below());
        if (under.isAir()) under = Blocks.COARSE_DIRT.defaultBlockState();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under), z.getX(), z.getY() + 0.1, z.getZ(), count, 0.35, 0.1, 0.35, 0.1);
    }

    /** Gunshots and explosions draw every idle zombie in range. */
    public static void noise(ServerLevel level, double x, double y, double z, int radius) {
        for (Zombie zombie : level.getEntitiesOfClass(Zombie.class, new AABB(x, y, z, x, y, z).inflate(radius))) {
            if (zombie.getTarget() instanceof ServerPlayer) continue;
            heard.put(zombie, new Heard(new Vec3(x, y, z), now + 240));
            zombie.getNavigation().moveTo(x, y, z, 1.2);
        }
    }

    /** Zombies with no player to chase go after animals they can see. */
    public static void hunt(ServerLevel level, ServerPlayer player) {
        for (Zombie z : level.getEntitiesOfClass(Zombie.class, player.getBoundingBox().inflate(40))) {
            LivingEntity target = z.getTarget();
            if (target != null && target.isAlive()) continue;
            level.getEntitiesOfClass(Animal.class, z.getBoundingBox().inflate(12),
                            a -> a.isAlive() && !(a instanceof TamableAnimal pet && pet.isTame()) && z.hasLineOfSight(a)).stream()
                    .min(Comparator.comparingDouble(z::distanceToSqr))
                    .ifPresent(z::setTarget);
        }
    }

    /** Called twice a second for a zombie that has a target. */
    public static void consider(ServerLevel level, Zombie z, LivingEntity target, int tier) {
        if (!z.horizontalCollision) return;
        if (target.getY() > z.getY() + 1
                && level.getEntitiesOfClass(Zombie.class, z.getBoundingBox().inflate(0.8)).size() > 1) {
            climbing.put(z, now + 20);
        }
        if (breaking.containsKey(z)) return;
        BlockPos front = z.blockPosition().relative(z.getDirection());
        for (BlockPos pos : new BlockPos[]{front.above(), front}) {
            if (level.getBlockState(pos).is(BREAKABLE)) {
                breaking.put(z, new Breaking(pos.immutable(), 0));
                return;
            }
        }
    }

    /** A headshot can send the helmet flying. */
    public static void knockHelmet(ServerLevel level, Zombie z, Vec3 from) {
        ItemStack helmet = z.getItemBySlot(EquipmentSlot.HEAD);
        if (helmet.isEmpty() || z.getRandom().nextFloat() > 0.45f) return;
        z.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        ItemEntity item = new ItemEntity(level, z.getX(), z.getEyeY() + 0.2, z.getZ(), helmet.copy());
        item.setDeltaMovement(from.x * 0.35, 0.35, from.z * 0.35);
        // only for show: nobody gets free armour from it
        item.setNeverPickUp();
        level.addFreshEntity(item);
        flying.put(item, now + 50);
        level.playSound(null, z.getX(), z.getEyeY(), z.getZ(), SoundEvents.SHIELD_BREAK.value(), SoundSource.HOSTILE, 0.9f, 1.3f);
    }

    private static void tick() {
        for (Iterator<Map.Entry<ItemEntity, Integer>> it = flying.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            if (now < e.getValue()) continue;
            e.getKey().discard();
            it.remove();
        }
        for (Iterator<Map.Entry<Zombie, Integer>> it = emerging.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            Zombie z = e.getKey();
            if (z.isAlive() && now < e.getValue()) {
                z.getNavigation().stop();
                if (now % 5 == 0 && z.level() instanceof ServerLevel level) dirt(level, z, 10);
                continue;
            }
            if (z.getPose() == Pose.EMERGING) z.setPose(Pose.STANDING);
            it.remove();
        }
        for (Iterator<Map.Entry<Zombie, Integer>> it = climbing.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            Zombie z = e.getKey();
            if (!z.isAlive() || now > e.getValue()) {
                it.remove();
                continue;
            }
            if (z.horizontalCollision) {
                Vec3 v = z.getDeltaMovement();
                z.setDeltaMovement(v.x, 0.2, v.z);
                z.fallDistance = 0;
            }
        }
        if (now % 20 == 0) {
            heard.entrySet().removeIf(e -> !e.getKey().isAlive() || now > e.getValue().until()
                    || e.getKey().getTarget() != null || e.getKey().distanceToSqr(e.getValue().at()) < 9);
            heard.forEach((z, h) -> z.getNavigation().moveTo(h.at().x, h.at().y, h.at().z, 1.2));
        }
        if (now % 5 != 0) return;
        for (Iterator<Map.Entry<Zombie, Breaking>> it = breaking.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            Zombie z = e.getKey();
            Breaking b = e.getValue();
            if (!(z.level() instanceof ServerLevel level)) {
                it.remove();
                continue;
            }
            BlockState state = level.getBlockState(b.pos());
            if (!z.isAlive() || !state.is(BREAKABLE) || z.distanceToSqr(Vec3.atCenterOf(b.pos())) > 6) {
                level.destroyBlockProgress(z.getId(), b.pos(), -1);
                it.remove();
                continue;
            }
            // glass goes quickly, wood takes longer; tools and late days speed it up
            int needed = state.getBlock().defaultDestroyTime() < 1f ? 30 : 80;
            int done = b.done() + 5 + Director.tier(level) / 4 + (z.getMainHandItem().isEmpty() ? 0 : 3);
            z.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            if (now % 15 == 0) level.playSound(null, b.pos(), SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.HOSTILE, 0.7f, 1f);
            if (done >= needed) {
                level.destroyBlockProgress(z.getId(), b.pos(), -1);
                level.destroyBlock(b.pos(), true, z);
                it.remove();
            } else {
                level.destroyBlockProgress(z.getId(), b.pos(), done * 10 / needed);
                e.setValue(new Breaking(b.pos(), done));
            }
        }
    }

    private Siege() {
    }
}
