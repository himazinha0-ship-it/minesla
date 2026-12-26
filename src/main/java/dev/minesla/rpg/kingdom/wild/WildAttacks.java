package dev.minesla.rpg.kingdom.wild;

import dev.minesla.rpg.entity.BossShot;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;

/** Os golpes de cada bicho. Os ticks de impacto acompanham {@code gerar_bichos.py} e, nos humanoides, {@code gerar_mobs.py}. */
public final class WildAttacks {
    private static final int BITE = 8;
    private static final int SWIPE = 10;
    private static final int SLASH = 10;
    private static final int LEAP = 10;
    private static final int CHARGE = 10;
    private static final int SPIT = 12;
    private static final int OVERHEAD = 15;
    private static final int CAST = 16;

    private static final Map<WildKind, List<WildAttack>> ATTACKS = new EnumMap<>(WildKind.class);

    static {
        put(WildKind.MOOSE, bite(2, 0.7F), charge(1.2F));

        put(WildKind.ICE_WOLF, bite(1.5, 1), leap(1.1F));
        put(WildKind.CAVE_BEAR, swipe(2.3, 1), bite(1.8, 0.9F), charge(1.2F));
        put(WildKind.SNOW_TROLL, slash(3, 1, 40), overhead(4.5, 3, 1.4F), throwIce(1));
        put(WildKind.FROZEN_ZOMBIE, slash(1.8, 1, 20));
        put(WildKind.ICE_SPIDER, bite(1.6, 1), leap(1), spit(0.8F));

        ATTACKS.putAll(UmbraliaAttacks.table());
    }

    private WildAttacks() {}

    private static void put(WildKind kind, WildAttack... attacks) {
        ATTACKS.put(kind, List.of(attacks));
    }

    /** Vazio para quem só foge. */
    public static List<WildAttack> of(WildKind kind) {
        return ATTACKS.getOrDefault(kind, List.of());
    }

    static WildAttack.Action at(int tick, BiConsumer<WildFight, LivingEntity> action) {
        return (fight, target, age) -> {
            if (age == tick) {
                action.accept(fight, target);
            }
        };
    }

    static WildAttack strike(String animation, int length, int impact, int cooldown, double reach, double degrees, float strength,
            double push, SoundEvent sound) {
        return new WildAttack(animation, length, impact - 3, cooldown, 0, reach, at(impact, (fight, target) -> {
            fight.sound(sound, 0.8F, 0.9F);
            fight.sweep(reach, degrees, strength, push);
        }));
    }

    private static WildAttack bite(double reach, float strength) {
        return strike("bite", 16, BITE, 14, reach, 110, strength, 0.3, SoundEvents.FOX_BITE);
    }

    private static WildAttack swipe(double reach, float strength) {
        return strike("swipe", 20, SWIPE, 16, reach, 140, strength, 0.7, SoundEvents.PLAYER_ATTACK_SWEEP);
    }

    private static WildAttack slash(double reach, float strength, int cooldown) {
        return strike("slash", 20, SLASH, cooldown, reach, 130, strength, 0.4, SoundEvents.PLAYER_ATTACK_SWEEP);
    }

    /** Agacha e salta; fere quem estiver no caminho. */
    private static WildAttack leap(float strength) {
        return new WildAttack("leap", 28, LEAP - 2, 80, 2.5, 7, (fight, target, age) -> {
            if (age == LEAP) {
                fight.leapAt(target);
            } else if (age > LEAP && age < LEAP + 12) {
                fight.ram(strength, 0.4);
            }
        });
    }

    /** Baixa a cabeça e corre em linha reta. */
    private static WildAttack charge(float strength) {
        return new WildAttack("charge", 30, CHARGE - 1, 110, 3, 9, (fight, target, age) -> {
            if (age == CHARGE) {
                fight.sound(SoundEvents.GOAT_PREPARE_RAM, 1, 0.7F);
            }
            if (age >= CHARGE && age < CHARGE + 12) {
                fight.rush(0.62);
                fight.ram(strength, 1);
            }
        });
    }

    private static WildAttack overhead(double max, double radius, float strength) {
        return new WildAttack("overhead", 28, OVERHEAD - 4, 90, 0, max, at(OVERHEAD, (fight, target) -> {
            fight.sound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 1, 0.7F);
            fight.slam(2.4, radius, strength);
        }));
    }

    private static WildAttack throwIce(float strength) {
        return new WildAttack("cast", 28, CAST, 90, 5, 16, at(CAST, (fight, target) -> fight.shoot(BossShot.Kind.ICE, target, 0.95, strength)));
    }

    private static WildAttack spit(float strength) {
        return new WildAttack("spit", 22, SPIT, 110, 3, 12, at(SPIT, (fight, target) -> {
            fight.particles(ParticleTypes.SNOWFLAKE, fight.body().getEyePosition(), 12, 0.3);
            fight.shoot(BossShot.Kind.ICE, target, 0.75, strength);
        }));
    }
}
