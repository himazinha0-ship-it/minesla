package dev.minesla.rpg.kingdom.people;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.kingdom.world.Country;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** A arma que cada guarda carrega: a do reino. */
public final class Arms {
    private static final String[][] BY_COUNTRY = {{"glacier_halberd", "frostfang"}, {"lightning_spear", "stormneedle"}, {"ember_glaive", "solar_scimitar"}, {"umbral_scythe", "nightfang"},
            {"forge_hammer", "cinder_blade"}, {"eclipse_scythe", "astral_rapier"}};

    private Arms() {}

    static Item weapon(Resident resident) {
        return weapon(resident.site().country(), resident.id());
    }

    public static Item weapon(Country country, int number) {
        String[] options = BY_COUNTRY[country.ordinal()];
        Item item = BuiltInRegistries.ITEM.get(Minesla.id(options[number % options.length]));
        return item == Items.AIR ? Items.IRON_SWORD : item;
    }
}
