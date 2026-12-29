package dev.zombiecraft;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;

/** Hold to wind up (trident pose), release to throw. */
public class ThrowItem extends Item {
    public ThrowItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.TRIDENT;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return 72000;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        level.playSound(player, player.getX(), player.getY(), player.getZ(), ModSounds.get("pin"), SoundSource.PLAYERS, 1.5f, 1f);
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity user, int timeLeft) {
        if (!(user instanceof Player player) || getUseDuration(stack, user) - timeLeft < 6) return false;
        if (level instanceof ServerLevel server) {
            Grenade grenade = new Grenade(player, server, stack.copyWithCount(1));
            grenade.shootFromRotation(player, player.getXRot(), player.getYRot(), -5f, 1.2f, 0.5f);
            server.addFreshEntity(grenade);
            if (!player.isCreative()) stack.shrink(1);
        }
        return true;
    }
}
