package dev.minesla.rpg.client.kingdom;

import dev.minesla.rpg.client.Ui;
import dev.minesla.rpg.client.party.PartyClient;
import dev.minesla.rpg.kingdom.adventure.Contracts;
import dev.minesla.rpg.kingdom.guild.Quest;
import dev.minesla.rpg.kingdom.guild.QuestType;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** O desenho de uma missão, igual no balcão da guilda e no diário. */
final class QuestCard {
    static final int HEIGHT = 46;
    static final int[] RANK_COLORS = {0xFFB8B8B8, 0xFF7FD08A, 0xFF6FB4FF, 0xFFC08CFF, 0xFFFFB050, 0xFFFF6A5A, 0xFFFFE070};

    private QuestCard() {}

    static void draw(GuiGraphics graphics, Quest quest, int x, int y, int width, boolean open, boolean ready) {
        Font font = Minecraft.getInstance().font;
        graphics.fill(x, y, x + width, y + HEIGHT - 3, Ui.PANEL_DEEP);
        graphics.renderOutline(x, y, width, HEIGHT - 3, ready ? Ui.GREEN : Ui.PANEL_LIGHT);
        int color = RANK_COLORS[quest.rank()];
        graphics.fill(x + 1, y + 1, x + 15, y + HEIGHT - 4, color & 0x40FFFFFF);
        graphics.drawCenteredString(font, quest.guildRank().name(), x + 8, y + 17, color);
        graphics.drawString(font, quest.title(), x + 20, y + 4, Ui.TEXT);
        if (Contracts.isContract(quest)) {
            Component tag = Component.translatable("gui.minesla.contract");
            int start = x + 26 + font.width(quest.title());
            graphics.fill(start, y + 3, start + font.width(tag) + 6, y + 13, 0xFF7A2418);
            graphics.drawString(font, tag, start + 3, y + 4, 0xFFFFD8B0);
        }
        List<FormattedCharSequence> lines = font.split(quest.description(), width - 100);
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            graphics.drawString(font, lines.get(i), x + 20, y + 14 + i * 9, Ui.TEXT_DIM);
        }
        if (open) {
            Component state = ready ? Component.translatable("gui.minesla.ready") : quest.type() == QuestType.DELIVER || quest.needed() == 1
                    ? Component.translatable("gui.minesla.ongoing") : Component.literal(quest.progress() + "/" + quest.needed());
            boolean elsewhere = quest.dimension() != Minecraft.getInstance().level.dimension();
            Component where = quest.located() && !quest.isDone() && elsewhere ? Component.translatable("gui.minesla.elsewhere", state,
                    Component.translatable("dimension.minesla." + quest.dimension().location().getPath()))
                    : quest.located() && !quest.isDone() ? Component.translatable("gui.minesla.state_where", state,
                    KingdomClient.direction(quest.x(), quest.z())) : state;
            graphics.drawString(font, where, x + 20, y + 33, ready ? Ui.GREEN : Ui.XP);
            List<String> partners = PartyClient.partners(quest.id());
            if (!partners.isEmpty()) {
                int start = x + 26 + font.width(where);
                String names = Component.translatable("gui.minesla.party.together", String.join(", ", partners)).getString();
                graphics.drawString(font, font.plainSubstrByWidth(names, x + width - 76 - start), start, y + 33, 0xFF6FE0FF);
            }
        } else if (!quest.isTrial()) {
            graphics.drawString(font, Component.translatable("gui.minesla.quest_points", quest.points()), x + 20, y + 33, Ui.XP);
            int after = x + 20 + font.width(Component.translatable("gui.minesla.quest_points", quest.points())) + 52;
            KingdomClient.price(graphics, quest.coins(), after, y + 33, Ui.GOLD);
            if (!quest.isStory()) {
                graphics.drawString(font, Component.translatable("gui.minesla.quest_xp", KingdomClient.coins(quest.guildRank().questXp)), after + 10, y + 33, Ui.GREEN);
            }
        }
    }
}
