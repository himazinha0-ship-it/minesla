package dev.minesla.rpg.kingdom.city;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Os 13 tipos de loja. O que cada um vende e compra fica em {@code data/minesla/shops/<tipo>.json}. */
public enum ShopKind {
    WEAPONS, ARMOR, TOOLS, FOOD, BAKERY, POTIONS, MAGIC, BUILDING, FARM, HUNTER, JEWELS, TRAVEL,
    /** Ferramentas de quem entra sem bater. Só nas cidades da planta nova. */
    UTILITY;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component displayName() {
        return Component.translatable("shop.minesla." + id());
    }
}
