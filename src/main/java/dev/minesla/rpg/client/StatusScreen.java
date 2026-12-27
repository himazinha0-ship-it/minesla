package dev.minesla.rpg.client;

import dev.minesla.rpg.artifact.ArtifactStat;
import dev.minesla.rpg.network.OpenArtifactsPayload;
import dev.minesla.rpg.network.SpendPointsPayload;
import dev.minesla.rpg.registry.ModAttributes;
import dev.minesla.rpg.stats.PlayerStats;
import dev.minesla.rpg.stats.Stat;
import dev.minesla.rpg.stats.StatService;
import dev.minesla.rpg.client.kingdom.TitleScreen;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** Tela de status: os pontos ficam pendentes até o jogador confirmar. */
public final class StatusScreen extends Screen {
    private static final int WIDTH = 304;
    private static final int HEIGHT = 226;
    private static final int LEFT_COLUMN = 92;
    private static final int ROW_HEIGHT = 25;
    private static final int ROWS_TOP = 28;
    private static final int SHIFT_AMOUNT = 10;

    private final Map<Stat, Integer> pending = new EnumMap<>(Stat.class);
    private int left;
    private int top;

    public StatusScreen() {
        super(Component.translatable("gui.minesla.status"));
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        for (Stat stat : Stat.values()) {
            int y = rowY(stat) + 4;
            addRenderableWidget(new UiButton(left + WIDTH - 42, y, 16, 16, Component.literal("-"),
                    () -> change(stat, -1), () -> pending(stat) > 0));
            addRenderableWidget(new UiButton(left + WIDTH - 24, y, 16, 16, Component.literal("+"),
                    () -> change(stat, 1), () -> room(stat) > 0));
        }
        addRenderableWidget(new UiButton(left + LEFT_COLUMN + 6, top + HEIGHT - 25, 96, 18,
                Component.translatable("gui.minesla.confirm"), this::confirm, () -> pendingTotal() > 0));
        addRenderableWidget(new UiButton(left + WIDTH - 104, top + HEIGHT - 25, 96, 18,
                Component.translatable("gui.minesla.undo"), pending::clear, () -> pendingTotal() > 0));
        addRenderableWidget(new UiButton(left + 8, top + HEIGHT - 37, LEFT_COLUMN - 10, 14, Component.translatable("gui.minesla.titles"),
                () -> minecraft.setScreen(new TitleScreen(this)), () -> true));
        addRenderableWidget(new UiButton(left + 8, top + HEIGHT - 20, LEFT_COLUMN - 10, 14, Component.translatable("gui.minesla.artifacts"),
                () -> PacketDistributor.sendToServer(new OpenArtifactsPayload()), () -> true));
    }

    private int rowY(Stat stat) {
        return top + ROWS_TOP + stat.ordinal() * ROW_HEIGHT;
    }

    private PlayerStats stats() {
        return StatService.get(minecraft.player);
    }

    private int pending(Stat stat) {
        return pending.getOrDefault(stat, 0);
    }

    private int pendingTotal() {
        return pending.values().stream().mapToInt(Integer::intValue).sum();
    }

    private int remaining() {
        return stats().freePoints() - pendingTotal();
    }

    /** Quantos pontos ainda cabem neste atributo. */
    private int room(Stat stat) {
        return Math.min(remaining(), Stat.MAX_POINTS - stats().points(stat) - pending(stat));
    }

    private void change(Stat stat, int direction) {
        int amount = hasShiftDown() ? SHIFT_AMOUNT : 1;
        int delta = direction > 0 ? Math.min(amount, room(stat)) : -Math.min(amount, pending(stat));
        pending.merge(stat, delta, Integer::sum);
    }

    private void confirm() {
        PacketDistributor.sendToServer(new SpendPointsPayload(Map.copyOf(pending)));
        pending.clear();
    }

    @Override
    public void tick() {
        // O progresso pode mudar com a tela aberta, por exemplo por um comando.
        if (remaining() < 0) {
            pending.clear();
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        PlayerStats stats = stats();
        Ui.panel(graphics, left, top, WIDTH, HEIGHT);
        graphics.drawCenteredString(font, title, left + LEFT_COLUMN + (WIDTH - LEFT_COLUMN) / 2, top + 11, Ui.GOLD);
        renderCharacter(graphics, stats, mouseX, mouseY);
        for (Stat stat : Stat.values()) {
            renderRow(graphics, stats, stat, mouseX, mouseY);
        }
        renderCritical(graphics, mouseX, mouseY);
    }

    private void renderCharacter(GuiGraphics graphics, PlayerStats stats, int mouseX, int mouseY) {
        int x = left + 8;
        int right = left + LEFT_COLUMN - 2;
        int center = (x + right) / 2;
        graphics.fill(x, top + 10, right, top + 122, Ui.PANEL_DEEP);
        graphics.renderOutline(x, top + 10, right - x, 112, Ui.GOLD_DARK);
        InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, x + 1, top + 14, right - 1, top + 120,
                45, 0.0625F, mouseX, mouseY, minecraft.player);
        graphics.drawCenteredString(font, Component.translatable("gui.minesla.level", stats.level()), center, top + 128, Ui.GOLD);
        Ui.bar(graphics, x, top + 140, right - x, 7, LevelHud.xpFraction(stats), Ui.XP);
        Component xp = stats.isMaxLevel() ? Component.translatable("gui.minesla.max_level")
                : Component.literal(stats.xp() + " / " + PlayerStats.xpToNext(stats.level()) + " XP");
        graphics.drawCenteredString(font, xp, center, top + 151, Ui.TEXT_DIM);
        int free = remaining();
        graphics.drawCenteredString(font, Component.translatable("gui.minesla.points"), center, top + 164, Ui.TEXT_DIM);
        graphics.drawCenteredString(font, String.valueOf(free), center, top + 175, free > 0 ? Ui.GREEN : Ui.TEXT);
    }

    /** Só artefatos mudam o crítico, então ele não tem botões. */
    private void renderCritical(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = left + LEFT_COLUMN + 6;
        int y = top + ROWS_TOP + Stat.values().length * ROW_HEIGHT;
        int right = left + WIDTH - 8;
        boolean hovered = mouseX >= x && mouseX < right && mouseY >= y && mouseY < y + 16;
        graphics.fill(x, y, right, y + 16, hovered ? Ui.PANEL_LIGHT : Ui.PANEL_DEEP);
        Component chance = Component.translatable("gui.minesla.crit_chance",
                ArtifactStat.number(minecraft.player.getAttributeValue(ModAttributes.CRIT_CHANCE) * 100));
        Component damage = Component.translatable("gui.minesla.crit_damage",
                ArtifactStat.number(minecraft.player.getAttributeValue(ModAttributes.CRIT_DAMAGE) * 100));
        graphics.drawString(font, chance, x + 5, y + 4, Ui.GOLD);
        graphics.drawString(font, damage, right - 5 - font.width(damage), y + 4, Ui.GOLD);
        if (hovered) {
            setTooltipForNextRenderPass(font.split(Component.translatable("gui.minesla.crit.desc"), 190));
        }
    }

    private void renderRow(GuiGraphics graphics, PlayerStats stats, Stat stat, int mouseX, int mouseY) {
        int x = left + LEFT_COLUMN + 6;
        int y = rowY(stat);
        int rowRight = left + WIDTH - 46;
        boolean hovered = mouseX >= x && mouseX < rowRight && mouseY >= y && mouseY < y + ROW_HEIGHT - 1;
        graphics.fill(x, y, rowRight, y + ROW_HEIGHT - 2, hovered ? Ui.PANEL_LIGHT : Ui.PANEL_DEEP);
        graphics.blit(stat.icon(), x + 3, y + 3, 0, 0, 16, 16, 16, 16);

        int points = stats.points(stat);
        int extra = pending(stat);
        String value = (points + extra) + "/" + Stat.MAX_POINTS;
        graphics.drawString(font, stat.displayName(), x + 23, y + 3, Ui.TEXT);
        int honor = (int) Math.round(StatService.honor(minecraft.player, stat) * 100);
        if (honor > 0) {
            // O rank da guilda e o título em uso, por cima dos pontos.
            graphics.drawString(font, "+" + honor + "%", x + 27 + font.width(stat.displayName()), y + 3, Ui.GREEN);
        }
        graphics.drawString(font, value, rowRight - 4 - font.width(value), y + 3, extra > 0 ? Ui.GREEN : Ui.GOLD);
        graphics.drawString(font, stat.effect(points + extra), x + 23, y + 13, extra > 0 ? Ui.GREEN : Ui.TEXT_DIM);
        if (hovered) {
            setTooltipForNextRenderPass(font.split(stat.description(), 190));
        }
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (MineslaClient.STATUS_KEY.matches(key, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
