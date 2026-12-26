package dev.minesla.rpg.client.enchant;

import dev.minesla.rpg.enchant.Enchant;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** O que cada encantamento do mod faz, logo abaixo do nome dele: sempre nos livros, e com Shift nos equipamentos. */
public final class EnchantTooltip {
    private static final String PREFIX = "enchantment.minesla.";
    private static final int WIDTH = 210;

    private EnchantTooltip() {}

    public static void add(ItemTooltipEvent event) {
        ItemEnchantments stored = event.getItemStack().get(DataComponents.STORED_ENCHANTMENTS);
        boolean book = stored != null;
        ItemEnchantments all = book ? stored : event.getItemStack().getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (all.keySet().stream().noneMatch(each -> each.getRegisteredName().startsWith("minesla:"))) {
            return;
        }
        boolean open = book || Screen.hasShiftDown();
        List<Component> lines = new ArrayList<>();
        for (Component line : event.getToolTip()) {
            lines.add(line);
            if (open && line.getContents() instanceof TranslatableContents text && text.getKey().startsWith(PREFIX)) {
                Enchant enchant = Enchant.byId(text.getKey().substring(PREFIX.length()));
                if (enchant != null) {
                    int level = all.entrySet().stream().filter(each -> each.getKey().is(enchant.key())).mapToInt(each -> each.getIntValue()).findFirst().orElse(1);
                    wrap(lines, enchant.description(level), ChatFormatting.DARK_GREEN);
                    if (book) {
                        wrap(lines, Component.translatable("tooltip.minesla.enchantment.place", enchant.place()), ChatFormatting.DARK_GRAY);
                    }
                }
            }
        }
        if (!open) {
            lines.add(Component.translatable("tooltip.minesla.enchantment.more").withStyle(ChatFormatting.DARK_GRAY));
        }
        event.getToolTip().clear();
        event.getToolTip().addAll(lines);
    }

    private static void wrap(List<Component> lines, Component text, ChatFormatting color) {
        Style style = Style.EMPTY.withColor(color);
        Minecraft.getInstance().font.getSplitter().splitLines(text, WIDTH, style)
                .forEach(line -> lines.add(Component.literal(" " + line.getString()).withStyle(style)));
    }
}
