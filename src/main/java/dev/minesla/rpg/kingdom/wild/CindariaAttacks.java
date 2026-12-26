package dev.minesla.rpg.kingdom.wild;

import static dev.minesla.rpg.kingdom.wild.WildAttacks.at;
import static dev.minesla.rpg.kingdom.wild.WildAttacks.strike;

import dev.minesla.rpg.entity.BossShot;
import java.util.List;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Os golpes dos monstros de Cindária. Os ticks de impacto acompanham {@code bichos_cindaria.py}. O fogo queima quem apanha, nunca o mundo. */
final class CindariaAttacks {
    private static final int BITE = 8;
    private static final int SHAKE = 16;
    private static final int LEAP = 12;
    private static final int LASH = 13;
    private static final int SPIT = 13;

    /** Largura da nuvem de cinza, em blocos, e por quantos ticks ela cega. */
    private static final double CLOUD = 3.6;
    private static final int BLIND_TICKS = 40;
    /** Depois que um morcego solta cinza, os outros do bando esperam isto, para ninguém ficar cego o tempo todo. */
    private static final int FLOCK_PAUSE = 140;
    private static final double FLOCK = 20;

    private static final WildAttack ASH = ash();

    private CindariaAttacks() {}

    static Map<WildKind, List<WildAttack>> table() {
        // Empurra pouco: do outro lado de quem luta na margem costuma haver mais lava.
        return Map.of(WildKind.ASH_BAT, List.of(snap(), ASH),
                WildKind.LAVA_SERPENT, List.of(strike("bite", 16, BITE, 16, 2.4, 110, 0.8F, 0.2, SoundEvents.HOGLIN_ATTACK),
                        strike("swipe", 28, LASH, 80, 2.8, 300, 1, 0.35, SoundEvents.PLAYER_ATTACK_SWEEP), leap(), glob()));
    }

    /** O que cada golpe deixa em quem foi ferido. */
    static void afflict(WildKind kind, WildAttack attack, LivingEntity target) {
        if (kind == WildKind.ASH_BAT && attack == ASH) {
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLIND_TICKS, 0, false, false, true));
        } else if (kind == WildKind.LAVA_SERPENT && !attack.animation().equals("swipe")) {
            target.igniteForSeconds(attack.animation().equals("leap") ? 4 : 2);
        }
    }

    /** Desce até o rosto do alvo, morde e volta a voar. */
    private static WildAttack snap() {
        return new WildAttack("bite", 16, BITE - 2, 24, 0, 3.4, (fight, target, age) -> {
            if (age < BITE) {
                fight.fly(target.position().add(0, 0.9, 0));
            } else if (age == BITE) {
                fight.sound(SoundEvents.FOX_BITE, 0.7F, 1.5F);
                fight.sweep(1.8, 150, 1, 0.15);
            } else {
                fight.fly(fight.body().position().add(0, 1.5, 0));
            }
        });
    }

    /** Paira sobre o alvo e sacode as asas. A cinza cai devagar e à vista: quem sai de baixo escapa. */
    private static WildAttack ash() {
        return new WildAttack("ash", 28, SHAKE, 160, 0, 8, (fight, target, age) -> {
            Mob mob = fight.body();
            if (age < SHAKE - 4) {
                fight.fly(target.position().add(0, target.getBbHeight() + 0.9, 0));
                fight.particles(ParticleTypes.ASH, mob.getBoundingBox().getCenter(), 6, 0.4);
            } else if (age == SHAKE - 4) {
                fight.aim(mob.position());
                fight.sound(SoundEvents.PHANTOM_FLAP, 1, 1.4F);
            } else if (age == SHAKE && fight.aimed() != null) {
                Vec3 below = fight.aimed().add(0, -1, 0);
                fight.sound(SoundEvents.SAND_BREAK, 1, 0.6F);
                fight.particles(ParticleTypes.LARGE_SMOKE, below, 26, CLOUD / 4);
                fight.particles(ParticleTypes.WHITE_ASH, below, 80, CLOUD / 3);
                for (LivingEntity victim : fight.victims(AABB.ofSize(below, CLOUD, 4, CLOUD))) {
                    if (mob.hasLineOfSight(victim)) {
                        fight.hitFromAfar(victim, 0.35F);
                    }
                }
                for (WildMonster other : mob.level().getEntitiesOfClass(WildMonster.class, mob.getBoundingBox().inflate(FLOCK))) {
                    if (other != mob && other.kind() == WildKind.ASH_BAT) {
                        other.fight().delay(ASH, FLOCK_PAUSE);
                    }
                }
            }
        });
    }

    /** Afunda a cabeça e salta por cima da margem. Cai em terra firme, onde {@link LavaSwim} a deixa por um tempo. */
    private static WildAttack leap() {
        return new WildAttack("leap", 36, LEAP - 1, 100, 2.5, 10, (fight, target, age) -> {
            Mob mob = fight.body();
            if (age < LEAP) {
                fight.particles(ParticleTypes.LAVA, mob.position().add(0, 1, 0), 2, 0.6);
            } else if (age == LEAP) {
                fight.sound(SoundEvents.BLAZE_SHOOT, 1.2F, 0.5F);
                fight.particles(ParticleTypes.LAVA, mob.position().add(0, 1, 0), 30, 0.8);
                if (mob instanceof WildMonster monster && monster.swim() != null) {
                    monster.swim().leapTo(target.position());
                }
            } else if (age < LEAP + 16) {
                fight.particles(ParticleTypes.FLAME, mob.position().add(0, 0.7, 0), 5, 0.5);
                fight.ram(1.2F, 0.25);
            }
        });
    }

    /** Para quem se afasta da margem. */
    private static WildAttack glob() {
        return new WildAttack("glob", 26, SPIT, 90, 3.5, 16, at(SPIT, (fight, target) -> {
            fight.sound(SoundEvents.LAVA_POP, 1.5F, 0.6F);
            fight.shoot(BossShot.Kind.FIRE, target, 0.85, 0.7F);
        }));
    }
}
