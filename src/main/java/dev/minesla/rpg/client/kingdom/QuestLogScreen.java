package dev.minesla.rpg.client.kingdom;

import dev.minesla.rpg.client.Ui;
import dev.minesla.rpg.client.UiButton;
import dev.minesla.rpg.client.party.PartyClient;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.guild.Quest;
import dev.minesla.rpg.network.PartyActionPayload;
import dev.minesla.rpg.party.SharedQuests;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Diário de missões: as abertas, o que falta e para que lado ir. */
public final class QuestLogScreen extends Screen {
    private static final int WIDTH = 330;
    private static final int VISIBLE = 4;

    private int left;
    private int top;
    private int scroll;
    private List<Quest> last = List.of();
    private boolean grouped;

    public QuestLogScreen() {
        super(Component.translatable("gui.minesla.quest_log"));
    }

    private int panelHeight() {
        return 42 + VISIBLE * QuestCard.HEIGHT;
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = Math.max(2, (height - panelHeight()) / 2);
        last = Journey.get(minecraft.player).quests();
        grouped = PartyClient.inParty();
        scroll = Math.clamp(scroll, 0, Math.max(0, last.size() - VISIBLE));
        for (int i = 0; i < VISIBLE && i + scroll < last.size(); i++) {
            Quest quest = last.get(i + scroll);
            String id = quest.id();
            int y = top + 26 + i * QuestCard.HEIGHT;
            boolean shared = grouped && SharedQuests.canBeShared(quest);
            if (shared) {
                addRenderableWidget(new UiButton(left + WIDTH - 82, y + 5, 68, 15, Component.translatable("gui.minesla.party.share"),
                        () -> PartyClient.act(PartyActionPayload.Action.SHARE, id), () -> quest.progress() == 0));
            }
            addRenderableWidget(new UiButton(left + WIDTH - 82, y + (shared ? 23 : 13), 68, shared ? 15 : 16,
                    Component.translatable("gui.minesla.abandon"), () -> KingdomClient.act(0, "abandon", id, 1), () -> true));
        }
    }

    @Override
    public void tick() {
        if (!Journey.get(minecraft.player).quests().equals(last) || grouped != PartyClient.inParty()) {
            rebuildWidgets();
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        Ui.panel(graphics, left, top, WIDTH, panelHeight());
        graphics.drawString(font, title, left + 10, top + 9, Ui.GOLD);
        for (int i = 0; i < VISIBLE && i + scroll < last.size(); i++) {
            Quest quest = last.get(i + scroll);
            QuestCard.draw(graphics, quest, left + 10, top + 26 + i * QuestCard.HEIGHT, WIDTH - 20, true, quest.isDone());
        }
        if (last.isEmpty()) {
            graphics.drawCenteredString(font, Component.translatable("gui.minesla.no_quests"), left + WIDTH / 2, top + 100, Ui.TEXT_DIM);
        }
        graphics.drawCenteredString(font, Component.translatable("gui.minesla.quest_log_hint"), left + WIDTH / 2, top + panelHeight() - 13, Ui.TEXT_DIM);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll -= (int) Math.signum(scrollY);
        rebuildWidgets();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (KingdomClient.QUESTS_KEY.matches(key, scan)) {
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
