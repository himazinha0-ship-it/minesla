package dev.minesla.rpg.kingdom.fame;

import dev.minesla.rpg.kingdom.world.Country;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/** A posição de um jogador em um reino, conforme a reputação nele. */
public enum Standing {
    WANTED(Fame.LOWEST), STRANGER(0), FRIEND(100), KNIGHT(300), LORD(700);

    /** Reputação em que esta posição começa. */
    public final int from;

    Standing(int from) {
        this.from = from;
    }

    public static Standing of(int reputation) {
        Standing reached = WANTED;
        for (Standing each : values()) {
            reached = reputation >= each.from ? each : reached;
        }
        return reached;
    }

    public boolean atLeast(Standing other) {
        return ordinal() >= other.ordinal();
    }

    public Standing next() {
        return this == LORD ? null : values()[ordinal() + 1];
    }

    /** Amigo e Lorde têm nome próprio em cada reino. */
    public Component displayName(Country country) {
        String id = name().toLowerCase(Locale.ROOT);
        return Component.translatable(atLeast(FRIEND) ? "title.minesla." + country.id() + "_" + id : "standing.minesla." + id);
    }
}
