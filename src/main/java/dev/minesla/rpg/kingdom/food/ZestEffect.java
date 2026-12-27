package dev.minesla.rpg.kingdom.food;

import dev.minesla.rpg.Minesla;
import java.util.function.BiConsumer;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Tempero: aumenta o dano corpo a corpo. Níveis acima do terceiro, só possíveis por comando, valem o mesmo que ele. */
public final class ZestEffect extends MobEffect {
    public static final double PER_LEVEL = 0.05;
    private static final int STRONGEST = 2;

    public ZestEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xE83C18);
        addAttributeModifier(Attributes.ATTACK_DAMAGE, Minesla.id("zest"), PER_LEVEL, Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public void addAttributeModifiers(AttributeMap attributes, int amplifier) {
        super.addAttributeModifiers(attributes, Math.min(amplifier, STRONGEST));
    }

    @Override
    public void createModifiers(int amplifier, BiConsumer<Holder<Attribute>, AttributeModifier> output) {
        super.createModifiers(Math.min(amplifier, STRONGEST), output);
    }
}
