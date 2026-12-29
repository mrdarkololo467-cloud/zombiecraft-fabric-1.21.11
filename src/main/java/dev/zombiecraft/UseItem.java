package dev.zombiecraft;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Medkit and antidote. */
public class UseItem extends Item {
    private final boolean medkit;

    public UseItem(boolean medkit, Properties properties) {
        super(properties);
        this.medkit = medkit;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel) {
            if (medkit) player.heal(14f);
            player.removeEffect(ModEffects.INFECTION);
            player.getCooldowns().addCooldown(stack, 40);
            if (!player.isCreative()) stack.shrink(1);
        }
        return InteractionResult.SUCCESS;
    }
}
