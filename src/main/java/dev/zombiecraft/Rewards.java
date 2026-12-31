package dev.zombiecraft;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;

/** More experience and upgrade parts from kills, plus the on-hit upgrades. */
public final class Rewards {
    public static void init() {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!(entity instanceof Zombie z) || !(z.level() instanceof ServerLevel level)
                    || !(source.getEntity() instanceof ServerPlayer)) return;
            // vanilla already drops 5; top it up to 3x on day one and 8x on day 100
            int times = 3 + Director.tier(level) / 4;
            int extra = 5 * (times - 1);
            Kind kind = z instanceof ModZombie m ? m.kind() : null;
            if (kind != null) extra = kind.boss ? 500 : extra * (kind.health >= 44 ? 2 : 1) + 5 * times / 2;
            ExperienceOrb.award(level, z.position(), extra);
            if (kind == null) return;
            boolean strong = kind.boss || kind.health >= 34;
            if (strong && z.getRandom().nextFloat() < (kind.boss ? 1f : 0.2f)) {
                z.spawnAtLocation(level, new ItemStack(ModItems.get("steel_plate"), kind.boss ? 8 : 1));
            }
            if (strong && z.getRandom().nextFloat() < (kind.boss ? 1f : 0.06f)) {
                z.spawnAtLocation(level, new ItemStack(ModItems.get("circuit"), kind.boss ? 3 : 1));
            }
        });

        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            if (blocked || !(source.getDirectEntity() instanceof ServerPlayer player) || entity == player) return;
            ItemStack weapon = player.getMainHandItem();
            int fire = Upgrade.FIRE.level(weapon);
            if (fire > 0) entity.igniteForSeconds(2 * fire);
            int steal = Upgrade.LIFESTEAL.level(weapon);
            if (steal > 0) player.heal(taken * 0.05f * steal);
        });
    }

    private Rewards() {
    }
}
