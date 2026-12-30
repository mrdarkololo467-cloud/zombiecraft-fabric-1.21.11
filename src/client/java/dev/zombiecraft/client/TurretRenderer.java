package dev.zombiecraft.client;

import dev.zombiecraft.TurretEntity;
import dev.zombiecraft.ZombieCraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class TurretRenderer extends MobRenderer<TurretEntity, LivingEntityRenderState, TurretModel> {
    private static final Identifier TEXTURE = ZombieCraft.id("textures/entity/turret.png");

    public TurretRenderer(EntityRendererProvider.Context context) {
        super(context, new TurretModel(context.bakeLayer(TurretModel.LAYER)), 0.7f);
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }
}
