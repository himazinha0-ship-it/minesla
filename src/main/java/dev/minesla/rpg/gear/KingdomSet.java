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
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;

/** Armaduras das guardas dos reinos. Não têm receita: são vendidas nas lojas. */
public enum KingdomSet {
    /** Entre o Oricalco e a Sangrita. As peles também protegem do frio, por uma tag. */
    NEVARIA_GUARD(40, 4, 6, 8, 4, 2.75F, 0.05F, List.of(ArmorSet.percent(Attributes.ATTACK_DAMAGE, 0.045), ArmorSet.add(ModAttributes.MAX_ENERGY, 18)),
            ArmorSet.add(ModAttributes.RESISTANCE, 0.2), ArmorSet.add(ModAttributes.MAX_ENERGY, 30)),
    /** Couro e capuz para quem conjura: protege menos que a de Nevária, mais que as arcanas. */
    UMBRALIA_GUARD(40, 3, 5, 7, 3, 1, 0, List.of(ArmorSet.add(ModAttributes.MAX_MANA, 38), ArmorSet.add(ModAttributes.SPELL_POWER, 0.08)),
            ArmorSet.add(ModAttributes.MAX_MANA, 80), ArmorSet.add(ModAttributes.SPELL_POWER, 0.15));

    private final String id = name().toLowerCase(Locale.ROOT);
    private final int durability;
    private final Map<ArmorItem.Type, Integer> defense;
    private final float toughness;
    private final float knockback;
    private final List<ArmorSet.Bonus> piece;
    private final List<ArmorSet.Bonus> bonus;

    /** @param piece o que cada peça dá sozinha, além da proteção */
    KingdomSet(int durability, int helmet, int leggings, int chestplate, int boots, float toughness, float knockback, List<ArmorSet.Bonus> piece,
            ArmorSet.Bonus... bonus) {
        this.durability = durability;
        this.defense = Map.of(ArmorItem.Type.HELMET, helmet, ArmorItem.Type.LEGGINGS, leggings, ArmorItem.Type.CHESTPLATE, chestplate,
                ArmorItem.Type.BOOTS, boots);
        this.toughness = toughness;
        this.knockback = knockback;
        this.piece = piece;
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
        for (ArmorSet.Bonus each : piece) {
            output.accept(new ArmorSet.Bonus(each.attribute(), new AttributeModifier(id, each.modifier().amount(), each.modifier().operation())));
        }
    }
}
