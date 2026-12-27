package dev.minesla.rpg.utility;

import dev.minesla.rpg.Minesla;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/** Botas de feltro: anda agachado quase como em pé, e quem está por perto demora mais a perceber. */
public final class FeltBootsItem extends ArmorItem {
    private static final double SNEAKING = 0.35;

    public FeltBootsItem(Properties properties) {
        super(ArmorMaterials.LEATHER, Type.BOOTS, properties.durability(Type.BOOTS.getDurability(12)));
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers() {
        return super.getDefaultAttributeModifiers().withModifierAdded(Attributes.SNEAKING_SPEED,
                new AttributeModifier(Minesla.id("felt_boots"), SNEAKING, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.FEET);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.minesla.felt_boots.desc").withStyle(ChatFormatting.GRAY));
    }
}
