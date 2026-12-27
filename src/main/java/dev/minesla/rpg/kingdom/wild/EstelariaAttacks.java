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

/** Os golpes do Caçador do Eclipse e da Baleia Estelar. Os ticks de impacto acompanham {@code bichos_estelaria.py}. */
final class EstelariaAttacks {
    private static final int SLASH = 11;
    private static final int THROW = 13;
    /** Some, muda de lugar e aparece, duas vezes. A folga antes de aparecer é para o cliente não o mostrar deslizando. */
    private static final int[] VANISH = {6, 20};
    private static final int[] MOVE = {10, 24};
    private static final int[] APPEAR = {15, 29};
    private static final int AMBUSH = 36;

    private static final int DIVE = 18;
    /** Do fim do mergulho até aqui a baleia fica encalhada, ao alcance de qualquer espada. */
    private static final int LANDED = 34;
    private static final int RISE = 84;
    private static final int SWIPE = 20;
    /** Cada nota marca um ponto e, depois da espera, a estrela cai nele. */
    private static final int[] NOTES = {16, 32, 48};
    private static final int FALL = 12;
    private static final double STAR_RADIUS = 2;

    private EstelariaAttacks() {}

    static void fill(Map<WildKind, List<WildAttack>> attacks) {
        attacks.put(WildKind.ECLIPSE_HUNTER, List.of(strike("slash", 24, SLASH, 18, 2.2, 130, 1, 0.4, SoundEvents.PLAYER_ATTACK_SWEEP), eclipse(), shard()));
        attacks.put(WildKind.STAR_WHALE, List.of(dive(), swipe(), song()));
    }

    /** O bote do eclipse escurece a vista. */
    static void afflict(WildKind kind, WildAttack attack, LivingEntity target) {
        if (kind == WildKind.ECLIPSE_HUNTER && attack.animation().equals("eclipse")) {
            target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false, true));
        }
    }

    /** Some, reaparece ao lado para enganar, some de novo e golpeia pelas costas. Alcança quem tenta fugir. */
    private static WildAttack eclipse() {
        return new WildAttack("eclipse", 48, AMBUSH - 3, 130, 2, 14, (fight, target, age) -> {
            for (int i = 0; i < VANISH.length; i++) {
                if (age == VANISH[i]) {
                    veil(fight);
                    fight.sound(SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.9F, 0.6F);
                    fight.hide(true);
                } else if (age == MOVE[i]) {
                    if (i == 0) {
                        int side = fight.body().getRandom().nextBoolean() ? 1 : -1;
                        UmbraliaAttacks.moveNear(fight.body(), target, 3, side * 120, side * -120, 180, 0);
                    } else {
                        UmbraliaAttacks.moveNear(fight.body(), target, 1.2, 0, 45, -45, 90, -90);
                    }
                } else if (age == APPEAR[i]) {
                    fight.hide(false);
                    veil(fight);
                }
            }
            if (age == AMBUSH) {
                fight.sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.6F);
                fight.sweep(2.6, 130, 1.3F, 0.5);
            }
        });
    }

    private static void veil(WildFight fight) {
        Vec3 middle = fight.body().getBoundingBox().getCenter();
        fight.particles(ParticleTypes.SQUID_INK, middle, 20, 0.4);
        fight.particles(ParticleTypes.END_ROD, middle, 14, 0.5);
    }

    private static WildAttack shard() {
        return new WildAttack("throw", 26, THROW - 2, 80, 5, 16, at(THROW, (fight, target) -> fight.shoot(BossShot.Kind.ECLIPSE, target, 0.95, 0.9F)));
    }

    /** Sobe, mergulha no alvo e fica encalhada: é a hora de quem não voa. */
    private static WildAttack dive() {
        return new WildAttack("dive", 100, DIVE, 60, 3, 30, (fight, target, age) -> {
            Mob mob = fight.body();
            if (age == 2) {
                fight.sound(SoundEvents.DOLPHIN_AMBIENT_WATER, 3, 0.3F);
            }
            if (age < DIVE) {
                fight.fly(mob.position().add(0, 3, 0));
            } else if (age == DIVE) {
                fight.sound(SoundEvents.PHANTOM_SWOOP, 2, 0.5F);
                fight.diveAt(target);
            } else if (age < LANDED) {
                fight.particles(ParticleTypes.END_ROD, mob.getBoundingBox().getCenter(), 5, 1.5);
                fight.ram(1.2F, 1.1);
            } else if (age < RISE) {
                if (age == LANDED) {
                    fight.sound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.5F, 0.6F);
                    fight.particles(ParticleTypes.CLOUD, mob.position(), 40, 2);
                }
                // Se parou fora da ilha, encosta perto do alvo, que está em terra.
                Vec3 rest = Sky.isOverLand(mob) ? mob.position().add(0, -1, 0) : target.position();
                fight.fly(rest);
            } else {
                fight.fly(mob.position().add(0, 3, 0));
            }
        });
    }

    /** Desce ao lado do alvo e gira, batendo com a cauda. */
    private static WildAttack swipe() {
        return new WildAttack("swipe", 44, SWIPE - 4, 70, 0, 9, (fight, target, age) -> {
            if (age < SWIPE) {
                Vec3 away = fight.body().position().subtract(target.position()).multiply(1, 0, 1);
                double room = fight.body().getBbWidth() / 2 + 1;
                fight.fly(target.position().add(away.lengthSqr() < 0.01 ? new Vec3(room, 0, 0) : away.normalize().scale(room)));
            } else if (age == SWIPE) {
                fight.sound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, 0.4F);
                fight.sweep(2.8, 360, 1, 1.4);
            }
        });
    }

    /** Três notas, três estrelas que caem onde o alvo estava. */
    private static WildAttack song() {
        return new WildAttack("song", 76, NOTES[2] + FALL, 200, 4, 26, (fight, target, age) -> {
            for (int note : NOTES) {
                if (age == note) {
                    fight.aim(target.position());
                    fight.sound(SoundEvents.DOLPHIN_PLAY, 3, 0.3F + note * 0.005F);
                } else if (age > note && age < note + FALL) {
                    mark(fight, age - note);
                } else if (age == note + FALL) {
                    land(fight);
                }
            }
        });
    }

    private static void mark(WildFight fight, int age) {
        Vec3 at = fight.aimed();
        if (at == null) {
            return;
        }
        for (int i = 0; i < 12; i++) {
            double angle = i * Math.PI / 6;
            fight.particles(ParticleTypes.WITCH, at.add(Math.cos(angle) * STAR_RADIUS, 0.15, Math.sin(angle) * STAR_RADIUS), 1, 0);
        }
        fight.particles(ParticleTypes.END_ROD, at.add(0, (FALL - age) * 0.9, 0), 6, 0.2);
    }

    private static void land(WildFight fight) {
        Vec3 at = fight.aimed();
        if (at == null) {
            return;
        }
        fight.particles(ParticleTypes.END_ROD, at.add(0, 0.4, 0), 50, STAR_RADIUS / 2);
        fight.particles(ParticleTypes.FLASH, at.add(0, 0.6, 0), 1, 0);
        fight.sound(SoundEvents.FIREWORK_ROCKET_BLAST_FAR, 2, 0.7F);
        for (LivingEntity victim : fight.victims(AABB.ofSize(at, STAR_RADIUS * 2, 4, STAR_RADIUS * 2))) {
            if (victim.position().subtract(at).horizontalDistance() <= STAR_RADIUS + victim.getBbWidth() / 2) {
                fight.hitFromAfar(victim, 0.7F);
            }
        }
    }
}
