package dev.minesla.rpg.kingdom.world;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/** Os quatro países do mundo normal. Cada um ocupa um lado inteiro, da região central até a borda. */
public enum Country implements StringRepresentable {
    NEVARIA(0, -1, 0x9CC8FF, true),
    TROVALIA(1, 0, 0xE0A060, false),
    SOLARIA(0, 1, 0xF0C850, false),
    UMBRALIA(-1, 0, 0xA070D8, false);

    public static final Codec<Country> CODEC = StringRepresentable.fromEnum(Country::values);
    /** Metade da faixa neutra de 500 blocos, medida na diagonal entre dois países. */
    private static final double HALF_STRIP = 250 * Math.sqrt(2);
    /** A região em volta do centro não é de ninguém. */
    public static final int NEUTRAL_RADIUS = 1000;

    public final int dirX;
    public final int dirZ;
    public final int color;
    /** Se o reino já foi construído. Os outros só aparecem como fronteira no Atlas. */
    public final boolean built;

    Country(int dirX, int dirZ, int color, boolean built) {
        this.dirX = dirX;
        this.dirZ = dirZ;
        this.color = color;
        this.built = built;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String getSerializedName() {
        return id();
    }

    public Component displayName() {
        return Component.translatable("country.minesla." + id());
    }

    public boolean contains(double x, double z) {
        double forward = x * dirX + z * dirZ;
        double side = Math.abs(x * dirZ + z * dirX);
        return forward - side > HALF_STRIP && x * x + z * z > (double) NEUTRAL_RADIUS * NEUTRAL_RADIUS;
    }

    /** O país daquele ponto, ou {@code null} na faixa neutra e no centro. */
    public static Country at(double x, double z) {
        for (Country country : values()) {
            if (country.contains(x, z)) {
                return country;
            }
        }
        return null;
    }
}
