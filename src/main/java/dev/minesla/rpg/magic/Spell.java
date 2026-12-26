package dev.minesla.rpg.magic;

import dev.minesla.rpg.Minesla;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.IntFunction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ByIdMap;

/** As 24 magias. Dentro de cada escola, a ordem aqui é a ordem em que os cajados as liberam. */
public enum Spell {
    FIREBALL(School.FIRE, 15, 15, 8, Gesture.BOLT, SpellEffects::fireball),
    FLAME_STEP(School.FIRE, 20, 60, 9, Gesture.DASH, SpellEffects::flameStep),
    FLAME_WALL(School.FIRE, 35, 200, 12, Gesture.GROUND, SpellEffects::zoneAtTarget),
    IGNEOUS_LANCE(School.FIRE, 35, 80, 12, Gesture.BOLT, SpellEffects::igneousLance),
    ERUPTION(School.FIRE, 50, 200, 14, Gesture.GROUND, SpellEffects::zoneAtTarget),
    METEOR(School.FIRE, 100, 600, 20, Gesture.SKY, SpellEffects::zoneAtTarget),

    ICE_SHARDS(School.ICE, 12, 12, 8, Gesture.BOLT, SpellEffects::iceShards),
    FROZEN_GROUND(School.ICE, 30, 160, 12, Gesture.GROUND, SpellEffects::zoneAtSelf),
    GLACIAL_SHIELD(School.ICE, 40, 400, 10, Gesture.SELF, SpellEffects::glacialShield),
    ICE_PRISON(School.ICE, 45, 240, 10, Gesture.BOLT, SpellEffects::icePrison),
    BLIZZARD(School.ICE, 70, 400, 16, Gesture.SKY, SpellEffects::zoneAtTarget),
    AVALANCHE(School.ICE, 90, 500, 18, Gesture.GROUND, SpellEffects::zoneAhead),

    SPARK(School.LIGHTNING, 10, 10, 7, Gesture.BOLT, SpellEffects::spark),
    THUNDER_DASH(School.LIGHTNING, 25, 80, 9, Gesture.DASH, SpellEffects::thunderDash),
    CHAIN_LIGHTNING(School.LIGHTNING, 35, 100, 10, Gesture.BOLT, SpellEffects::chainLightning),
    STATIC_FIELD(School.LIGHTNING, 50, 300, 10, Gesture.SELF, SpellEffects::zoneAtSelf),
    STORM(School.LIGHTNING, 80, 500, 18, Gesture.SKY, SpellEffects::zoneAtTarget),
    JUDGMENT(School.LIGHTNING, 110, 600, 20, Gesture.SKY, SpellEffects::zoneAtTarget),

    VOID_ORB(School.VOID, 18, 25, 8, Gesture.BOLT, SpellEffects::voidOrb),
    TELEPORT(School.VOID, 25, 60, 5, Gesture.SELF, SpellEffects::teleport),
    PULL(School.VOID, 30, 140, 10, Gesture.GROUND, SpellEffects::pull),
    LIFE_DRAIN(School.VOID, 40, 200, 44, Gesture.CHANNEL, SpellEffects::lifeDrain),
    RIFT(School.VOID, 65, 300, 14, Gesture.GROUND, SpellEffects::zoneAhead),
    BLACK_HOLE(School.VOID, 120, 700, 20, Gesture.SKY, SpellEffects::zoneAtTarget);

    /** Movimento do corpo ao conjurar; cada um é uma animação {@code cast_<nome>}. */
    public enum Gesture {
        BOLT, DASH, GROUND, SKY, SELF, CHANNEL;

        public String animation() {
            return "cast_" + name().toLowerCase(Locale.ROOT);
        }
    }

    private static final IntFunction<Spell> BY_ID =
            ByIdMap.continuous(Spell::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, Spell> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, Spell::ordinal);
    private static final int PER_SCHOOL = 6;

    private final String id = name().toLowerCase(Locale.ROOT);
    private final School school;
    private final float cost;
    private final int cooldown;
    private final int duration;
    private final Gesture gesture;
    private final SpellEffects.Effect effect;

    Spell(School school, float cost, int cooldown, int duration, Gesture gesture, SpellEffects.Effect effect) {
        this.school = school;
        this.cost = cost;
        this.cooldown = cooldown;
        this.duration = duration;
        this.gesture = gesture;
        this.effect = effect;
    }

    public static Spell byId(int id) {
        return BY_ID.apply(id);
    }

    public static List<Spell> of(School school) {
        return Arrays.stream(values()).filter(spell -> spell.school == school).toList();
    }

    public School school() {
        return school;
    }

    /** Posição dentro da escola, de 0 a 5. */
    public int order() {
        return ordinal() % PER_SCHOOL;
    }

    public float cost() {
        return cost;
    }

    public int cooldown() {
        return cooldown;
    }

    /** Ticks em que o jogador fica conjurando. */
    public int duration() {
        return duration;
    }

    public Gesture gesture() {
        return gesture;
    }

    /** Se o Eco pode repeti-la. As que movem, protegem ou prendem quem conjura ficam de fora. */
    public boolean echoes() {
        return gesture != Gesture.DASH && gesture != Gesture.CHANNEL && this != TELEPORT && this != GLACIAL_SHIELD;
    }

    SpellEffects.Effect effect() {
        return effect;
    }

    public Component displayName() {
        return Component.translatable("spell.minesla." + id);
    }

    public Component description() {
        return Component.translatable("spell.minesla." + id + ".desc");
    }

    public ResourceLocation icon() {
        return Minesla.id("textures/gui/spell/" + id + ".png");
    }
}
