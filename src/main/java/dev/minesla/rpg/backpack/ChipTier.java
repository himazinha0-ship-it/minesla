package dev.minesla.rpg.backpack;

import java.util.Locale;

/** Os níveis de um chip, um por minério. O primeiro é de madeira e couro. */
public enum ChipTier {
    BASIC, STONE, IRON, GOLD, DIAMOND, NETHERITE, MITHRIL, ORICHALCUM, SANGRITE, INFERNITE, ASTRALITE, VOIDITE;

    private final String id = name().toLowerCase(Locale.ROOT);

    public String id() {
        return id;
    }

    /** De 1 a 12. */
    public int level() {
        return ordinal() + 1;
    }
}
