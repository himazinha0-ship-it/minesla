package dev.minesla.rpg.kingdom.crime;

import dev.minesla.rpg.registry.ModComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Tranca portas, baús e afins. Na primeira vez, ganha o id de quem a usou; quem tiver uma chave com aquele id abre tudo o que o dono trancou. */
public final class PersonalKeyItem extends Item {
    public PersonalKeyItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        OwnerKey key = stack.get(ModComponents.OWNER_KEY);
        return key == null ? super.getName(stack) : Component.translatable("item.minesla.personal_key.of", key.name());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(ModComponents.OWNER_KEY) || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        OwnerKey key = stack.get(ModComponents.OWNER_KEY);
        if (key == null) {
            tooltip.add(Component.translatable("item.minesla.personal_key.blank").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("item.minesla.personal_key.id", key.shortId()).withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.translatable("item.minesla.personal_key.desc", key.name()).withStyle(ChatFormatting.GRAY));
        }
    }
}
