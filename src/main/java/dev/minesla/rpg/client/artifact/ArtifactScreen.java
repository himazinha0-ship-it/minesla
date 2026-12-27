package dev.minesla.rpg.client.artifact;

import dev.minesla.rpg.artifact.Artifact;
import dev.minesla.rpg.artifact.ArtifactItem;
import dev.minesla.rpg.artifact.ArtifactMenu;
import dev.minesla.rpg.artifact.ArtifactSet;
import dev.minesla.rpg.artifact.ArtifactSlot;
import dev.minesla.rpg.artifact.Artifacts;
import dev.minesla.rpg.client.MineslaClient;
import dev.minesla.rpg.client.Ui;
import dev.minesla.rpg.client.UiButton;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** À esquerda, os cinco lugares; à direita, o artefato escolhido; embaixo, o inventário e a melhoria. */
public final class ArtifactScreen extends AbstractContainerScreen<ArtifactMenu> {
    private static final int LEFT = 8;
    private static final int LIST_RIGHT = 175;
    private static final int DETAIL = 183;
    private static final int SLOT_EDGE = 0xFF4A4458;

    public ArtifactScreen(ArtifactMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 342;
        imageHeight = 240;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(new UiButton(leftPos + DETAIL, topPos + ArtifactMenu.TRAY_TOP + 38, 74, 16,
                Component.translatable("gui.minesla.artifacts.feed"), () -> press(ArtifactMenu.FEED), () -> canGrow() && menu.trayWorth() > 0));
        addRenderableWidget(new UiButton(leftPos + DETAIL + 78, topPos + ArtifactMenu.TRAY_TOP + 38, 74, 16,
                Component.translatable("gui.minesla.artifacts.spend_xp"), () -> press(ArtifactMenu.SPEND_XP),
                () -> canGrow() && (minecraft.player.getAbilities().instabuild || ArtifactMenu.experience(minecraft.player) > 0)));
    }

    private void press(int button) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
    }

    private ItemStack chosen() {
        return menu.worn(menu.selected());
    }

    private boolean canGrow() {
        Artifact artifact = ArtifactItem.data(chosen());
        return artifact != null && !artifact.isMaxLevel();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        ArtifactSet set = setAt(mouseX, mouseY);
        if (set != null && menu.getCarried().isEmpty()) {
            List<Component> lines = new ArrayList<>();
            int pieces = Artifacts.pieces(menu.worn(), set);
            lines.add(ArtifactTooltip.setName(set, pieces));
            ArtifactTooltip.addBonuses(lines, set, pieces);
            graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Os textos são desenhados com o fundo.
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        Ui.panel(graphics, leftPos, topPos, imageWidth, imageHeight);
        graphics.drawString(font, title, leftPos + LEFT + 2, topPos + 9, Ui.GOLD);
        for (Slot slot : menu.slots) {
            int x = leftPos + slot.x - 1;
            int y = topPos + slot.y - 1;
            graphics.fill(x, y, x + 18, y + 18, Ui.PANEL_DEEP);
            graphics.renderOutline(x, y, 18, 18, SLOT_EDGE);
        }
        for (ArtifactSlot place : ArtifactSlot.values()) {
            row(graphics, place, mouseX, mouseY);
        }
        sets(graphics);
        detail(graphics);
        growth(graphics);
    }

    private int rowTop(ArtifactSlot place) {
        return topPos + ArtifactMenu.ROWS_TOP + place.ordinal() * ArtifactMenu.ROW;
    }

    private boolean isOver(ArtifactSlot place, double mouseX, double mouseY) {
        return mouseX >= leftPos + 30 && mouseX < leftPos + LIST_RIGHT && mouseY >= rowTop(place) && mouseY < rowTop(place) + ArtifactMenu.ROW - 1;
    }

    private void row(GuiGraphics graphics, ArtifactSlot place, int mouseX, int mouseY) {
        int x = leftPos + 31;
        int y = rowTop(place);
        int right = leftPos + LIST_RIGHT;
        boolean chosen = menu.selected() == place.ordinal();
        graphics.fill(x, y, right, y + 20, isOver(place, mouseX, mouseY) ? Ui.PANEL_LIGHT : Ui.PANEL_DEEP);
        if (chosen) {
            graphics.renderOutline(x, y, right - x, 20, Ui.GOLD);
        }
        Artifact artifact = ArtifactItem.data(menu.worn(place.ordinal()));
        if (artifact == null) {
            graphics.drawString(font, place.displayName(), x + 5, y + 6, Ui.TEXT_DIM);
            return;
        }
        String level = "+" + artifact.level();
        graphics.drawString(font, level, right - 4 - font.width(level), y + 2, artifact.isMaxLevel() ? Ui.GREEN : Ui.TEXT_DIM);
        fitted(graphics, menu.worn(place.ordinal()).getHoverName(), x + 4, y + 2, right - x - 12 - font.width(level), Ui.TEXT);
        fitted(graphics, artifact.main().describe(artifact.mainValue()), x + 4, y + 11, right - x - 8, Ui.TEXT_DIM);
    }

    /** Um texto comprido encolhe até caber. */
    private void fitted(GuiGraphics graphics, Component text, int x, int y, int width, int color) {
        float scale = Math.min(1, width / (float) Math.max(1, font.width(text)));
        graphics.pose().pushPose();
        graphics.pose().translate(x, y + 4 * (1 - scale), 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, text, 0, 0, color);
        graphics.pose().popPose();
    }

    /** Conjuntos com 2 peças ou mais: no máximo dois. */
    private List<ArtifactSet> activeSets() {
        List<ArtifactSet> active = new ArrayList<>();
        for (ArtifactSet set : ArtifactSet.values()) {
            if (Artifacts.pieces(menu.worn(), set) >= 2) {
                active.add(set);
            }
        }
        return active;
    }

    private void sets(GuiGraphics graphics) {
        List<ArtifactSet> active = activeSets();
        int y = topPos + 131;
        if (active.isEmpty()) {
            fitted(graphics, Component.translatable("gui.minesla.artifacts.no_set"), leftPos + LEFT + 2, y + 5, 164, Ui.TEXT_DIM);
        }
        for (int i = 0; i < active.size(); i++) {
            int pieces = Artifacts.pieces(menu.worn(), active.get(i));
            Component text = ArtifactTooltip.setName(active.get(i), pieces >= 4 ? 4 : 2);
            fitted(graphics, text, leftPos + LEFT + 2, y + i * 11, 164, Ui.GREEN);
        }
    }

    private ArtifactSet setAt(int mouseX, int mouseY) {
        List<ArtifactSet> active = activeSets();
        int index = Math.floorDiv(mouseY - topPos - 130, 11);
        return mouseX >= leftPos + LEFT && mouseX < leftPos + LIST_RIGHT && index >= 0 && index < active.size() ? active.get(index) : null;
    }

    private void detail(GuiGraphics graphics) {
        int x = leftPos + DETAIL;
        int y = topPos + 9;
        int right = leftPos + imageWidth - 8;
        graphics.fill(x, y, right, topPos + 143, Ui.PANEL_DEEP);
        graphics.renderOutline(x, y, right - x, topPos + 143 - y, Ui.GOLD_DARK);
        ItemStack stack = chosen();
        Artifact artifact = ArtifactItem.data(stack);
        int width = right - x - 12;
        if (artifact == null) {
            int line = y + 14;
            for (var text : font.split(Component.translatable("gui.minesla.artifacts.empty"), width)) {
                graphics.drawString(font, text, x + 6, line, Ui.TEXT_DIM);
                line += 11;
            }
            return;
        }
        fitted(graphics, stack.getHoverName(), x + 6, y + 6, width, Ui.TEXT);
        fitted(graphics, Component.translatable("tooltip.minesla.artifact.level", artifact.quality().displayName(), artifact.level(),
                artifact.quality().maxLevel), x + 6, y + 18, width, Ui.TEXT_DIM);
        fitted(graphics, artifact.main().describe(artifact.mainValue()), x + 6, y + 34, width, Ui.GOLD);
        for (int i = 0; i < artifact.subs().size(); i++) {
            fitted(graphics, ArtifactTooltip.sub(artifact.subs().get(i)), x + 6, y + 50 + i * 12, width, Ui.TEXT);
        }
        Component next = Component.translatable(artifact.isMaxLevel() ? "gui.minesla.artifacts.max" : "gui.minesla.artifacts.next_step",
                (artifact.level() / Artifact.STEP_LEVELS + 1) * Artifact.STEP_LEVELS);
        if (artifact.isMaxLevel() || (artifact.level() / Artifact.STEP_LEVELS + 1) * Artifact.STEP_LEVELS <= artifact.quality().maxLevel) {
            fitted(graphics, next, x + 6, y + 120, width, Ui.GREEN);
        }
    }

    private void growth(GuiGraphics graphics) {
        int x = leftPos + DETAIL;
        graphics.drawString(font, Component.translatable("gui.minesla.artifacts.tray"), x, topPos + 147, Ui.TEXT_DIM);
        Artifact artifact = ArtifactItem.data(chosen());
        if (artifact == null) {
            return;
        }
        int y = topPos + ArtifactMenu.TRAY_TOP + 20;
        int needed = Artifact.xpToNext(artifact.level());
        Ui.bar(graphics, x, y + 10, 152, 6, artifact.isMaxLevel() ? 1 : artifact.xp() / (float) needed, Ui.XP);
        int worth = menu.trayWorth();
        Component text = artifact.isMaxLevel() ? Component.translatable("gui.minesla.max_level")
                : worth > 0 ? Component.translatable("gui.minesla.artifacts.gain", artifact.xp(), needed, worth)
                : Component.literal(artifact.xp() + " / " + needed + " XP");
        fitted(graphics, text, x, y, 152, worth > 0 && !artifact.isMaxLevel() ? Ui.GREEN : Ui.TEXT);
        fitted(graphics, Component.translatable("gui.minesla.artifacts.my_xp", ArtifactMenu.experience(minecraft.player)),
                x, topPos + ArtifactMenu.TRAY_TOP + 60, 152, Ui.TEXT_DIM);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (ArtifactSlot place : ArtifactSlot.values()) {
            if (isOver(place, mouseX, mouseY)) {
                press(place.ordinal());
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (MineslaClient.STATUS_KEY.matches(key, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }
}
