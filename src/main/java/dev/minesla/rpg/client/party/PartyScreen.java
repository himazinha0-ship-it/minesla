package dev.minesla.rpg.client.party;

import dev.minesla.rpg.client.Ui;
import dev.minesla.rpg.client.UiButton;
import dev.minesla.rpg.kingdom.guild.GuildRank;
import dev.minesla.rpg.network.PartyActionPayload;
import dev.minesla.rpg.network.PartyActionPayload.Action;
import dev.minesla.rpg.network.PartyPayload;
import dev.minesla.rpg.network.PartyPayload.Invite;
import dev.minesla.rpg.network.PartyPayload.Member;
import dev.minesla.rpg.network.PartyPayload.QuestOffer;
import dev.minesla.rpg.party.Party;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

/** O grupo à esquerda; à direita, os convites recebidos e quem dá para chamar. */
public final class PartyScreen extends Screen {
    private static final int WIDTH = 316;
    private static final int HEIGHT = 226;
    private static final int ROW = 27;
    private static final int ROWS = 6;
    private static final int TOP = 26;
    private static final int MIDDLE = 186;

    /** Uma linha da direita. */
    private record Entry(Component title, Component detail, UUID face, List<Choice> choices) {}

    private record Choice(Component label, Runnable action) {}

    private int left;
    private int top;
    private int scroll;
    private PartyPayload shown;
    private List<Entry> entries = List.of();

    public PartyScreen() {
        super(Component.translatable("gui.minesla.party"));
    }

    private static Component text(String key, Object... values) {
        return Component.translatable("gui.minesla.party." + key, values);
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = Math.max(2, (height - HEIGHT) / 2);
        shown = PartyClient.party();
        entries = entries();
        scroll = Math.clamp(scroll, 0, Math.max(0, entries.size() - ROWS));
        UUID me = minecraft.player.getUUID();
        if (PartyClient.isLeader()) {
            for (int i = 0; i < shown.members().size(); i++) {
                UUID member = shown.members().get(i).id();
                if (!member.equals(me)) {
                    int y = top + TOP + i * ROW + 2;
                    addRenderableWidget(new UiButton(left + MIDDLE - 50, y, 42, 10, text("promote"), () -> PartyClient.act(Action.PROMOTE, member), () -> true));
                    addRenderableWidget(new UiButton(left + MIDDLE - 50, y + 12, 42, 10, text("kick"), () -> PartyClient.act(Action.KICK, member), () -> true));
                }
            }
        }
        if (PartyClient.inParty()) {
            addRenderableWidget(new UiButton(left + 8, top + HEIGHT - 26, 70, 16, text("leave"),
                    () -> PartyClient.act(Action.LEAVE, PartyActionPayload.NOBODY), () -> true));
            addRenderableWidget(new UiButton(left + 82, top + HEIGHT - 26, MIDDLE - 90, 16, text(shown.friendlyFire() ? "fire_on" : "fire_off"),
                    () -> PartyClient.act(Action.FRIENDLY_FIRE, PartyActionPayload.NOBODY), PartyClient::isLeader));
        }
        for (int i = 0; i < ROWS && i + scroll < entries.size(); i++) {
            int x = left + WIDTH - 10;
            for (Choice choice : entries.get(i + scroll).choices.reversed()) {
                x -= 18;
                addRenderableWidget(new UiButton(x, top + TOP + i * ROW + 5, 16, 16, choice.label, choice.action, () -> true));
            }
        }
    }

    private List<Entry> entries() {
        List<Entry> list = new ArrayList<>();
        Component yes = Component.literal("✔");
        Component no = Component.literal("✘");
        for (Invite invite : shown.invites()) {
            list.add(new Entry(Component.literal(invite.name()), text("invites_you"), invite.id(), List.of(
                    new Choice(yes, () -> PartyClient.act(Action.ACCEPT, invite.id())), new Choice(no, () -> PartyClient.act(Action.REFUSE, invite.id())))));
        }
        for (QuestOffer offer : shown.quests()) {
            String id = offer.quest().id();
            list.add(new Entry(offer.quest().title(), text("quest_from", offer.from()), null, List.of(
                    new Choice(yes, () -> PartyClient.act(Action.JOIN, id)), new Choice(no, () -> PartyClient.act(Action.DECLINE, id)))));
        }
        boolean full = shown.members().size() >= Party.MAX_MEMBERS;
        minecraft.getConnection().getOnlinePlayers().stream().filter(info -> !info.getProfile().getId().equals(minecraft.player.getUUID())
                        && shown.members().stream().noneMatch(member -> member.id().equals(info.getProfile().getId()))
                        && shown.invites().stream().noneMatch(invite -> invite.id().equals(info.getProfile().getId())))
                .sorted(Comparator.comparing((PlayerInfo info) -> info.getProfile().getName(), String.CASE_INSENSITIVE_ORDER)).forEach(info -> {
                    UUID id = info.getProfile().getId();
                    list.add(new Entry(Component.literal(info.getProfile().getName()), text("online"), id,
                            full ? List.of() : List.of(new Choice(Component.literal("+"), () -> PartyClient.act(Action.INVITE, id)))));
                });
        return list;
    }

    @Override
    public void tick() {
        // As telas do mod só refazem os botões quando algo que eles usam muda; a vida muda o tempo todo e não conta.
        PartyPayload now = PartyClient.party();
        boolean same = now.leader().equals(shown.leader()) && now.friendlyFire() == shown.friendlyFire() && now.invites().equals(shown.invites())
                && now.quests().equals(shown.quests()) && ids(now).equals(ids(shown));
        shown = now;
        if (!same || entries().size() != entries.size()) {
            rebuildWidgets();
        }
    }

    private static List<UUID> ids(PartyPayload party) {
        return party.members().stream().map(Member::id).toList();
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        Ui.panel(graphics, left, top, WIDTH, HEIGHT);
        List<Member> members = shown.members();
        graphics.drawString(font, members.isEmpty() ? title : text("count", members.size(), Party.MAX_MEMBERS), left + 10, top + 11, Ui.GOLD);
        graphics.drawString(font, text("invite"), left + MIDDLE + 4, top + 11, Ui.GOLD);
        graphics.fill(left + MIDDLE - 2, top + 10, left + MIDDLE - 1, top + HEIGHT - 10, Ui.PANEL_LIGHT);
        if (members.isEmpty()) {
            int y = top + TOP + 4;
            for (var line : font.split(text("alone"), MIDDLE - 22)) {
                graphics.drawString(font, line, left + 10, y, Ui.TEXT_DIM);
                y += 10;
            }
        }
        for (int i = 0; i < members.size(); i++) {
            drawMember(graphics, members.get(i), left + 8, top + TOP + i * ROW, MIDDLE - 14);
        }
        for (int i = 0; i < ROWS && i + scroll < entries.size(); i++) {
            drawEntry(graphics, entries.get(i + scroll), left + MIDDLE + 3, top + TOP + i * ROW, WIDTH - MIDDLE - 11);
        }
        if (entries.isEmpty()) {
            int y = top + TOP + 4;
            for (var line : font.split(text("nobody"), WIDTH - MIDDLE - 14)) {
                graphics.drawString(font, line, left + MIDDLE + 4, y, Ui.TEXT_DIM);
                y += 10;
            }
        }
    }

    private void drawMember(GuiGraphics graphics, Member member, int x, int y, int span) {
        boolean leads = member.id().equals(shown.leader());
        graphics.fill(x, y, x + span, y + ROW - 2, Ui.PANEL_DEEP);
        graphics.renderOutline(x, y, span, ROW - 2, leads ? Ui.GOLD_DARK : Ui.PANEL_LIGHT);
        PlayerFaceRenderer.draw(graphics, PartyClient.skin(member.id()), x + 4, y + 4, 16);
        graphics.drawString(font, font.plainSubstrByWidth(member.name(), 92), x + 24, y + 2, leads ? Ui.GOLD : member.online() ? Ui.TEXT : Ui.TEXT_DIM);
        if (!member.online()) {
            graphics.drawString(font, text("offline"), x + 24, y + 14, Ui.TEXT_DIM);
            return;
        }
        graphics.drawString(font, text("level", member.level(), GuildRank.values()[member.rank()].name()), x + 24, y + 11, Ui.TEXT_DIM);
        float share = (float) member.place().health() / member.place().maxHealth();
        Ui.bar(graphics, x + 24, y + 20, 92, 4, share, PartyHud.color(share));
    }

    private void drawEntry(GuiGraphics graphics, Entry entry, int x, int y, int span) {
        graphics.fill(x, y, x + span, y + ROW - 2, Ui.PANEL_DEEP);
        graphics.renderOutline(x, y, span, ROW - 2, entry.choices.size() > 1 ? Ui.GREEN : Ui.PANEL_LIGHT);
        int start = x + 4;
        if (entry.face != null) {
            PlayerFaceRenderer.draw(graphics, PartyClient.skin(entry.face), x + 4, y + 6, 12);
            start += 15;
        }
        int room = x + span - start - entry.choices.size() * 18 - 4;
        fit(graphics, entry.title, start, y + 4, room, Ui.TEXT);
        fit(graphics, entry.detail, start, y + 14, room, Ui.TEXT_DIM);
    }

    /** Um texto comprido encolhe até caber. */
    private void fit(GuiGraphics graphics, Component text, int x, int y, int room, int color) {
        float scale = Math.min(1, (float) room / Math.max(1, font.width(text)));
        graphics.pose().pushPose();
        graphics.pose().translate(x, y + 4 * (1 - scale), 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, text, 0, 0, color);
        graphics.pose().popPose();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll -= (int) Math.signum(scrollY);
        rebuildWidgets();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (PartyClient.KEY.matches(key, scan)) {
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
