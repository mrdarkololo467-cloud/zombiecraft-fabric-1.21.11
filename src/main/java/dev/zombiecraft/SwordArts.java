package dev.zombiecraft;

import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;

/** The five sword techniques: learned at a training post, used with the use button while holding a sword. */
public final class SwordArts extends SavedData {
    public static final int WHIRL = 0;
    public static final int DASH = 1;
    public static final int SKY = 2;
    public static final int WAVE = 3;
    public static final int GUARD = 4;
    public static final TagKey<Item> SWORDS = TagKey.create(Registries.ITEM, ZombieCraft.id("sword_style"));
    private static final int[] COOLDOWN = {60, 50, 100, 45, 0};
    public static final int LEVEL_COST = 5;

    private static final Codec<SwordArts> CODEC = Codec.unboundedMap(Codec.STRING, Codec.INT)
            .xmap(SwordArts::new, data -> data.learned);
    private static final SavedDataType<SwordArts> TYPE =
            new SavedDataType<>("zombiecraftj_sword_arts", () -> new SwordArts(Map.of()), CODEC, null);

    private final Map<String, Integer> learned;

    // running dashes and leaps
    private static final Map<UUID, Integer> dashing = new HashMap<>();
    private static final Map<UUID, Set<Integer>> dashHits = new HashMap<>();
    private static final Map<UUID, Integer> leaping = new HashMap<>();
    private static final Map<UUID, Long> ready = new HashMap<>();

    private SwordArts(Map<String, Integer> learned) {
        this.learned = new HashMap<>(learned);
    }

    private static SwordArts data(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    private static int known(ServerPlayer player) {
        return data((ServerLevel) player.level()).learned.getOrDefault(player.getUUID().toString(), 0);
    }

    private static boolean knows(ServerPlayer player, int art) {
        return (known(player) & (1 << art)) != 0;
    }

    /** Called by a training post. */
    public static void learn(ServerPlayer player, int art) {
        ServerLevel level = (ServerLevel) player.level();
        Component name = Component.translatable("zombiecraftj.art." + art);
        if (knows(player, art)) {
            player.displayClientMessage(Component.translatable("zombiecraftj.art.already", name), false);
            player.displayClientMessage(Component.translatable("zombiecraftj.art.how." + art), false);
            return;
        }
        if (!player.isCreative() && player.experienceLevel < LEVEL_COST) {
            player.displayClientMessage(Component.translatable("zombiecraftj.art.need", LEVEL_COST), true);
            return;
        }
        if (!player.isCreative()) player.giveExperienceLevels(-LEVEL_COST);
        SwordArts data = data(level);
        data.learned.merge(player.getUUID().toString(), 1 << art, (a, b) -> a | b);
        data.setDirty();
        player.displayClientMessage(Component.translatable("zombiecraftj.art.learned", name), false);
        player.displayClientMessage(Component.translatable("zombiecraftj.art.how." + art), false);
        level.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.5, player.getZ(), 200, 0.6, 1, 0.6, 1);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 0.2, player.getZ(), 60, 0.8, 0.1, 0.8, 0.05);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1f, 0.7f);
        animate(player, art);
    }

    private static void animate(ServerPlayer player, int art) {
        SkillPayload payload = new SkillPayload(player.getId(), art);
        ServerPlayNetworking.send(player, payload);
        for (ServerPlayer other : PlayerLookup.tracking(player)) {
            if (other != player) ServerPlayNetworking.send(other, payload);
        }
    }

    public static void init() {
        UseItemCallback.EVENT.register((player, level, hand) -> {
            if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer server)) return InteractionResult.PASS;
            ItemStack sword = player.getMainHandItem();
            if (!sword.is(SWORDS) || player.isPassenger()) return InteractionResult.PASS;
            // what you are doing decides which technique comes out
            int art = player.isShiftKeyDown() ? WHIRL : player.isSprinting() ? DASH : !player.onGround() ? SKY : WAVE;
            if (!knows(server, art)) return InteractionResult.PASS;
            long now = server.level().getGameTime();
            if (ready.getOrDefault(player.getUUID(), 0L) > now) return InteractionResult.PASS;
            ready.put(player.getUUID(), now + COOLDOWN[art]);
            perform(server, art);
            return InteractionResult.SUCCESS;
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) tick(player);
        });
        // the guard turns some blows back on whoever struck
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayer player) || !(source.getEntity() instanceof LivingEntity attacker)
                    || attacker == player || !player.getMainHandItem().is(SWORDS) || !knows(player, GUARD)
                    || player.getRandom().nextFloat() >= 0.3f) {
                return true;
            }
            ServerLevel level = (ServerLevel) player.level();
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.5f, 1.8f);
            level.sendParticles(ParticleTypes.CRIT, player.getX(), player.getY() + 1.2, player.getZ(), 25, 0.4, 0.4, 0.4, 0.4);
            animate(player, GUARD);
            if (source.getDirectEntity() == attacker) attacker.hurtServer(level, level.damageSources().playerAttack(player), 8f);
            return false;
        });
    }

    private static float power(ServerPlayer player) {
        return (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    private static void strike(ServerPlayer player, LivingEntity target, float damage, Vec3 from, double push) {
        ServerLevel level = (ServerLevel) player.level();
        target.invulnerableTime = 0;
        target.hurtServer(level, level.damageSources().playerAttack(player), damage);
        target.knockback(push, from.x - target.getX(), from.z - target.getZ());
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY() + 1, target.getZ(), 1, 0, 0, 0, 0);
    }

    private static Iterable<LivingEntity> foes(ServerPlayer player, double radius) {
        return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius, 2, radius),
                e -> e instanceof Enemy && e.isAlive());
    }

    private static void perform(ServerPlayer player, int art) {
        ServerLevel level = (ServerLevel) player.level();
        Vec3 at = player.position();
        level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.5f, art == SKY ? 0.6f : 0.9f);
        animate(player, art);
        if (art == WHIRL) {
            for (LivingEntity foe : foes(player, 4)) strike(player, foe, power(player) * 1.5f, at, 1.1);
            for (int i = 0; i < 36; i++) {
                double a = i * Math.PI / 18;
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, at.x + Math.cos(a) * 2.5, at.y + 1, at.z + Math.sin(a) * 2.5, 1, 0, 0, 0, 0);
            }
        } else if (art == DASH) {
            Vec3 look = player.getViewVector(1f);
            player.setDeltaMovement(look.x * 1.9, 0.18, look.z * 1.9);
            player.hurtMarked = true;
            dashing.put(player.getUUID(), 10);
            dashHits.put(player.getUUID(), new HashSet<>());
        } else if (art == SKY) {
            player.setDeltaMovement(player.getDeltaMovement().x, -1.7, player.getDeltaMovement().z);
            player.hurtMarked = true;
            leaping.put(player.getUUID(), 40);
        } else if (art == WAVE) {
            Vec3 look = player.getViewVector(1f);
            Vec3 eye = player.getEyePosition().add(0, -0.4, 0);
            Set<Integer> done = new HashSet<>();
            for (double d = 1.5; d <= 16; d += 0.8) {
                Vec3 p = eye.add(look.scale(d));
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.x, p.y, p.z, 6, 0.5, 0.1, 0.5, 0.01);
                for (LivingEntity foe : level.getEntitiesOfClass(LivingEntity.class,
                        new net.minecraft.world.phys.AABB(p, p).inflate(1.2), e -> e instanceof Enemy && e.isAlive())) {
                    if (done.add(foe.getId())) strike(player, foe, power(player) * 1.2f, at, 0.7);
                }
            }
        }
    }

    private static void tick(ServerPlayer player) {
        UUID id = player.getUUID();
        // every technique learned makes sword cuts a tenth stronger
        AttributeInstance attack = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null && player.tickCount % 5 == 0) {
            int count = player.getMainHandItem().is(SWORDS) ? Integer.bitCount(known(player)) : 0;
            if (count == 0) attack.removeModifier(ZombieCraft.id("sword_arts"));
            else attack.addOrUpdateTransientModifier(new AttributeModifier(ZombieCraft.id("sword_arts"), 0.1 * count,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        Integer dash = dashing.get(id);
        if (dash != null) {
            player.resetFallDistance();
            for (LivingEntity foe : foes(player, 1.8)) {
                if (dashHits.get(id).add(foe.getId())) strike(player, foe, power(player) * 1.7f, player.position(), 0.6);
            }
            if (dash <= 1) {
                dashing.remove(id);
                dashHits.remove(id);
            } else {
                dashing.put(id, dash - 1);
            }
        }
        Integer leap = leaping.get(id);
        if (leap != null) {
            player.resetFallDistance();
            if (player.onGround()) {
                leaping.remove(id);
                slam(player);
            } else if (leap <= 1) {
                leaping.remove(id);
            } else {
                leaping.put(id, leap - 1);
            }
        }
    }

    private static void slam(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        Vec3 at = player.position();
        for (LivingEntity foe : foes(player, 5.5)) {
            strike(player, foe, power(player) * 2.2f, at, 1.4);
            foe.setDeltaMovement(foe.getDeltaMovement().add(0, 0.6, 0));
        }
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.3, at.z, 8, 2, 0.1, 2, 0);
        level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.3, at.z, 60, 2.5, 0.1, 2.5, 0);
        level.playSound(null, at.x, at.y, at.z, ModSounds.get("bigboom"), SoundSource.PLAYERS, 1.5f, 1.5f);
    }
}
