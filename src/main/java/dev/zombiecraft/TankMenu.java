package dev.zombiecraft;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The 60 slot storage of a tank: five rows of twelve. */
public class TankMenu extends AbstractContainerMenu {
    public static final int SLOTS = 60;
    public static MenuType<TankMenu> TYPE;
    private final TankEntity tank;

    public static void init() {
        TYPE = Registry.register(BuiltInRegistries.MENU, ZombieCraft.id("tank"),
                new MenuType<>(TankMenu::new, FeatureFlags.VANILLA_SET));
    }

    public TankMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(SLOTS), null);
    }

    public TankMenu(int id, Inventory inventory, Container storage, TankEntity tank) {
        super(TYPE, id);
        this.tank = tank;
        for (int i = 0; i < SLOTS; i++) {
            addSlot(new Slot(storage, i, 8 + i % 12 * 18, 18 + i / 12 * 18));
        }
        addStandardInventorySlots(inventory, 35, 122);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = index < SLOTS
                ? moveItemStackTo(stack, SLOTS, slots.size(), true)
                : moveItemStackTo(stack, 0, SLOTS, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return tank == null || tank.isAlive() && player.distanceToSqr(tank) < 100;
    }
}
