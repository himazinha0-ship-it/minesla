package dev.minesla.rpg.kingdom.world;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;

/**
 * Os seis reinos. Os quatro primeiros são países do mundo normal, e cada um ocupa um lado inteiro, da região central até a borda.
 * Cindária e Estelária têm só a capital, no centro do Nether e do End. Novos entram no fim, porque a ordem é usada em contas e pacotes.
 */
public enum Country implements StringRepresentable {
    NEVARIA(0, -1, 0x9CC8FF),
    TROVALIA(1, 0, 0xE0A060),
    SOLARIA(0, 1, 0xF0C850),
    UMBRALIA(-1, 0, 0xA070D8),
    CINDARIA(Level.NETHER, 0xE8582C),
    ESTELARIA(Level.END, 0xD8C8F8);

    /** Os que dividem o mundo normal. */
    public static final List<Country> LANDS = List.of(NEVARIA, TROVALIA, SOLARIA, UMBRALIA);


    public static final Codec<Country> CODEC = StringRepresentable.fromEnum(Country::values);
    /** Metade da faixa neutra de 500 blocos, medida na diagonal entre dois países. */
    public static final double HALF_STRIP = 250 * Math.sqrt(2);
    /** A região em volta do centro não é de ninguém. */
    public static final int NEUTRAL_RADIUS = 1000;

    public final int dirX;
    public final int dirZ;
    public final int color;
    public final ResourceKey<Level> dimension;

    Country(ResourceKey<Level> dimension, int color) {
        dirX = 0;
        dirZ = 0;
        this.color = color;
        this.dimension = dimension;
    }

    Country(int dirX, int dirZ, int color) {
        this.dirX = dirX;
        this.dirZ = dirZ;
        this.color = color;
        dimension = Level.OVERWORLD;
    }

    /** Se é um dos quatro países do mundo normal, com biomas e cidades menores. */
    public boolean isLand() {
        return dimension == Level.OVERWORLD;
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

    /** O país daquele ponto do mundo normal, ou {@code null} na faixa neutra e no centro. */
    public static Country at(double x, double z) {
        for (Country country : LANDS) {
            if (country.contains(x, z)) {
                return country;
            }
        }
        return null;
    }
}
