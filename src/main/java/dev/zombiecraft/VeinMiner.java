package dev.zombiecraft;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Sneak while digging an ore with a pickaxe (left button) to break the whole vein. */
public final class VeinMiner {
    private static final int LIMIT = 64;

    private static boolean mining;

    public static void init() {
        // runs after the first block has been dug with the left button, so the rest of the vein follows it
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
            ItemStack tool = player.getMainHandItem();
            if (mining || !(player instanceof ServerPlayer server) || !player.isShiftKeyDown()
                    || !tool.is(ItemTags.PICKAXES) || !state.is(ConventionalBlockTags.ORES)
                    || !tool.isCorrectToolForDrops(state)) {
                return;
            }
            mining = true;
            try {
                mine(server, pos, state.getBlock());
            } finally {
                mining = false;
            }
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
        // the first block is already gone, so begin with its neighbours
        seen.add(start);
        for (BlockPos next : BlockPos.betweenClosed(start.offset(-1, -1, -1), start.offset(1, 1, 1))) {
            BlockPos copy = next.immutable();
            if (seen.add(copy)) open.add(copy);
        }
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
