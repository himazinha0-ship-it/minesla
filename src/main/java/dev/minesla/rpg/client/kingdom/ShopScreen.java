package dev.minesla.rpg.client.kingdom;

import dev.minesla.rpg.client.Ui;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.network.ShopPayload;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Balcão de loja: à esquerda o que ela vende, à direita o que ela compra. */
final class ShopScreen extends Screen {
    private static final int WIDTH = 340;
    private static final int HEIGHT = 214;
    private static final int ROW = 22;
    private static final int VISIBLE = 7;

    private ShopPayload shop;
    private int left;
    private int top;
    private final int[] scroll = new int[2];

    ShopScreen(ShopPayload shop) {
        super(shop.kind().displayName());
        this.shop = shop;
    }

    void update(ShopPayload changed) {
        shop = changed;
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
    }

    private List<ShopPayload.Row> rows(int side) {
        return side == 0 ? shop.sells() : shop.buys();
    }

    private int columnX(int side) {
        return left + 8 + side * 166;
    }

    private static int columnWidth() {
        return 158;
    }

    private int held(ItemStack wanted) {
        int total = 0;
        for (ItemStack stack : minecraft.player.getInventory().items) {
            total += stack.is(wanted.getItem()) && stack.getComponentsPatch().isEmpty() ? stack.getCount() : 0;
        }
        return total;
    }

    private boolean available(int side, ShopPayload.Row row) {
        return row.left() > 0 && (side == 0 ? Journey.get(minecraft.player).coins() >= row.price() : held(row.stack()) >= row.stack().getCount());
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        Ui.panel(graphics, left, top, WIDTH, HEIGHT);
        graphics.drawString(font, title, left + 10, top + 9, Ui.GOLD);
        graphics.drawString(font, Component.translatable("gui.minesla.served_by", shop.name()), left + 10, top + 20, Ui.TEXT_DIM);
        KingdomClient.price(graphics, Journey.get(minecraft.player).coins(), left + WIDTH - 10, top + 10, Ui.GOLD);
        ItemStack tip = ItemStack.EMPTY;
        for (int side = 0; side < 2; side++) {
            int x = columnX(side);
            graphics.drawString(font, Component.translatable(side == 0 ? "gui.minesla.buy" : "gui.minesla.sell"), x + 2, top + 34, Ui.TEXT);
            List<ShopPayload.Row> rows = rows(side);
            for (int i = 0; i < VISIBLE && i + scroll[side] < rows.size(); i++) {
                ShopPayload.Row row = rows.get(i + scroll[side]);
                int y = top + 45 + i * ROW;
                boolean over = over(side, i, mouseX, mouseY);
                boolean can = available(side, row);
                graphics.fill(x, y, x + columnWidth(), y + ROW - 2, over && can ? Ui.GOLD_DARK : Ui.PANEL_DEEP);
                graphics.renderItem(row.stack(), x + 3, y + 2);
                graphics.renderItemDecorations(font, row.stack(), x + 3, y + 2);
                String name = font.plainSubstrByWidth(row.stack().getHoverName().getString(), 84);
                graphics.drawString(font, name, x + 23, y + 2, can ? Ui.TEXT : Ui.TEXT_DIM);
                graphics.drawString(font, row.left() == ShopPayload.RESERVED ? Component.translatable("gui.minesla.knights_only")
                        : Component.translatable("gui.minesla.left_today", row.left()), x + 23, y + 11, row.left() > 0 ? Ui.TEXT_DIM : 0xFFE07070);
                KingdomClient.price(graphics, row.price(), x + columnWidth() - 4, y + (row.trend() == 0 ? 6 : 2), can ? Ui.GOLD : Ui.TEXT_DIM);
                if (row.trend() != 0) {
                    // Verde é bom para o jogador: barato na compra, caro na venda.
                    Component trend = Component.literal((row.trend() > 0 ? "▲" : "▼") + Math.abs(row.trend()) + "%");
                    graphics.drawString(font, trend, x + columnWidth() - 4 - font.width(trend), y + 11, row.trend() > 0 == (side == 1) ? 0xFF7ED07E : 0xFFE07070);
                }
                if (over && mouseX < x + 21) {
                    tip = row.stack();
                }
            }
            if (rows.isEmpty()) {
                graphics.drawString(font, Component.translatable("gui.minesla.nothing"), x + 4, top + 50, Ui.TEXT_DIM);
            } else if (rows.size() > VISIBLE) {
                int track = VISIBLE * ROW - 2;
                int bar = Math.max(10, track * VISIBLE / rows.size());
                int at = (track - bar) * scroll[side] / (rows.size() - VISIBLE);
                graphics.fill(x + columnWidth() + 1, top + 45 + at, x + columnWidth() + 3, top + 45 + at + bar, Ui.GOLD_DARK);
            }
        }
        graphics.drawCenteredString(font, Component.translatable("gui.minesla.shop_hint"), left + WIDTH / 2, top + HEIGHT - 13, Ui.TEXT_DIM);
        if (!tip.isEmpty()) {
            setTooltipForNextRenderPass(getTooltipFromItem(minecraft, tip).stream().map(Component::getVisualOrderText).toList());
        }
    }

    private boolean over(int side, int row, double mouseX, double mouseY) {
        int x = columnX(side);
        int y = top + 45 + row * ROW;
        return mouseX >= x && mouseX < x + columnWidth() && mouseY >= y && mouseY < y + ROW - 2;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int side = 0; side < 2; side++) {
            for (int i = 0; i < VISIBLE && i + scroll[side] < rows(side).size(); i++) {
                if (over(side, i, mouseX, mouseY)) {
                    ShopPayload.Row row = rows(side).get(i + scroll[side]);
                    KingdomClient.act(shop.keeper(), side == 0 ? "buy" : "sell", Integer.toString(row.index()), hasShiftDown() ? 64 : 1);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int side = mouseX < left + WIDTH / 2.0 ? 0 : 1;
        scroll[side] = Math.clamp(scroll[side] - (int) Math.signum(scrollY), 0, Math.max(0, rows(side).size() - VISIBLE));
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
