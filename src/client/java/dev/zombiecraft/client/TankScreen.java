package dev.zombiecraft.client;

import dev.zombiecraft.TankMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** The armoured store of a tank. */
public class TankScreen extends AbstractContainerScreen<TankMenu> {
    public TankScreen(TankMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 230;
        this.imageHeight = 206;
        this.inventoryLabelX = 35;
        this.inventoryLabelY = 111;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF14100E);
        g.fill(x + 2, y + 2, x + imageWidth - 2, y + imageHeight - 2, 0xFFB0A898);
        g.fill(x + 4, y + 15, x + imageWidth - 4, y + 109, 0xFF3A2420);
        for (int i = 4; i < imageWidth - 8; i += 8) g.fill(x + i, y + 2, x + i + 4, y + 4, 0xFFB02010);
        for (var slot : menu.slots) {
            g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, 0xFF26201C);
            g.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, 0xFF7C746A);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
    }
}
