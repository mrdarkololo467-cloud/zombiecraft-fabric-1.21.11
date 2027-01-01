package dev.zombiecraft.client;

import dev.zombiecraft.ModItems;
import dev.zombiecraft.Upgrade;
import dev.zombiecraft.UpgradeMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** The weapon goes in the slot on the left; the buttons list what it can get. */
public class UpgradeScreen extends AbstractContainerScreen<UpgradeMenu> {
    private final List<Button> buttons = new ArrayList<>();

    public UpgradeScreen(UpgradeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 230;
        this.imageHeight = 236;
        this.inventoryLabelX = 35;
        this.inventoryLabelY = 141;
    }

    @Override
    protected void init() {
        super.init();
        buttons.clear();
        for (Upgrade u : Upgrade.values()) {
            Button button = Button.builder(Component.empty(),
                    b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, u.ordinal()))
                    .bounds(leftPos + 36, topPos, 188, 16).build();
            buttons.add(addRenderableWidget(button));
        }
        refresh();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refresh();
    }

    private void refresh() {
        ItemStack weapon = menu.weapon();
        Inventory inventory = minecraft.player.getInventory();
        int row = 0;
        for (Upgrade u : Upgrade.values()) {
            Button button = buttons.get(u.ordinal());
            button.visible = u.fits(weapon);
            if (!button.visible) continue;
            button.setY(topPos + 17 + row++ * 17);
            int have = u.level(weapon);
            if (have >= Upgrade.MAX) {
                button.setMessage(Component.translatable(u.key_()).append(" V ✔").withStyle(net.minecraft.ChatFormatting.GOLD));
                button.active = false;
                continue;
            }
            int next = have + 1;
            int circuits = Upgrade.circuitCost(next);
            Component cost = Component.translatable(circuits > 0 ? "zombiecraftj.upgrade.cost2" : "zombiecraftj.upgrade.cost",
                    Upgrade.xpCost(next), Upgrade.plateCost(next), circuits);
            button.setMessage(Component.translatable(u.key_()).append(" " + Upgrade.roman(next) + "  §7(").append(cost).append("§7)"));
            button.active = minecraft.player.isCreative() || minecraft.player.experienceLevel >= Upgrade.xpCost(next)
                    && UpgradeMenu.count(inventory, ModItems.get("steel_plate")) >= Upgrade.plateCost(next)
                    && UpgradeMenu.count(inventory, ModItems.get("circuit")) >= circuits;
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF14140F);
        g.fill(x + 2, y + 2, x + imageWidth - 2, y + imageHeight - 2, 0xFFB8B4A4);
        g.fill(x + 32, y + 15, x + imageWidth - 4, y + 139, 0xFF3A3D2E);
        for (int i = 4; i < imageWidth - 8; i += 8) g.fill(x + i, y + 2, x + i + 4, y + 4, 0xFFC9A227);
        for (var slot : menu.slots) {
            g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, 0xFF26261F);
            g.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, 0xFF7C7A6D);
        }
        if (menu.weapon().isEmpty()) {
            g.drawCenteredString(font, Component.translatable("zombiecraftj.upgrade.empty"), x + 130, y + 70, 0xFFE8D27A);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
    }
}
