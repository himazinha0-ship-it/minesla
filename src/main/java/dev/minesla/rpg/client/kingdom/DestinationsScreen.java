package dev.minesla.rpg.client.kingdom;

import dev.minesla.rpg.client.Ui;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.network.DestinationsPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Para onde a carruagem vai. O preço aparece antes, e só dá para escolher o que o dinheiro paga. */
final class DestinationsScreen extends Screen {
    private static final int WIDTH = 230;
    private static final int ROW = 20;
    private static final int VISIBLE = 8;

    private final DestinationsPayload payload;
    private int left;
    private int top;
    private int scroll;

    DestinationsScreen(DestinationsPayload payload) {
        super(Component.translatable("gui.minesla.carriage"));
        this.payload = payload;
    }

    private int panelHeight() {
        return 50 + Math.min(VISIBLE, payload.places().size()) * ROW;
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - panelHeight()) / 2;
    }

    static Component name(DestinationsPayload.Destination place) {
        return place.stop() == 0 && !place.site().isCapital() ? place.site().displayName()
                : Component.translatable("gui.minesla.stop", place.site().displayName(), Component.translatable("stop.minesla." + place.stop()));
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        int coins = Journey.get(minecraft.player).coins();
        Ui.panel(graphics, left, top, WIDTH, panelHeight());
        graphics.drawString(font, title, left + 10, top + 9, Ui.GOLD);
        graphics.drawString(font, Component.translatable("gui.minesla.driver", payload.name()), left + 10, top + 20, Ui.TEXT_DIM);
        KingdomClient.price(graphics, coins, left + WIDTH - 10, top + 10, Ui.GOLD);
        for (int i = 0; i < VISIBLE && i + scroll < payload.places().size(); i++) {
            DestinationsPayload.Destination place = payload.places().get(i + scroll);
            int y = top + 38 + i * ROW;
            boolean can = coins >= place.price();
            graphics.fill(left + 8, y, left + WIDTH - 8, y + ROW - 2, over(i, mouseX, mouseY) && can ? Ui.GOLD_DARK : Ui.PANEL_DEEP);
            graphics.drawString(font, name(place), left + 14, y + 5, can ? Ui.TEXT : Ui.TEXT_DIM);
            KingdomClient.price(graphics, place.price(), left + WIDTH - 14, y + 5, can ? Ui.GOLD : 0xFFE07070);
        }
    }

    private boolean over(int row, double mouseX, double mouseY) {
        int y = top + 38 + row * ROW;
        return mouseX >= left + 8 && mouseX < left + WIDTH - 8 && mouseY >= y && mouseY < y + ROW - 2;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = 0; i < VISIBLE && i + scroll < payload.places().size(); i++) {
            DestinationsPayload.Destination place = payload.places().get(i + scroll);
            if (over(i, mouseX, mouseY) && Journey.get(minecraft.player).coins() >= place.price()) {
                KingdomClient.act(payload.driver(), "ride", place.place(), 1);
                onClose();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll = Math.clamp(scroll - (int) Math.signum(scrollY), 0, Math.max(0, payload.places().size() - VISIBLE));
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
