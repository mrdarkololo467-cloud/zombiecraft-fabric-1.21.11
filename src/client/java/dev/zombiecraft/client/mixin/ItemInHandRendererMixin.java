package dev.zombiecraft.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.zombiecraft.GunItem;
import dev.zombiecraft.SwordArts;
import dev.zombiecraft.client.GunAnim;
import dev.zombiecraft.client.SwordAnim;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Replaces the vanilla first person drawing of our guns with the animated one. */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    @Shadow
    public abstract void renderItem(LivingEntity entity, ItemStack stack, ItemDisplayContext context, PoseStack pose,
                                    SubmitNodeCollector collector, int light);

    @Unique
    private boolean zombiecraftj$pushed;

    @Inject(method = "renderArmWithItem", at = @At("RETURN"))
    private void zombiecraftj$swordDone(CallbackInfo ci, @Local(argsOnly = true) PoseStack pose) {
        if (!zombiecraftj$pushed) return;
        zombiecraftj$pushed = false;
        pose.popPose();
    }

    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void zombiecraftj$gun(CallbackInfo ci,
                                  @Local(argsOnly = true) AbstractClientPlayer player,
                                  @Local(argsOnly = true) InteractionHand hand,
                                  @Local(argsOnly = true) ItemStack stack,
                                  @Local(argsOnly = true) PoseStack pose,
                                  @Local(argsOnly = true) SubmitNodeCollector collector,
                                  @Local(argsOnly = true) int light,
                                  @Local(argsOnly = true, ordinal = 0) float partial,
                                  @Local(argsOnly = true, ordinal = 3) float equip) {
        if (hand != InteractionHand.MAIN_HAND || !(player instanceof LocalPlayer local)) return;
        if (!(stack.getItem() instanceof GunItem)) {
            // a sword technique moves the blade across the screen
            if (stack.is(SwordArts.SWORDS) && SwordAnim.active(local.getId())) {
                pose.pushPose();
                zombiecraftj$pushed = true;
                SwordAnim.firstPerson(local.getId(), pose);
            }
            return;
        }
        GunAnim.render(stack, local, partial, equip, pose, light, (model, modelLight) ->
                renderItem(local, model, ItemDisplayContext.NONE, pose, collector, modelLight), collector);
        ci.cancel();
    }
}
