package dev.minesla.rpg.kingdom.world;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/** Os quatro países do mundo normal. Cada um ocupa um lado inteiro, da região central até a borda. */
public enum Country implements StringRepresentable {
    NEVARIA(0, -1, 0x9CC8FF),
    TROVALIA(1, 0, 0xE0A060),
    SOLARIA(0, 1, 0xF0C850),
    UMBRALIA(-1, 0, 0xA070D8);

    public static final Codec<Country> CODEC = StringRepresentable.fromEnum(Country::values);
    /** Metade da faixa neutra de 500 blocos, medida na diagonal entre dois países. */
    public static final double HALF_STRIP = 250 * Math.sqrt(2);
    /** A região em volta do centro não é de ninguém. */
    public static final int NEUTRAL_RADIUS = 1000;

    public final int dirX;
    public final int dirZ;
    public final int color;

    Country(int dirX, int dirZ, int color) {
        this.dirX = dirX;
        this.dirZ = dirZ;
        this.color = color;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String getSerializedName() {
        return id();
    }

    /** Coluna leste-oeste de um ponto a {@code forward} blocos do centro do mundo, para dentro do país, e {@code side} para o lado. */
    double worldX(double forward, double side) {
        return forward * dirX - side * dirZ;
    }

    double worldZ(double forward, double side) {
        return forward * dirZ + side * dirX;
    }

    double forward(double x, double z) {
        return x * dirX + z * dirZ;
    }

    double side(double x, double z) {
        return z * dirX - x * dirZ;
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
