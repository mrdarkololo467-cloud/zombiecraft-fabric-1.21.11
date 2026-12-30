package dev.zombiecraft.client.mixin;

import dev.zombiecraft.GunItem;
import dev.zombiecraft.client.GunAnim;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Zoom while aiming; the game already eases the value between ticks. */
@Mixin(AbstractClientPlayer.class)
public abstract class AimZoomMixin {
    @Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
    private void zombiecraftj$zoom(CallbackInfoReturnable<Float> cir) {
        if ((Object) this == Minecraft.getInstance().player && GunAnim.aiming()
                && ((AbstractClientPlayer) (Object) this).getUseItem().getItem() instanceof GunItem gun) {
            cir.setReturnValue(cir.getReturnValue() * gun.zoom());
        }
    }
}
