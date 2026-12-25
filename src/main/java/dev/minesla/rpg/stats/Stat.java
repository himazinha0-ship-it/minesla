package dev.minesla.rpg.stats;

import com.mojang.serialization.Codec;
import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.registry.ModAttributes;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Os seis atributos em que o jogador gasta pontos, e o que cada ponto faz. */
public enum Stat implements StringRepresentable {
    STRENGTH(() -> List.of(new Bonus(Attributes.ATTACK_DAMAGE, Operation.ADD_MULTIPLIED_TOTAL, 0.02))),
    DEFENSE(() -> List.of(new Bonus(ModAttributes.DAMAGE_REDUCTION, Operation.ADD_VALUE, 0.008))),
    DEXTERITY(() -> List.of(new Bonus(Attributes.ATTACK_SPEED, Operation.ADD_MULTIPLIED_TOTAL, 0.012))),
    VITALITY(() -> List.of(new Bonus(Attributes.MAX_HEALTH, Operation.ADD_VALUE, 0.8))),
    MAGIC(() -> List.of(
            new Bonus(ModAttributes.MAX_MANA, Operation.ADD_VALUE, 4.0),
            new Bonus(ModAttributes.SPELL_POWER, Operation.ADD_VALUE, 0.02))),
    VIGOR(() -> List.of(new Bonus(ModAttributes.MAX_ENERGY, Operation.ADD_VALUE, 2.0)));

    public static final int MAX_POINTS = 50;
    public static final Codec<Stat> CODEC = StringRepresentable.fromEnum(Stat::values);

    private final String name = name().toLowerCase(Locale.ROOT);
    private final Supplier<List<Bonus>> bonuses;

    Stat(Supplier<List<Bonus>> bonuses) {
        this.bonuses = bonuses;
    }

    /** Lido só depois do registro, porque alguns atributos são do próprio mod. */
    public List<Bonus> bonuses() {
        return bonuses.get();
    }

    public ResourceLocation modifierId() {
        return Minesla.id("stat/" + name);
    }

    public ResourceLocation icon() {
        return Minesla.id("textures/gui/stat/" + name + ".png");
    }

    public Component displayName() {
        return Component.translatable("stat.minesla." + name);
    }

    public Component description() {
        return Component.translatable("stat.minesla." + name + ".desc");
    }

    /** Texto curto do efeito com {@code points} pontos, por exemplo "+24% de dano". */
    public Component effect(int points) {
        Object[] args = bonuses().stream().map(bonus -> bonus.format(this, points)).toArray();
        return Component.translatable("stat.minesla." + name + ".effect", args);
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public record Bonus(Holder<Attribute> attribute, Operation operation, double perPoint) {
        private String format(Stat stat, int points) {
            double total = perPoint * points;
            if (stat == VITALITY) {
                total /= 2; // mostrado em corações
            } else if (operation != Operation.ADD_VALUE || perPoint < 0.1) {
                total *= 100; // mostrado em porcentagem
            }
            String text = String.format(Locale.ROOT, "%.1f", total);
            return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
        }
    }
}
