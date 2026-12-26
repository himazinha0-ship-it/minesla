package dev.minesla.rpg.gear;

import static dev.minesla.rpg.gear.GearFocus.ARCANE;
import static dev.minesla.rpg.gear.GearFocus.WAR;

import dev.minesla.rpg.gear.SetPower.Kind;
import dev.minesla.rpg.registry.ModItems;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;

/** Armaduras das guardas dos reinos. Não têm receita: são vendidas nas lojas. */
public enum KingdomSet {
    /** Entre o Oricalco e a Sangrita. As peles também protegem do frio, por uma tag. */
    NEVARIA_GUARD(40, 4, 6, 8, 4, 2.75F, 0.05F, WAR, 1.5, new ArmorSet.Tiers(List.of(ArmorSet.cut(0.08)),
            List.of(ArmorSet.damage(0.1), ArmorSet.energy(60), ArmorSet.cut(0.04)), new SetPower(Kind.THORNS, 20))),
    /** Mais leve que a de Mithril, em troca de golpes mais rápidos e mais energia. */
    TROVALIA_GUARD(36, 3, 6, 7, 3, 2.25F, 0, WAR, 1, new ArmorSet.Tiers(List.of(ArmorSet.percent(Attributes.ATTACK_SPEED, 0.12)),
            List.of(ArmorSet.damage(0.08), ArmorSet.energy(80)), new SetPower(Kind.SKILL, 20))),
    /** Mais leve que a de Nevária e feita para bater. Cada peça também segura parte do fogo: veja {@link GearEvents}. */
    SOLARIA_GUARD(38, 4, 6, 8, 3, 2.5F, 0, WAR, 2, new ArmorSet.Tiers(List.of(ArmorSet.damage(0.15)),
            List.of(ArmorSet.damage(0.05), ArmorSet.percent(Attributes.MOVEMENT_SPEED, 0.05)), new SetPower(Kind.BURN, 20))),
    /** Couro e capuz para quem conjura: protege menos que a de Nevária, mais que as arcanas. */
    UMBRALIA_GUARD(40, 3, 5, 7, 3, 1, 0, ARCANE, 2, new ArmorSet.Tiers(List.of(ArmorSet.mana(100)),
            List.of(ArmorSet.power(0.14), ArmorSet.regen(0.3)), new SetPower(Kind.HASTE, 20))),
    // Estelária
    /** Perto da de Infernita, para quem não para no lugar: anda, rola e cai melhor. */
    ESTELARIA_GUARD(46, 4, 7, 9, 4, 3, 0.05F, WAR, 3, new ArmorSet.Tiers(List.of(ArmorSet.percent(Attributes.MOVEMENT_SPEED, 0.12)),
            List.of(ArmorSet.percent(Attributes.MOVEMENT_SPEED, 0.08), ArmorSet.energy(80), ArmorSet.add(Attributes.SAFE_FALL_DISTANCE, 10)),
            new SetPower(Kind.ENDURANCE, 30))),
    // Cindária
    /** Pedra negra, quase tão dura quanto a Infernita: feita para aguentar. */
    CINDARIA_GUARD(44, 4, 7, 9, 4, 3.25F, 0.05F, WAR, 2.5, new ArmorSet.Tiers(List.of(ArmorSet.cut(0.1)),
            List.of(ArmorSet.damage(0.15), ArmorSet.cut(0.05)), new SetPower(Kind.LAST_STAND, 30)));

    private final String id = name().toLowerCase(Locale.ROOT);
    private final int durability;
    private final Map<ArmorItem.Type, Integer> defense;
    private final float toughness;
    private final float knockback;
    private final GearFocus focus;
    private final double rank;
    private final ArmorSet.Tiers tiers;

    /** @param rank a força das peças, na mesma régua de {@link OreMaterial#rank} */
    KingdomSet(int durability, int helmet, int leggings, int chestplate, int boots, float toughness, float knockback, GearFocus focus,
            double rank, ArmorSet.Tiers tiers) {
        this.durability = durability;
        this.defense = Map.of(ArmorItem.Type.HELMET, helmet, ArmorItem.Type.LEGGINGS, leggings, ArmorItem.Type.CHESTPLATE, chestplate,
                ArmorItem.Type.BOOTS, boots);
        this.toughness = toughness;
        this.knockback = knockback;
        this.focus = focus;
        this.rank = rank;
        this.tiers = tiers;
    }

    public String id() {
        return id;
    }

    int durability() {
        return durability;
    }

    ArmorSet.Tiers tiers() {
        return tiers;
    }

    public ArmorMaterial armor() {
        return new ArmorMaterial(defense, 14, SoundEvents.ARMOR_EQUIP_NETHERITE, () -> Ingredient.of(ModItems.material(repair())),
                List.of(), toughness, knockback);
    }

    private OreMaterial repair() {
        return this == CINDARIA_GUARD ? OreMaterial.INFERNITE : OreMaterial.MITHRIL;
    }

    /** Feita em cima de um lago de lava: não queima se cair nela. */
    public boolean fireproof() {
        return this == CINDARIA_GUARD;
    }

    List<ArmorSet.Bonus> piece(EquipmentSlot slot) {
        return ArmorSet.piece(focus, rank, slot);
    }
}
