package dev.minesla.rpg.stats;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Mth;

/**
 * O que o jogador escolheu na tecla de velocidade.
 *
 * @param on    se a Destreza acelera o passo
 * @param limit quantas vezes a velocidade normal ele aceita, de 1 a {@link SpeedService#MAX}
 */
public record SpeedSetting(boolean on, float limit) {
    public static final float STEP = 0.25F;
    public static final SpeedSetting DEFAULT = new SpeedSetting(true, SpeedService.MAX);

    public static final Codec<SpeedSetting> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.fieldOf("on").forGetter(SpeedSetting::on),
            Codec.floatRange(1, SpeedService.MAX).fieldOf("limit").forGetter(SpeedSetting::limit)
    ).apply(instance, SpeedSetting::new));

    SpeedSetting toggled() {
        return new SpeedSetting(!on, limit);
    }

    /** Ajustar também liga: quem gira a roda quer ver o efeito. */
    SpeedSetting adjusted(int steps) {
        return new SpeedSetting(true, Mth.clamp(limit + Mth.clamp(steps, -12, 12) * STEP, 1, SpeedService.MAX));
    }
}
