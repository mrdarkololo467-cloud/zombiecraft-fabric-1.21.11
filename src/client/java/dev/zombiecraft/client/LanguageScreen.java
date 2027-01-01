package dev.zombiecraft.client;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Asks once, the first time a player joins, whether they want English or Arabic. */
public class LanguageScreen extends Screen {
    private static boolean waiting;

    public LanguageScreen() {
        super(Component.translatable("zombiecraftj.language"));
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("zombiecraftj-language.txt");
    }

    public static void register() {
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) ->
                // the automated tests open this screen themselves
                waiting = !Files.exists(file()) && !FabricLoader.getInstance().isModLoaded("zombiecraftj-test"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (waiting && client.player != null && client.screen == null) {
                waiting = false;
                client.setScreen(new LanguageScreen());
            }
        });
    }

    private void choose(String code) {
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), code);
        } catch (IOException ignored) {
            // it will simply ask again next time
        }
        Minecraft client = Minecraft.getInstance();
        client.setScreen(null);
        if (code.equals(client.getLanguageManager().getSelected())) return;
        client.options.languageCode = code;
        client.getLanguageManager().setSelected(code);
        client.options.save();
        client.reloadResourcePacks();
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("العربية"), b -> choose("ar_sa"))
                .bounds(width / 2 - 100, height / 2 - 12, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("English"), b -> choose("en_us"))
                .bounds(width / 2 - 100, height / 2 + 14, 200, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        g.drawCenteredString(font, "§4§l☣ ZombieCraft ☣", width / 2, height / 2 - 52, 0xFFFFFFFF);
        g.drawCenteredString(font, title, width / 2, height / 2 - 34, 0xFFE8D27A);
    }
}
