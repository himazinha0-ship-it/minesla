package dev.minesla.rpg.kingdom.food;

import dev.minesla.rpg.registry.ModEffects;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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

    /** Solária: comida temperada, que aumenta o dano corpo a corpo. */
    public static KingdomFoodItem spicedSkewer(Properties properties) {
        return new KingdomFoodItem(false, false, properties.food(spicy(8, 0.8F, 4, 1).usingConvertsTo(Items.STICK).build()));
    }

    public static KingdomFoodItem goldenRice(Properties properties) {
        return new KingdomFoodItem(false, false, properties.stacksTo(16).food(spicy(9, 0.8F, 5, 2).usingConvertsTo(Items.BOWL).build()));
    }

    public static KingdomFoodItem dateSweet(Properties properties) {
        return new KingdomFoodItem(false, false, properties.food(spicy(4, 0.4F, 4, 0).fast().build()));
    }

    private static FoodProperties.Builder spicy(int nutrition, float saturation, int minutes, int amplifier) {
        return meal(ModEffects.ZEST, nutrition, saturation, minutes, amplifier);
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
        return meal(ModEffects.LUCIDITY, nutrition, saturation, minutes, amplifier);
    }

    private static FoodProperties.Builder warm(int nutrition, float saturation, int minutes, int amplifier) {
        return meal(ModEffects.WARMTH, nutrition, saturation, minutes, amplifier);
    }

    // Estelária: queda lenta, o efeito do próprio jogo. A fruta é para comer já caindo.

    public static KingdomFoodItem starFruit(Properties properties) {
        return new KingdomFoodItem(false, false, properties.food(meal(MobEffects.SLOW_FALLING, 4, 0.4F, 1, 0).alwaysEdible().fast().build()));
    }

    public static KingdomFoodItem moonCake(Properties properties) {
        return new KingdomFoodItem(false, false, properties.food(meal(MobEffects.SLOW_FALLING, 9, 0.8F, 5, 0).build()));
    }

    public static KingdomFoodItem nectar(Properties properties) {
        return new KingdomFoodItem(true, false, properties.stacksTo(16)
                .food(meal(MobEffects.SLOW_FALLING, 3, 0.4F, 3, 0).alwaysEdible().usingConvertsTo(Items.GLASS_BOTTLE).build()));
    }

    // Trovália

    public static KingdomFoodItem meatPie(Properties properties) {
        return new KingdomFoodItem(false, false, properties.stacksTo(16).food(hearty(10, 0.8F, 5, 2).build()));
    }

    public static KingdomFoodItem silverCheese(Properties properties) {
        return new KingdomFoodItem(false, false, properties.food(hearty(6, 0.7F, 4, 0).build()));
    }

    public static KingdomFoodItem fruitJuice(Properties properties) {
        return new KingdomFoodItem(true, false, properties.stacksTo(16)
                .food(hearty(4, 0.4F, 3, 1).alwaysEdible().usingConvertsTo(Items.GLASS_BOTTLE).build()));
    }

    private static FoodProperties.Builder hearty(int nutrition, float saturation, int minutes, int amplifier) {
        return meal(ModEffects.SECOND_WIND, nutrition, saturation, minutes, amplifier);
    }

    // Cindária

    public static KingdomFoodItem emberSteak(Properties properties) {
        return new KingdomFoodItem(false, false, properties.fireResistant().food(ashen(9, 0.8F, 4, 1).build()));
    }

    public static KingdomFoodItem stuffedPepper(Properties properties) {
        return new KingdomFoodItem(false, false, properties.stacksTo(16).fireResistant().food(ashen(8, 0.7F, 5, 2).build()));
    }

    public static KingdomFoodItem charcoalBread(Properties properties) {
        return new KingdomFoodItem(false, false, properties.fireResistant().food(ashen(6, 0.6F, 4, 0).build()));
    }

    private static FoodProperties.Builder ashen(int nutrition, float saturation, int minutes, int amplifier) {
        return meal(ModEffects.ASHEN_SKIN, nutrition, saturation, minutes, amplifier);
    }

    private static FoodProperties.Builder meal(Holder<MobEffect> effect, int nutrition, float saturation, int minutes, int amplifier) {
        return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation)
                .effect(() -> new MobEffectInstance(effect, minutes * MINUTE, amplifier), 1);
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
            // Este efeito não muda atributo nenhum, então o jogo não mostraria o quanto ele vale.
            food.effects().stream().map(FoodProperties.PossibleEffect::effect).filter(effect -> effect.is(ModEffects.ASHEN_SKIN)).forEach(effect ->
                    tooltip.add(Component.translatable("tooltip.minesla.fire_ward", Math.round(AshenSkinEffect.ward(effect.getAmplifier()) * 100))
                            .withStyle(ChatFormatting.BLUE)));
        }
    }
}
