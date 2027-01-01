package dev.zombiecraft;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.ToolMaterial;

public final class ModItems {
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();

    public static Item get(String name) {
        return ITEMS.get(name);
    }

    private static void add(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ZombieCraft.id(name));
        ITEMS.put(name, Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key))));
    }

    private static Item.Properties props() {
        return new Item.Properties();
    }

    private static void sword(String name, ToolMaterial material, float damage, float speed) {
        add(name, Item::new, props().sword(material, damage, speed));
    }

    private static void axe(String name, ToolMaterial material, float damage, float speed) {
        add(name, p -> new AxeItem(material, damage, speed, p), props());
    }

    private static void gun(String name, int mag, float damage, int delay, int pellets, float spread, int range, float recoil, String sound, int noise) {
        String ammo = name.equals("m4") ? "ammo_ak" : "ammo_" + name;
        GunItem.Spec spec = new GunItem.Spec(damage, delay, pellets, spread, range, recoil, sound, ammo, noise);
        add(name, p -> new GunItem(spec, p), props().durability(mag + 1));
        if (!name.equals("m4")) add("ammo_" + name, Item::new, props().stacksTo(name.equals("rpg") ? 16 : 64));
    }

    private static void food(String name, int nutrition, float saturation) {
        add(name, Item::new, props().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build()));
    }

    private static MobEffectInstance effect(Holder<MobEffect> effect, int seconds, int level) {
        return new MobEffectInstance(effect, seconds * 20, level);
    }

    // a food or drink that also gives effects, and can be taken while full
    private static void consumable(String name, int nutrition, float saturation, Consumable.Builder how, MobEffectInstance... effects) {
        FoodProperties food = new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).alwaysEdible().build();
        how.onConsume(new ApplyStatusEffectsConsumeEffect(List.of(effects)));
        add(name, Item::new, props().food(food, how.build()));
    }

    private static void meal(String name, int nutrition, float saturation, MobEffectInstance... effects) {
        consumable(name, nutrition, saturation, Consumables.defaultFood(), effects);
    }

    private static void drink(String name, int nutrition, float saturation, MobEffectInstance... effects) {
        consumable(name, nutrition, saturation, Consumables.defaultDrink(), effects);
    }

    public static void init() {
        //  name       mag dmg delay pellets spread range recoil sound noise
        gun("pistol", 12, 8, 6, 1, 0.005f, 60, 2.0f, "pistol", 32);
        gun("revolver", 6, 16, 12, 1, 0.004f, 70, 4.0f, "revolver", 40);
        gun("smg", 30, 6, 2, 1, 0.03f, 50, 0.8f, "smg", 32);
        gun("shotgun", 8, 5, 18, 8, 0.08f, 24, 6.0f, "shotgun", 48);
        gun("ak", 30, 11, 3, 1, 0.015f, 100, 1.4f, "ak", 48);
        gun("sniper", 5, 55, 30, 1, 0f, 160, 8.0f, "sniper", 64);
        gun("minigun", 120, 9, 1, 1, 0.045f, 80, 0.35f, "heavy", 64);
        gun("rpg", 1, 0, 40, 0, 0f, 0, 7.0f, "rpg", 64);
        add("silenced_pistol", p -> new GunItem(new GunItem.Spec(8, 6, 1, 0.005f, 50, 1.5f, "silenced", "ammo_pistol", 4), p), props().durability(13));

        gun("m4", 30, 10, 2, 1, 0.012f, 110, 1.1f, "m4", 48);
        add("auto_turret", TurretItem::new, props().stacksTo(4));
        add("ammo_turret", Item::new, props());
        add("tank", p -> new TankItem(false, p), props().stacksTo(1).fireResistant());
        add("amphibious_tank", p -> new TankItem(true, p), props().stacksTo(1).fireResistant());
        add("ammo_shell", Item::new, props().stacksTo(16));
        for (String part : new String[]{"tank_armor", "tank_engine", "tank_cannon", "tank_tracks"}) {
            add(part, Item::new, props().stacksTo(16));
        }
        add("upgrade_station", p -> new net.minecraft.world.item.BlockItem(ModBlocks.UPGRADE_STATION, p), props().useBlockDescriptionPrefix());
        add("backpack", BackpackItem::new, props().stacksTo(1));

        add("grenade", ThrowItem::new, props().stacksTo(8));
        for (String extra : new String[]{"heavy_grenade", "frag_grenade", "cluster_grenade", "cryo_grenade", "toxic_grenade"}) {
            add(extra, ThrowItem::new, props().stacksTo(8));
        }
        add("bomblet", Item::new, props());
        add("molotov", ThrowItem::new, props().stacksTo(8));
        add("rocket", Item::new, props());

        sword("spiked_bat", ToolMaterial.STONE, 4, -2.4f);
        sword("cleaver", ToolMaterial.IRON, 4, -2.0f);
        sword("katana", ToolMaterial.IRON, 5, -1.8f);
        sword("machete", ToolMaterial.IRON, 4, -1.9f);
        sword("dagger", ToolMaterial.IRON, 2, -0.8f);
        sword("crowbar", ToolMaterial.IRON, 3, -1.8f);
        sword("slayer_blade", ToolMaterial.DIAMOND, 6, -2.2f);
        sword("demon_blade", ToolMaterial.NETHERITE, 8, -2.2f);
        sword("butcher_cleaver", ToolMaterial.NETHERITE, 10, -2.6f);
        sword("king_sword", ToolMaterial.NETHERITE, 13, -2.3f);
        sword("war_hammer", ToolMaterial.IRON, 9, -3.2f);
        axe("fire_axe", ToolMaterial.IRON, 7, -2.9f);
        axe("battle_axe", ToolMaterial.DIAMOND, 8, -3.0f);
        axe("lumber_axe", ToolMaterial.IRON, 6, -3.0f);
        add("scythe", p -> new HoeItem(ToolMaterial.IRON, 5, -2.8f, p), props());
        add("trench_shovel", p -> new ShovelItem(ToolMaterial.IRON, 4, -2.2f, p), props());
        add("excavator", Item::new, props().pickaxe(ToolMaterial.DIAMOND, 4, -2.8f));
        add("survival_multitool", Item::new, props().pickaxe(ToolMaterial.IRON, 3, -2.4f));
        add("flashlight", Item::new, props().stacksTo(1));

        add("medkit", p -> new UseItem(true, p), props().stacksTo(8));
        add("antidote", p -> new UseItem(false, p), props().stacksTo(16));
        food("survivor_stew", 10, 0.8f);
        food("jerky", 6, 0.8f);
        meal("energy_bar", 4, 0.6f, effect(MobEffects.REGENERATION, 10, 0), effect(MobEffects.SPEED, 30, 0));
        food("burger", 12, 0.8f);
        meal("golden_soup", 8, 1.2f, effect(MobEffects.REGENERATION, 15, 1), effect(MobEffects.ABSORPTION, 120, 1));
        food("canned_beans", 6, 0.7f);
        food("canned_meat", 8, 0.8f);
        meal("canned_peaches", 5, 0.6f, effect(MobEffects.REGENERATION, 6, 0));
        food("bread_ration", 7, 0.6f);
        meal("chocolate_bar", 4, 0.4f, effect(MobEffects.SPEED, 25, 0));
        drink("water_bottle", 1, 0.2f, effect(MobEffects.REGENERATION, 6, 0));
        drink("energy_drink", 2, 0.2f, effect(MobEffects.SPEED, 60, 1), effect(MobEffects.HASTE, 60, 0), effect(MobEffects.REGENERATION, 8, 0));
        drink("coffee", 2, 0.3f, effect(MobEffects.SPEED, 45, 0), effect(MobEffects.HASTE, 45, 1), effect(MobEffects.NIGHT_VISION, 45, 0));
        meal("instant_noodles", 7, 0.6f, effect(MobEffects.RESISTANCE, 20, 0));
        food("pizza_slice", 8, 0.7f);
        food("hot_dog", 7, 0.7f);
        food("dried_fish", 6, 0.7f);
        meal("honey_jar", 6, 0.8f, effect(MobEffects.REGENERATION, 12, 0));
        meal("army_ration", 14, 1.0f, effect(MobEffects.RESISTANCE, 60, 0), effect(MobEffects.STRENGTH, 60, 0));
        food("fruit_pie", 9, 0.8f);

        for (String part : new String[]{"barrel_short", "barrel_long", "receiver", "trigger_group", "gun_stock", "grip", "magazine",
                "spring", "scope_lens", "steel_plate", "screws", "casing", "blade_blank", "tool_handle", "circuit", "motor"}) {
            add(part, Item::new, props());
        }

        for (Kind k : Kind.values()) {
            add(k.id() + "_spawn_egg", SpawnEggItem::new, props().spawnEgg(ModEntities.TYPES.get(k)));
        }

        List<Item> all = List.copyOf(ITEMS.values());
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, ZombieCraft.id("main"), FabricItemGroup.builder()
                .title(Component.translatable("itemGroup.zombiecraftj"))
                .icon(() -> new ItemStack(get("ak")))
                .displayItems((parameters, output) -> all.forEach(i -> {
                    if (i != get("rocket") && i != get("bomblet")) output.accept(i);
                }))
                .build());
    }
}
