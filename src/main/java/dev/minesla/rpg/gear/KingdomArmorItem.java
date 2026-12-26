package dev.minesla.rpg.gear;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Uma peça da armadura de um reino. */
public final class KingdomArmorItem extends SetArmorItem {
    /** Dano de fogo que cada peça de Solária segura. */
    private static final float FIRE_WARD = 0.1F;

    private final KingdomSet set;

    public KingdomArmorItem(KingdomSet set, Holder<ArmorMaterial> armor, Type type, Properties properties) {
        super(armor, type, set.durability(), properties);
        this.set = set;
    }

    @Override
    public String model() {
        return set.id();
    }

    @Override
    public List<ArmorSet.Bonus> setBonus() {
        return set.bonus();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (set == KingdomSet.SOLARIA_GUARD) {
            tooltip.add(Component.translatable("tooltip.minesla.fire_ward", Math.round(FIRE_WARD * 100)).withStyle(ChatFormatting.BLUE));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }

    /** Quanto do dano de fogo passa pelas peças de Solária que a criatura veste. */
    static float fireLeft(LivingEntity entity) {
        float left = 1;
        for (ItemStack stack : entity.getArmorSlots()) {
            if (stack.getItem() instanceof KingdomArmorItem piece && piece.set == KingdomSet.SOLARIA_GUARD) {
                left -= FIRE_WARD;
            }
        }
        return left;
    }

    @Override
    void pieceBonus(String slot, Consumer<ArmorSet.Bonus> output) {
        set.pieceBonus(slot, output);
    }
}
