package dev.zombiecraft;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;

public class ZombieCraft implements ModInitializer {
    public static final String MOD_ID = "zombiecraftj";

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModEffects.init();
        ModEntities.init();
        ModBlocks.init();
        ModItems.init();
        TurretMenu.init();
        TankMenu.init();
        PayloadTypeRegistry.playS2C().register(SkillPayload.TYPE, SkillPayload.CODEC);
        SwordArts.init();
        Abilities.init();
        Director.init();
        VeinMiner.init();
        UpgradeMenu.init();
        Rewards.init();
        PayloadTypeRegistry.playC2S().register(FirePayload.TYPE, FirePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(ReloadPayload.TYPE, ReloadPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(TankPayload.TYPE, TankPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(TankPayload.TYPE, (payload, context) -> {
            var player = context.player();
            if (!(player.getVehicle() instanceof TankEntity tank) || !(player.level() instanceof net.minecraft.server.level.ServerLevel level)) return;
            if (payload.change()) tank.switchSeat(player);
            else tank.fire(level, player);
        });
        // riders are inside armour: what zombies do to them hits the tank instead
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity.getVehicle() instanceof TankEntity tank && source.getEntity() instanceof net.minecraft.world.entity.monster.zombie.Zombie
                    && entity.level() instanceof net.minecraft.server.level.ServerLevel level) {
                tank.hurtServer(level, source, amount);
                return false;
            }
            return true;
        });
        ServerPlayNetworking.registerGlobalReceiver(FirePayload.TYPE, (payload, context) -> GunItem.trigger(context.player()));
    }
}
