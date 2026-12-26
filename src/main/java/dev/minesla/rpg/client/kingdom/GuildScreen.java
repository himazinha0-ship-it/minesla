package dev.minesla.rpg.client.kingdom;

import dev.minesla.rpg.client.Ui;
import dev.minesla.rpg.client.UiButton;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.guild.GuildRank;
import dev.minesla.rpg.kingdom.guild.Quest;
import dev.minesla.rpg.network.GuildPayload;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** O balcão da guilda: missões de hoje, as suas e o rank. */
final class GuildScreen extends Screen {
    private static final int WIDTH = 330;
    private static final int HEIGHT = 226;
    private static final int VISIBLE = 3;

    private enum Page { OFFERS, MINE, RANK }

    private GuildPayload guild;
    private Page page = Page.OFFERS;
    private int scroll;
    private int left;
    private int top;

    GuildScreen(GuildPayload guild) {
        super(Component.translatable("gui.minesla.guild"));
        this.guild = guild;
        page = guild.ready().isEmpty() ? Page.OFFERS : Page.MINE;
    }

    void update(GuildPayload changed) {
        guild = changed;
        rebuildWidgets();
    }

    private Journey journey() {
        return Journey.get(minecraft.player);
    }

    private List<Quest> shown() {
        return page == Page.OFFERS ? guild.offers() : page == Page.MINE ? journey().quests() : List.of();
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        for (Page each : Page.values()) {
            addRenderableWidget(new UiButton(left + 10 + each.ordinal() * 104, top + 24, 100, 16,
                    Component.translatable("gui.minesla.guild." + each.name().toLowerCase(java.util.Locale.ROOT)), () -> open(each), () -> page != each));
        }
        List<Quest> quests = shown();
        scroll = Math.clamp(scroll, 0, Math.max(0, quests.size() - VISIBLE));
        for (int i = 0; i < VISIBLE && i + scroll < quests.size(); i++) {
            Quest quest = quests.get(i + scroll);
            int y = top + 48 + i * QuestCard.HEIGHT;
            if (page == Page.OFFERS) {
                button(y + 13, "gui.minesla.accept", "accept", quest.id(), true);
            } else {
                button(y + 4, "gui.minesla.claim", "claim", quest.id(), guild.ready().contains(quest.id()));
                button(y + 23, "gui.minesla.abandon", "abandon", quest.id(), true);
            }
        }
        if (page == Page.RANK) {
            addRenderableWidget(new UiButton(left + WIDTH / 2 - 75, top + HEIGHT - 42, 150, 18, Component.translatable("gui.minesla.take_trial"),
                    () -> KingdomClient.act(guild.clerk(), "accept", guild.trial(), 1), () -> !guild.trial().isEmpty()));
        }
    }

    private void button(int y, String label, String action, String quest, boolean enabled) {
        addRenderableWidget(new UiButton(left + WIDTH - 82, y, 68, 16, Component.translatable(label), () -> {
            KingdomClient.act(guild.clerk(), action, quest, 1);
            if (action.equals("abandon")) {
                // A guilda não responde a uma desistência; a lista muda quando o progresso chegar.
                KingdomClient.act(guild.clerk(), "refresh", "", 1);
            }
        }, () -> enabled));
    }

    private void open(Page next) {
        page = next;
        scroll = 0;
        rebuildWidgets();
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        Ui.panel(graphics, left, top, WIDTH, HEIGHT);
        GuildRank rank = journey().guildRank();
        graphics.drawString(font, title, left + 10, top + 9, Ui.GOLD);
        graphics.drawString(font, Component.translatable("gui.minesla.your_rank", rank.displayName()), left + 150, top + 9,
                QuestCard.RANK_COLORS[rank.ordinal()]);
        KingdomClient.price(graphics, journey().coins(), left + WIDTH - 10, top + 9, Ui.GOLD);
        if (page == Page.RANK) {
            ranks(graphics, rank);
            return;
        }
        List<Quest> quests = shown();
        for (int i = 0; i < VISIBLE && i + scroll < quests.size(); i++) {
            Quest quest = quests.get(i + scroll);
            QuestCard.draw(graphics, quest, left + 10, top + 48 + i * QuestCard.HEIGHT, WIDTH - 20, page == Page.MINE, guild.ready().contains(quest.id()));
        }
        if (quests.isEmpty()) {
            graphics.drawCenteredString(font, Component.translatable(page == Page.OFFERS ? "gui.minesla.no_offers" : "gui.minesla.no_quests"),
                    left + WIDTH / 2, top + 100, Ui.TEXT_DIM);
        }
        graphics.drawCenteredString(font, Component.translatable("gui.minesla.guild_limits", guild.rewardsLeft(),
                journey().quests().stream().filter(quest -> !quest.isTrial() && !quest.isStory()).count(), Journey.MAX_QUESTS), left + WIDTH / 2, top + HEIGHT - 16, Ui.TEXT_DIM);
    }

    private void ranks(GuiGraphics graphics, GuildRank rank) {
        GuildRank next = rank.next();
        int points = journey().points();
        for (GuildRank each : GuildRank.values()) {
            int y = top + 50 + each.ordinal() * 15;
            boolean reached = each.ordinal() <= rank.ordinal();
            int color = reached ? QuestCard.RANK_COLORS[each.ordinal()] : Ui.TEXT_DIM;
            if (each == rank) {
                graphics.fill(left + 10, y - 3, left + WIDTH - 10, y + 11, Ui.PANEL_LIGHT);
            }
            graphics.drawString(font, each.displayName(), left + 16, y, color);
            graphics.drawString(font, Component.translatable("gui.minesla.rank_points", KingdomClient.coins(each.points)), left + 70, y, color);
            graphics.drawString(font, each == GuildRank.F ? Component.translatable("gui.minesla.rank_none")
                    : Component.translatable("gui.minesla.rank_bonus", each.bonus, each.hearts, each.extraCoins), left + 142, y, color);
        }
        float fraction = next == null ? 1 : (float) (points - rank.points) / (next.points - rank.points);
        Ui.bar(graphics, left + 16, top + 160, WIDTH - 32, 8, fraction, Ui.XP);
        graphics.drawCenteredString(font, next == null ? Component.translatable("gui.minesla.rank_top")
                : Component.translatable("gui.minesla.rank_progress", KingdomClient.coins(points), KingdomClient.coins(next.points), next.displayName()),
                left + WIDTH / 2, top + 171, Ui.TEXT);
        graphics.drawCenteredString(font, Component.translatable("gui.minesla.rank_note"), left + WIDTH / 2, top + HEIGHT - 16, Ui.TEXT_DIM);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll -= (int) Math.signum(scrollY);
        rebuildWidgets();
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
