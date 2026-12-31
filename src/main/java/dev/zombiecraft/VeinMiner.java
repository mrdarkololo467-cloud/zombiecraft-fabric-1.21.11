package dev.zombiecraft;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Sneak and use a pickaxe on an ore to break the whole vein at once. */
public final class VeinMiner {
    private static final int LIMIT = 64;

    public static void init() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            ItemStack tool = player.getMainHandItem();
            BlockState state = level.getBlockState(hit.getBlockPos());
            if (hand != InteractionHand.MAIN_HAND || player.isSpectator() || !player.isShiftKeyDown()
                    || !tool.is(ItemTags.PICKAXES) || !state.is(ConventionalBlockTags.ORES)
                    || !tool.isCorrectToolForDrops(state)) {
                return InteractionResult.PASS;
            }
            if (player instanceof ServerPlayer server) mine(server, hit.getBlockPos(), state.getBlock());
            return InteractionResult.SUCCESS;
        });
    }

    // stone and deepslate versions of one ore belong to the same vein
    private static String family(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).getPath().replace("deepslate_", "");
    }

    private static void mine(ServerPlayer player, BlockPos start, Block ore) {
        String family = family(ore);
        ItemStack tool = player.getMainHandItem();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        open.add(start);
        seen.add(start);
        int broken = 0;
        while (!open.isEmpty() && broken < LIMIT) {
            BlockPos pos = open.poll();
            // stop when the pickaxe breaks
            if (player.getMainHandItem() != tool || tool.isEmpty()) return;
            if (!family(player.level().getBlockState(pos).getBlock()).equals(family)) continue;
            if (!player.gameMode.destroyBlock(pos)) continue;
            broken++;
            for (BlockPos next : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
                BlockPos copy = next.immutable();
                if (seen.add(copy)) open.add(copy);
            }
        }
    }

    private VeinMiner() {
    }
}
