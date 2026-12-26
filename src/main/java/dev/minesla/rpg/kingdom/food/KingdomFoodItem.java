package dev.minesla.rpg.kingdom.food;

import dev.minesla.rpg.registry.ModEffects;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;

/** Comida ou bebida típica de um reino. A dica do item mostra o efeito que ela dá. */
public final class KingdomFoodItem extends Item {
    private static final int MINUTE = 20 * 60;

    private final boolean drink;
    private final boolean hot;

    private KingdomFoodItem(boolean drink, boolean hot, Properties properties) {
        super(properties);
        this.drink = drink;
        this.hot = hot;
    }

    public static KingdomFoodItem northernStew(Properties properties) {
        return new KingdomFoodItem(false, false, properties.stacksTo(16).food(warm(10, 0.8F, 5, 2).usingConvertsTo(Items.BOWL).build()));
    }

    public static KingdomFoodItem honeyBread(Properties properties) {
        return new KingdomFoodItem(false, false, properties.food(warm(7, 0.7F, 4, 0).build()));
    }

    /** Dá para beber sem fome, porque também serve para descongelar. */
    public static KingdomFoodItem hotTea(Properties properties) {
        return new KingdomFoodItem(true, true, properties.stacksTo(16)
                .food(warm(2, 0.3F, 3, 1).alwaysEdible().usingConvertsTo(Items.GLASS_BOTTLE).build()));
    }

    // Umbrália

    public static KingdomFoodItem mushroomSoup(Properties properties) {
        return new KingdomFoodItem(false, false, properties.stacksTo(16).food(lucid(9, 0.8F, 5, 2).usingConvertsTo(Items.BOWL).build()));
    }

    public static KingdomFoodItem purpleJelly(Properties properties) {
        return new KingdomFoodItem(false, false, properties.food(lucid(5, 0.6F, 4, 0).build()));
    }

    /** Dá para beber sem fome e não deixa ninguém tonto. */
    public static KingdomFoodItem berryWine(Properties properties) {
        return new KingdomFoodItem(true, false, properties.stacksTo(16)
                .food(lucid(2, 0.3F, 3, 1).alwaysEdible().usingConvertsTo(Items.GLASS_BOTTLE).build()));
    }

    private static FoodProperties.Builder lucid(int nutrition, float saturation, int minutes, int amplifier) {
        return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation)
                .effect(() -> new MobEffectInstance(ModEffects.LUCIDITY, minutes * MINUTE, amplifier), 1);
    }

    private static FoodProperties.Builder warm(int nutrition, float saturation, int minutes, int amplifier) {
        return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation)
                .effect(() -> new MobEffectInstance(ModEffects.WARMTH, minutes * MINUTE, amplifier), 1);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return drink ? UseAnim.DRINK : UseAnim.EAT;
    }

    @Override
    public SoundEvent getEatingSound() {
        return drink ? SoundEvents.GENERIC_DRINK : super.getEatingSound();
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (hot && !level.isClientSide) {
            entity.setTicksFrozen(0);
        }
        return super.finishUsingItem(stack, level, entity);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        FoodProperties food = stack.get(DataComponents.FOOD);
        if (food != null) {
            PotionContents.addPotionTooltip(food.effects().stream().map(FoodProperties.PossibleEffect::effect).toList(), tooltip::add, 1,
                    context.tickRate());
        }
    }
}
