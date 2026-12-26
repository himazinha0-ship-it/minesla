package dev.minesla.rpg.artifact;

import com.mojang.serialization.Codec;
import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.registry.ModAttributes;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * O que um artefato pode dar. As porcentagens usam {@code ADD_MULTIPLIED_BASE}: somam entre si e com as das armaduras,
 * e o que os pontos, o rank e o título dão multiplica o total.
 */
public enum ArtifactStat implements StringRepresentable {
    HEARTS(() -> Attributes.MAX_HEALTH, Operation.ADD_VALUE, 24, 1, 3),
    DAMAGE(() -> Attributes.ATTACK_DAMAGE, Operation.ADD_VALUE, 3, 0.2, 0.5),
    MANA(() -> ModAttributes.MAX_MANA, Operation.ADD_VALUE, 200, 8, 20),
    ENERGY(() -> ModAttributes.MAX_ENERGY, Operation.ADD_VALUE, 120, 5, 12),
    HEALTH_PERCENT(() -> Attributes.MAX_HEALTH, Operation.ADD_MULTIPLIED_BASE, 0.65, 0.025, 0.05),
    DAMAGE_PERCENT(() -> Attributes.ATTACK_DAMAGE, Operation.ADD_MULTIPLIED_BASE, 0.65, 0.015, 0.035),
    SPELL_PERCENT(() -> ModAttributes.SPELL_POWER, Operation.ADD_MULTIPLIED_BASE, 0.65, 0.015, 0.035),
    MANA_PERCENT(() -> ModAttributes.MAX_MANA, Operation.ADD_MULTIPLIED_BASE, 0.65, 0.03, 0.06),
    ENERGY_PERCENT(() -> ModAttributes.MAX_ENERGY, Operation.ADD_MULTIPLIED_BASE, 0.65, 0.03, 0.06),
    MANA_REGEN(() -> ModAttributes.MANA_REGEN, Operation.ADD_MULTIPLIED_BASE, 0.65, 0.03, 0.06),
    ATTACK_SPEED(() -> Attributes.ATTACK_SPEED, Operation.ADD_MULTIPLIED_BASE, 0.4, 0.015, 0.03),
    CRIT_CHANCE(() -> ModAttributes.CRIT_CHANCE, Operation.ADD_VALUE, 0.25, 0.012, 0.028),
    CRIT_DAMAGE(() -> ModAttributes.CRIT_DAMAGE, Operation.ADD_VALUE, 0.65, 0.025, 0.05);

    /** Nenhuma porcentagem de um artefato passa disto, seja principal ou substatus (pedido do Ever). */
    public static final double MAX_PERCENT = 0.65;
    public static final Codec<ArtifactStat> CODEC = StringRepresentable.fromEnum(ArtifactStat::values);

    private final String name = name().toLowerCase(Locale.ROOT);
    private final Supplier<Holder<Attribute>> attribute;
    final Operation operation;
    /** Status principal de um lendário perfeito no nível 15. */
    final double main;
    /** Valor inicial de um substatus de lendário. */
    final double low;
    final double high;

    ArtifactStat(Supplier<Holder<Attribute>> attribute, Operation operation, double main, double low, double high) {
        this.attribute = attribute;
        this.operation = operation;
        this.main = main;
        this.low = low;
        this.high = high;
    }

    public Holder<Attribute> attribute() {
        return attribute.get();
    }

    public boolean isPercent() {
        return ordinal() >= HEALTH_PERCENT.ordinal();
    }

    /** O meio da faixa em que um substatus de lendário começa. */
    public double middle() {
        return (low + high) / 2;
    }

    double cap(double value) {
        return isPercent() ? Math.min(value, MAX_PERCENT) : value;
    }

    ResourceLocation modifierId() {
        return Minesla.id("artifact/" + name);
    }

    /** Por exemplo "+61,2% de dano mágico". */
    public Component describe(double value) {
        double shown = this == HEARTS ? value / 2 : isPercent() ? value * 100 : value;
        return Component.translatable("artifact_stat.minesla." + name, number(shown));
    }

    /** Uma casa decimal, com a vírgula ou o ponto do idioma. */
    public static String number(double value) {
        String text = String.format(Locale.ROOT, "%.1f", value);
        text = text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
        return text.replace(".", Language.getInstance().getOrDefault("gui.minesla.decimal", "."));
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
