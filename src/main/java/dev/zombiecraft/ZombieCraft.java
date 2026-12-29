package dev.zombiecraft;

import java.util.function.Function;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.levelgen.Heightmap;

public class ZombieCraft implements ModInitializer {
    public static final String MOD_ID = "zombiecraftj";

    public static final ResourceKey<EntityType<?>> RUNNER_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("runner"));
    public static EntityType<RunnerZombie> RUNNER;
    public static Item PISTOL;
    public static Item PISTOL_AMMO;
    public static Item RUNNER_EGG;

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    private static Item item(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
    }

    @Override
    public void onInitialize() {
        RUNNER = Registry.register(BuiltInRegistries.ENTITY_TYPE, RUNNER_KEY,
                FabricEntityType.Builder.createMob(RunnerZombie::new, MobCategory.MONSTER, mob -> mob
                                .spawnRestriction(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules)
                                .defaultAttributes(RunnerZombie::createRunnerAttributes))
                        .sized(0.6f, 1.95f)
                        .clientTrackingRange(8)
                        .build(RUNNER_KEY));

        PISTOL_AMMO = item("pistol_ammo", Item::new, new Item.Properties());
        PISTOL = item("pistol", PistolItem::new, new Item.Properties().stacksTo(1));
        RUNNER_EGG = item("runner_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(RUNNER));

        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(entries -> {
            entries.accept(PISTOL);
            entries.accept(PISTOL_AMMO);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register(entries -> entries.accept(RUNNER_EGG));

        BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), MobCategory.MONSTER, RUNNER, 60, 1, 3);
    }
}
