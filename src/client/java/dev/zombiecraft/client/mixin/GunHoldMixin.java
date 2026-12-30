package dev.zombiecraft.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.zombiecraft.GunItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Players hold guns with both arms raised, so other players see them aimed forward. */
@Mixin(AvatarRenderer.class)
public abstract class GunHoldMixin {
    @Inject(method = "getArmPose(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/client/model/HumanoidModel$ArmPose;",
            at = @At("HEAD"), cancellable = true)
    private static void zombiecraftj$hold(CallbackInfoReturnable<HumanoidModel.ArmPose> cir, @Local(argsOnly = true) ItemStack stack) {
        if (stack.getItem() instanceof GunItem) cir.setReturnValue(HumanoidModel.ArmPose.CROSSBOW_HOLD);
    }
}
