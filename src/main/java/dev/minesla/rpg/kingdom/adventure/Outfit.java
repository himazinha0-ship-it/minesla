package dev.minesla.rpg.kingdom.adventure;

import dev.minesla.rpg.kingdom.world.Country;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.world.entity.EquipmentSlot;
import org.jetbrains.annotations.Nullable;

/**
 * Os conjuntos de armadura que os aventureiros conhecem, do pior para o melhor.
 *
 * @param name    o começo do nome dos itens
 * @param level   nível em que um aventureiro passa a comprar este
 * @param price   Coroas por peça, em média
 * @param arcane  {@code null} se serve para qualquer um
 * @param country {@code null}, ou o único reino cuja gente o usa
 */
record Outfit(String name, int level, int price, @Nullable Boolean arcane, @Nullable Country country) {
    static final List<EquipmentSlot> SLOTS = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    private static final List<String> PIECES = List.of("_helmet", "_chestplate", "_leggings", "_boots");
    /** Quanto cada peça custa em relação à média. */
    private static final double[] SHARE = {0.8, 1.3, 1.15, 0.75};

    private static final List<Outfit> LADDER = List.of(
            new Outfit("minecraft:leather", 0, 30, null, null), new Outfit("minecraft:chainmail", 15, 55, false, null),
            new Outfit("mithril_arcane", 18, 300, true, null), new Outfit("minecraft:iron", 28, 65, false, null),
            new Outfit("mithril_war", 50, 300, false, null), new Outfit("mana_crystal_arcane", 60, 450, true, null),
            new Outfit("orichalcum_war", 75, 450, false, null), new Outfit("nevaria_guard", 90, 300, false, Country.NEVARIA),
            new Outfit("trovalia_guard", 90, 300, false, Country.TROVALIA), new Outfit("solaria_guard", 85, 300, false, Country.SOLARIA),
            new Outfit("umbralia_guard", 75, 300, true, Country.UMBRALIA), new Outfit("sangrite_war", 130, 700, false, null),
            new Outfit("ember_crystal_arcane", 150, 900, true, null), new Outfit("infernite_war", 170, 950, false, null),
            new Outfit("astralite_arcane", 200, 1300, true, null), new Outfit("astralite_war", 225, 1400, false, null),
            new Outfit("star_crystal_arcane", 240, 1800, true, null), new Outfit("voidite_war", 270, 1800, false, null));

    String item(EquipmentSlot slot) {
        return name + PIECES.get(SLOTS.indexOf(slot));
    }

    int price(EquipmentSlot slot) {
        return (int) (price * SHARE[SLOTS.indexOf(slot)]);
    }

    /** Coroas que ele paga ao jogador por esta peça. */
    int offer(EquipmentSlot slot) {
        return Math.max(1, (int) Goods.capped(item(slot), 1, price(slot) * 0.5));
    }

    static Stream<List<String>> all() {
        return LADDER.stream().map(outfit -> SLOTS.stream().map(outfit::item).toList());
    }

    /** Os conjuntos que servem para alguém, do pior para o melhor. */
    static List<Outfit> fitting(Hero hero) {
        return LADDER.stream().filter(outfit -> (outfit.arcane == null || outfit.arcane == hero.style.isMagic())
                && (outfit.country == null || outfit.country == hero.home)).toList();
    }

    /** A posição da peça entre as que servem para ele; -1 se não usa nada. */
    static int rank(Hero hero, EquipmentSlot slot, @Nullable String item) {
        List<Outfit> ladder = fitting(hero);
        for (int i = 0; i < ladder.size(); i++) {
            if (ladder.get(i).item(slot).equals(item)) {
                return i;
            }
        }
        return -1;
    }
}
