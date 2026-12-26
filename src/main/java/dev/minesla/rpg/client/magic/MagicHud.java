package dev.minesla.rpg.client.magic;

import dev.minesla.rpg.client.Ui;
import dev.minesla.rpg.magic.ManaStatus;
import dev.minesla.rpg.magic.Spell;
import dev.minesla.rpg.magic.StaffItem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

/** Mana e magia escolhida, logo acima da energia. */
public final class MagicHud implements LayeredDraw.Layer {
    private static final int HOTBAR_HALF = 91;
    private static final int BAR_WIDTH = 62;
    private static final int BOX = 20;
    private static final int ROW = 23;
    private static final int MANA = 0xFF5AA2FF;
    private static final int EMPTY = 0xFFFF5A4D;
    private static final int FLASH_TICKS = 10;

    private static int flash;

    static void flashMana() {
        flash = FLASH_TICKS;
    }

    public static void tick() {
        if (flash > 0) {
            flash--;
        }
    }

    @Override
    public void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui || player.isSpectator()) {
            return;
        }
        float mana = ManaStatus.current(player);
        float max = ManaStatus.max(player);
        ItemStack stack = player.getMainHandItem();
        StaffItem staff = stack.getItem() instanceof StaffItem item ? item : null;
        // Sem cajado e com a mana cheia, a barra só ocuparia espaço.
        if (staff == null && mana >= max) {
            return;
        }
        boolean right = player.getMainArm() == HumanoidArm.RIGHT;
        int center = graphics.guiWidth() / 2;
        int x = right ? center + HOTBAR_HALF + 7 : center - HOTBAR_HALF - 7 - (BOX + 3 + BAR_WIDTH);
        int y = graphics.guiHeight() - BOX - 1 - ROW;
        if (staff != null) {
            renderSpell(graphics, minecraft, player, staff.selected(stack), mana, x, y);
        }
        boolean warn = flash > 0 && flash / 2 % 2 == 0;
        graphics.drawString(minecraft.font, Mth.floor(mana) + "/" + Mth.floor(max), x + BOX + 3, y + 1, warn ? EMPTY : Ui.TEXT);
        Ui.bar(graphics, x + BOX + 3, y + 12, BAR_WIDTH, 7, max == 0 ? 0 : mana / max, warn ? EMPTY : MANA);
    }

    private static void renderSpell(GuiGraphics graphics, Minecraft minecraft, LocalPlayer player, Spell spell, float mana,
            int x, int y) {
        int cooldown = ManaStatus.cooldown(player, spell);
        boolean ready = cooldown == 0 && (mana >= ManaStatus.cost(player, spell) || player.getAbilities().instabuild);
        graphics.fill(x, y, x + BOX, y + BOX, Ui.PANEL);
        graphics.blit(spell.icon(), x + 2, y + 2, 0, 0, 16, 16, 16, 16);
        if (!ready) {
            int covered = cooldown == 0 ? 16 : Math.min(16, Mth.ceil(16.0F * cooldown / ManaStatus.fullCooldown(player, spell)));
            graphics.fill(x + 2, y + 18 - covered, x + 18, y + 18, 0xB0000000);
        }
        graphics.renderOutline(x, y, BOX, BOX, ready ? 0xFF000000 | spell.school().color() : Ui.PANEL_LIGHT);
        String label = cooldown > 0 ? String.valueOf(Mth.ceil(cooldown / 20.0F))
                : ClientMagic.WHEEL_KEY.getTranslatedKeyMessage().getString();
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 200);
        graphics.drawString(minecraft.font, label, x + BOX - 1 - minecraft.font.width(label), y + BOX - 9, ready ? Ui.TEXT : Ui.TEXT_DIM);
        graphics.pose().popPose();
    }
}
