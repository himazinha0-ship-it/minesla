package dev.minesla.rpg.gear;

import static dev.minesla.rpg.gear.GearFocus.ARCANE;
import static dev.minesla.rpg.gear.GearFocus.WAR;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.registry.ModAttributes;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.Nullable;

/** Bônus de vestir as quatro peças do mesmo conjunto. */
public final class ArmorSet {
    private static final ResourceLocation BONUS_ID = Minesla.id("set_bonus");
    private static final EquipmentSlot[] SLOTS =
            {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    public record Bonus(Holder<Attribute> attribute, AttributeModifier modifier) {}

    private ArmorSet() {}

    public static List<Bonus> bonus(OreMaterial material, GearFocus focus) {
        boolean war = focus == WAR;
        return switch (material) {
            case MITHRIL -> List.of(war ? percent(Attributes.MOVEMENT_SPEED, 0.12) : add(ModAttributes.MANA_REGEN, 0.4));
            case ORICHALCUM -> List.of(war ? add(ModAttributes.RESISTANCE, 0.25) : add(ModAttributes.SPELL_POWER, 0.2));
            case MANA_CRYSTAL -> List.of(war ? add(ModAttributes.MAX_ENERGY, 60) : add(ModAttributes.MAX_MANA, 150));
            case SANGRITE -> List.of(war ? percent(Attributes.ATTACK_DAMAGE, 0.2) : add(Attributes.MAX_HEALTH, 10));
            case INFERNITE -> List.of(percent(Attributes.BURNING_TIME, -1),
                    war ? add(Attributes.ARMOR_TOUGHNESS, 4) : add(ModAttributes.SPELL_POWER, 0.25));
            case EMBER_CRYSTAL -> List.of(war ? percent(Attributes.ATTACK_SPEED, 0.15) : add(ModAttributes.SPELL_POWER, 0.4));
            case ASTRALITE -> List.of(war ? add(Attributes.MAX_HEALTH, 12) : add(ModAttributes.MANA_REGEN, 0.8));
            case VOIDITE -> List.of(war ? percent(Attributes.ATTACK_DAMAGE, 0.3) : add(ModAttributes.SPELL_POWER, 0.5));
            case STAR_CRYSTAL -> List.of(war ? add(ModAttributes.RESISTANCE, 0.5) : add(ModAttributes.MAX_MANA, 300));
        };
    }

    /** O que cada peça dá sozinha, além da proteção. */
    static void pieceBonus(OreMaterial material, GearFocus focus, String slot, Consumer<Bonus> output) {
        ResourceLocation id = Minesla.id("armor/" + slot);
        int rank = material.rank();
        if (focus == WAR) {
            output.accept(new Bonus(Attributes.ATTACK_DAMAGE, new AttributeModifier(id, 0.03 + 0.01 * rank, Operation.ADD_MULTIPLIED_TOTAL)));
            output.accept(new Bonus(ModAttributes.MAX_ENERGY, new AttributeModifier(id, 10 + 5 * rank, Operation.ADD_VALUE)));
        } else if (focus == ARCANE) {
            output.accept(new Bonus(ModAttributes.MAX_MANA, new AttributeModifier(id, 20 + 12 * rank, Operation.ADD_VALUE)));
            output.accept(new Bonus(ModAttributes.SPELL_POWER, new AttributeModifier(id, 0.05 + 0.02 * rank, Operation.ADD_VALUE)));
            output.accept(new Bonus(ModAttributes.MANA_REGEN, new AttributeModifier(id, 0.08 + 0.02 * rank, Operation.ADD_VALUE)));
        }
    }

    private static void remove(LivingEntity entity, List<Bonus> bonuses) {
        for (Bonus bonus : bonuses) {
            AttributeInstance instance = entity.getAttribute(bonus.attribute);
            if (instance != null) {
                instance.removeModifier(BONUS_ID);
            }
        }
    }

    static Bonus add(Holder<Attribute> attribute, double amount) {
        return new Bonus(attribute, new AttributeModifier(BONUS_ID, amount, Operation.ADD_VALUE));
    }

    private static Bonus percent(Holder<Attribute> attribute, double amount) {
        return new Bonus(attribute, new AttributeModifier(BONUS_ID, amount, Operation.ADD_MULTIPLIED_TOTAL));
    }

    /** A peça do peito, se as quatro formam um conjunto completo. */
    public static @Nullable SetArmorItem worn(LivingEntity entity) {
        SetArmorItem first = null;
        for (EquipmentSlot slot : SLOTS) {
            if (!(entity.getItemBySlot(slot).getItem() instanceof SetArmorItem piece)
                    || first != null && !piece.model().equals(first.model())) {
                return null;
            }
            first = piece;
        }
        return first;
    }

    /** Refaz o bônus depois de qualquer troca de armadura. */
    public static void update(LivingEntity entity) {
        for (OreMaterial material : OreMaterial.values()) {
            for (GearFocus focus : GearFocus.values()) {
                remove(entity, bonus(material, focus));
            }
        }
        for (KingdomSet set : KingdomSet.values()) {
            remove(entity, set.bonus());
        }
        SetArmorItem worn = worn(entity);
        if (worn != null) {
            for (Bonus bonus : worn.setBonus()) {
                AttributeInstance instance = entity.getAttribute(bonus.attribute);
                if (instance != null) {
                    instance.addPermanentModifier(bonus.modifier);
                }
            }
        }
        if (entity.getHealth() > entity.getMaxHealth()) {
            entity.setHealth(entity.getMaxHealth());
        }
    }
}
