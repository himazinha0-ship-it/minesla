package dev.minesla.rpg.client.kingdom;

import dev.minesla.rpg.client.Ui;
import dev.minesla.rpg.client.UiButton;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.fame.Fame;
import dev.minesla.rpg.kingdom.fame.Standing;
import dev.minesla.rpg.kingdom.fame.Title;
import dev.minesla.rpg.kingdom.world.Country;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Reputação em cada reino e os títulos, com o que cada um dá e como ganhar os que faltam. */
public final class TitleScreen extends Screen {
    private static final int WIDTH = 340;
    private static final int HEIGHT = 238;
    private static final int ROW = 27;
    private static final int VISIBLE = 5;
    private static final int LIST_TOP = 87;

    private final Screen parent;
    private List<Title> titles = List.of();
    private Fame last = Fame.NONE;
    private int left;
    private int top;
    private int scroll;

    public TitleScreen(Screen parent) {
        super(Component.translatable("gui.minesla.titles"));
        this.parent = parent;
    }

    private Fame fame() {
        return Journey.get(minecraft.player).fame();
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        last = fame();
        // Primeiro os que já são seus.
        titles = java.util.Arrays.stream(Title.values()).sorted(Comparator.comparing((Title title) -> !last.titles().contains(title))).toList();
        scroll = Math.clamp(scroll, 0, titles.size() - VISIBLE);
        for (int i = 0; i < VISIBLE; i++) {
            Title title = titles.get(i + scroll);
            if (last.titles().contains(title)) {
                boolean used = last.worn().contains(title);
                addRenderableWidget(new UiButton(left + WIDTH - 78, top + LIST_TOP + i * ROW + 4, 62, 16,
                        Component.translatable(used ? "gui.minesla.titles.stop" : "gui.minesla.titles.use"),
                        () -> KingdomClient.act(0, used ? "untitle" : "title", title.getSerializedName(), 1), () -> true));
            }
        }
    }

    @Override
    public void tick() {
        if (!fame().equals(last)) {
            rebuildWidgets();
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        Ui.panel(graphics, left, top, WIDTH, HEIGHT);
        graphics.drawString(font, title, left + 10, top + 9, Ui.GOLD);
        for (Country country : Country.values()) {
            int x = left + 10 + country.ordinal() % 2 * 162;
            int y = top + 22 + country.ordinal() / 2 * 21;
            reputation(graphics, country, x, y);
        }
        for (int i = 0; i < VISIBLE; i++) {
            Title each = titles.get(i + scroll);
            int y = top + LIST_TOP + i * ROW;
            boolean mine = last.titles().contains(each);
            boolean used = last.worn().contains(each);
            graphics.fill(left + 10, y, left + WIDTH - 10, y + ROW - 3, Ui.PANEL_DEEP);
            if (used) {
                graphics.renderOutline(left + 10, y, WIDTH - 20, ROW - 3, Ui.GOLD);
            }
            graphics.drawString(font, each.displayName(), left + 15, y + 3, mine ? each.country == null ? Ui.GOLD : KingdomClient.color(each.country) : Ui.TEXT_DIM);
            graphics.drawString(font, mine ? each.effect() : Component.translatable("gui.minesla.titles.locked", each.effect(), each.howTo()), left + 15, y + 13,
                    mine ? Ui.GREEN : 0xFF6E687C);
        }
        graphics.drawCenteredString(font, Component.translatable("gui.minesla.titles.hint"), left + WIDTH / 2, top + HEIGHT - 13, Ui.TEXT_DIM);
    }

    private void reputation(GuiGraphics graphics, Country country, int x, int y) {
        int points = last.in(country);
        Standing standing = last.standing(country);
        graphics.drawString(font, country.displayName(), x, y, KingdomClient.color(country));
        String text = String.valueOf(points);
        graphics.drawString(font, text, x + 156 - font.width(text), y, points < 0 ? 0xFFE07070 : Ui.TEXT);
        // O nome curto: o título inteiro não cabe aqui e já está na lista.
        Component name = Component.translatable("standing.minesla." + standing.name().toLowerCase(java.util.Locale.ROOT));
        int from = x + Math.min(58, 150 - font.width(text) - font.width(name));
        graphics.drawString(font, name, Math.max(from, x + font.width(country.displayName()) + 5), y, Ui.TEXT_DIM);
        Standing next = standing.next();
        float part = next == null ? (points - standing.from) / (float) (Fame.HIGHEST - standing.from)
                : (points - standing.from) / (float) (next.from - standing.from);
        Ui.bar(graphics, x, y + 11, 156, 6, part, points < 0 ? 0xFFC05050 : KingdomClient.color(country));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll -= (int) Math.signum(scrollY);
        rebuildWidgets();
        return true;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
