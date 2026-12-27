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

/** Os seis atributos em que o jogador gasta pontos, e o que cada um faz. */
public enum Stat implements StringRepresentable {
    STRENGTH(() -> List.of(new Bonus(Attributes.ATTACK_DAMAGE, Operation.ADD_MULTIPLIED_TOTAL, 5.0))),
    DEFENSE(() -> List.of(new Bonus(ModAttributes.RESISTANCE, Operation.ADD_VALUE, 5.0))),
    /** Andar chega a 4x, e não a 6x como o resto; {@link SpeedService} limita o total. */
    DEXTERITY(() -> List.of(
            new Bonus(Attributes.ATTACK_SPEED, Operation.ADD_MULTIPLIED_TOTAL, 5.0),
            new Bonus(Attributes.MOVEMENT_SPEED, Operation.ADD_MULTIPLIED_TOTAL, SpeedService.MAX - 1))),
    VITALITY(() -> List.of(new Bonus(Attributes.MAX_HEALTH, Operation.ADD_VALUE, 240.0))),
    MAGIC(() -> List.of(
            new Bonus(ModAttributes.MAX_MANA, Operation.ADD_VALUE, 500.0),
            new Bonus(ModAttributes.SPELL_POWER, Operation.ADD_VALUE, 5.0))),
    VIGOR(() -> List.of(new Bonus(ModAttributes.MAX_ENERGY, Operation.ADD_VALUE, 500.0)));

    public static final int MAX_POINTS = 150;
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

    /** O multiplicador do rank da guilda e do título em uso. */
    public ResourceLocation honorId() {
        return Minesla.id("honor/" + name);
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

    /** @param atMax bônus com {@link #MAX_POINTS} pontos; cresce por igual a cada ponto */
    public record Bonus(Holder<Attribute> attribute, Operation operation, double atMax) {
        public double amount(int points) {
            return atMax * points / MAX_POINTS;
        }

        private String format(Stat stat, int points) {
            double amount = amount(points);
            double shown = switch (stat) {
                case VITALITY -> amount / 2; // corações
                case DEFENSE -> 100 * (1 - 1 / (1 + amount)); // dano evitado
                default -> atMax < 100 ? amount * 100 : amount; // porcentagem, ou valor direto
            };
            String text = String.format(Locale.ROOT, stat != VITALITY && shown >= 10 ? "%.0f" : "%.1f", shown);
            return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
        }
    }
}
