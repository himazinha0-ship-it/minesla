package dev.minesla.rpg.client.combat;

import dev.minesla.rpg.client.Ui;
import dev.minesla.rpg.combat.CombatService;
import dev.minesla.rpg.combat.CombatStatus;
import dev.minesla.rpg.combat.OffhandCombat;
import dev.minesla.rpg.combat.WeaponSkill;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

/** Energia e habilidade ao lado da barra de itens, e a recarga da mão secundária sob a mira. */
public final class CombatHud implements LayeredDraw.Layer {
    private static final int HOTBAR_HALF = 91;
    private static final int BAR_WIDTH = 62;
    private static final int BOX = 20;
    private static final int ENERGY = 0xFFFFC94D;
    private static final int EMPTY = 0xFFFF5A4D;
    private static final int FLASH_TICKS = 10;

    private static int flash;

    static void flashEnergy() {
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
        // Do lado em que o jogo não desenha o item da mão secundária.
        boolean right = player.getMainArm() == HumanoidArm.RIGHT;
        int center = graphics.guiWidth() / 2;
        int width = BOX + 3 + BAR_WIDTH;
        int x = right ? center + HOTBAR_HALF + 7 : center - HOTBAR_HALF - 7 - width;
        int y = graphics.guiHeight() - BOX - 1;
        WeaponSkill skill = WeaponSkill.of(player.getMainHandItem());
        if (skill != null) {
            renderSkill(graphics, minecraft, player, skill, x, y);
        }
        renderEnergy(graphics, minecraft, player, x + BOX + 3, y);
        if (OffhandCombat.isDualWielding(player) && minecraft.options.getCameraType().isFirstPerson()) {
            float charge = ClientCombat.offhandCharge(player);
            if (charge < 1) {
                // Logo abaixo do indicador vanilla, que mostra a mão principal.
                Ui.bar(graphics, center - 8, graphics.guiHeight() / 2 + 15, 16, 4, charge, Ui.XP);
            }
        }
    }

    private static void renderEnergy(GuiGraphics graphics, Minecraft minecraft, LocalPlayer player, int x, int y) {
        float energy = CombatStatus.energy(player);
        float max = CombatStatus.maxEnergy(player);
        boolean warn = flash > 0 && flash / 2 % 2 == 0;
        String text = Mth.floor(energy) + "/" + Mth.floor(max);
        graphics.drawString(minecraft.font, text, x, y + 1, warn ? EMPTY : Ui.TEXT);
        Ui.bar(graphics, x, y + 12, BAR_WIDTH, 7, max == 0 ? 0 : energy / max, warn ? EMPTY : ENERGY);
    }

    private static void renderSkill(GuiGraphics graphics, Minecraft minecraft, LocalPlayer player, WeaponSkill skill,
            int x, int y) {
        int cooldown = CombatStatus.cooldown(player, skill);
        boolean ready = cooldown == 0 && CombatService.hasEnergy(player, skill.cost());
        graphics.fill(x, y, x + BOX, y + BOX, Ui.PANEL);
        graphics.blit(skill.icon(), x + 2, y + 2, 0, 0, 16, 16, 16, 16);
        if (!ready) {
            int covered = cooldown == 0 ? 16 : Math.min(16, Mth.ceil(16.0F * cooldown / CombatStatus.fullCooldown(player, skill)));
            graphics.fill(x + 2, y + 18 - covered, x + 18, y + 18, 0xB0000000);
        }
        graphics.renderOutline(x, y, BOX, BOX, ready ? Ui.GOLD : Ui.PANEL_LIGHT);
        String label = cooldown > 0 ? String.valueOf(Mth.ceil(cooldown / 20.0F))
                : ClientCombat.SKILL_KEY.getTranslatedKeyMessage().getString();
        // Acima do ícone, senão o texto fica atrás dele.
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 200);
        graphics.drawString(minecraft.font, label, x + BOX - 1 - minecraft.font.width(label), y + BOX - 9,
                ready ? Ui.GOLD : Ui.TEXT_DIM);
        graphics.pose().popPose();
    }
}
