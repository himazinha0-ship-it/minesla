package dev.minesla.rpg.kingdom.crime;

import dev.minesla.rpg.registry.ModComponents;
import dev.minesla.rpg.registry.ModItems;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A chave de uma casa ou loja. Basta estar no inventário para a porta certa abrir. */
public final class HouseKeyItem extends Item {
    public HouseKeyItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(HouseKey key) {
        ItemStack stack = ModItems.HOUSE_KEY.toStack();
        stack.set(ModComponents.HOUSE_KEY, key);
        return stack;
    }

    @Override
    public Component getName(ItemStack stack) {
        HouseKey key = stack.get(ModComponents.HOUSE_KEY);
        return key == null ? super.getName(stack) : Component.translatable("item.minesla.house_key.of", key.owner());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        HouseKey key = stack.get(ModComponents.HOUSE_KEY);
        if (key != null) {
            tooltip.add(Component.translatable("item.minesla.house_key.where", Component.translatable("city.minesla." + key.site().replace(':', '.')),
                    key.x(), key.z()).withStyle(ChatFormatting.GRAY));
        }
    }
}
