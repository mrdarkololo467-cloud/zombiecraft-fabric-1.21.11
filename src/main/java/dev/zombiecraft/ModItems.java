package dev.zombiecraft;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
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

    public static void init() {
        //  name       mag dmg delay pellets spread range recoil sound noise
        gun("pistol", 12, 8, 6, 1, 0.005f, 60, 2.0f, "pistol", 32);
        gun("revolver", 6, 16, 12, 1, 0.004f, 70, 4.0f, "revolver", 40);
        gun("smg", 30, 6, 2, 1, 0.03f, 50, 0.8f, "smg", 32);
        gun("shotgun", 8, 5, 18, 8, 0.08f, 24, 6.0f, "shotgun", 48);
        gun("ak", 30, 11, 3, 1, 0.015f, 100, 1.4f, "rifle", 48);
        gun("sniper", 5, 55, 30, 1, 0f, 160, 8.0f, "sniper", 64);
        gun("minigun", 120, 9, 1, 1, 0.045f, 80, 0.35f, "heavy", 64);
        gun("rpg", 1, 0, 40, 0, 0f, 0, 7.0f, "rpg", 64);
        add("silenced_pistol", p -> new GunItem(new GunItem.Spec(8, 6, 1, 0.005f, 50, 1.5f, "silenced", "ammo_pistol", 4), p), props().durability(13));

        gun("m4", 30, 10, 2, 1, 0.012f, 110, 1.1f, "rifle", 48);
        add("auto_turret", TurretItem::new, props().stacksTo(4));
        add("ammo_turret", Item::new, props());
        add("backpack", BackpackItem::new, props().stacksTo(1));

        add("grenade", ThrowItem::new, props().stacksTo(8));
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
        food("energy_bar", 4, 0.6f);
        food("burger", 12, 0.8f);
        food("golden_soup", 8, 1.2f);

        for (Kind k : Kind.values()) {
            add(k.id() + "_spawn_egg", SpawnEggItem::new, props().spawnEgg(ModEntities.TYPES.get(k)));
        }

        List<Item> all = List.copyOf(ITEMS.values());
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, ZombieCraft.id("main"), FabricItemGroup.builder()
                .title(Component.translatable("itemGroup.zombiecraftj"))
                .icon(() -> new ItemStack(get("ak")))
                .displayItems((parameters, output) -> all.forEach(i -> {
                    if (i != get("rocket")) output.accept(i);
                }))
                .build());
    }
}
