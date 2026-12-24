package de.handel;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.*;

/** Aussehen wie das Villager-Menue, links die markierten Trades. */
public class HandelScreen extends Screen {
    private static final Identifier BG = Identifier.withDefaultNamespace("textures/gui/container/villager.png");
    private static final int W = 276, H = 166, ROWS = 7;

    private final List<Map.Entry<String, Integer>> trades = new ArrayList<>(Store.summary().entrySet());
    private int page;

    public HandelScreen() { super(Component.literal("Handel")); }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }
    private int pages() { return Math.max(1, (trades.size() + ROWS - 1) / ROWS); }

    @Override
    protected void init() {
        for (int row = 0; row < ROWS && page * ROWS + row < trades.size(); row++) {
            String key = trades.get(page * ROWS + row).getKey();
            int y = top() + 18 + row * 20;
            addRenderableWidget(Button.builder(Component.empty(), b -> run(Set.of(key)))
                    .bounds(left() + 5, y, 68, 20).build());
            addRenderableWidget(Button.builder(Component.literal("..."), b -> {
                Trader.openManual(key);
                onClose();
            }).bounds(left() + 74, y, 19, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Alles traden"), b -> run(Store.summary().keySet()))
                .bounds(left() + 140, top() + 30, 110, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Stopp"), b -> Trader.stop())
                .bounds(left() + 140, top() + 54, 110, 20).build());
        if (pages() > 1) {
            addRenderableWidget(Button.builder(Component.literal("Seite " + (page + 1) + "/" + pages()), b -> {
                page = (page + 1) % pages();
                rebuildWidgets();
            }).bounds(left() + 5, top() + H + 2, 88, 20).build());
        }
    }

    private void run(Set<String> keys) {
        Trader.start(keys);
        onClose();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        graphics.blit(GuiPipeline.TEXTURED, BG, left(), top(), 0, 0, W, H, 512, 256);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        for (int row = 0; row < ROWS && page * ROWS + row < trades.size(); row++) {
            var entry = trades.get(page * ROWS + row);
            int y = top() + 20 + row * 20;
            graphics.item(Trades.icon(entry.getKey(), 0), left() + 8, y);
            graphics.item(Trades.icon(entry.getKey(), 2), left() + 30, y);
            int near = Trader.reachable(entry.getKey()).size();
            graphics.text(font, near + "/" + entry.getValue(), left() + 49, y + 4, near > 0 ? 0xFF55FF55 : 0xFFAAAAAA);
        }
        if (trades.isEmpty()) graphics.text(font, "Nichts markiert", left() + 110, top() + 10, 0xFF404040);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
