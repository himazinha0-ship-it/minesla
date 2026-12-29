package dev.minesla.rpg.client.kingdom;

import dev.minesla.rpg.client.Ui;
import dev.minesla.rpg.kingdom.gateway.Gateways;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.network.GatewayPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Para qual reino o portal de Cindária leva. */
public final class GatewayScreen extends Screen {
    private static final int WIDTH = 230;
    private static final int ROW = 24;
    private static final int HEADER = 38;

    private final GatewayPayload payload;
    private int left;
    private int top;

    GatewayScreen(GatewayPayload payload) {
        super(Component.translatable("gui.minesla.gateway"));
        this.payload = payload;
    }

    private int rows() {
        return payload.capitals().size() + (payload.home() ? 1 : 0);
    }

    private int panelHeight() {
        return HEADER + 8 + rows() * ROW;
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - panelHeight()) / 2;
    }

    /** Dentro de um portal, o jogo fecha qualquer tela que não pause. Sem o portal no jogador, ele não vê motivo para isso. */
    @Override
    public void tick() {
        minecraft.player.portalProcess = null;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        Ui.panel(graphics, left, top, WIDTH, panelHeight());
        graphics.drawString(font, title, left + 10, top + 9, Ui.GOLD);
        graphics.drawString(font, Component.translatable("gui.minesla.gateway.hint"), left + 10, top + 21, Ui.TEXT_DIM);
        for (int i = 0; i < rows(); i++) {
            int y = top + HEADER + i * ROW;
            graphics.fill(left + 8, y, left + WIDTH - 8, y + ROW - 2, over(i, mouseX, mouseY) ? Ui.GOLD_DARK : Ui.PANEL_DEEP);
            if (i == payload.capitals().size()) {
                graphics.drawString(font, Component.translatable("gui.minesla.gateway.home"), left + 18, y + 7, Ui.TEXT);
                continue;
            }
            Site site = payload.capitals().get(i);
            Component city = site.displayName();
            graphics.fill(left + 8, y, left + 11, y + ROW - 2, KingdomClient.color(site.country()));
            graphics.drawString(font, site.country().displayName(), left + 18, y + 7, KingdomClient.color(site.country()));
            graphics.drawString(font, city, left + WIDTH - 14 - font.width(city), y + 7, Ui.TEXT_DIM);
        }
    }

    private boolean over(int row, double mouseX, double mouseY) {
        int y = top + HEADER + row * ROW;
        return mouseX >= left + 8 && mouseX < left + WIDTH - 8 && mouseY >= y && mouseY < y + ROW - 2;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = 0; i < rows(); i++) {
            if (over(i, mouseX, mouseY)) {
                KingdomClient.act(0, Gateways.ACTION, i == payload.capitals().size() ? Gateways.HOME : payload.capitals().get(i).country().id(), 1);
                onClose();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
