package dev.minesla.rpg.decor;

import dev.minesla.rpg.registry.ModEffects;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/** As bebidas: em que copo vão, o que as enche no barril, o efeito que dão e se deixam tonto. */
public enum Drink implements StringRepresentable {
    BEER("wooden_mug", Items.WHEAT, true, () -> new MobEffectInstance(ModEffects.ZEST, 3600)),
    MEAD("wooden_mug", Items.HONEY_BOTTLE, true, () -> new MobEffectInstance(MobEffects.REGENERATION, 200)),
    CIDER("wooden_mug", Items.APPLE, true, () -> new MobEffectInstance(ModEffects.SECOND_WIND, 3600)),
    RED_WINE("crystal_goblet", Items.SWEET_BERRIES, true, () -> new MobEffectInstance(ModEffects.LUCIDITY, 3600)),
    WHITE_WINE("crystal_goblet", Items.GLOW_BERRIES, true, () -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1200)),
    BERRY_WINE("crystal_goblet", null, false, () -> new MobEffectInstance(ModEffects.LUCIDITY, 3600, 1)),
    HOT_TEA("wooden_mug", null, false, () -> new MobEffectInstance(ModEffects.WARMTH, 3600, 1));

    private static final int TIPSY_TICKS = 1200;
    private static final int TIPSY_MOST = 4;

    private final String cup;
    /** O que enche o barril, ou {@code null} para as que só são feitas na bancada. */
    private final @Nullable Item brew;
    private final boolean strong;
    private final Supplier<MobEffectInstance> effect;

    Drink(String cup, @Nullable Item brew, boolean strong, Supplier<MobEffectInstance> effect) {
        this.cup = cup;
        this.brew = brew;
        this.strong = strong;
        this.effect = effect;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static @Nullable Drink brewedFrom(ItemStack stack) {
        for (Drink drink : values()) {
            if (drink.brew != null && stack.is(drink.brew)) {
                return drink;
            }
        }
        return null;
    }

    public Item item() {
        return DecorBlocks.item(getSerializedName());
    }

    public Item cup() {
        return DecorBlocks.item(cup);
    }

    public boolean isStrong() {
        return strong;
    }

    FoodProperties food() {
        return new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).alwaysEdible().usingConvertsTo(cup()).effect(effect, 1).build();
    }

    /** O que beber faz além do efeito: o chá esquenta e corta a tontura; as fortes somam uma dose dela. */
    void swallow(LivingEntity drinker) {
        if (drinker.level().isClientSide) {
            return;
        }
        MobEffectInstance dizzy = drinker.getEffect(ModEffects.TIPSY);
        if (this == HOT_TEA) {
            drinker.setTicksFrozen(0);
            drinker.removeEffect(ModEffects.TIPSY);
        } else if (strong) {
            int doses = dizzy == null ? 0 : Math.min(TIPSY_MOST, dizzy.getAmplifier() + 1);
            drinker.addEffect(new MobEffectInstance(ModEffects.TIPSY, TIPSY_TICKS, doses, false, false, true));
        }
    }

    /** Bebe direto do copo que está na mesa. */
    void drinkFromTable(LivingEntity drinker) {
        drinker.addEffect(effect.get());
        if (drinker instanceof Player player) {
            player.getFoodData().eat(2, 0.3F);
        }
        drinker.level().playSound(null, drinker.blockPosition(), SoundEvents.GENERIC_DRINK, drinker.getSoundSource(), 0.7F, 1);
        swallow(drinker);
    }
}
