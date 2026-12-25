package dev.minesla.rpg.magic;

import java.util.Locale;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;

/** Escolas de magia, com as cores usadas nos efeitos. */
public enum School {
    FIRE(0xFF7A1E, 0xFFD27A, ParticleTypes.FLAME),
    ICE(0x6FD0FF, 0xE6FAFF, ParticleTypes.SNOWFLAKE),
    LIGHTNING(0xFFE23C, 0xFFFFD0, ParticleTypes.ELECTRIC_SPARK),
    VOID(0xA340F0, 0xF0B8FF, ParticleTypes.PORTAL);

    private final String id = name().toLowerCase(Locale.ROOT);
    private final int color;
    private final int light;
    private final ParticleOptions particle;

    School(int color, int light, ParticleOptions particle) {
        this.color = color;
        this.light = light;
        this.particle = particle;
    }

    public String id() {
        return id;
    }

    public int color() {
        return color;
    }

    public int light() {
        return light;
    }

    public ParticleOptions particle() {
        return particle;
    }

    public Component displayName() {
        return Component.translatable("school.minesla." + id);
    }
}
