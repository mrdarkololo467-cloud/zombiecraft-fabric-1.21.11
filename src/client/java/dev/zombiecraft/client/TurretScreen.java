package dev.zombiecraft.client;

import dev.zombiecraft.TurretMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** A dark military panel drawn with plain rectangles. */
public class TurretScreen extends AbstractContainerScreen<TurretMenu> {
    public TurretScreen(TurretMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 194;
        this.imageHeight = 168;
        this.inventoryLabelX = 17;
        this.inventoryLabelY = 73;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF14140F);
        g.fill(x + 2, y + 2, x + imageWidth - 2, y + imageHeight - 2, 0xFFB8B4A4);
        g.fill(x + 4, y + 15, x + imageWidth - 4, y + 73, 0xFF3A3D2E);
        for (int i = 4; i < imageWidth - 8; i += 8) g.fill(x + i, y + 2, x + i + 4, y + 4, 0xFFC9A227);
        for (var slot : menu.slots) {
            g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, 0xFF26261F);
            g.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, 0xFF7C7A6D);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
    }
}
