package dev.zombiecraft;

import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;

public final class ModEntities {
    public static final Map<Kind, EntityType<ModZombie>> TYPES = new EnumMap<>(Kind.class);
    public static EntityType<Grenade> GRENADE;
    public static EntityType<TurretEntity> TURRET;
    public static EntityType<TankEntity> TANK;
    public static EntityType<TankEntity> AMPHIBIOUS_TANK;

    public static Kind kindOf(EntityType<?> type) {
        return Kind.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath().toUpperCase(java.util.Locale.ROOT));
    }

    private static <T extends net.minecraft.world.entity.Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, ZombieCraft.id(name));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
    }

    public static void init() {
        for (Kind k : Kind.values()) {
            EntityType<ModZombie> type = register(k.id(), EntityType.Builder.<ModZombie>of(ModZombie::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f).clientTrackingRange(k.boss ? 12 : 8));
            TYPES.put(k, type);
            FabricDefaultAttributeRegistry.register(type, ModZombie.attributes(k));
        }
        SpawnPlacements.register(TYPES.get(Kind.RUNNER), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules);
        TURRET = register("turret", EntityType.Builder.<TurretEntity>of(TurretEntity::new, MobCategory.MISC)
                .sized(1.0f, 2.0f).eyeHeight(1.6f).clientTrackingRange(10));
        FabricDefaultAttributeRegistry.register(TURRET, TurretEntity.attributes());
        TANK = register("tank", EntityType.Builder.<TankEntity>of(TankEntity::new, MobCategory.MISC)
                .sized(3.0f, 1.7f).eyeHeight(1.6f).clientTrackingRange(10).fireImmune());
        FabricDefaultAttributeRegistry.register(TANK, TankEntity.attributes(false));
        AMPHIBIOUS_TANK = register("amphibious_tank", EntityType.Builder.<TankEntity>of(TankEntity::new, MobCategory.MISC)
                .sized(3.0f, 1.7f).eyeHeight(1.6f).clientTrackingRange(10).fireImmune());
        FabricDefaultAttributeRegistry.register(AMPHIBIOUS_TANK, TankEntity.attributes(true));
        GRENADE = register("grenade", EntityType.Builder.<Grenade>of(Grenade::new, MobCategory.MISC)
                .sized(0.35f, 0.35f).clientTrackingRange(8).updateInterval(2));
        BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), MobCategory.MONSTER, TYPES.get(Kind.RUNNER), 40, 1, 3);
    }
}
