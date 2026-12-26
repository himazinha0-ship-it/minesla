package dev.minesla.rpg.client.artifact;

import dev.minesla.rpg.artifact.Artifact;
import dev.minesla.rpg.artifact.ArtifactItem;
import dev.minesla.rpg.artifact.ArtifactSet;
import dev.minesla.rpg.artifact.ArtifactStat;
import dev.minesla.rpg.artifact.Artifacts;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Texto de um artefato: raridade, nível, status e os bônus do conjunto, acesos quando valem. */
public final class ArtifactTooltip {
    private static final int WIDTH = 210;

    private ArtifactTooltip() {}

    public static void add(ItemTooltipEvent event) {
        if (!(event.getItemStack().getItem() instanceof ArtifactItem item)) {
            return;
        }
        List<Component> lines = new ArrayList<>();
        Artifact artifact = ArtifactItem.data(event.getItemStack());
        if (artifact == null) {
            lines.add(Component.translatable("tooltip.minesla.artifact.unrolled").withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(Component.translatable("tooltip.minesla.artifact.level", artifact.quality().displayName(), artifact.level(),
                    artifact.quality().maxLevel).withStyle(ChatFormatting.GRAY));
            lines.add(artifact.main().describe(artifact.mainValue()).copy().withStyle(ChatFormatting.GOLD));
            for (Artifact.Sub sub : artifact.subs()) {
                lines.add(sub(sub));
            }
        }
        // Sem jogador quando o jogo monta o índice de busca do criativo.
        int pieces = event.getEntity() == null ? 0 : Artifacts.pieces(Artifacts.worn(event.getEntity()), item.set());
        lines.add(Component.empty());
        lines.add(setName(item.set(), pieces).copy().withStyle(ChatFormatting.YELLOW));
        addBonuses(lines, item.set(), pieces);
        event.getToolTip().addAll(Math.min(1, event.getToolTip().size()), lines);
    }

    static Component sub(Artifact.Sub sub) {
        Component text = Component.literal("• ").append(sub.stat().describe(sub.value())).withStyle(ChatFormatting.WHITE);
        return sub.steps() == 0 ? text : text.copy().append(Component.literal(" (" + (sub.steps() + 1) + "x)").withStyle(ChatFormatting.GREEN));
    }

    static Component setName(ArtifactSet set, int pieces) {
        return Component.translatable("tooltip.minesla.artifact.set", set.displayName(), Math.min(pieces, 4));
    }

    static void addBonuses(List<Component> lines, ArtifactSet set, int pieces) {
        Font font = Minecraft.getInstance().font;
        for (int needed : new int[] {2, 4}) {
            Component text = Component.translatable("tooltip.minesla.artifact.bonus", needed, set.bonusText(needed));
            Style style = Style.EMPTY.withColor(pieces >= needed ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY);
            font.getSplitter().splitLines(text, WIDTH, style).forEach(line -> lines.add(Component.literal(line.getString()).withStyle(style)));
        }
    }
}
