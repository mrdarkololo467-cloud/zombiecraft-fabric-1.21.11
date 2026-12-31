package dev.zombiecraft.client;

import dev.zombiecraft.Kind;
import dev.zombiecraft.ModZombie;
import dev.zombiecraft.ZombieCraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.zombie.ZombieModel;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

public class HorrorRenderer extends HumanoidMobRenderer<ModZombie, ZombieRenderState, ZombieModel<ZombieRenderState>> {
    private final Identifier texture;

    public HorrorRenderer(EntityRendererProvider.Context context, Kind kind) {
        super(context, kind.boss ? new BossModel(context.bakeLayer(HorrorModel.layer(kind)), kind)
                : new HorrorModel(context.bakeLayer(HorrorModel.layer(kind)), kind), kind == Kind.DRAGON ? 1.2f : 0.5f);
        this.texture = ZombieCraft.id("textures/entity/" + kind.id() + ".png");
        addLayer(new HumanoidArmorLayer<>(this,
                ArmorModelSet.bake(ModelLayers.ZOMBIE_ARMOR, context.getModelSet(), ZombieModel<ZombieRenderState>::new),
                context.getEquipmentRenderer()));
        RenderType eyes = RenderTypes.eyes(ZombieCraft.id("textures/entity/" + kind.id() + "_eyes.png"));
        addLayer(new EyesLayer<ZombieRenderState, ZombieModel<ZombieRenderState>>(this) {
            @Override
            public RenderType renderType() {
                return eyes;
            }
        });
    }

    // wings and weapons reach far past the hitbox: do not hide them too early
    @Override
    protected AABB getBoundingBoxForCulling(ModZombie zombie) {
        AABB box = super.getBoundingBoxForCulling(zombie);
        return zombie.kind().boss ? box.inflate(zombie.kind().scale * 1.5) : box;
    }

    @Override
    public ZombieRenderState createRenderState() {
        return new ZombieRenderState();
    }

    @Override
    public Identifier getTextureLocation(ZombieRenderState state) {
        return texture;
    }
}
