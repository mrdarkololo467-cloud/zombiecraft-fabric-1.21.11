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

/** The 30 slot magazine of the automatic turret. */
public class TurretMenu extends AbstractContainerMenu {
    public static final int SLOTS = 30;
    public static MenuType<TurretMenu> TYPE;
    private final TurretEntity turret;

    public static void init() {
        TYPE = Registry.register(BuiltInRegistries.MENU, ZombieCraft.id("turret"),
                new MenuType<>(TurretMenu::new, FeatureFlags.VANILLA_SET));
    }

    public TurretMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(SLOTS), null);
    }

    public TurretMenu(int id, Inventory inventory, Container magazine, TurretEntity turret) {
        super(TYPE, id);
        this.turret = turret;
        for (int i = 0; i < SLOTS; i++) {
            addSlot(new Slot(magazine, i, 8 + i % 10 * 18, 18 + i / 10 * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.is(ModItems.get("ammo_turret"));
                }
            });
        }
        addStandardInventorySlots(inventory, 17, 84);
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
        return turret == null || turret.isAlive() && player.distanceToSqr(turret) < 64;
    }
}
