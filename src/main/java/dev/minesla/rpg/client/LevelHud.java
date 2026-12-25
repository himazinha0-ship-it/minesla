package dev.minesla.rpg.client;

import dev.minesla.rpg.stats.PlayerStats;
import dev.minesla.rpg.stats.StatService;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/** Nível e XP no canto superior esquerdo, com o último ganho aparecendo por um instante. */
final class LevelHud implements LayeredDraw.Layer {
    private static final int GAIN_TICKS = 40;
    private static final int LOGIN_GRACE_TICKS = 40;
    private static final int BAR_WIDTH = 80;

    private PlayerStats last = PlayerStats.NEW;
    private int gain;
    private int gainTicks;

    void tick() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            gainTicks = 0;
            return;
        }
        PlayerStats now = StatService.get(player);
        if (gainTicks > 0) {
            gainTicks--;
        }
        int gained = xpBetween(last, now);
        // Ao entrar no mundo, o progresso salvo chega de uma vez: isso não é um ganho.
        if (gained > 0 && player.tickCount > LOGIN_GRACE_TICKS) {
            gain = gainTicks > 0 ? gain + gained : gained;
            gainTicks = GAIN_TICKS;
        }
        last = now;
    }

    private static int xpBetween(PlayerStats from, PlayerStats to) {
        int total = to.xp() - from.xp();
        for (int level = from.level(); level < to.level(); level++) {
            total += PlayerStats.xpToNext(level);
        }
        return total;
    }

    @Override
    public void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.options.hideGui || minecraft.player.isSpectator()
                || minecraft.getDebugOverlay().showDebugScreen()) {
            return;
        }
        PlayerStats stats = StatService.get(minecraft.player);
        int x = 6;
        int y = 6;
        graphics.drawString(minecraft.font, Component.translatable("gui.minesla.level", stats.level()), x, y, Ui.GOLD);
        Ui.bar(graphics, x, y + 11, BAR_WIDTH, 5, xpFraction(stats), Ui.XP);
        if (stats.freePoints() > 0) {
            graphics.drawString(minecraft.font, Component.translatable("gui.minesla.hud.points", stats.freePoints(),
                    MineslaClient.STATUS_KEY.getTranslatedKeyMessage()), x, y + 20, Ui.TEXT);
        }
        if (gainTicks > 0) {
            int alpha = Math.min(255, gainTicks * 16);
            // O jogo desenha textos com alfa abaixo de 4 como opacos.
            if (alpha > 4) {
                graphics.drawString(minecraft.font, "+" + gain + " XP", x + BAR_WIDTH + 5, y + 9,
                        alpha << 24 | Ui.XP & 0xFFFFFF);
            }
        }
    }

    static float xpFraction(PlayerStats stats) {
        return stats.isMaxLevel() ? 1.0F : (float) stats.xp() / PlayerStats.xpToNext(stats.level());
    }
}
