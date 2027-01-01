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
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

/** Difficulty, horde size, smarter zombies, blood moon, supply drops and ambience. */
public final class Director {
    private static final List<Zombie> fresh = new ArrayList<>();
    private static final List<Entity> banned = new ArrayList<>();
    private static final Map<UUID, BlockPos> lights = new HashMap<>();
    private static long lastMoon = -1;
    private static long lastDrop = -1;
    private static long lastWarning = -1;
    private static int lastTier = -1;

    /** The first day is day 1. */
    public static long day(Level level) {
        return level.getDayTime() / 24000 + 1;
    }

    public static int tier(Level level) {
        return (int) Math.min(20, day(level) / 5);
    }

    public static void noise(ServerLevel level, double x, double y, double z, int radius) {
        Siege.noise(level, x, y, z, radius);
    }

    public static void init() {
        Siege.init();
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
                Commands.literal("zombiecraft").then(Commands.literal("auto").executes(context -> {
                    maxZombies = -1;
                    context.getSource().sendSuccess(() -> Component.translatable("zombiecraftj.limit.auto"), true);
                    return 1;
                })).then(Commands.literal("max").then(
                        Commands.argument("count", IntegerArgumentType.integer(0, 200)).executes(context -> {
                            maxZombies = IntegerArgumentType.getInteger(context, "count");
                            context.getSource().sendSuccess(() -> Component.translatable("zombiecraftj.limit.set", maxZombies), true);
                            return 1;
                        })))));
    }

    private static boolean modify(Zombie z, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double amount) {
        AttributeInstance instance = z.getAttribute(attribute);
        if (instance == null || instance.getModifier(ZombieCraft.id("tier")) != null) return false;
        instance.addPermanentModifier(new AttributeModifier(ZombieCraft.id("tier"), amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        return true;
    }

    /** Health grows 4% every five days: 180% on day 100. */
    private static double healthBonus(int tier) {
        return tier * 0.04;
    }

    private static void strengthen(ServerLevel level, Zombie z, int tier) {
        // 80% of the normal speed on the first day, 120% on day 100
        // never fast enough to catch a sprinting player
        double base = z.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
        modify(z, Attributes.MOVEMENT_SPEED, Math.min(-0.2 + 0.02 * tier, 0.34 / base - 1));
        modify(z, Attributes.ATTACK_DAMAGE, 0.03 * tier);
        z.setHealth(z.getMaxHealth());
        if (!(z instanceof ModZombie m && m.kind().boss)) Gear.equip(level, z, tier);
    }

    private static void process(ServerLevel level, Zombie z) {
        if (z.isRemoved() || z.getAttribute(Attributes.MAX_HEALTH) == null) return;
        int tier = tier(level);
        double bonus = healthBonus(tier);
        // the health modifier also marks a zombie as already handled
        if (!modify(z, Attributes.MAX_HEALTH, bonus + (z.getType() == EntityType.ZOMBIE ? 0.7 : 0))) return;
        boolean boss = z instanceof ModZombie m && m.kind().boss;
        if (boss) {
            z.setPersistenceRequired();
            strengthen(level, z, tier);
            return;
        }
        strengthen(level, z, tier);
        if (z.getType() != EntityType.ZOMBIE || level.dimension() != Level.OVERWORLD) return;
        if (level.getEntitiesOfClass(Zombie.class, z.getBoundingBox().inflate(48)).size() > limit(level)) return;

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
        modify(extra, Attributes.MAX_HEALTH, healthBonus(tier(level)) + (type == EntityType.ZOMBIE ? 0.7 : 0));
        strengthen(level, extra, tier(level));
        level.addFreshEntity(extra);
        Siege.emerge(level, extra);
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
        Siege.consider(level, z, target, tier);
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
            if (time % 40 == 20) Siege.hunt(level, player);
            boolean moon = bloodMoon(level);
            if (moon && time % 120 == 60) wave(level, player);
            if (moon && time % 10 == 0) {
                level.sendParticles(new DustParticleOptions(0xB00000, 1.6f), player.getX(), player.getY() + 3, player.getZ(), 30, 14, 4, 14, 0);
            }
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

        long day = day(level);
        long clock = level.getDayTime() % 24000;
        int tier = tier(level);
        if (lastTier >= 0 && tier > lastTier) {
            broadcast(server, Component.translatable("zombiecraftj.tier", tier));
            warn(level, tier);
        }
        lastTier = tier;

        // a warning at dusk, then the boss rises with the blood moon
        if (day >= 10 && day % 10 == 0 && clock >= 12000 && clock < 13000 && lastWarning != day) {
            lastWarning = day;
            broadcast(server, Component.translatable("zombiecraftj.bosswarning"));
        }
        if (day >= 10 && clock >= 13000 && clock < 23000 && level.getDifficulty() != Difficulty.PEACEFUL
                && BossDays.claim(level, (int) (day / 10))) {
            var players = level.players();
            BossAI.arrive(level, players.get(level.getRandom().nextInt(players.size())), (int) (day / 10));
        }
        if (bloodMoon(level) && lastMoon != day) {
            lastMoon = day;
            broadcast(server, Component.translatable("zombiecraftj.bloodmoon"));
            for (ServerPlayer player : level.players()) {
                sound(level, player, "roar", 2f, 0.6f);
                for (int i = 0; i < 10; i++) {
                    int x = player.getBlockX() + level.getRandom().nextInt(41) - 20;
                    int z = player.getBlockZ() + level.getRandom().nextInt(41) - 20;
                    int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    Zombie zombie = spawn(level, pick(level, tier), x + 0.5, y, z + 0.5);
                    if (zombie != null && !player.isCreative()) zombie.setTarget(player);
                }
            }
        }
        if (day > 0 && day % 3 == 0 && clock < 12000 && lastDrop != day) {
            lastDrop = day;
            supplyDrop(level, level.players().get(level.getRandom().nextInt(level.players().size())));
        }
    }

    /** Every tenth night. */
    public static boolean bloodMoon(Level level) {
        long day = day(level);
        long clock = level.getDayTime() % 24000;
        return day >= 10 && day % 10 == 0 && clock > 13000 && clock < 23000;
    }

    /** -1 grows with the days; /zombiecraft max sets a fixed number instead. */
    public static int maxZombies = -1;

    /** How many zombies should be around one player: 15 on day one, 6 more every five days. */
    public static int limit(ServerLevel level) {
        if (maxZombies >= 0) return maxZombies;
        int count = 15 + 6 * tier(level);
        if (bloodMoon(level)) count = count * 13 / 10;
        // a struggling server gets a few less until it recovers; spawning never stops
        if (level.getServer().getAverageTickTimeNanos() > 45_000_000L) count = count * 2 / 3;
        return count;
    }
    private static final Map<UUID, Integer> pressure = new HashMap<>();

    /** A simple director: steady waves day and night, and a big horde when the pressure builds up. */
    private static void wave(ServerLevel level, ServerPlayer player) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) return;
        long clock = level.getDayTime() % 24000;
        boolean night = clock >= 13000 && clock < 23000;
        int tier = tier(level);
        int alive = level.getEntitiesOfClass(Zombie.class, player.getBoundingBox().inflate(64)).size();
        int heat = pressure.merge(player.getUUID(), 4 + tier / 3 + (night ? 2 : 0), Integer::sum);
        int limit = limit(level);
        if (alive >= limit) return;

        // about every four minutes (sooner when hard or noisy) a whole horde comes from one side
        boolean horde = heat >= 200;
        if (horde) {
            pressure.put(player.getUUID(), 0);
            player.displayClientMessage(Component.translatable("zombiecraftj.horde"), true);
            sound(level, player, "roar", 3f, 0.8f);
        }
        int count = horde ? 8 + limit / 4 : 3 + level.getRandom().nextInt(3) + limit / 8 + (night ? 2 : 0);
        count = Math.min(count, limit - alive);
        double side = level.getRandom().nextDouble() * Math.PI * 2;
        for (int i = 0; i < count; i++) {
            double angle = horde ? side + level.getRandom().nextGaussian() * 0.25 : level.getRandom().nextDouble() * Math.PI * 2;
            double distance = 20 + level.getRandom().nextInt(18);
            int x = (int) Math.floor(player.getX() + Math.cos(angle) * distance);
            int z = (int) Math.floor(player.getZ() + Math.sin(angle) * distance);
            BlockPos pos = stand(level, player, x, z);
            EntityType<? extends Zombie> type = null;
            if (pos == null) {
                pos = water(level, x, z);
                if (pos == null) continue;
                Kind[] swimmers = {Kind.MARINE, Kind.RAIDER, Kind.HARPOONER, Kind.DIVER, Kind.BOMBARDIER};
                type = ModEntities.TYPES.get(swimmers[level.getRandom().nextInt(swimmers.length)]);
            }
            Zombie zombie = spawn(level, type != null ? type : pick(level, tier), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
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

    private static BlockPos water(ServerLevel level, int x, int z) {
        if (!level.hasChunkAt(new BlockPos(x, 64, z))) return null;
        BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 2, z);
        return level.getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER) ? pos : null;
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

    /** A big red warning across every screen when the difficulty goes up. */
    private static void warn(ServerLevel level, int tier) {
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 80, 20));
            player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("zombiecraftj.warning.sub", tier)));
            player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("zombiecraftj.warning")));
            sound(level, player, "roar", 3f, 0.55f);
            sound(level, player, "scream", 2f, 0.7f);
        }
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
