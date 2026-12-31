package dev.zombiecraft;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;

/** More experience and upgrade parts from kills, plus the on-hit upgrades. */
public final class Rewards {
    public static void init() {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!(entity instanceof Zombie z) || !(z.level() instanceof ServerLevel level)) return;
            if (z instanceof ModZombie m && m.kind().boss) trophy(level, m);
            if (!(source.getEntity() instanceof ServerPlayer)) return;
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

    /** A named, already upgraded weapon that only this boss carries. */
    private static void trophy(ServerLevel level, ModZombie boss) {
        switch (boss.kind()) {
            case SLAUGHTERER -> give(level, boss, "butcher_cleaver", "ساطور الجزار", Upgrade.SHARPNESS, 4, Upgrade.LIFESTEAL, 2);
            case MOTHER -> give(level, boss, "scythe", "منجل أم السرب", Upgrade.LIFESTEAL, 4, Upgrade.SHARPNESS, 3);
            case DOCTOR -> give(level, boss, "silenced_pistol", "مسدس الدكتور", Upgrade.POWER, 4, Upgrade.MAGAZINE, 3);
            case HAMMER -> give(level, boss, "war_hammer", "مطرقة العملاق", Upgrade.SHARPNESS, 5, Upgrade.LIFESTEAL, 1);
            case GENERAL -> give(level, boss, "minigun", "ميني گن الوحش", Upgrade.POWER, 3, Upgrade.MAGAZINE, 3);
            case ARACHNE -> give(level, boss, "dagger", "ناب العنكبوت", Upgrade.LIFESTEAL, 5, Upgrade.SHARPNESS, 4);
            case ICELORD -> give(level, boss, "sniper", "قناص الجليد", Upgrade.PIERCE, 4, Upgrade.RELOAD, 3);
            case INFERNO -> give(level, boss, "shotgun", "شوزن الجحيم", Upgrade.FIRE, 5, Upgrade.POWER, 3);
            case KING -> give(level, boss, "king_sword", "سيف العرش", Upgrade.SHARPNESS, 5, Upgrade.FIRE, 3);
            case DRAGON -> give(level, boss, "ak", "سلاح قاتل التنين", Upgrade.POWER, 5, Upgrade.PIERCE, 5);
            default -> {
            }
        }
    }

    private static void give(ServerLevel level, ModZombie boss, String item, String name, Upgrade first, int a, Upgrade second, int b) {
        ItemStack stack = new ItemStack(ModItems.get(item));
        for (int i = 0; i < a; i++) first.apply(level, stack);
        for (int i = 0; i < b; i++) second.apply(level, stack);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("§6§l" + name));
        boss.spawnAtLocation(level, stack);
    }

    private Rewards() {
    }
}
