package dev.minesla.rpg.client.magic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.platform.InputConstants;
import dev.minesla.rpg.client.Ui;
import dev.minesla.rpg.magic.ManaStatus;
import dev.minesla.rpg.magic.Spell;
import dev.minesla.rpg.magic.StaffItem;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** Roda de magias: fica aberta enquanto a tecla está apertada e escolhe a fatia apontada ao soltar. */
public final class SpellWheelScreen extends Screen {
    private static final float RADIUS = 52;
    private static final float DEAD_ZONE = 24;

    private int hovered = -1;

    public SpellWheelScreen() {
        super(Component.translatable("key.minesla.spell_wheel"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Sem fundo borrado: a luta continua. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {}

    private StaffItem staff() {
        LocalPlayer player = minecraft.player;
        return player != null && player.getMainHandItem().getItem() instanceof StaffItem staff ? staff : null;
    }

    @Override
    public void tick() {
        if (staff() == null) {
            onClose();
        }
    }

    @Override
    public boolean keyReleased(int key, int scanCode, int modifiers) {
        if (ClientMagic.WHEEL_KEY.isActiveAndMatches(InputConstants.getKey(key, scanCode))
                || ClientMagic.WHEEL_KEY.matches(key, scanCode)) {
            choose();
            return true;
        }
        return super.keyReleased(key, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        choose();
        return true;
    }

    private void choose() {
        if (hovered >= 0) {
            ClientMagic.select(hovered);
        }
        onClose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        StaffItem staff = staff();
        if (staff == null) {
            return;
        }
        ItemStack stack = minecraft.player.getMainHandItem();
        List<Spell> spells = staff.spells();
        int count = spells.size();
        float centerX = width / 2F;
        // Um pouco acima do meio, para o texto não ficar sobre a barra de itens.
        float centerY = height / 2F - 20;
        float slice = 360F / count;
        double distance = Math.hypot(mouseX - centerX, mouseY - centerY);
        // 0 grau no alto, no sentido do relógio.
        double angle = Math.toDegrees(Math.atan2(mouseX - centerX, centerY - mouseY));
        hovered = distance < DEAD_ZONE ? -1 : Math.floorMod(Math.round((float) angle / slice), count);

        Spell selected = staff.selected(stack);
        int school = staff.school().color();
        for (int i = 0; i < count; i++) {
            boolean active = i == hovered;
            int color = active ? 0xC0000000 | school : spells.get(i) == selected ? 0xD0463A66 : 0xC0181424;
            wedge(graphics, centerX, centerY, i * slice, slice, 24, active ? RADIUS + 26 : RADIUS + 20, color);
        }
        for (int i = 0; i < count; i++) {
            Spell spell = spells.get(i);
            float at = i * slice * Mth.DEG_TO_RAD;
            int x = Math.round(centerX + Mth.sin(at) * (RADIUS - 8));
            int y = Math.round(centerY - Mth.cos(at) * (RADIUS - 8));
            graphics.blit(spell.icon(), x - 12, y - 12, 24, 24, 0, 0, 16, 16, 16, 16);
            int cooldown = ManaStatus.cooldown(minecraft.player, spell);
            if (cooldown > 0) {
                graphics.drawCenteredString(font, String.valueOf(Mth.ceil(cooldown / 20F)), x, y + 5, Ui.TEXT);
            }
        }
        Spell shown = hovered >= 0 ? spells.get(hovered) : selected;
        graphics.drawCenteredString(font, shown.displayName(), width / 2, (int) (centerY + RADIUS + 28), 0xFF000000 | staff.school().light());
        graphics.drawCenteredString(font, shown.description(), width / 2, (int) (centerY + RADIUS + 39), Ui.TEXT);
        graphics.drawCenteredString(font, Component.translatable("gui.minesla.spell.info", Math.round(ManaStatus.cost(minecraft.player, shown)),
                String.format("%.1f", ManaStatus.fullCooldown(minecraft.player, shown) / 20F)), width / 2, (int) (centerY + RADIUS + 50), Ui.TEXT_DIM);
    }

    private static void wedge(GuiGraphics graphics, float centerX, float centerY, float middle, float slice, float inner,
            float outer, int color) {
        PoseStack pose = graphics.pose();
        var buffer = graphics.bufferSource().getBuffer(RenderType.gui());
        int steps = Math.max(4, (int) (slice / 6));
        float gap = 1.2F;
        for (int i = 0; i < steps; i++) {
            float a = (middle - slice / 2 + gap + (slice - 2 * gap) * i / steps) * Mth.DEG_TO_RAD;
            float b = (middle - slice / 2 + gap + (slice - 2 * gap) * (i + 1) / steps) * Mth.DEG_TO_RAD;
            var matrix = pose.last().pose();
            buffer.addVertex(matrix, centerX + Mth.sin(a) * outer, centerY - Mth.cos(a) * outer, 0).setColor(color);
            buffer.addVertex(matrix, centerX + Mth.sin(a) * inner, centerY - Mth.cos(a) * inner, 0).setColor(color);
            buffer.addVertex(matrix, centerX + Mth.sin(b) * inner, centerY - Mth.cos(b) * inner, 0).setColor(color);
            buffer.addVertex(matrix, centerX + Mth.sin(b) * outer, centerY - Mth.cos(b) * outer, 0).setColor(color);
        }
        graphics.flush();
    }
}
