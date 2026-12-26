package dev.minesla.rpg.client.kingdom;

import dev.minesla.rpg.client.Ui;
import dev.minesla.rpg.client.UiButton;
import dev.minesla.rpg.network.DialoguePayload;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;

/** Uma conversa: quem fala, o que diz e as respostas possíveis. O texto aparece aos poucos. */
final class DialogueScreen extends Screen {
    private static final int WIDTH = 340;
    private static final int PORTRAIT = 74;
    private static final int LINE = 10;
    private static final int BUTTON = 18;
    private static final int VISIBLE = 7;
    /** Letras por tick. */
    private static final int PACE = 4;

    private final DialoguePayload talk;
    private List<FormattedCharSequence> lines = List.of();
    private int left;
    private int top;
    private int height;
    private int choicesTop;
    private int scroll;
    private int age;

    DialogueScreen(DialoguePayload talk) {
        super(talk.name());
        this.talk = talk;
    }

    @Override
    protected void init() {
        lines = font.split(talk.text(), WIDTH - PORTRAIT - 26);
        int shown = Math.min(VISIBLE, talk.choices().size() + 1);
        int text = Math.max(PORTRAIT + 6, 38 + lines.size() * LINE);
        height = text + 12 + shown * BUTTON + 6;
        left = (width - WIDTH) / 2;
        top = Math.max(2, (super.height - height) / 2);
        choicesTop = top + text + 10;
        int count = talk.choices().size() + 1;
        scroll = Math.clamp(scroll, 0, Math.max(0, count - VISIBLE));
        for (int i = 0; i < shown; i++) {
            int index = i + scroll;
            int y = choicesTop + i * BUTTON;
            if (index == talk.choices().size()) {
                addRenderableWidget(new UiButton(left + 12, y, WIDTH - 24, BUTTON - 2, Component.translatable("gui.minesla.goodbye"), this::onClose, () -> true));
            } else {
                DialoguePayload.Choice choice = talk.choices().get(index);
                addRenderableWidget(new UiButton(left + 12, y, WIDTH - 24, BUTTON - 2, choice.label(),
                        () -> KingdomClient.act(talk.speaker(), choice.action(), choice.detail(), 1), choice::enabled));
            }
        }
    }

    @Override
    public void tick() {
        age++;
        if (minecraft.level.getEntity(talk.speaker()) == null) {
            onClose();
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        Ui.panel(graphics, left, top, WIDTH, height);
        graphics.fill(left + 10, top + 10, left + 10 + PORTRAIT - 8, top + PORTRAIT + 6, Ui.PANEL_DEEP);
        graphics.renderOutline(left + 10, top + 10, PORTRAIT - 8, PORTRAIT - 4, Ui.GOLD_DARK);
        if (minecraft.level.getEntity(talk.speaker()) instanceof LivingEntity speaker) {
            // O rosto acompanha o mouse só um pouco, para nunca sair do quadro.
            int centerX = left + PORTRAIT / 2 + 6;
            int centerY = top + PORTRAIT / 2 + 8;
            PersonRenderer.portrait = true;
            InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, left + 11, top + 11, left + PORTRAIT + 1, top + PORTRAIT + 5, 58, 0.62F,
                    centerX + Math.clamp(mouseX - centerX, -22, 22), centerY + Math.clamp(mouseY - centerY, -6, 6), speaker);
            PersonRenderer.portrait = false;
        }
        int x = left + PORTRAIT + 12;
        graphics.drawString(font, talk.name(), x, top + 11, Ui.GOLD);
        graphics.drawString(font, talk.role(), x, top + 22, Ui.TEXT_DIM);
        int letters = (int) ((age + partialTick) * PACE);
        for (int i = 0; i < lines.size() && letters > 0; i++) {
            letters -= write(graphics, lines.get(i), x, top + 38 + i * LINE, letters);
        }
        int count = talk.choices().size() + 1;
        if (count > VISIBLE) {
            graphics.drawString(font, scroll == 0 ? "▼" : scroll == count - VISIBLE ? "▲" : "↕", left + WIDTH - 11, choicesTop + 3, Ui.TEXT_DIM);
        }
    }

    /** Escreve até {@code letters} letras da linha e devolve quantas ela tem. */
    private int write(GuiGraphics graphics, FormattedCharSequence line, int x, int y, int letters) {
        int[] count = {0};
        FormattedCharSequence part = sink -> line.accept((index, style, code) -> count[0]++ >= letters || sink.accept(index, style, code));
        graphics.drawString(font, part, x, y, Ui.TEXT);
        return Math.max(1, count[0]);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll -= (int) Math.signum(scrollY);
        rebuildWidgets();
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        age = Math.max(age, 1000);
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
