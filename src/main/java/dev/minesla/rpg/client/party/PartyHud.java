package dev.minesla.rpg.client.party;

import dev.minesla.rpg.client.ClientConfig;
import dev.minesla.rpg.client.Ui;
import dev.minesla.rpg.network.PartyPayload.Member;
import dev.minesla.rpg.network.PartyPayload.Place;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/** A vida dos amigos do grupo, embaixo do nível, no canto esquerdo. */
public final class PartyHud implements LayeredDraw.Layer {
    private static final int LEFT = 6;
    private static final int TOP = 42;
    private static final int ROW = 23;
    private static final int FACE = 16;
    private static final int BAR = 78;
    /** Perto assim, a seta e a distância só atrapalham. */
    private static final int CLOSE = 12;
    /** Da frente, no sentido do relógio. */
    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
    private static final int GRAY = 0xFF8A8596;

    @Override
    public void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || !PartyClient.inParty() || minecraft.options.hideGui || minecraft.getDebugOverlay().showDebugScreen()
                || !ClientConfig.PARTY_HEALTH.get()) {
            return;
        }
        int y = TOP;
        for (Member mate : PartyClient.mates()) {
            draw(graphics, minecraft.font, player, mate, y);
            y += ROW;
        }
    }

    private static void draw(GuiGraphics graphics, Font font, LocalPlayer player, Member mate, int y) {
        Place place = mate.place();
        boolean down = mate.online() && place.health() == 0;
        graphics.fill(LEFT - 1, y - 1, LEFT + FACE + 1, y + FACE + 1, mate.id().equals(PartyClient.party().leader()) ? Ui.GOLD : 0xFF000000);
        if (!mate.online() || down) {
            graphics.setColor(0.4F, 0.4F, 0.4F, 1);
        }
        PlayerFaceRenderer.draw(graphics, PartyClient.skin(mate.id()), LEFT, y, FACE);
        graphics.setColor(1, 1, 1, 1);
        int x = LEFT + FACE + 4;
        graphics.drawString(font, font.plainSubstrByWidth(mate.name(), BAR), x, y - 1, mate.online() ? Ui.TEXT : GRAY);
        if (!mate.online()) {
            graphics.drawString(font, Component.translatable("gui.minesla.party.offline"), x, y + 9, GRAY);
            return;
        }
        Ui.bar(graphics, x, y + 8, BAR, 10, (float) place.health() / place.maxHealth(), color((float) place.health() / place.maxHealth()));
        Component health = down ? Component.translatable("gui.minesla.party.down") : Component.literal(place.health() + "/" + place.maxHealth());
        graphics.drawString(font, health, x + (BAR - font.width(health)) / 2, y + 9, down ? 0xFFFF6A5A : 0xFFFFFFFF);
        graphics.drawString(font, where(player, place), x + BAR + 4, y + 9, Ui.TEXT_DIM);
    }

    static int color(float share) {
        return share > 0.5F ? 0xFF3FA34D : share > 0.25F ? 0xFFC99A2E : 0xFFC0392B;
    }

    /** A distância e uma seta que gira com o olhar; em outro mundo, o nome dele. */
    static Component where(LocalPlayer player, Place place) {
        if (!player.level().dimension().location().equals(place.dimension())) {
            return Component.translatableWithFallback("dimension.minesla." + place.dimension().getPath(), place.dimension().getPath());
        }
        double x = place.x() + 2 - player.getX();
        double z = place.z() + 2 - player.getZ();
        int distance = (int) Math.hypot(x, z);
        if (distance < CLOSE) {
            return Component.empty();
        }
        double turn = Math.toDegrees(Math.atan2(-x, z)) - player.getYRot();
        return Component.literal(ARROWS[Math.floorMod((int) Math.round(turn / 45), 8)] + " " + distance + " m");
    }
}
