package dev.minesla.rpg.gear;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.registry.ModAttributes;
import dev.minesla.rpg.registry.ModItems;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;

/** Armaduras das guardas dos reinos. Não têm receita: são vendidas nas lojas. */
public enum KingdomSet {
    /** Entre o Oricalco e a Sangrita. As peles também protegem do frio, por uma tag. */
    NEVARIA_GUARD(40, 4, 6, 8, 4, 2.75F, 0.05F, 0.045, 18, ArmorSet.add(ModAttributes.RESISTANCE, 0.2), ArmorSet.add(ModAttributes.MAX_ENERGY, 30)),
    /** Mais leve que a de Mithril, em troca de golpes mais rápidos e mais energia. */
    TROVALIA_GUARD(36, 3, 6, 7, 3, 2.25F, 0, 0.03, 22, ArmorSet.percent(Attributes.ATTACK_SPEED, 0.15), ArmorSet.add(ModAttributes.MAX_ENERGY, 60)),

    /** Mais leve que a de Nevária e feita para bater. Cada peça também segura parte do fogo: veja {@link GearEvents}. */
    SOLARIA_GUARD(38, 4, 6, 8, 3, 2.5F, 0, 0.05, 15, ArmorSet.percent(Attributes.ATTACK_DAMAGE, 0.15));

    private final String id = name().toLowerCase(Locale.ROOT);
    private final int durability;
    private final Map<ArmorItem.Type, Integer> defense;
    private final float toughness;
    private final float knockback;
    private final double pieceDamage;
    private final double pieceEnergy;
    private final List<ArmorSet.Bonus> bonus;

    KingdomSet(int durability, int helmet, int leggings, int chestplate, int boots, float toughness, float knockback, double pieceDamage,
            double pieceEnergy, ArmorSet.Bonus... bonus) {
        this.durability = durability;
        this.defense = Map.of(ArmorItem.Type.HELMET, helmet, ArmorItem.Type.LEGGINGS, leggings, ArmorItem.Type.CHESTPLATE, chestplate,
                ArmorItem.Type.BOOTS, boots);
        this.toughness = toughness;
        this.knockback = knockback;
        this.pieceDamage = pieceDamage;
        this.pieceEnergy = pieceEnergy;
        this.bonus = List.of(bonus);
    }

    public String id() {
        return id;
    }

    int durability() {
        return durability;
    }

    List<ArmorSet.Bonus> bonus() {
        return bonus;
    }

    public ArmorMaterial armor() {
        return new ArmorMaterial(defense, 14, SoundEvents.ARMOR_EQUIP_NETHERITE, () -> Ingredient.of(ModItems.material(OreMaterial.MITHRIL)),
                List.of(), toughness, knockback);
    }

    void pieceBonus(String slot, Consumer<ArmorSet.Bonus> output) {
        var id = Minesla.id("armor/" + slot);
        output.accept(new ArmorSet.Bonus(Attributes.ATTACK_DAMAGE, new AttributeModifier(id, pieceDamage, Operation.ADD_MULTIPLIED_TOTAL)));
        output.accept(new ArmorSet.Bonus(ModAttributes.MAX_ENERGY, new AttributeModifier(id, pieceEnergy, Operation.ADD_VALUE)));
    }
}
