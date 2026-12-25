package dev.minesla.rpg.gear;

import dev.minesla.rpg.registry.ModItems;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.SimpleTier;

/**
 * Os nove minérios. Os metais fazem armas e ferramentas; os cristais, cajados. Todos fazem armadura.
 *
 * <p>{@code rank} vai de 0 a 5 e define a força do material.
 */
public enum OreMaterial {
    MITHRIL(true, 0, 1400, 3.5F), ORICHALCUM(true, 1, 1900, 4.5F), SANGRITE(true, 2, 2300, 5.5F),
    INFERNITE(true, 3, 2800, 7.0F), ASTRALITE(true, 4, 3300, 8.5F), VOIDITE(true, 5, 4000, 10.0F),
    MANA_CRYSTAL(false, 1, 1900, 4.5F), EMBER_CRYSTAL(false, 3, 2800, 7.0F), STAR_CRYSTAL(false, 5, 4000, 10.0F);

    private static final int[][] WAR_DEFENSE = {
            {3, 6, 8, 3}, {4, 6, 8, 3}, {4, 7, 8, 4}, {4, 7, 9, 4}, {5, 7, 9, 4}, {5, 8, 10, 4}};
    private static final int[][] ARCANE_DEFENSE = {
            {2, 4, 5, 2}, {2, 5, 6, 2}, {3, 5, 6, 2}, {3, 5, 6, 3}, {3, 6, 7, 3}, {4, 6, 7, 3}};

    private final String id = name().toLowerCase(Locale.ROOT);
    private final boolean metal;
    private final int rank;
    private final Tier tier;

    OreMaterial(boolean metal, int rank, int uses, float damage) {
        this.metal = metal;
        this.rank = rank;
        this.tier = new SimpleTier(rank == 0 ? BlockTags.INCORRECT_FOR_DIAMOND_TOOL : BlockTags.INCORRECT_FOR_NETHERITE_TOOL,
                uses, 8.5F + rank, damage, 14 + rank * 2, this::repairIngredient);
    }

    public String id() {
        return id;
    }

    public boolean isMetal() {
        return metal;
    }

    public int rank() {
        return rank;
    }

    public Tier tier() {
        return tier;
    }

    /** Barra dos metais ou o próprio cristal. */
    public Ingredient repairIngredient() {
        return Ingredient.of(ModItems.material(this));
    }

    public ArmorMaterial armor(GearFocus focus) {
        int[] values = (focus == GearFocus.WAR ? WAR_DEFENSE : ARCANE_DEFENSE)[rank];
        Map<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        defense.put(ArmorItem.Type.HELMET, values[0]);
        defense.put(ArmorItem.Type.LEGGINGS, values[1]);
        defense.put(ArmorItem.Type.CHESTPLATE, values[2]);
        defense.put(ArmorItem.Type.BOOTS, values[3]);
        boolean war = focus == GearFocus.WAR;
        return new ArmorMaterial(defense, war ? 12 + rank : 18 + rank * 2,
                war ? SoundEvents.ARMOR_EQUIP_NETHERITE : SoundEvents.ARMOR_EQUIP_LEATHER, this::repairIngredient,
                List.of(), war ? 2 + rank * 0.5F : 0.5F * rank, war ? rank * 0.02F : 0);
    }

    int armorDurability() {
        return 34 + rank * 4;
    }
}
