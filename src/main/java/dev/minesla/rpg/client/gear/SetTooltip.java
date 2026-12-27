package dev.minesla.rpg.client.gear;

import dev.minesla.rpg.gear.ArmorSet;
import dev.minesla.rpg.gear.SetArmorItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Os bônus de duas e de quatro peças no texto da armadura, em verde quando estão valendo. O de cada peça já sai na lista do jogo. */
public final class SetTooltip {
    private SetTooltip() {}

    public static void add(ItemTooltipEvent event) {
        if (!(event.getItemStack().getItem() instanceof SetArmorItem piece)) {
            return;
        }
        int worn = event.getEntity() == null ? 0 : ArmorSet.count(event.getEntity(), piece);
        ArmorSet.Tiers tiers = piece.tiers();
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("tooltip.minesla.set", worn).withStyle(ChatFormatting.GOLD));
        tier(event, lines, "pair", tiers.pair(), worn >= ArmorSet.PAIR);
        boolean full = worn >= ArmorSet.FULL;
        tier(event, lines, "full", tiers.full(), full);
        lines.add(line(tiers.power().description(), full ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.DARK_GRAY));
        event.getToolTip().addAll(Math.min(1, event.getToolTip().size()), lines);
    }

    private static void tier(ItemTooltipEvent event, List<Component> lines, String name, List<ArmorSet.Bonus> bonuses, boolean active) {
        lines.add(Component.translatable("tooltip.minesla.set." + name).withStyle(active ? ChatFormatting.WHITE : ChatFormatting.GRAY));
        for (ArmorSet.Bonus bonus : bonuses) {
            lines.add(line(bonus.attribute().value().toComponent(bonus.shown(), event.getFlags()), active ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
        }
    }

    private static Component line(Component text, ChatFormatting color) {
        return Component.literal(" ").append(text.copy().withStyle(color));
    }
}
