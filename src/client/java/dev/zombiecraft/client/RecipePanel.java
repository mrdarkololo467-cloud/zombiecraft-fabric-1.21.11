package dev.zombiecraft.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.zombiecraft.ZombieCraft;
import dev.zombiecraft.client.mixin.ContainerScreenAccessor;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** A list of everything the mod can craft, beside the crafting table. Tap an item to see how. */
public final class RecipePanel {
    private static final int COLUMNS = 5;
    private static final int ROWS = 4;
    private static final int WIDTH = COLUMNS * 18 + 8;

    private record Recipe(ItemStack result, ItemStack[] grid) {
    }

    private static List<Recipe> recipes;
    private static int page;
    private static int chosen = -1;

    public static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof CraftingScreen)) return;
            ScreenEvents.afterRender(screen).register((s, graphics, mouseX, mouseY, delta) ->
                    draw((CraftingScreen) s, graphics, mouseX, mouseY));
            ScreenMouseEvents.allowMouseClick(screen).register((s, click) -> !click((CraftingScreen) s, click.x(), click.y()));
        });
    }

    // the server does not send recipes to players, so read them from the mod itself
    private static List<Recipe> load() {
        List<Recipe> list = new ArrayList<>();
        Path folder = FabricLoader.getInstance().getModContainer(ZombieCraft.MOD_ID)
                .flatMap(mod -> mod.findPath("data/zombiecraftj/recipe")).orElse(null);
        if (folder == null) return list;
        try (Stream<Path> files = Files.list(folder)) {
            for (Path file : files.sorted().toList()) {
                try (Reader reader = Files.newBufferedReader(file)) {
                    Recipe recipe = parse(JsonParser.parseReader(reader).getAsJsonObject());
                    if (recipe != null) list.add(recipe);
                }
            }
        } catch (IOException | RuntimeException e) {
            return list;
        }
        return list;
    }

    private static Recipe parse(JsonObject json) {
        ItemStack[] grid = new ItemStack[9];
        for (int i = 0; i < 9; i++) grid[i] = ItemStack.EMPTY;
        if (json.has("pattern")) {
            JsonArray pattern = json.getAsJsonArray("pattern");
            JsonObject key = json.getAsJsonObject("key");
            for (int row = 0; row < pattern.size(); row++) {
                String line = pattern.get(row).getAsString();
                for (int column = 0; column < line.length(); column++) {
                    JsonElement ingredient = key.get(String.valueOf(line.charAt(column)));
                    if (ingredient != null) grid[row * 3 + column] = stack(ingredient);
                }
            }
        } else if (json.has("ingredients")) {
            JsonArray ingredients = json.getAsJsonArray("ingredients");
            for (int i = 0; i < ingredients.size() && i < 9; i++) grid[i] = stack(ingredients.get(i));
        } else {
            return null;
        }
        JsonObject result = json.getAsJsonObject("result");
        ItemStack stack = item(result.get("id").getAsString());
        if (result.has("count")) stack.setCount(result.get("count").getAsInt());
        return new Recipe(stack, grid);
    }

    private static ItemStack stack(JsonElement ingredient) {
        JsonElement first = ingredient.isJsonArray() ? ingredient.getAsJsonArray().get(0) : ingredient;
        return item(first.getAsString());
    }

    private static ItemStack item(String name) {
        if (name.startsWith("#")) {
            TagKey<Item> tag = TagKey.create(Registries.ITEM, Identifier.parse(name.substring(1)));
            for (var holder : BuiltInRegistries.ITEM.getTagOrEmpty(tag)) return new ItemStack(holder.value());
            return ItemStack.EMPTY;
        }
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(name)));
    }

    private static int left(CraftingScreen screen) {
        ContainerScreenAccessor at = (ContainerScreenAccessor) screen;
        int right = at.zombiecraftj$left() + 180;
        // on a narrow phone screen it goes to the other side
        return right + WIDTH <= screen.width ? right : Math.max(0, at.zombiecraftj$left() - WIDTH - 4);
    }

    private static int top(CraftingScreen screen) {
        return Math.max(0, Math.min(((ContainerScreenAccessor) screen).zombiecraftj$top(), screen.height - 176));
    }

    private static void slot(GuiGraphics g, ItemStack stack, int x, int y, boolean lit) {
        g.fill(x, y, x + 17, y + 17, lit ? 0xFF8A2A1A : 0xFF55524A);
        if (stack.isEmpty()) return;
        g.renderItem(stack, x, y);
        g.renderItemDecorations(Minecraft.getInstance().font, stack, x, y);
    }

    private static void draw(CraftingScreen screen, GuiGraphics g, int mouseX, int mouseY) {
        if (recipes == null) recipes = load();
        var font = Minecraft.getInstance().font;
        int x = left(screen);
        int y = top(screen);
        int pages = Math.max(1, (recipes.size() + COLUMNS * ROWS - 1) / (COLUMNS * ROWS));
        g.fill(x, y, x + WIDTH, y + 176, 0xF0181614);
        g.fill(x, y, x + WIDTH, y + 1, 0xFFB02010);
        g.drawCenteredString(font, Component.translatable("zombiecraftj.recipes"), x + WIDTH / 2, y + 3, 0xFFE8D27A);
        g.drawString(font, "<", x + 6, y + 14, 0xFFFFFFFF);
        g.drawString(font, ">", x + WIDTH - 10, y + 14, 0xFFFFFFFF);
        g.drawCenteredString(font, (page + 1) + " / " + pages, x + WIDTH / 2, y + 14, 0xFFAAAAAA);
        for (int i = 0; i < COLUMNS * ROWS; i++) {
            int index = page * COLUMNS * ROWS + i;
            if (index >= recipes.size()) break;
            slot(g, recipes.get(index).result(), x + 4 + i % COLUMNS * 18, y + 24 + i / COLUMNS * 18, index == chosen);
        }
        int below = y + 24 + ROWS * 18 + 3;
        if (chosen < 0 || chosen >= recipes.size()) {
            g.drawCenteredString(font, Component.translatable("zombiecraftj.recipes.hint"), x + WIDTH / 2, below + 20, 0xFF888888);
            return;
        }
        Recipe recipe = recipes.get(chosen);
        String name = font.plainSubstrByWidth(recipe.result().getHoverName().getString(), WIDTH - 4);
        g.drawCenteredString(font, name, x + WIDTH / 2, below, 0xFFFFFFFF);
        for (int i = 0; i < 9; i++) slot(g, recipe.grid()[i], x + 4 + i % 3 * 18, below + 11 + i / 3 * 18, false);
        g.drawString(font, "=", x + 61, below + 34, 0xFFFFFFFF);
        slot(g, recipe.result(), x + 73, below + 29, true);
        // the name of whatever is under the pointer
        for (int i = 0; i < 9; i++) {
            int sx = x + 4 + i % 3 * 18, sy = below + 11 + i / 3 * 18;
            ItemStack stack = recipe.grid()[i];
            if (!stack.isEmpty() && mouseX >= sx && mouseX < sx + 17 && mouseY >= sy && mouseY < sy + 17) {
                g.fill(x, y + 164, x + WIDTH, y + 176, 0xFF000000);
                g.drawCenteredString(font, font.plainSubstrByWidth(stack.getHoverName().getString(), WIDTH - 2), x + WIDTH / 2, y + 166, 0xFF7FFF7F);
            }
        }
    }

    private static boolean click(CraftingScreen screen, double mouseX, double mouseY) {
        if (recipes == null) return false;
        int x = left(screen);
        int y = top(screen);
        if (mouseX < x || mouseX >= x + WIDTH || mouseY < y || mouseY >= y + 176) return false;
        int pages = Math.max(1, (recipes.size() + COLUMNS * ROWS - 1) / (COLUMNS * ROWS));
        if (mouseY >= y + 11 && mouseY < y + 23) {
            if (mouseX < x + 24) page = (page + pages - 1) % pages;
            else if (mouseX > x + WIDTH - 24) page = (page + 1) % pages;
        }
        int column = (int) (mouseX - x - 4) / 18;
        int row = (int) Math.floor((mouseY - y - 24) / 18);
        if (column >= 0 && column < COLUMNS && row >= 0 && row < ROWS) {
            int index = page * COLUMNS * ROWS + row * COLUMNS + column;
            if (index < recipes.size()) chosen = index;
        }
        return true;
    }

    private RecipePanel() {
    }
}
