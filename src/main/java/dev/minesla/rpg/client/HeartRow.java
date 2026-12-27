package dev.minesla.rpg.client;

import dev.minesla.rpg.Minesla;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A vida do jogador em uma única fileira de 10 corações. Cada fileira cheia é uma camada de outra cor por cima da anterior,
 * então a vida desce cor por cor. As contas são em meios corações, como no jogo.
 */
public final class HeartRow {
    private static final int SLOTS = 10;
    public static final int LAYER = SLOTS * 2;
    /** Da segunda camada em diante; a primeira é o coração do jogo. Os nomes são os das imagens de {@code gerar_texturas.py}. */
    private static final String[] COLORS = {"orange", "green", "blue", "purple", "pink", "teal", "white"};
    private static final int WAVE_TICKS = 25;

    private static final RandomSource RANDOM = RandomSource.create();

    private HeartRow() {}

    /** A camada do topo: 0 para até 10 corações, 1 para até 20 e assim por diante. */
    public static int topLayer(int health) {
        return Math.max(0, health - 1) / LAYER;
    }

    /** Quanto do coração {@code slot} a camada preenche: 0, 1 (meio) ou 2. */
    public static int filled(int health, int layer, int slot) {
        return Mth.clamp(health - layer * LAYER - slot * 2, 0, 2);
    }

    /** O lugar do primeiro coração de absorção: depois dos vazios se tudo couber na fileira, senão logo depois da vida. */
    public static int absorptionStart(int health, int maxHealth, int absorption) {
        int containers = Mth.positiveCeilDiv(maxHealth, 2);
        return containers + Mth.positiveCeilDiv(absorption, 2) <= SLOTS ? containers : Mth.positiveCeilDiv(health, 2);
    }

    /** O que a absorção mostra no coração {@code slot}: 0, 1 ou 2. Mais de 10 corações dão a volta, e o último a sair aparece. */
    public static int absorbed(int start, int absorption, int slot) {
        int index = Math.floorMod(slot - start, SLOTS);
        return Mth.clamp(absorption - index * 2, 0, 2);
    }

    /** @param shown a vida antes do último golpe, que pisca por um instante */
    public static void render(GuiGraphics graphics, Player player, int x, int y, float maxHealth, int health, int shown, int absorption,
            boolean blink, int ticks) {
        Gui.HeartType look = look(player);
        boolean hardcore = player.level().getLevelData().isHardcore();
        int max = Mth.ceil(maxHealth);
        int layer = topLayer(health);
        int containers = Math.min(SLOTS, Mth.positiveCeilDiv(max, 2));
        int start = absorptionStart(health, max, absorption);
        // A onda da regeneração do jogo percorre todos os corações; aqui são sempre 10.
        int wave = player.hasEffect(MobEffects.REGENERATION) ? ticks % WAVE_TICKS : -1;
        RANDOM.setSeed(ticks * 312871L);
        for (int slot = SLOTS - 1; slot >= 0; slot--) {
            int gold = absorbed(start, absorption, slot);
            if (slot >= containers && gold == 0) {
                continue;
            }
            int left = x + slot * 8;
            int top = y - (slot == wave && slot < containers ? 2 : 0) + (health + absorption <= 4 ? RANDOM.nextInt(2) : 0);
            int filled = filled(health, layer, slot);
            heart(graphics, Gui.HeartType.CONTAINER.getSprite(hardcore, false, blink), left, top);
            if (layer > 0 && filled < 2) {
                heart(graphics, sprite(layer - 1, Gui.HeartType.NORMAL, hardcore, false), left, top);
            }
            int lost = blink ? filled(shown, layer, slot) : 0;
            if (lost > filled) {
                heart(graphics, look.getSprite(hardcore, lost == 1, true), left, top);
            }
            if (filled > 0) {
                heart(graphics, sprite(layer, look, hardcore, filled == 1), left, top);
            }
            if (gold > 0) {
                Gui.HeartType type = look == Gui.HeartType.WITHERED ? look : Gui.HeartType.ABSORBING;
                heart(graphics, type.getSprite(hardcore, gold == 1, false), left, top);
            }
        }
        numbers(graphics, player, health, max, x, y);
    }

    /** Com mais de uma camada, as cores já não dizem quanto falta: o número fica ao lado, ou por cima se a mana ocupa aquele canto. */
    private static void numbers(GuiGraphics graphics, Player player, int health, int max, int x, int y) {
        if (max <= LAYER || !ClientConfig.HEALTH_NUMBERS.get()) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        String text = health + "/" + max;
        int left = player.getMainArm() == HumanoidArm.RIGHT ? x - 4 - font.width(text) : x + (SLOTS * 8 + 1 - font.width(text)) / 2;
        for (int side = -1; side <= 1; side += 2) {
            graphics.drawString(font, text, left + side, y + 1, 0xFF000000, false);
            graphics.drawString(font, text, left, y + 1 + side, 0xFF000000, false);
        }
        graphics.drawString(font, text, left, y + 1, 0xFFFFFFFF, false);
    }

    /** Veneno, decomposição e frio trocam a cor da camada do topo; a de baixo continua com a dela. */
    private static ResourceLocation sprite(int layer, Gui.HeartType look, boolean hardcore, boolean half) {
        if (layer == 0 || look != Gui.HeartType.NORMAL) {
            return look.getSprite(hardcore, half, false);
        }
        return Minesla.id("hud/heart/" + COLORS[(layer - 1) % COLORS.length] + (hardcore ? "_hardcore" : "") + (half ? "_half" : "_full"));
    }

    private static Gui.HeartType look(Player player) {
        Gui.HeartType type = player.hasEffect(MobEffects.POISON) ? Gui.HeartType.POISIONED
                : player.hasEffect(MobEffects.WITHER) ? Gui.HeartType.WITHERED
                : player.isFullyFrozen() ? Gui.HeartType.FROZEN : Gui.HeartType.NORMAL;
        return EventHooks.firePlayerHeartTypeEvent(player, type);
    }

    private static void heart(GuiGraphics graphics, ResourceLocation sprite, int x, int y) {
        graphics.blitSprite(sprite, x, y, 9, 9);
    }
}
