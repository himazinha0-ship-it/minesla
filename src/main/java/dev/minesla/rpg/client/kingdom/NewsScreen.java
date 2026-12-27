package dev.minesla.rpg.client.kingdom;

import dev.minesla.rpg.network.NewsPayload;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** O quadro da praça: papéis pregados na madeira. */
final class NewsScreen extends Screen {
    private static final int WIDTH = 392;
    private static final int HEIGHT = 226;
    private static final int LEFT = 214;
    private static final int PAPER = 0xFFEDE0BE;
    private static final int SHADOW = 0x60000000;
    private static final int INK = 0xFF3A2A1C;
    private static final int FADED = 0xFF7A6448;
    private static final int LINE = 10;

    private final NewsPayload news;
    private int left;
    private int top;
    private int scroll;
    private int overflow;

    NewsScreen(NewsPayload news) {
        super(Component.translatable("gui.minesla.news"));
        this.news = news;
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = Math.max(2, (height - HEIGHT) / 2);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left - 4, top - 4, left + WIDTH + 4, top + HEIGHT + 4, 0xFF2E1C10);
        for (int y = 0; y < HEIGHT; y += 16) {
            graphics.fill(left, top + y, left + WIDTH, top + Math.min(HEIGHT, y + 15), y / 16 % 2 == 0 ? 0xFF6A4626 : 0xFF61401F);
        }
        paper(graphics, left + 6, top + 6, LEFT - 6, HEIGHT - 12);
        text(graphics, Component.translatable("gui.minesla.news.title", news.city()), left + 14, top + 13, INK);
        graphics.fill(left + 14, top + 24, left + LEFT - 8, top + 25, FADED);
        int y = top + 30 - scroll * LINE;
        int bottom = top + HEIGHT - 12;
        graphics.enableScissor(left + 6, top + 28, left + LEFT, bottom);
        y = lines(graphics, news.events(), left + 14, y, LEFT - 26, "gui.minesla.news.none");
        graphics.disableScissor();
        overflow = Math.max(0, (y + scroll * LINE - bottom + LINE - 1) / LINE);

        int side = left + LEFT + 6;
        int room = WIDTH - LEFT - 12;
        paper(graphics, side, top + 6, room, 112);
        text(graphics, Component.translatable("gui.minesla.news.wanted_title"), side + 7, top + 13, 0xFFA02A1E);
        lines(graphics, news.wanted(), side + 7, top + 26, room - 14, "gui.minesla.news.none");
        paper(graphics, side, top + 122, room, HEIGHT - 128);
        int down = lines(graphics, List.of(news.weather()), side + 7, top + 128, room - 14, "gui.minesla.news.none") + 2;
        text(graphics, Component.translatable("gui.minesla.news.prices"), side + 7, down, 0xFF3A5A8A);
        lines(graphics, news.prices(), side + 7, down + 11, room - 14, "gui.minesla.news.steady");
    }

    private static void paper(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x + 2, y + 2, x + width + 2, y + height + 2, SHADOW);
        graphics.fill(x, y, x + width, y + height, PAPER);
        graphics.fill(x, y + height - 1, x + width, y + height, 0xFFCDBB90);
        graphics.fill(x + width / 2 - 2, y - 2, x + width / 2 + 2, y + 2, 0xFFB8342A);
    }

    private void text(GuiGraphics graphics, Component text, int x, int y, int color) {
        graphics.drawString(font, text, x, y, color, false);
    }

    private int lines(GuiGraphics graphics, List<Component> all, int x, int y, int width, String nothing) {
        for (Component each : all.isEmpty() ? List.<Component>of(Component.translatable(nothing)) : all) {
            for (FormattedCharSequence line : font.split(each, width)) {
                graphics.drawString(font, line, x, y, INK, false);
                y += LINE;
            }
            y += 3;
        }
        return y;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll = Math.clamp(scroll - (int) Math.signum(scrollY), 0, overflow);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
