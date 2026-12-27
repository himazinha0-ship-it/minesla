package dev.minesla.rpg.client.kingdom;

import dev.minesla.rpg.client.Ui;
import dev.minesla.rpg.client.UiButton;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.trade.Bank;
import dev.minesla.rpg.network.BankPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** O balcão do banco: escolha quanto e depois o que fazer com isso. */
final class BankScreen extends Screen {
    private static final int WIDTH = 260;
    private static final int HEIGHT = 176;
    private static final int[] AMOUNTS = {10, 100, 1000, Integer.MAX_VALUE};

    private final BankPayload bank;
    private int amount = 100;
    private int left;
    private int top;

    BankScreen(BankPayload bank) {
        super(Component.translatable("gui.minesla.bank"));
        this.bank = bank;
    }

    private Journey journey() {
        return Journey.get(minecraft.player);
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        for (int i = 0; i < AMOUNTS.length; i++) {
            int each = AMOUNTS[i];
            Component label = each == Integer.MAX_VALUE ? Component.translatable("gui.minesla.bank.all") : Component.literal(KingdomClient.coins(each));
            addRenderableWidget(new UiButton(left + 12 + i * 60, top + 98, 56, 16, label, () -> amount = each, () -> amount != each));
        }
        String[] actions = {"deposit", "withdraw", "coins"};
        for (int i = 0; i < actions.length; i++) {
            String action = actions[i];
            addRenderableWidget(new UiButton(left + 12 + i * 80, top + 122, 76, 18, Component.translatable("gui.minesla.bank." + action),
                    () -> KingdomClient.act(bank.banker(), action, "", amount),
                    () -> (action.equals("withdraw") ? journey().bank().balance() : journey().coins()) > 0));
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        Ui.panel(graphics, left, top, WIDTH, HEIGHT);
        graphics.drawString(font, title, left + 12, top + 9, Ui.GOLD);
        graphics.drawString(font, Component.translatable("gui.minesla.served_by", bank.name()), left + 12, top + 20, Ui.TEXT_DIM);
        int balance = journey().bank().balance();
        line(graphics, 0, "gui.minesla.bank.wallet", journey().coins());
        line(graphics, 1, "gui.minesla.bank.account", balance);
        line(graphics, 2, "gui.minesla.bank.interest", (int) Bank.Account.interest(balance));
        graphics.drawString(font, Component.translatable("gui.minesla.bank.amount"), left + 12, top + 87, Ui.TEXT);
        graphics.drawCenteredString(font, Component.translatable("gui.minesla.bank.rule", Bank.MAX_INTEREST), left + WIDTH / 2, top + 148, Ui.TEXT_DIM);
        graphics.drawCenteredString(font, Component.translatable("gui.minesla.bank.hint"), left + WIDTH / 2, top + 160, Ui.TEXT_DIM);
    }

    private void line(GuiGraphics graphics, int index, String label, int value) {
        int y = top + 35 + index * 16;
        graphics.fill(left + 12, y, left + WIDTH - 12, y + 14, Ui.PANEL_DEEP);
        graphics.drawString(font, Component.translatable(label), left + 17, y + 3, Ui.TEXT);
        KingdomClient.price(graphics, value, left + WIDTH - 17, y + 3, Ui.GOLD);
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
