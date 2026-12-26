package dev.minesla.rpg.kingdom.people;

import dev.minesla.rpg.Minesla;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** A arma que cada guarda carrega: a do reino. */
final class Arms {
    private static final String[][] BY_COUNTRY = {{"glacier_halberd", "frostfang"}, {"lightning_spear", "stormneedle"}, {"ember_glaive", "solar_scimitar"}, {"umbral_scythe", "nightfang"},
            {"forge_hammer", "cinder_blade"}, {"eclipse_scythe", "astral_rapier"}};

    private Arms() {}

    static Item weapon(Resident resident) {
        String[] options = BY_COUNTRY[resident.site().country().ordinal()];
        Item item = BuiltInRegistries.ITEM.get(Minesla.id(options[resident.id() % options.length]));
        return item == Items.AIR ? Items.IRON_SWORD : item;
    }
}
