package dev.zombiecraft.client;

import dev.zombiecraft.ZombieCraft;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.entity.EntityRenderers;

public class ZombieCraftClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRenderers.register(ZombieCraft.RUNNER, RunnerRenderer::new);
    }
}
