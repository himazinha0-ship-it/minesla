package dev.minesla.rpg.client;

import net.minecraft.client.gui.GuiGraphics;

/** Cores e peças de interface compartilhadas pelas telas do mod. */
public final class Ui {
    public static final int GOLD = 0xFFE8C46A;
    public static final int GOLD_DARK = 0xFF7A5C24;
    public static final int TEXT = 0xFFF1ECE0;
    public static final int TEXT_DIM = 0xFFA9A3B8;
    public static final int GREEN = 0xFF7FE08A;
    public static final int XP = 0xFF6FC3FF;
    public static final int PANEL = 0xF0181424;
    public static final int PANEL_LIGHT = 0xFF2A2340;
    public static final int PANEL_DEEP = 0xFF0E0B17;

    private Ui() {}

    public static void panel(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, PANEL);
        graphics.renderOutline(x, y, width, height, GOLD_DARK);
        graphics.renderOutline(x + 2, y + 2, width - 4, height - 4, PANEL_LIGHT);
        for (int cornerX : new int[] {x - 1, x + width - 5}) {
            for (int cornerY : new int[] {y - 1, y + height - 5}) {
                graphics.fill(cornerX, cornerY, cornerX + 6, cornerY + 6, GOLD_DARK);
                graphics.fill(cornerX + 1, cornerY + 1, cornerX + 5, cornerY + 5, GOLD);
            }
        }
    }

    public static void bar(GuiGraphics graphics, int x, int y, int width, int height, float fraction, int color) {
        graphics.fill(x, y, x + width, y + height, 0xFF000000);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, PANEL_LIGHT);
        int filled = Math.round((width - 2) * Math.clamp(fraction, 0.0F, 1.0F));
        graphics.fill(x + 1, y + 1, x + 1 + filled, y + height - 1, color);
    }
}
