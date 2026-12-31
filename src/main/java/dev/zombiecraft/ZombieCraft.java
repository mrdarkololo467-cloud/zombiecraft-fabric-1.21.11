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
        Abilities.init();
        Director.init();
        VeinMiner.init();
        UpgradeMenu.init();
        Rewards.init();
        PayloadTypeRegistry.playC2S().register(FirePayload.TYPE, FirePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(ReloadPayload.TYPE, ReloadPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(FirePayload.TYPE, (payload, context) -> GunItem.trigger(context.player()));
    }
}
