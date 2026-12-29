package dev.minesla.rpg.client.kingdom;

import dev.minesla.rpg.client.Ui;
import dev.minesla.rpg.client.UiButton;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.network.HouseTourPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** As casas à venda: setas dos dois lados para trocar e, embaixo, o que se sabe da casa que está na tela. */
public final class HouseScreen extends Screen {
    private static final int WIDTH = 270;
    private static final int HEIGHT = 78;
    private static final int ARROW = 26;
    private static final int RED = 0xFFE07070;

    private HouseTourPayload tour;
    private HouseScene scene;
    /** O primeiro clique em comprar só pergunta. */
    private boolean asked;

    HouseScreen(HouseTourPayload tour, HouseScene scene) {
        super(Component.translatable("gui.minesla.homes"));
        this.tour = tour;
        this.scene = scene;
    }

    void update(HouseTourPayload next, HouseScene shown) {
        if (next.index() != tour.index()) {
            asked = false;
        }
        tour = next;
        scene = shown;
        rebuildWidgets();
    }

    private HouseTourPayload.Offer offer() {
        return tour.offers().get(tour.index());
    }

    private int left() {
        return (width - WIDTH) / 2;
    }

    private int top() {
        return height - HEIGHT - 12;
    }

    private boolean isReady() {
        return scene.isShown();
    }

    private boolean canPay() {
        return Journey.get(minecraft.player).coins() >= offer().kind().price;
    }

    @Override
    protected void init() {
        int middle = top() + (HEIGHT - ARROW) / 2;
        addRenderableWidget(new UiButton(left() - ARROW - 8, middle, ARROW, ARROW, Component.literal("◀"), () -> turn(-1), this::isReady));
        addRenderableWidget(new UiButton(left() + WIDTH + 8, middle, ARROW, ARROW, Component.literal("▶"), () -> turn(1), this::isReady));
        addRenderableWidget(new UiButton(left() + 10, top() + HEIGHT - 26, 160, 18, label(), this::buy, () -> isReady() && canPay()));
        addRenderableWidget(new UiButton(left() + WIDTH - 90, top() + HEIGHT - 26, 80, 18, Component.translatable("gui.minesla.homes.leave"), this::onClose, () -> true));
    }

    private Component label() {
        return !canPay() ? Component.translatable("gui.minesla.homes.poor")
                : Component.translatable(asked ? "gui.minesla.homes.sure" : "gui.minesla.homes.buy", KingdomClient.coins(offer().kind().price));
    }

    private void turn(int way) {
        if (isReady()) {
            KingdomClient.act(0, "tour_go", String.valueOf(Math.floorMod(tour.index() + way, tour.offers().size())), 1);
        }
    }

    private void buy() {
        if (asked) {
            KingdomClient.act(0, "tour_buy", String.valueOf(offer().lot()), 1);
        } else {
            asked = true;
            rebuildWidgets();
        }
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_A || key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_D) {
            turn(key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_A ? -1 : 1);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    /** Sem o fundo escuro do jogo, para a casa aparecer inteira. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int x = left();
        int y = top();
        HouseTourPayload.Offer home = offer();
        Ui.panel(graphics, x, y, WIDTH, HEIGHT);
        graphics.drawString(font, home.kind().displayName(), x + 10, y + 9, Ui.GOLD);
        KingdomClient.price(graphics, home.kind().price, x + WIDTH - 10, y + 9, canPay() ? Ui.GOLD : RED);
        graphics.drawString(font, Component.translatable("gui.minesla.homes.where", home.district(), tour.city()), x + 10, y + 21, Ui.TEXT);
        graphics.drawString(font, Component.translatable(home.floors() == 1 ? "gui.minesla.homes.size.one" : "gui.minesla.homes.size", home.floors(), home.area()),
                x + 10, y + 33, Ui.TEXT_DIM);
        String purse = KingdomClient.coins(Journey.get(minecraft.player).coins());
        Component have = Component.translatable("gui.minesla.homes.purse", purse);
        graphics.drawString(font, have, x + WIDTH - 10 - font.width(have), y + 33, Ui.TEXT_DIM);
        int count = tour.offers().size();
        for (int i = 0; i < count; i++) {
            int dot = width / 2 + (i * 2 - count + 1) * 5;
            graphics.fill(dot - 2, y - 9, dot + 2, y - 5, i == tour.index() ? Ui.GOLD : 0xB0A9A3B8);
        }
        if (!isReady()) {
            graphics.drawCenteredString(font, Component.translatable("gui.minesla.homes.loading"), width / 2, (height - HEIGHT) / 2, Ui.TEXT);
        }
    }

    /** O servidor leva o jogador de volta antes de a tela fechar. */
    @Override
    public void onClose() {
        KingdomClient.act(0, "tour_close", "", 1);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
