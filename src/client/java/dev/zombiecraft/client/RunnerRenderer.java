package dev.zombiecraft.client;

import dev.zombiecraft.ZombieCraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.resources.Identifier;

public class RunnerRenderer extends ZombieRenderer {
    private static final Identifier TEXTURE = ZombieCraft.id("textures/entity/runner.png");

    public RunnerRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public Identifier getTextureLocation(ZombieRenderState state) {
        return TEXTURE;
    }
}
