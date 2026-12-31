package dev.zombiecraft.client.mixin;

import dev.zombiecraft.client.ZombieAnim;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.monster.zombie.AbstractZombieModel;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gives every zombie, vanilla ones too, the new movements. */
@Mixin(AbstractZombieModel.class)
public abstract class ZombieModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/ZombieRenderState;)V", at = @At("TAIL"))
    private void zombiecraftj$animate(ZombieRenderState state, CallbackInfo ci) {
        ZombieAnim.apply((HumanoidModel<?>) (Object) this, state);
    }
}
