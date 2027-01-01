package dev.zombiecraft;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** A sword master's post. Each of the five kinds teaches its own technique. */
public class TrainingPostBlock extends Block {
    public static final IntegerProperty STYLE = IntegerProperty.create("style", 0, 4);

    public TrainingPostBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STYLE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STYLE);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server) {
            int art = state.getValue(STYLE);
            if (server.getMainHandItem().is(SwordArts.SWORDS)) {
                SwordArts.learn(server, art);
            } else {
                server.displayClientMessage(Component.translatable("zombiecraftj.art.post",
                        Component.translatable("zombiecraftj.art." + art), SwordArts.LEVEL_COST), false);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
