package dev.zombiecraft;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.Commands;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

/** Difficulty, horde size, smarter zombies, blood moon, supply drops and ambience. */
public final class Director {
    private static final TagKey<Block> BREAKABLE = TagKey.create(Registries.BLOCK, ZombieCraft.id("breakable"));
    private static final List<Zombie> fresh = new ArrayList<>();
    private static final List<Entity> banned = new ArrayList<>();
    private static final Map<UUID, BlockPos> lights = new HashMap<>();
    private static long lastMoon = -1;
    private static long lastDrop = -1;
    private static int lastTier = -1;

    public static int tier(Level level) {
        return (int) Math.min(20, level.getDayTime() / 24000 / 5);
    }

    public static void noise(ServerLevel level, double x, double y, double z, int radius) {
        for (Zombie zombie : level.getEntitiesOfClass(Zombie.class, new net.minecraft.world.phys.AABB(x, y, z, x, y, z).inflate(radius))) {
            if (zombie.getTarget() == null) zombie.getNavigation().moveTo(x, y, z, 1.15);
        }
    }

    public static void init() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof Zombie zombie) {
                fresh.add(zombie);
            } else if (level.dimension() == Level.OVERWORLD) {
                EntityType<?> t = entity.getType();
                if (t == EntityType.SKELETON || t == EntityType.CREEPER || t == EntityType.SPIDER || t == EntityType.ENDERMAN
                        || t == EntityType.WITCH || t == EntityType.SLIME || t == EntityType.PHANTOM || t == EntityType.STRAY) {
                    if (entity instanceof Mob mob && !mob.isPersistenceRequired()) banned.add(entity);
                }
            }
        });

        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            if (!blocked && entity instanceof ServerPlayer player && source.getEntity() instanceof Zombie
                    && player.getRandom().nextFloat() < 0.08f && !player.hasEffect(ModEffects.INFECTION)) {
                player.addEffect(new MobEffectInstance(ModEffects.INFECTION, 2400, 0));
                player.displayClientMessage(Component.translatable("zombiecraftj.infected"), true);
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(Director::tick);

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> Welcome.send(handler.getPlayer()));
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> dispatcher.register(
                Commands.literal("zombiecraft").then(Commands.literal("max").then(
                        Commands.argument("count", IntegerArgumentType.integer(0, 200)).executes(context -> {
                            maxZombies = IntegerArgumentType.getInteger(context, "count");
                            context.getSource().sendSuccess(() -> Component.literal("§aحد الزومبي: " + maxZombies), true);
                            return 1;
                        })))));
    }

    private static boolean modify(Zombie z, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double amount) {
        AttributeInstance instance = z.getAttribute(attribute);
        if (instance == null || instance.getModifier(ZombieCraft.id("tier")) != null) return false;
        instance.addPermanentModifier(new AttributeModifier(ZombieCraft.id("tier"), amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        return true;
    }

    private static void strengthen(Zombie z, int tier) {
        double bonus = tier * (tier + 19) / 400.0;
        modify(z, Attributes.MOVEMENT_SPEED, Math.min(0.3, 0.015 * tier));
        modify(z, Attributes.ATTACK_DAMAGE, bonus);
        z.setHealth(z.getMaxHealth());
        ItemStack[][] sets = {
                {new ItemStack(Items.LEATHER_HELMET), new ItemStack(Items.LEATHER_CHESTPLATE)},
                {new ItemStack(Items.CHAINMAIL_HELMET), new ItemStack(Items.CHAINMAIL_CHESTPLATE)},
                {new ItemStack(Items.IRON_HELMET), new ItemStack(Items.IRON_CHESTPLATE)},
                {new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.DIAMOND_CHESTPLATE)},
                {new ItemStack(Items.NETHERITE_HELMET), new ItemStack(Items.NETHERITE_CHESTPLATE)}};
        ItemStack[] set = sets[Math.min(4, tier / 4)];
        float chance = 0.08f + tier * 0.04f;
        if (tier > 0 && z.getRandom().nextFloat() < chance) z.setItemSlot(EquipmentSlot.HEAD, set[0]);
        if (tier > 0 && z.getRandom().nextFloat() < chance * 0.7f) z.setItemSlot(EquipmentSlot.CHEST, set[1]);
    }

    private static void process(ServerLevel level, Zombie z) {
        if (z.isRemoved() || z.getAttribute(Attributes.MAX_HEALTH) == null) return;
        int tier = tier(level);
        double bonus = tier * (tier + 19) / 400.0;
        // the health modifier also marks a zombie as already handled
        if (!modify(z, Attributes.MAX_HEALTH, bonus + (z.getType() == EntityType.ZOMBIE ? 0.7 : 0))) return;
        boolean boss = z instanceof ModZombie m && m.kind().boss;
        if (boss) {
            z.setPersistenceRequired();
            z.setHealth(z.getMaxHealth());
            return;
        }
        strengthen(z, tier);
        if (z.getType() != EntityType.ZOMBIE || level.dimension() != Level.OVERWORLD) return;
        if (level.getEntitiesOfClass(Zombie.class, z.getBoundingBox().inflate(48)).size() > maxZombies) return;

        float extra = 0.66f + 0.08f * tier;
        if (z.getRandom().nextBoolean()) return;
        while (extra > 0) {
            if (z.getRandom().nextFloat() < extra) spawn(level, pick(level, tier), z.getX(), z.getY(), z.getZ());
            extra -= 1f;
        }
    }

    private static EntityType<? extends Zombie> pick(ServerLevel level, int tier) {
        if (level.getRandom().nextFloat() > 0.3f + tier * 0.03f) return EntityType.ZOMBIE;
        int total = 0;
        for (Kind k : Kind.values()) if (!k.boss && k.minTier <= tier) total += k.weight;
        int roll = level.getRandom().nextInt(total);
        for (Kind k : Kind.values()) {
            if (k.boss || k.minTier > tier) continue;
            roll -= k.weight;
            if (roll < 0) return ModEntities.TYPES.get(k);
        }
        return EntityType.ZOMBIE;
    }

    private static Zombie spawn(ServerLevel level, EntityType<? extends Zombie> type, double x, double y, double z) {
        Zombie extra = type.create(level, EntitySpawnReason.MOB_SUMMONED);
        if (extra == null) return null;
        extra.setPos(x, y, z);
        // marked before it loads, so extra zombies never multiply again
        modify(extra, Attributes.MAX_HEALTH, tier(level) * (tier(level) + 19) / 400.0 + (type == EntityType.ZOMBIE ? 0.7 : 0));
        strengthen(extra, tier(level));
        level.addFreshEntity(extra);
        return extra;
    }

    private static void think(ServerLevel level, Zombie z) {
        var target = z.getTarget();
        if (target == null) return;
        int tier = tier(level);

        // call the pack
        if (z.tickCount % 60 < 10) {
            for (Zombie other : level.getEntitiesOfClass(Zombie.class, z.getBoundingBox().inflate(16))) {
                if (other.getTarget() == null) other.setTarget(target);
            }
        }
        // break weak cover
        if (z.horizontalCollision && level.getRandom().nextFloat() < 0.12f + tier * 0.02f) {
            BlockPos front = z.blockPosition().relative(z.getDirection());
            for (BlockPos pos : new BlockPos[]{front.above(), front}) {
                if (level.getBlockState(pos).is(BREAKABLE)) {
                    level.destroyBlock(pos, true, z);
                    break;
                }
            }
        }
        // climb over each other
        if (z.horizontalCollision && target.getY() > z.getY() + 1
                && level.getEntitiesOfClass(Zombie.class, z.getBoundingBox().inflate(0.6)).size() > 1) {
            Vec3 v = z.getDeltaMovement();
            z.setDeltaMovement(v.x, 0.32, v.z);
        }
    }

    private static void tick(MinecraftServer server) {
        ServerLevel level = server.overworld();

        for (Entity e : banned) e.discard();
        banned.clear();
        if (!fresh.isEmpty()) {
            List<Zombie> batch = new ArrayList<>(fresh);
            fresh.clear();
            for (Zombie z : batch) if (z.level() instanceof ServerLevel l) process(l, z);
        }

        long time = server.getTickCount();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            flashlight(player);
            if (player.isSpectator() || player.level() != level) continue;
            if (time % 10 == 0) {
                for (Zombie z : level.getEntitiesOfClass(Zombie.class, player.getBoundingBox().inflate(32))) think(level, z);
            }
            if (time % 1200 == 600 && level.getRandom().nextFloat() < 0.6f) sound(level, player, "crow", 0.7f, 1f);
            if (time % 120 == 0) wave(level, player);
            if (time % 40 == 0) {
                level.sendParticles(ParticleTypes.ASH, player.getX(), player.getY() + 2, player.getZ(), 120, 12, 5, 12, 0);
            }
        }
        if (time % 100 != 0 || level.players().isEmpty()) return;

        long day = level.getDayTime() / 24000;
        long clock = level.getDayTime() % 24000;
        int tier = tier(level);
        if (lastTier >= 0 && tier > lastTier) {
            broadcast(server, Component.translatable("zombiecraftj.tier", tier));
        }
        lastTier = tier;

        if (day >= 10 && day % 10 == 0 && clock > 13000 && clock < 22000 && lastMoon != day) {
            lastMoon = day;
            broadcast(server, Component.translatable("zombiecraftj.bloodmoon"));
            for (ServerPlayer player : level.players()) {
                sound(level, player, "roar", 2f, 0.6f);
                for (int i = 0; i < 10; i++) {
                    int x = player.getBlockX() + level.getRandom().nextInt(41) - 20;
                    int z = player.getBlockZ() + level.getRandom().nextInt(41) - 20;
                    int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    spawn(level, pick(level, tier), x + 0.5, y, z + 0.5);
                }
            }
        }
        if (day > 0 && day % 3 == 0 && clock < 12000 && lastDrop != day) {
            lastDrop = day;
            supplyDrop(level, level.players().get(level.getRandom().nextInt(level.players().size())));
        }
    }

    /** Most zombies allowed around one player; /zombiecraft max changes it. */
    public static int maxZombies = 60;
    private static final Map<UUID, Integer> pressure = new HashMap<>();

    /** A simple director: steady waves day and night, and a big horde when the pressure builds up. */
    private static void wave(ServerLevel level, ServerPlayer player) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) return;
        long clock = level.getDayTime() % 24000;
        boolean night = clock >= 13000 && clock < 23000;
        int tier = tier(level);
        int alive = level.getEntitiesOfClass(Zombie.class, player.getBoundingBox().inflate(64)).size();
        int heat = pressure.merge(player.getUUID(), 4 + tier / 3 + (night ? 2 : 0), Integer::sum);
        if (alive >= maxZombies) return;

        // about every four minutes (sooner when hard or noisy) a whole horde comes from one side
        boolean horde = heat >= 200;
        if (horde) {
            pressure.put(player.getUUID(), 0);
            player.displayClientMessage(Component.literal("§4§lالهورده جايه عليكم!"), true);
            sound(level, player, "roar", 3f, 0.8f);
        }
        int count = horde ? 20 + tier : 5 + level.getRandom().nextInt(4) + tier / 2 + (night ? 3 : 0);
        count = Math.min(count, maxZombies - alive);
        double side = level.getRandom().nextDouble() * Math.PI * 2;
        for (int i = 0; i < count; i++) {
            double angle = horde ? side + level.getRandom().nextGaussian() * 0.25 : level.getRandom().nextDouble() * Math.PI * 2;
            double distance = 20 + level.getRandom().nextInt(18);
            int x = (int) Math.floor(player.getX() + Math.cos(angle) * distance);
            int z = (int) Math.floor(player.getZ() + Math.sin(angle) * distance);
            BlockPos pos = stand(level, player, x, z);
            if (pos == null) continue;
            Zombie zombie = spawn(level, pick(level, tier), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            if (zombie != null && !player.isCreative() && (horde || level.getRandom().nextBoolean())) zombie.setTarget(player);
        }
    }

    public static void heat(ServerPlayer player, int amount) {
        pressure.merge(player.getUUID(), amount, Integer::sum);
    }

    private static BlockPos stand(ServerLevel level, ServerPlayer player, int x, int z) {
        if (!level.hasChunkAt(new BlockPos(x, player.getBlockY(), z))) return null;
        if (!Caves.inCave(level, player.blockPosition())) {
            return free(level, new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z));
        }
        for (int dy = 6; dy >= -6; dy--) {
            BlockPos pos = free(level, new BlockPos(x, player.getBlockY() + dy, z));
            if (pos != null) return pos;
        }
        return null;
    }

    private static BlockPos free(ServerLevel level, BlockPos pos) {
        boolean open = level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
                && level.getFluidState(pos).isEmpty();
        return open && level.getBlockState(pos.below()).isSolidRender() ? pos : null;
    }

    private static void supplyDrop(ServerLevel level, ServerPlayer player) {
        int x = player.getBlockX() + level.getRandom().nextInt(81) - 40;
        int z = player.getBlockZ() + level.getRandom().nextInt(81) - 40;
        BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        if (!level.getBlockState(pos).isAir()) return;
        level.setBlockAndUpdate(pos, Blocks.CHEST.defaultBlockState());
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
            ResourceKey<LootTable> table = ResourceKey.create(Registries.LOOT_TABLE, ZombieCraft.id("chests/military"));
            chest.setLootTable(table, level.getRandom().nextLong());
        }
        broadcast(level.getServer(), Component.translatable("zombiecraftj.supply", x, pos.getY(), z));
        noise(level, x, pos.getY(), z, 48);
    }

    private static void broadcast(MinecraftServer server, Component message) {
        server.getPlayerList().broadcastSystemMessage(message, false);
    }

    private static void sound(ServerLevel level, ServerPlayer player, String name, float volume, float pitch) {
        level.playSound(null, player.getX() + level.getRandom().nextInt(13) - 6, player.getY(),
                player.getZ() + level.getRandom().nextInt(13) - 6, ModSounds.get(name), SoundSource.AMBIENT, volume, pitch);
    }

    private static void flashlight(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) return;
        BlockPos next = null;
        if (player.getMainHandItem().is(ModItems.get("flashlight")) || player.getOffhandItem().is(ModItems.get("flashlight"))) {
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getViewVector(1f);
            for (int i = 1; i <= 14; i++) {
                BlockPos p = BlockPos.containing(eye.add(look.scale(i)));
                if (level.getBlockState(p).isAir() || level.getBlockState(p).is(Blocks.LIGHT)) next = p;
                else break;
            }
        }
        BlockPos old = lights.get(player.getUUID());
        if (old != null && !old.equals(next) && level.getBlockState(old).is(Blocks.LIGHT)) {
            level.setBlockAndUpdate(old, Blocks.AIR.defaultBlockState());
        }
        if (next == null) {
            lights.remove(player.getUUID());
        } else {
            if (level.getBlockState(next).isAir()) level.setBlockAndUpdate(next, Blocks.LIGHT.defaultBlockState());
            lights.put(player.getUUID(), next);
        }
    }
}
