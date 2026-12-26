package dev.minesla.rpg.decor;

import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** O item de um bloco decorativo. */
public class DecorItem extends BlockItem {
    private final DecorSpec spec;

    private DecorItem(DecorSpec spec, Block block, Properties properties) {
        super(block, properties);
        this.spec = spec;
    }

    public static DecorItem of(DecorSpec spec, Block block) {
        if (!spec.kind().equals("drink")) {
            return new DecorItem(spec, block, new Properties());
        }
        Drink drink = Drink.valueOf(spec.id().toUpperCase(Locale.ROOT));
        return new Beverage(spec, drink, block, new Properties().stacksTo(16).food(drink.food()));
    }

    public DecorSpec spec() {
        return spec;
    }

    /** Uma bebida: com Shift vai para a mesa; sem, vai para a boca. */
    private static final class Beverage extends DecorItem {
        private final Drink drink;

        private Beverage(DecorSpec spec, Drink drink, Block block, Properties properties) {
            super(spec, block, properties);
            this.drink = drink;
        }

        @Override
        public InteractionResult useOn(UseOnContext context) {
            return context.isSecondaryUseActive() ? place(new BlockPlaceContext(context)) : InteractionResult.PASS;
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return UseAnim.DRINK;
        }

        @Override
        public SoundEvent getEatingSound() {
            return SoundEvents.GENERIC_DRINK;
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
            drink.swallow(entity);
            return super.finishUsingItem(stack, level, entity);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            FoodProperties food = stack.get(DataComponents.FOOD);
            if (food != null) {
                PotionContents.addPotionTooltip(food.effects().stream().map(FoodProperties.PossibleEffect::effect).toList(), tooltip::add, 1, context.tickRate());
            }
            tooltip.add(Component.translatable("tooltip.minesla.drink.place").withStyle(ChatFormatting.GRAY));
            if (drink.isStrong()) {
                tooltip.add(Component.translatable("tooltip.minesla.drink.tipsy").withStyle(ChatFormatting.GRAY));
            }
        }
    }
}
