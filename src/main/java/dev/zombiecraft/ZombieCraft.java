package dev.zombiecraft;

import net.fabricmc.api.ModInitializer;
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
        ModItems.init();
        Director.init();
    }
}
