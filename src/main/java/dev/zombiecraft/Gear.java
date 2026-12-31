package dev.zombiecraft;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;

/** Armour and tools: better and more common as the hundred days go by. */
public final class Gear {
    // helmet, chestplate, leggings, boots, sword, axe, pickaxe, shovel
    private static final Item[][] SETS = {
            {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS,
                    Items.WOODEN_SWORD, Items.WOODEN_AXE, Items.WOODEN_PICKAXE, Items.WOODEN_SHOVEL},
            {Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.GOLDEN_LEGGINGS, Items.GOLDEN_BOOTS,
                    Items.STONE_SWORD, Items.STONE_AXE, Items.STONE_PICKAXE, Items.STONE_SHOVEL},
            {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS,
                    Items.IRON_SWORD, Items.IRON_AXE, Items.IRON_PICKAXE, Items.IRON_SHOVEL},
            {Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS,
                    Items.DIAMOND_SWORD, Items.DIAMOND_AXE, Items.DIAMOND_PICKAXE, Items.DIAMOND_SHOVEL},
            {Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS,
                    Items.NETHERITE_SWORD, Items.NETHERITE_AXE, Items.NETHERITE_PICKAXE, Items.NETHERITE_SHOVEL}};
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final float[] PIECE = {1f, 0.7f, 0.55f, 0.5f};

    /** tier is the number of five day steps, 0 to 20. */
    private static int material(RandomSource random, int tier) {
        int set;
        if (tier < 4) set = 0;
        else if (tier < 8) set = 1;
        else if (tier < 12) set = 2;
        else if (tier < 16) set = random.nextFloat() < 0.25f ? 3 : 2;
        else set = random.nextFloat() < (tier - 15) * 0.07f ? 4 : 3;
        // now and then one step better, more often as it gets harder; netherite only late
        if (random.nextFloat() < tier * 0.012f) set++;
        return Math.min(set, tier >= 16 ? 4 : 3);
    }

    public static void equip(ServerLevel level, Zombie z, int tier) {
        RandomSource random = z.getRandom();
        if (random.nextFloat() < 0.10f + tier * 0.0375f) {
            for (int i = 0; i < 4; i++) {
                if (random.nextFloat() < PIECE[i]) put(level, z, ARMOR[i], SETS[material(random, tier)][i], tier);
            }
        }
        if (random.nextFloat() < 0.10f + tier * 0.03f) {
            put(level, z, EquipmentSlot.MAINHAND, SETS[material(random, tier)][4 + random.nextInt(4)], tier);
        }
    }

    private static void put(ServerLevel level, Zombie z, EquipmentSlot slot, Item item, int tier) {
        if (!z.getItemBySlot(slot).isEmpty()) return;
        ItemStack stack = new ItemStack(item);
        RandomSource random = z.getRandom();
        if (tier >= 12 && random.nextFloat() < (tier - 11) * 0.05f) {
            var enchantments = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            var enchantment = enchantments.getOrThrow(slot == EquipmentSlot.MAINHAND ? Enchantments.SHARPNESS : Enchantments.PROTECTION);
            stack.enchant(enchantment, 1 + random.nextInt(tier >= 18 ? 3 : 2));
        }
        z.setItemSlot(slot, stack);
        z.setDropChance(slot, 0.03f);
    }

    private Gear() {
    }
}
