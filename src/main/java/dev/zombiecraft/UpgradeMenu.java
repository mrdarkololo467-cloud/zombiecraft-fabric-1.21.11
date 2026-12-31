package dev.zombiecraft;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** One weapon slot; each button is one upgrade. */
public class UpgradeMenu extends AbstractContainerMenu {
    public static MenuType<UpgradeMenu> TYPE;
    private final Container weapon = new SimpleContainer(1);
    private final ContainerLevelAccess access;

    public static void init() {
        TYPE = Registry.register(BuiltInRegistries.MENU, ZombieCraft.id("upgrade"),
                new MenuType<>(UpgradeMenu::new, FeatureFlags.VANILLA_SET));
    }

    public UpgradeMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public UpgradeMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(TYPE, id);
        this.access = access;
        addSlot(new Slot(weapon, 0, 12, 22) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return accepts(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        addStandardInventorySlots(inventory, 35, 152);
    }

    private static boolean accepts(ItemStack stack) {
        for (Upgrade u : Upgrade.values()) if (u.fits(stack)) return true;
        return false;
    }

    public ItemStack weapon() {
        return weapon.getItem(0);
    }

    public static int count(Inventory inventory, Item item) {
        int total = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).is(item)) total += inventory.getItem(i).getCount();
        }
        return total;
    }

    private static void take(Inventory inventory, Item item, int amount) {
        for (int i = 0; i < inventory.getContainerSize() && amount > 0; i++) {
            if (inventory.getItem(i).is(item)) amount -= inventory.removeItem(i, amount).getCount();
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id >= Upgrade.values().length) return false;
        Upgrade upgrade = Upgrade.values()[id];
        ItemStack stack = weapon();
        int next = upgrade.level(stack) + 1;
        if (!upgrade.fits(stack) || next > Upgrade.MAX) return false;
        Item plate = ModItems.get("steel_plate");
        Item circuit = ModItems.get("circuit");
        if (!player.isCreative()) {
            Inventory inventory = player.getInventory();
            if (player.experienceLevel < Upgrade.xpCost(next) || count(inventory, plate) < Upgrade.plateCost(next)
                    || count(inventory, circuit) < Upgrade.circuitCost(next)) return false;
            player.giveExperienceLevels(-Upgrade.xpCost(next));
            take(inventory, plate, Upgrade.plateCost(next));
            take(inventory, circuit, Upgrade.circuitCost(next));
        }
        upgrade.apply(player.level(), stack);
        weapon.setChanged();
        broadcastChanges();
        access.execute((level, pos) -> level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.8f, 1.2f));
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = index == 0
                ? moveItemStackTo(stack, 1, slots.size(), true)
                : moveItemStackTo(stack, 0, 1, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return before;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        access.execute((level, pos) -> clearContainer(player, weapon));
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.UPGRADE_STATION);
    }
}
