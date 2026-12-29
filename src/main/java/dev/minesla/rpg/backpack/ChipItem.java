package dev.minesla.rpg.backpack;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Um chip de melhoria, para os espaços do lado da mochila. */
public final class ChipItem extends Item {
    private final ChipType type;
    private final ChipTier tier;

    public ChipItem(ChipType type, ChipTier tier, Properties properties) {
        super(properties.stacksTo(16));
        this.type = type;
        this.tier = tier;
    }

    public ChipType type() {
        return type;
    }

    public int level() {
        return tier.level();
    }

    static boolean is(ItemStack stack, ChipType type) {
        return stack.getItem() instanceof ChipItem chip && chip.type == type;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int level = level();
        Object[] numbers = switch (type) {
            case STACK -> new Object[] {level};
            case SLOTS -> new Object[] {ChipType.extraSlots(level)};
            case FURNACE -> new Object[] {level, String.format("%.1f", ChipType.furnaceSpeed(level))};
            case MAGNET -> new Object[] {ChipType.reach(level)};
            case FILTER -> new Object[] {ChipType.open(type, level)};
            case POTION -> new Object[] {ChipType.potionSeconds(level)};
            default -> new Object[0];
        };
        String key = "tooltip.minesla.chip." + type.id() + (type == ChipType.GRAB && tier == ChipTier.DIAMOND ? ".smart" : "");
        tooltip.add(Component.translatable(key, numbers).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.minesla.chip").withStyle(ChatFormatting.DARK_GRAY));
    }
}
