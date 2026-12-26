package dev.minesla.rpg.client;

import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/** Botão das telas do mod. Fica apagado enquanto {@code enabled} for falso. */
public final class UiButton extends AbstractButton {
    private final Runnable action;
    private final BooleanSupplier enabled;

    public UiButton(int x, int y, int width, int height, Component label, Runnable action,
            BooleanSupplier enabled) {
        super(x, y, width, height, label);
        this.action = action;
        this.enabled = enabled;
    }

    @Override
    public void onPress() {
        action.run();
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        active = enabled.getAsBoolean();
        boolean highlighted = active && isHoveredOrFocused();
        graphics.fill(getX(), getY(), getX() + width, getY() + height, highlighted ? Ui.GOLD_DARK : Ui.PANEL_LIGHT);
        graphics.renderOutline(getX(), getY(), width, height, active ? Ui.GOLD : 0xFF4A4458);
        Font font = Minecraft.getInstance().font;
        // Um texto comprido encolhe até caber.
        float scale = Math.min(1, (width - 6F) / Math.max(1, font.width(getMessage())));
        graphics.pose().pushPose();
        graphics.pose().translate(getX() + width / 2F, getY() + height / 2F, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawCenteredString(font, getMessage(), 0, -4, active ? Ui.TEXT : 0xFF6E687C);
        graphics.pose().popPose();
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
