package dev.zombiecraft;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

/** The ten upgrades of the upgrade station, each from I to V. */
public enum Upgrade {
    SHARPNESS("حدة"),
    LIFESTEAL("مصاص دم"),
    POWER("قوة الطلقة"),
    MAGAZINE("مخزن موسع"),
    RELOAD("تلقيم سريع"),
    STABILITY("ثبات"),
    PIERCE("اختراق"),
    FIRE("حرق"),
    SILENCER("كاتم صوت"),
    TURRET("ترقية الرشاش الآلي");

    public static final int MAX = 5;
    private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V"};
    public final String title;

    Upgrade(String title) {
        this.title = title;
    }

    public static String roman(int level) {
        return ROMAN[Math.max(0, Math.min(MAX, level))];
    }

    private String key() {
        return "zc_" + name().toLowerCase(java.util.Locale.ROOT);
    }

    public int level(ItemStack stack) {
        // sharpness is the real enchantment, everything else is our own data
        if (this == SHARPNESS) {
            for (var entry : stack.getEnchantments().entrySet()) {
                if (entry.getKey().is(Enchantments.SHARPNESS)) return Math.min(MAX, entry.getIntValue());
            }
            return 0;
        }
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getIntOr(key(), 0);
    }

    public boolean fits(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.is(ModItems.get("auto_turret"))) return this == TURRET;
        if (stack.getItem() instanceof GunItem gun) {
            boolean rocket = gun.spec().ammo().equals("ammo_rpg");
            return switch (this) {
                case MAGAZINE, RELOAD, STABILITY, SILENCER -> true;
                case POWER, PIERCE, FIRE -> !rocket;
                default -> false;
            };
        }
        return stack.has(DataComponents.WEAPON) && (this == SHARPNESS || this == LIFESTEAL || this == FIRE);
    }

    /** XP levels needed to reach the given level. */
    public static int xpCost(int level) {
        return level * 3;
    }

    public static int plateCost(int level) {
        return level;
    }

    public static int circuitCost(int level) {
        return Math.max(0, level - 3);
    }

    public void apply(Level level, ItemStack stack) {
        int next = level(stack) + 1;
        if (next > MAX) return;
        if (this == SHARPNESS) {
            var enchantments = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            stack.enchant(enchantments.getOrThrow(Enchantments.SHARPNESS), next);
        } else {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(key(), next));
        }
        if (this == MAGAZINE && stack.getItem() instanceof GunItem gun) {
            // a bigger magazine keeps the rounds already in it
            int base = gun.getDefaultInstance().getMaxDamage() - 1;
            int size = base + Math.max(next, Math.round(base * 0.25f * next));
            int used = stack.getDamageValue() + size + 1 - stack.getMaxDamage();
            stack.set(DataComponents.MAX_DAMAGE, size + 1);
            stack.setDamageValue(used);
        }
        List<Component> lines = new ArrayList<>();
        for (Upgrade u : values()) {
            int have = u.level(stack);
            if (u != SHARPNESS && have > 0) {
                lines.add(Component.literal(u.title + " " + roman(have)).withStyle(ChatFormatting.GOLD));
            }
        }
        stack.set(DataComponents.LORE, new ItemLore(lines));
    }
}
