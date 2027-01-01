package dev.zombiecraft.client;

import dev.zombiecraft.TankEntity;
import dev.zombiecraft.ZombieCraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

public class TankRenderer extends MobRenderer<TankEntity, TankRenderState, TankModel> {
    private static final Identifier TANK = ZombieCraft.id("textures/entity/tank.png");
    private static final Identifier AMPHIBIOUS = ZombieCraft.id("textures/entity/amphibious_tank.png");

    public TankRenderer(EntityRendererProvider.Context context) {
        super(context, new TankModel(context.bakeLayer(TankModel.LAYER)), 2.0f);
    }

    @Override
    public TankRenderState createRenderState() {
        return new TankRenderState();
    }

    @Override
    public void extractRenderState(TankEntity tank, TankRenderState state, float partial) {
        super.extractRenderState(tank, state, partial);
        state.amphibious = tank.amphibious();
        Entity driver = tank.rider(0);
        state.turretYaw = driver == null ? 0f : Mth.wrapDegrees(driver.getViewYRot(partial) - state.bodyRot);
        state.cannonPitch = driver == null ? 0f : driver.getViewXRot(partial);
        Entity gunner = tank.rider(1);
        // the machine gun sits on the turret, so its turn is measured from the turret
        state.gunYaw = gunner == null ? 0f : Mth.wrapDegrees(gunner.getViewYRot(partial) - state.bodyRot - state.turretYaw);
        state.gunPitch = gunner == null ? 0f : gunner.getViewXRot(partial);
    }

    @Override
    public Identifier getTextureLocation(TankRenderState state) {
        return state.amphibious ? AMPHIBIOUS : TANK;
    }

    // the cannon reaches far past the hitbox
    @Override
    protected AABB getBoundingBoxForCulling(TankEntity tank) {
        return super.getBoundingBoxForCulling(tank).inflate(2.5);
    }
}
