package dev.minesla.rpg.registry;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.combat.StarlightEffect;
import dev.minesla.rpg.combat.StunnedEffect;
import dev.minesla.rpg.magic.GlacialShieldEffect;
import dev.minesla.rpg.kingdom.food.AshenSkinEffect;
import dev.minesla.rpg.kingdom.food.SecondWindEffect;
import dev.minesla.rpg.kingdom.food.LucidityEffect;
import dev.minesla.rpg.kingdom.food.WarmthEffect;
import dev.minesla.rpg.kingdom.food.ZestEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEffects {
    private static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, Minesla.MOD_ID);

    public static final DeferredHolder<MobEffect, StunnedEffect> STUNNED =
            EFFECTS.register("stunned", StunnedEffect::new);

    public static final DeferredHolder<MobEffect, GlacialShieldEffect> GLACIAL_SHIELD =
            EFFECTS.register("glacial_shield", GlacialShieldEffect::new);

    /** Preço da Adaga do Ritual já pago: mais dano com armas e magias. */
    public static final DeferredHolder<MobEffect, MobEffect> BLOOD_PACT = EFFECTS.register("blood_pact", () ->
            new SimpleEffect(MobEffectCategory.BENEFICIAL, 0xC8283C)
                    .addAttributeModifier(Attributes.ATTACK_DAMAGE, Minesla.id("blood_pact"), 0.4, Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(ModAttributes.SPELL_POWER, Minesla.id("blood_pact"), 0.4, Operation.ADD_MULTIPLIED_TOTAL));

    /** Veneno das Presas Astrais. */
    public static final DeferredHolder<MobEffect, StarlightEffect> STARLIGHT = EFFECTS.register("starlight", StarlightEffect::new);

    /** Calor das comidas de Nevária: 5% de resistência por nível, até 15%. */
    public static final DeferredHolder<MobEffect, WarmthEffect> WARMTH = EFFECTS.register("warmth", WarmthEffect::new);
    /** Comidas de Trovália. */
    public static final DeferredHolder<MobEffect, SecondWindEffect> SECOND_WIND = EFFECTS.register("second_wind", SecondWindEffect::new);

    /** Tempero das comidas de Solária: 5% de dano corpo a corpo por nível, até 15%. */
    public static final DeferredHolder<MobEffect, ZestEffect> ZEST = EFFECTS.register("zest", ZestEffect::new);

    /** Comidas de Umbrália: 5% de mana máxima por nível, até 15%. */
    public static final DeferredHolder<MobEffect, LucidityEffect> LUCIDITY = EFFECTS.register("lucidity", LucidityEffect::new);

    /** Comidas de Cindária: seguram 15% do dano de fogo e lava por nível, até 45%. */
    public static final DeferredHolder<MobEffect, AshenSkinEffect> ASHEN_SKIN = EFFECTS.register("ashen_skin", AshenSkinEffect::new);

    /** Doses de bebida forte: a tela só balança a partir da terceira. */
    public static final DeferredHolder<MobEffect, MobEffect> TIPSY =
            EFFECTS.register("tipsy", () -> new SimpleEffect(MobEffectCategory.NEUTRAL, 0xD89428));

    private static final class SimpleEffect extends MobEffect {
        private SimpleEffect(MobEffectCategory category, int color) {
            super(category, color);
        }
    }

    private ModEffects() {}

    public static void register(IEventBus modBus) {
        EFFECTS.register(modBus);
    }
}
