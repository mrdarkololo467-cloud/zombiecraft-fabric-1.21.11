package dev.zombiecraft;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

/** 27 extra slots. Guns also reload from it. */
public class BackpackItem extends Item {
    private static final int SIZE = 27;

    public BackpackItem(Properties properties) {
        super(properties);
    }

    private static NonNullList<ItemStack> read(ItemStack pack) {
        NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        pack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
        return items;
    }

    private static void write(ItemStack pack, NonNullList<ItemStack> items) {
        pack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
    }

    public static int takeFromPacks(Player player, Item ammo, int need) {
        int got = 0;
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize() && got < need; slot++) {
            ItemStack pack = inventory.getItem(slot);
            if (!(pack.getItem() instanceof BackpackItem)) continue;
            NonNullList<ItemStack> items = read(pack);
            for (ItemStack stack : items) {
                if (got >= need || !stack.is(ammo)) continue;
                int taken = Math.min(need - got, stack.getCount());
                stack.shrink(taken);
                got += taken;
            }
            write(pack, items);
        }
        return got;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack pack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new Menu(id, inventory, pack), pack.getHoverName()));
        }
        return InteractionResult.SUCCESS;
    }

    private static SimpleContainer container(ItemStack pack) {
        SimpleContainer container = new SimpleContainer(SIZE) {
            private boolean loading = true;

            {
                NonNullList<ItemStack> items = read(pack);
                for (int i = 0; i < SIZE; i++) setItem(i, items.get(i));
                loading = false;
            }

            @Override
            public void setChanged() {
                super.setChanged();
                if (loading) return;
                NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
                for (int i = 0; i < SIZE; i++) items.set(i, getItem(i));
                write(pack, items);
            }
        };
        return container;
    }

    private static class Menu extends ChestMenu {
        private final ItemStack pack;

        Menu(int id, Inventory inventory, ItemStack pack) {
            super(MenuType.GENERIC_9x3, id, inventory, container(pack), 3);
            this.pack = pack;
        }

        @Override
        public boolean stillValid(Player player) {
            return player.getMainHandItem() == pack || player.getOffhandItem() == pack;
        }

        // the open backpack must not move, and backpacks do not go inside backpacks
        @Override
        public void clicked(int slot, int button, ClickType type, Player player) {
            if (type == ClickType.SWAP) return;
            if (slot >= 0 && slot < slots.size() && slots.get(slot).getItem().getItem() instanceof BackpackItem) return;
            if (slot >= 0 && slot < SIZE && getCarried().getItem() instanceof BackpackItem) return;
            super.clicked(slot, button, type, player);
        }
    }
}
