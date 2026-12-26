package dev.minesla.rpg.kingdom.people;

import dev.minesla.rpg.Minesla;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** A arma que cada guarda carrega: a do reino, quando ela existe. */
final class Arms {
    private static final String[][] BY_COUNTRY = {{"glacier_halberd", "frostfang"}, {"mithril_hammer"}, {"mithril_sword"}, {"mithril_dagger"}};

    private Arms() {}

    static Item weapon(Resident resident) {
        String[] options = BY_COUNTRY[resident.site().country().ordinal()];
        Item item = BuiltInRegistries.ITEM.get(Minesla.id(options[resident.id() % options.length]));
        return item == Items.AIR ? Items.IRON_SWORD : item;
    }
}
