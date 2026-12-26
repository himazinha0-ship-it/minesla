package dev.minesla.rpg.gear;

import static dev.minesla.rpg.gear.GearFocus.WAR;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.gear.SetPower.Kind;
import dev.minesla.rpg.registry.ModAttributes;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.Nullable;

/**
 * Bônus de armadura: um por peça, conforme o lugar dela; um com duas peças do mesmo conjunto; e mais um com as quatro, que traz
 * também um {@link SetPower}. Dois pares de conjuntos diferentes somam os dois bônus de duas peças.
 */
public final class ArmorSet {
    /** Peças do mesmo conjunto para o primeiro e para o segundo bônus. */
    public static final int PAIR = 2;
    public static final int FULL = 4;
    /** Começo do id de todo bônus de conjunto; é por ele que os antigos são achados e tirados. */
    private static final String BONUS_ID = "set_bonus";
    private static final EquipmentSlot[] SLOTS =
            {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /** @param operation {@code ADD_MULTIPLIED_BASE} para porcentagens, que assim se somam entre peças e conjuntos */
    public record Bonus(Holder<Attribute> attribute, double amount, Operation operation) {
        AttributeModifier modifier(ResourceLocation id) {
            return new AttributeModifier(id, amount, operation);
        }

        public AttributeModifier shown() {
            return modifier(Minesla.id(BONUS_ID));
        }
    }

    /** @param full o que as quatro peças acrescentam ao bônus de duas */
    public record Tiers(List<Bonus> pair, List<Bonus> full, SetPower power) {}

    private ArmorSet() {}

    static Tiers tiers(OreMaterial material, GearFocus focus) {
        return focus == WAR ? war(material) : arcane(material);
    }

    private static Tiers war(OreMaterial material) {
        return switch (material) {
            case MITHRIL -> new Tiers(List.of(percent(Attributes.MOVEMENT_SPEED, 0.1)), List.of(damage(0.1), cut(0.05)), new SetPower(Kind.ENDURANCE, 25));
            case ORICHALCUM -> new Tiers(List.of(cut(0.08)), List.of(damage(0.1), cut(0.06)), new SetPower(Kind.THORNS, 30));
            case MANA_CRYSTAL -> new Tiers(List.of(energy(80)), List.of(damage(0.12), energy(80)), new SetPower(Kind.SKILL, 30));
            case SANGRITE -> new Tiers(List.of(damage(0.25)), List.of(health(30), cut(0.05)), new SetPower(Kind.LEECH, 5));
            case INFERNITE -> new Tiers(List.of(fireproof(), damage(0.1)), List.of(damage(0.2), cut(0.06)), new SetPower(Kind.BURN, 25));
            case EMBER_CRYSTAL -> new Tiers(List.of(percent(Attributes.ATTACK_SPEED, 0.15)), List.of(percent(Attributes.ATTACK_SPEED, 0.1), damage(0.12)),
                    new SetPower(Kind.EXECUTE, 30));
            case ASTRALITE -> new Tiers(List.of(health(30)), List.of(health(30), cut(0.1)), new SetPower(Kind.LAST_STAND, 40));
            case VOIDITE -> new Tiers(List.of(damage(0.3)), List.of(cut(0.06)), new SetPower(Kind.COMBO, 50));
            case STAR_CRYSTAL -> new Tiers(List.of(cut(0.12)), List.of(damage(0.15), cut(0.08)), new SetPower(Kind.PARRY_HEAL, 10));
        };
    }

    private static Tiers arcane(OreMaterial material) {
        return switch (material) {
            case MITHRIL -> new Tiers(List.of(regen(0.4)), List.of(power(0.1), mana(80)), new SetPower(Kind.THRIFT, 20));
            case ORICHALCUM -> new Tiers(List.of(power(0.1)), List.of(mana(60), cut(0.08)), new SetPower(Kind.LAST_STAND, 30));
            case MANA_CRYSTAL -> new Tiers(List.of(mana(150)), List.of(power(0.08), regen(0.4)), new SetPower(Kind.MANA_SHIELD, 25));
            case SANGRITE -> new Tiers(List.of(health(20)), List.of(power(0.12), health(20)), new SetPower(Kind.LEECH, 6));
            case INFERNITE -> new Tiers(List.of(fireproof(), power(0.08)), List.of(power(0.1), cut(0.05)), new SetPower(Kind.BURN, 25));
            case EMBER_CRYSTAL -> new Tiers(List.of(power(0.16)), List.of(regen(0.5), cut(0.04)), new SetPower(Kind.HASTE, 25));
            case ASTRALITE -> new Tiers(List.of(regen(0.8)), List.of(power(0.12), mana(150)), new SetPower(Kind.THRIFT, 35));
            case VOIDITE -> new Tiers(List.of(power(0.2)), List.of(mana(150), cut(0.06)), new SetPower(Kind.SPELL_COMBO, 50));
            case STAR_CRYSTAL -> new Tiers(List.of(mana(300)), List.of(power(0.12), cut(0.06)), new SetPower(Kind.MANA_SHIELD, 40));
        };
    }

    /** O que cada peça dá sozinha, além da proteção: elmo, força; peitoral, corte de dano; calças, reservas; botas, ritmo. */
    static List<Bonus> piece(GearFocus focus, double rank, EquipmentSlot slot) {
        boolean war = focus == WAR;
        return switch (slot) {
            case HEAD -> List.of(war ? damage(0.08 + 0.03 * rank) : power(0.05 + 0.02 * rank));
            case CHEST -> List.of(cut(war ? 0.08 + 0.024 * rank : 0.06 + 0.02 * rank));
            case LEGS -> war ? List.of(percent(Attributes.ATTACK_SPEED, 0.05 + 0.02 * rank), energy(40 + 20 * rank)) : List.of(mana(80 + 48 * rank));
            default -> List.of(war ? percent(Attributes.MOVEMENT_SPEED, 0.04 + 0.02 * rank) : regen(0.32 + 0.08 * rank));
        };
    }

    static Bonus damage(double amount) {
        return percent(Attributes.ATTACK_DAMAGE, amount);
    }

    static Bonus power(double amount) {
        return percent(ModAttributes.SPELL_POWER, amount);
    }

    static Bonus cut(double amount) {
        return add(ModAttributes.DAMAGE_CUT, amount);
    }

    static Bonus energy(double amount) {
        return add(ModAttributes.MAX_ENERGY, amount);
    }

    static Bonus mana(double amount) {
        return add(ModAttributes.MAX_MANA, amount);
    }

    static Bonus regen(double amount) {
        return add(ModAttributes.MANA_REGEN, amount);
    }

    private static Bonus health(double amount) {
        return add(Attributes.MAX_HEALTH, amount);
    }

    private static Bonus fireproof() {
        return new Bonus(Attributes.BURNING_TIME, -1, Operation.ADD_MULTIPLIED_TOTAL);
    }

    private static Bonus add(Holder<Attribute> attribute, double amount) {
        return new Bonus(attribute, amount, Operation.ADD_VALUE);
    }

    static Bonus percent(Holder<Attribute> attribute, double amount) {
        return new Bonus(attribute, amount, Operation.ADD_MULTIPLIED_BASE);
    }

    /** Quantas peças daquele conjunto a criatura veste. */
    public static int count(LivingEntity entity, SetArmorItem set) {
        int count = 0;
        for (EquipmentSlot slot : SLOTS) {
            if (entity.getItemBySlot(slot).getItem() instanceof SetArmorItem piece && piece.model().equals(set.model())) {
                count++;
            }
        }
        return count;
    }

    /** A peça do elmo, se as quatro formam um conjunto completo. */
    public static @Nullable SetArmorItem worn(LivingEntity entity) {
        return entity.getItemBySlot(SLOTS[0]).getItem() instanceof SetArmorItem first && count(entity, first) == FULL ? first : null;
    }

    /** Refaz os bônus depois de qualquer troca de armadura. São permanentes para a vida salva não ser cortada ao entrar no mundo. */
    public static void update(LivingEntity entity) {
        BuiltInRegistries.ATTRIBUTE.holders().filter(entity.getAttributes()::hasAttribute).map(entity::getAttribute).forEach(instance -> {
            for (AttributeModifier modifier : List.copyOf(instance.getModifiers())) {
                if (modifier.id().getNamespace().equals(Minesla.MOD_ID) && modifier.id().getPath().startsWith(BONUS_ID)) {
                    instance.removeModifier(modifier.id());
                }
            }
        });
        Set<String> seen = new HashSet<>();
        for (EquipmentSlot slot : SLOTS) {
            if (entity.getItemBySlot(slot).getItem() instanceof SetArmorItem piece && seen.add(piece.model())) {
                int count = count(entity, piece);
                if (count >= PAIR) {
                    apply(entity, piece.tiers().pair(), piece.model() + "/pair");
                }
                if (count >= FULL) {
                    apply(entity, piece.tiers().full(), piece.model() + "/full");
                }
            }
        }
        if (entity.getHealth() > entity.getMaxHealth()) {
            entity.setHealth(entity.getMaxHealth());
        }
    }

    private static void apply(LivingEntity entity, List<Bonus> bonuses, String name) {
        for (Bonus bonus : bonuses) {
            AttributeInstance instance = entity.getAttribute(bonus.attribute);
            if (instance != null) {
                instance.addOrReplacePermanentModifier(bonus.modifier(Minesla.id(BONUS_ID + "/" + name)));
            }
        }
    }
}
