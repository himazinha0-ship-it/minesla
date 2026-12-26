package dev.minesla.rpg.client.gear;

import dev.minesla.rpg.registry.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Avisa que a peça já foi reforçada na forja de Cindária. */
public final class TemperTooltip {
    private TemperTooltip() {}

    public static void add(ItemTooltipEvent event) {
        if (event.getItemStack().has(ModComponents.TEMPERED)) {
            event.getToolTip().add(Component.translatable("item.minesla.tempered").withStyle(ChatFormatting.GOLD));
        }
    }
}
