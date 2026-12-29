package dev.minesla.rpg.mount;

import com.mojang.serialization.Codec;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.registry.ModTags;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;

/** As montarias, uma por reino. Modelos, comidas e textos em {@code tools/montarias.py}; os golpes em {@link MountAttacks}. */
public enum MountKind implements StringRepresentable {
    SNOW_WOLF(Country.NEVARIA, 1.3F, 1.7F, 22.6F, 14, 23, 60, 1.1F, 0.62, SoundEvents.WOLF_AMBIENT, SoundEvents.WOLF_HURT, 0.6F, 0xD4E4F0, 0x4C9CD4),
    STORM_GRIFFIN(Country.TROVALIA, 1.4F, 1.8F, 23.2F, 13, 22, 60, 1, 0.85, SoundEvents.PHANTOM_AMBIENT, SoundEvents.PHANTOM_HURT, 0.8F, 0xBCC6DC, 0xBE9A66),
    DUNE_RAPTOR(Country.SOLARIA, 1.3F, 1.9F, 25, 17, 28, 50, 1, 0.66, SoundEvents.CAMEL_AMBIENT, SoundEvents.CAMEL_HURT, 1.5F, 0xC08A44, 0xF0702C),
    MOON_STAG(Country.UMBRALIA, 1.3F, 1.9F, 27.2F, 14, 23, 65, 1.1F, 0.72, SoundEvents.LLAMA_AMBIENT, SoundEvents.LLAMA_HURT, 1.3F, 0x5E4A82, 0xDCC8FF),
    MAGMA_SALAMANDER(Country.CINDARIA, 1.6F, 1.3F, 15.4F, 12, 20, 90, 0.32F, 0.62, SoundEvents.STRIDER_AMBIENT, SoundEvents.STRIDER_HURT, 0.6F, 0x342224, 0xFF7C1C),
    VOID_RAY(Country.ESTELARIA, 1.6F, 1.2F, 15.8F, 11, 20, 55, 1.2F, 0.42, SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, SoundEvents.ALLAY_HURT, 0.4F, 0x242C68, 0xE0B0FF);

    public static final Codec<MountKind> CODEC = StringRepresentable.fromEnum(MountKind::values);

    private final String id = name().toLowerCase(Locale.ROOT);
    public final Country country;
    public final float width;
    public final float height;
    /** Altura em que o jogador senta, em blocos. */
    public final float seat;
    private final double slow;
    private final double fast;
    private final double health;
    /** Quanto do dano do jogador um acerto do golpe causa no nível 1. */
    final float power;
    final double jump;
    final SoundEvent voice;
    final SoundEvent pain;
    final float pitch;
    public final int color;
    public final int spots;
    public final TagKey<Item> food = ModTags.item("mount_food/" + name().toLowerCase(Locale.ROOT));

    /** @param seat topo das costas, em pixels; {@code slow} e {@code fast}, blocos por segundo no nível 1 e no último */
    MountKind(Country country, float width, float height, float seat, double slow, double fast, double health, float power, double jump,
            SoundEvent voice, SoundEvent pain, float pitch, int color, int spots) {
        this.country = country;
        this.width = width;
        this.height = height;
        this.seat = seat / 16;
        this.slow = slow;
        this.fast = fast;
        this.health = health;
        this.power = power;
        this.jump = jump;
        this.voice = voice;
        this.pain = pain;
        this.pitch = pitch;
        this.color = color;
        this.spots = spots;
    }

    public String id() {
        return id;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public Component text(String key) {
        return Component.translatable("mount.minesla." + id + "." + key);
    }

    private static double grown(int level) {
        return (level - 1.0) / (Steed.MAX_LEVEL - 1);
    }

    /** Blocos por segundo correndo, sem contar a Destreza de quem monta. */
    public double speed(int level) {
        return Mth.lerp(grown(level), slow, fast);
    }

    public double maxHealth(int level) {
        return health * Mth.lerp(grown(level), 1, 6);
    }

    /** Dano de um acerto, em vezes o dano da arma de quem monta. */
    public float power(int level) {
        return power * (float) Mth.lerp(grown(level), 1, 2.2);
    }

    /** Voa de verdade. */
    public boolean flies() {
        return this == VOID_RAY;
    }

    /** Abre as asas para descer e as bate para subir. */
    public boolean glides() {
        return this == STORM_GRIFFIN;
    }

    /** Tem fôlego, que acaba no ar. */
    public boolean hasBreath() {
        return flies() || glides();
    }
}
