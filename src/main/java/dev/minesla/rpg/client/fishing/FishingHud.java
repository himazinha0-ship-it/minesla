package dev.minesla.rpg.client.fishing;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.client.Ui;
import dev.minesla.rpg.fishing.Angling.Look;
import dev.minesla.rpg.fishing.FishingGame;
import dev.minesla.rpg.network.FishingEndPayload;
import dev.minesla.rpg.network.FishingStartPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** O minigame da pesca: segure o botão de usar para levar a barra para a direita e mantenha o peixe dentro dela. */
public final class FishingHud implements LayeredDraw.Layer {
    /** Por quantos ticks ainda aparece a mensagem acima da hotbar. */
    public interface MessageTime {
        int minesla$messageTime();
    }

    /** A largura da hotbar. */
    private static final int WIDTH = 182;
    private static final int HEIGHT = 16;
    private static final int EDGE = 3;
    private static final int INNER = WIDTH - 2 * EDGE;
    private static final int GREEN = 0xFF6BE070;
    private static final int RED = 0xFFE05038;
    private static final int YELLOW = 0xFFF0C840;
    /** Por quanto tempo a barra ainda aparece depois do fim. */
    private static final int FAREWELL = 14;
    private static final int HELP_TICKS = 70;

    private static @Nullable FishingStartPayload start;
    private static @Nullable FishingGame game;
    private static final List<Integer> TOGGLES = new ArrayList<>();
    private static boolean held;
    /** O botão ainda está apertado desde o fim: sem isto, a vara seria lançada de novo sozinha. */
    private static boolean waitingRelease;
    private static int farewell;
    private static int lost;
    private static float lastBar;
    private static float lastFish;
    private static float lastProgress;

    public static void onStart(FishingStartPayload payload) {
        start = payload;
        game = new FishingGame(payload.seed(), payload.rules());
        TOGGLES.clear();
        held = false;
        farewell = 0;
        lost = 0;
        remember();
    }

    /** A partida em andamento, ou {@code null}. */
    public static @Nullable FishingGame game() {
        return game != null && farewell == 0 ? game : null;
    }

    private static void remember() {
        lastBar = game.bar();
        lastFish = game.fish();
        lastProgress = game.progress();
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        boolean down = minecraft.screen == null && minecraft.options.keyUse.isDown();
        waitingRelease &= down;
        if (game == null || minecraft.isPaused()) {
            return;
        }
        if (minecraft.player == null) {
            game = null;
            return;
        }
        remember();
        if (farewell > 0) {
            if (--farewell == 0) {
                game = null;
            }
            return;
        }
        // Trocar de item ou se afastar recolhe a linha, e a partida acaba. A folga é para a boia chegar pela rede.
        lost = minecraft.player.fishing == null ? lost + 1 : 0;
        if (lost > 5) {
            game = null;
            return;
        }
        if (down != held) {
            held = down;
            TOGGLES.add(game.tick());
        }
        game.step(held);
        if (game.isOn() && game.tick() % 5 == 0) {
            minecraft.player.playSound(SoundEvents.FISHING_BOBBER_RETRIEVE, 0.12F, 0.8F + game.progress());
        }
        if (game.state() != FishingGame.State.PLAYING) {
            PacketDistributor.sendToServer(new FishingEndPayload(start.id(), List.copyOf(TOGGLES)));
            farewell = FAREWELL;
            waitingRelease = down;
        }
    }

    /** Durante a partida, os botões do mouse são só dela. */
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        if (game() != null || waitingRelease && event.isUseItem()) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    @Override
    public void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        if (game == null || start == null || minecraft.options.hideGui || minecraft.player == null) {
            return;
        }
        // O resultado sai no mesmo lugar, como mensagem do jogo.
        if (farewell > 0 && ((MessageTime) minecraft.gui).minesla$messageTime() > 0) {
            return;
        }
        float partial = farewell > 0 ? 1 : delta.getGameTimeDeltaPartialTick(false);
        int x = graphics.guiWidth() / 2 - WIDTH / 2;
        // Logo acima da hotbar e das fileiras de vida e fome, que variam de altura.
        int y = graphics.guiHeight() - Math.max(minecraft.gui.leftHeight, minecraft.gui.rightHeight) - HEIGHT - 9;
        boolean on = game.isOn();
        // O peixe fora da barra puxa a linha: a moldura treme de leve.
        if (!on && farewell == 0 && game.tick() > 10) {
            x += Math.round(Mth.sin((game.tick() + partial) * 2.4F));
        }
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 100);
        frame(graphics, x, y, minecraft.level.dimension());
        float bar = Mth.lerp(partial, lastBar, game.bar());
        player(graphics, x + EDGE, y + EDGE, bar, on);
        icon(graphics, x + EDGE, y + HEIGHT / 2, Mth.lerp(partial, lastFish, game.fish()), partial);
        progress(graphics, x, y + HEIGHT + 1, Mth.lerp(partial, lastProgress, game.progress()));
        Component text = caption(minecraft);
        graphics.drawCenteredString(minecraft.font, text, graphics.guiWidth() / 2, y - 11, color(start.look()));
        graphics.pose().popPose();
    }

    private static Component caption(Minecraft minecraft) {
        if (farewell > 0) {
            return Component.translatable(game.state() == FishingGame.State.WON ? "gui.minesla.fishing.won" : "gui.minesla.fishing.lost");
        }
        return game.tick() < HELP_TICKS && start.look() != Look.BOSS ? Component.translatable("gui.minesla.fishing.help", minecraft.options.keyUse.getTranslatedKeyMessage())
                : Component.translatable("gui.minesla.fishing.look." + start.look().name().toLowerCase(Locale.ROOT));
    }

    private static void frame(GuiGraphics graphics, int x, int y, net.minecraft.resources.ResourceKey<Level> dimension) {
        graphics.fill(x - 1, y - 1, x + WIDTH + 1, y + HEIGHT + 6, 0xC0000000);
        graphics.fill(x, y, x + WIDTH, y + HEIGHT, Ui.GOLD_DARK);
        graphics.fill(x + 1, y + 1, x + WIDTH - 1, y + HEIGHT - 1, Ui.GOLD);
        graphics.fill(x + 2, y + 2, x + WIDTH - 2, y + HEIGHT - 2, 0xFF1A1424);
        int top = dimension == Level.NETHER ? 0xFFB8400C : dimension == Level.END ? 0xFF4A3478 : 0xFF2C7CA8;
        int bottom = dimension == Level.NETHER ? 0xFF4A1006 : dimension == Level.END ? 0xFF1A1034 : 0xFF0C2C50;
        graphics.fillGradient(x + EDGE, y + EDGE, x + WIDTH - EDGE, y + HEIGHT - EDGE, top, bottom);
    }

    private static void player(GuiGraphics graphics, int x, int y, float bar, boolean on) {
        int from = x + Math.round(bar * INNER);
        int to = Math.min(x + INNER, from + Math.round(game.rules().bar() * INNER));
        int height = HEIGHT - 2 * EDGE;
        int color = on ? GREEN : YELLOW;
        graphics.fill(from, y, to, y + height, FastColor.ARGB32.color(on ? 150 : 90, color));
        graphics.fill(from, y, to, y + 1, color);
        graphics.fill(from, y + height - 1, to, y + height, color);
        graphics.fill(from, y, from + 2, y + height, color);
        graphics.fill(to - 2, y, to, y + height, color);
    }

    private static void icon(GuiGraphics graphics, int x, int middle, float at, float partial) {
        ResourceLocation texture = Minesla.id("textures/gui/fishing/" + start.look().name().toLowerCase(Locale.ROOT) + ".png");
        float bob = Mth.sin((game.tick() + partial) * 0.4F) * 0.8F;
        graphics.pose().pushPose();
        graphics.pose().translate(x + at * INNER, middle + bob, 0);
        // Vira para o lado em que está nadando. Um espelho daria a volta nos vértices, então a textura é lida ao contrário.
        boolean right = game.fish() > lastFish;
        graphics.blit(texture, -8, -8, 16, 16, right ? 16 : 0, 0, right ? -16 : 16, 16, 16, 16);
        graphics.pose().popPose();
    }

    private static void progress(GuiGraphics graphics, int x, int y, float progress) {
        graphics.fill(x, y, x + WIDTH, y + 4, 0xFF1A1424);
        int color = progress < 0.5F ? FastColor.ARGB32.lerp(progress * 2, RED, YELLOW) : FastColor.ARGB32.lerp(progress * 2 - 1, YELLOW, GREEN);
        graphics.fill(x, y, x + Math.round(WIDTH * progress), y + 4, color);
        graphics.fill(x, y, x + Math.round(WIDTH * progress), y + 1, 0x60FFFFFF);
    }

    private static int color(Look look) {
        return switch (look) {
            case COMMON -> Ui.TEXT;
            case UNCOMMON -> 0xFFFFFF55;
            case RARE -> 0xFF55FFFF;
            case LEGENDARY -> 0xFFFF77FF;
            case TREASURE -> Ui.GOLD;
            case BOSS -> 0xFFFF5A4A;
        };
    }
}
