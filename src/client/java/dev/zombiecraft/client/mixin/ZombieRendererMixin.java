package dev.zombiecraft.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.zombiecraft.client.ZombieAnim;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.zombie.Zombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Rising from the ground, and falling flat on the face when killed. */
@Mixin(LivingEntityRenderer.class)
public abstract class ZombieRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
    private void zombiecraftj$read(LivingEntity entity, LivingEntityRenderState state, float partial, CallbackInfo ci) {
        if (entity instanceof Zombie zombie && state instanceof ZombieRenderState) {
            state.setData(ZombieAnim.KEY, ZombieAnim.read(zombie, entity.tickCount + partial));
        }
    }

    @Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V",
            at = @At("HEAD"), cancellable = true)
    private void zombiecraftj$move(LivingEntityRenderState state, PoseStack pose, float bodyRot, float scale, CallbackInfo ci) {
        if (!(state instanceof ZombieRenderState)) return;
        ZombieAnim.Data data = state.getData(ZombieAnim.KEY);
        if (data == null) return;
        if (state.deathTime > 0) {
            float t = Math.min(1f, Mth.sqrt(Math.max(0f, (state.deathTime - 1f) / 20f * 1.6f)));
            pose.mulPose(Axis.YP.rotationDegrees(180f - bodyRot));
            pose.mulPose(Axis.XP.rotationDegrees(-88f * t));
            ci.cancel();
        } else if (data.pose() == Pose.EMERGING) {
            pose.translate(0f, -1.7f * (1f - data.progress()) * scale, 0f);
        }
    }
}
