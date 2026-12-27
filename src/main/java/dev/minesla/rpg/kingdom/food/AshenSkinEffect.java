package dev.minesla.rpg.kingdom.food;

import dev.minesla.rpg.registry.ModEffects;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/** Pele de Cinza: segura parte do dano de fogo e lava. Níveis acima do terceiro, só possíveis por comando, valem o mesmo que ele. */
public final class AshenSkinEffect extends MobEffect {
    public static final float PER_LEVEL = 0.15F;
    private static final int STRONGEST = 2;

    public AshenSkinEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x988E90);
    }

    /** Parte do dano que um nível do efeito segura. */
    static float ward(int amplifier) {
        return PER_LEVEL * (Math.clamp(amplifier, 0, STRONGEST) + 1);
    }

    /** Quanto do dano de fogo ainda passa. */
    public static float fireLeft(LivingEntity entity) {
        MobEffectInstance effect = entity.getEffect(ModEffects.ASHEN_SKIN);
        return effect == null ? 1 : 1 - ward(effect.getAmplifier());
    }
}
