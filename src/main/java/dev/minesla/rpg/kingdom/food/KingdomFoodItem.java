package dev.minesla.rpg.kingdom.food;

import dev.minesla.rpg.fishing.FishKind;
import dev.minesla.rpg.kingdom.world.Country;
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
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.alchemy.PotionContents;

/** Comida ou bebida típica de um reino. A dica do item mostra o efeito que ela dá. */
public final class KingdomFoodItem extends Item {
    private static final int MINUTE = 20 * 60;

    private final boolean drink;

    private KingdomFoodItem(boolean drink, Properties properties) {
        super(properties);
        this.drink = drink;
    }

    public static KingdomFoodItem northernStew(Properties properties) {
        return new KingdomFoodItem(false, properties.stacksTo(16).food(warm(10, 0.8F, 5, 2).usingConvertsTo(Items.BOWL).build()));
    }

    public static KingdomFoodItem honeyBread(Properties properties) {
        return new KingdomFoodItem(false, properties.food(warm(7, 0.7F, 4, 0).build()));
    }

    /** Solária: comida temperada, que aumenta o dano corpo a corpo. */
    public static KingdomFoodItem spicedSkewer(Properties properties) {
        return new KingdomFoodItem(false, properties.food(spicy(8, 0.8F, 4, 1).usingConvertsTo(Items.STICK).build()));
    }

    public static KingdomFoodItem goldenRice(Properties properties) {
        return new KingdomFoodItem(false, properties.stacksTo(16).food(spicy(9, 0.8F, 5, 2).usingConvertsTo(Items.BOWL).build()));
    }

    public static KingdomFoodItem dateSweet(Properties properties) {
        return new KingdomFoodItem(false, properties.food(spicy(4, 0.4F, 4, 0).fast().build()));
    }

    private static FoodProperties.Builder spicy(int nutrition, float saturation, int minutes, int amplifier) {
        return meal(ModEffects.ZEST, nutrition, saturation, minutes, amplifier);
    }

    // Umbrália

    public static KingdomFoodItem mushroomSoup(Properties properties) {
        return new KingdomFoodItem(false, properties.stacksTo(16).food(lucid(9, 0.8F, 5, 2).usingConvertsTo(Items.BOWL).build()));
    }

    public static KingdomFoodItem purpleJelly(Properties properties) {
        return new KingdomFoodItem(false, properties.food(lucid(5, 0.6F, 4, 0).build()));
    }

    private static FoodProperties.Builder lucid(int nutrition, float saturation, int minutes, int amplifier) {
        return meal(ModEffects.LUCIDITY, nutrition, saturation, minutes, amplifier);
    }

    private static FoodProperties.Builder warm(int nutrition, float saturation, int minutes, int amplifier) {
        return meal(ModEffects.WARMTH, nutrition, saturation, minutes, amplifier);
    }

    // Estelária: queda lenta, o efeito do próprio jogo. A fruta é para comer já caindo.

    public static KingdomFoodItem starFruit(Properties properties) {
        return new KingdomFoodItem(false, properties.food(meal(MobEffects.SLOW_FALLING, 4, 0.4F, 1, 0).alwaysEdible().fast().build()));
    }

    public static KingdomFoodItem moonCake(Properties properties) {
        return new KingdomFoodItem(false, properties.food(meal(MobEffects.SLOW_FALLING, 9, 0.8F, 5, 0).build()));
    }

    public static KingdomFoodItem nectar(Properties properties) {
        return new KingdomFoodItem(true, properties.stacksTo(16)
                .food(meal(MobEffects.SLOW_FALLING, 3, 0.4F, 3, 0).alwaysEdible().usingConvertsTo(Items.GLASS_BOTTLE).build()));
    }

    // Trovália

    public static KingdomFoodItem meatPie(Properties properties) {
        return new KingdomFoodItem(false, properties.stacksTo(16).food(hearty(10, 0.8F, 5, 2).build()));
    }

    public static KingdomFoodItem silverCheese(Properties properties) {
        return new KingdomFoodItem(false, properties.food(hearty(6, 0.7F, 4, 0).build()));
    }

    public static KingdomFoodItem fruitJuice(Properties properties) {
        return new KingdomFoodItem(true, properties.stacksTo(16)
                .food(hearty(4, 0.4F, 3, 1).alwaysEdible().usingConvertsTo(Items.GLASS_BOTTLE).build()));
    }

    private static FoodProperties.Builder hearty(int nutrition, float saturation, int minutes, int amplifier) {
        return meal(ModEffects.SECOND_WIND, nutrition, saturation, minutes, amplifier);
    }

    // Cindária

    public static KingdomFoodItem emberSteak(Properties properties) {
        return new KingdomFoodItem(false, properties.fireResistant().food(ashen(9, 0.8F, 4, 1).build()));
    }

    public static KingdomFoodItem stuffedPepper(Properties properties) {
        return new KingdomFoodItem(false, properties.stacksTo(16).fireResistant().food(ashen(8, 0.7F, 5, 2).build()));
    }

    public static KingdomFoodItem charcoalBread(Properties properties) {
        return new KingdomFoodItem(false, properties.fireResistant().food(ashen(6, 0.6F, 4, 0).build()));
    }

    private static FoodProperties.Builder ashen(int nutrition, float saturation, int minutes, int amplifier) {
        return meal(ModEffects.ASHEN_SKIN, nutrition, saturation, minutes, amplifier);
    }

    /** Peixe cru. O comum só mata a fome; os outros dão o efeito do reino, cada vez mais forte. */
    public static KingdomFoodItem fish(FishKind fish, Properties properties) {
        // Todos resistem ao fogo, porque os de Cindária saem da lava.
        properties.fireResistant().rarity(fish.rarity.color);
        int best = fish.country == Country.ESTELARIA ? 0 : 2;
        return new KingdomFoodItem(false, properties.food((switch (fish.rarity) {
            case COMMON -> new FoodProperties.Builder().nutrition(2).saturationModifier(0.1F);
            case UNCOMMON -> meal(flavor(fish.country), 3, 0.2F, 2, 0);
            case RARE -> meal(flavor(fish.country), 6, 0.6F, 5, Math.min(1, best));
            case LEGENDARY -> meal(flavor(fish.country), 12, 1, 15, best).effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 300, 1), 1).alwaysEdible();
        }).build()));
    }

    public static KingdomFoodItem grilledFish(Country country, Properties properties) {
        return new KingdomFoodItem(false, properties.fireResistant().food(meal(flavor(country), 8, 0.8F, 5, country == Country.ESTELARIA ? 0 : 1).build()));
    }

    /** O efeito das comidas de cada reino. */
    private static Holder<MobEffect> flavor(Country country) {
        return switch (country) {
            case NEVARIA -> ModEffects.WARMTH;
            case TROVALIA -> ModEffects.SECOND_WIND;
            case SOLARIA -> ModEffects.ZEST;
            case UMBRALIA -> ModEffects.LUCIDITY;
            case CINDARIA -> ModEffects.ASHEN_SKIN;
            case ESTELARIA -> MobEffects.SLOW_FALLING;
        };
    }

    /** Só nos festivais: o efeito mais forte da comida daquele reino, por dez minutos, e um pouco de regeneração. */
    public static KingdomFoodItem festive(Country country, Properties properties) {
        return new KingdomFoodItem(false, properties.stacksTo(16).rarity(Rarity.UNCOMMON).food(meal(flavor(country), 10, 0.9F, 10, country == Country.ESTELARIA ? 0 : 2)
                .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 200, 1), 1).alwaysEdible().build()));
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
