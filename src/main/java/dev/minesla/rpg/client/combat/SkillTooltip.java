package dev.minesla.rpg.client.combat;

import dev.minesla.rpg.combat.WeaponSkill;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Mostra a habilidade no texto da arma, inclusive nas armas vanilla. */
public final class SkillTooltip {
    private SkillTooltip() {}

    public static void add(ItemTooltipEvent event) {
        WeaponSkill skill = WeaponSkill.of(event.getItemStack());
        if (skill == null) {
            return;
        }
        event.getToolTip().addAll(Math.min(1, event.getToolTip().size()), List.of(
                Component.translatable("tooltip.minesla.skill", ClientCombat.SKILL_KEY.getTranslatedKeyMessage(),
                        skill.displayName()).withStyle(ChatFormatting.GOLD),
                skill.description().copy().withStyle(ChatFormatting.GRAY),
                Component.translatable("tooltip.minesla.skill.cost", (int) skill.cost(), skill.cooldown() / 20)
                        .withStyle(ChatFormatting.DARK_GRAY)));
    }
}
