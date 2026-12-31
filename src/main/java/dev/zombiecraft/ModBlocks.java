package dev.zombiecraft;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class ModBlocks {
    public static Block UPGRADE_STATION;

    public static void init() {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, ZombieCraft.id("upgrade_station"));
        UPGRADE_STATION = Registry.register(BuiltInRegistries.BLOCK, key, new UpgradeStationBlock(BlockBehaviour.Properties.of()
                .setId(key).strength(3.5f, 1200f).sound(SoundType.METAL).lightLevel(s -> 9).noOcclusion()));
    }

    private ModBlocks() {
    }
}
