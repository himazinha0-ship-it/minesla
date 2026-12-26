package dev.minesla.rpg.kingdom.wild;

import dev.minesla.rpg.entity.WitchFlask;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Os golpes dos monstros de Umbrália. Os ticks de impacto acompanham {@code bichos_umbralia.py}. */
final class UmbraliaAttacks {
    private static final int VANISH = 8;
    /** Muda de lugar antes de aparecer, senão o cliente a mostraria deslizando até lá. */
    private static final int MOVE = 14;
    private static final int APPEAR = 20;
    private static final int AMBUSH = 28;
    private static final int POUNCE = 13;
    private static final int THROW = 13;
    private static final int GRAB = 14;
    private static final int ERUPT = 26;
    /** Força do bote quando ele vem pelas costas. */
    private static final float FROM_BEHIND = 1.8F;
    private static final double SPORES = 2.6;

    private UmbraliaAttacks() {}

    static Map<WildKind, List<WildAttack>> table() {
        return Map.of(
                WildKind.SHADOW_SPIDER, List.of(WildAttacks.strike("bite", 16, 8, 14, 1.8, 110, 1, 0.3, SoundEvents.FOX_BITE), vanish()),
                WildKind.NIGHT_PANTHER, List.of(claws(), pounce()),
                WildKind.AWAKENED_TREE, List.of(
                        WildAttacks.strike("slash", 26, 12, 24, 3.4, 150, 1, 1.1, SoundEvents.PLAYER_ATTACK_SWEEP), stomp(), roots()),
                WildKind.FUNGAL_ZOMBIE, List.of(WildAttacks.strike("slash", 20, 10, 20, 1.8, 130, 1, 0.4, SoundEvents.PLAYER_ATTACK_SWEEP), spores()),
                WildKind.MARSH_WITCH, List.of(WildAttacks.strike("slash", 20, 10, 30, 1.6, 120, 0.7F, 1.2, SoundEvents.PLAYER_ATTACK_SWEEP),
                        flask(WitchFlask.Brew.VENOM), flask(WitchFlask.Brew.MUD), flask(WitchFlask.Brew.MIST)));
    }

    /** Duas patadas, uma com cada pata. */
    private static WildAttack claws() {
        return new WildAttack("swipe", 22, 12, 16, 0, 1.8, (fight, target, age) -> {
            if (age == 8 || age == 15) {
                fight.sound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F, 1.3F);
                // A primeira pata não pode proteger da segunda.
                target.invulnerableTime = 0;
                fight.sweep(1.8, 120, 0.6F, 0.15);
            }
        });
    }

    /** O bote dela é mais longo e, pelas costas, quase dobra o dano. */
    private static WildAttack pounce() {
        return new WildAttack("pounce", 32, POUNCE - 2, 90, 2.5, 8, (fight, target, age) -> {
            if (age == POUNCE) {
                fight.leapAt(target);
            } else if (age > POUNCE && age < POUNCE + 13) {
                fight.ram(isBehind(fight.body(), target) ? FROM_BEHIND : 1, 0.4);
            }
        });
    }

    /** Se quem ataca está no meio círculo atrás do alvo. */
    static boolean isBehind(Mob mob, LivingEntity target) {
        Vec3 way = mob.position().subtract(target.position()).multiply(1, 0, 1);
        return way.dot(Vec3.directionFromRotation(0, target.getYRot())) < 0;
    }

    /** Some em fumaça, volta do outro lado do alvo e morde. */
    private static WildAttack vanish() {
        return new WildAttack("vanish", 40, AMBUSH - 3, 100, 1, 9, (fight, target, age) -> {
            if (age == VANISH) {
                smoke(fight);
                fight.sound(SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.8F, 0.7F);
                fight.hide(true);
            } else if (age == MOVE) {
                moveNear(fight.body(), target, 1.2, 0, 45, -45, 90, -90);
            } else if (age == APPEAR) {
                fight.hide(false);
                smoke(fight);
                fight.sound(SoundEvents.SPIDER_AMBIENT, 1, 0.5F);
            } else if (age == AMBUSH) {
                fight.sound(SoundEvents.FOX_BITE, 0.9F, 0.7F);
                fight.sweep(2.4, 120, 1.3F, 0.3);
            }
        });
    }

    private static void smoke(WildFight fight) {
        fight.particles(ParticleTypes.LARGE_SMOKE, fight.body().getBoundingBox().getCenter(), 24, 0.5);
        fight.particles(ParticleTypes.REVERSE_PORTAL, fight.body().getBoundingBox().getCenter(), 16, 0.4);
    }

    /**
     * Reaparece em chão firme e de frente para o alvo; sem lugar nenhum, fica onde estava.
     *
     * @param gap   espaço entre os dois corpos
     * @param turns lados em que tentar, em ordem, em graus a partir das costas do alvo
     */
    static void moveNear(Mob mob, LivingEntity target, double gap, int... turns) {
        Vec3 facing = Vec3.directionFromRotation(0, target.getYRot());
        for (int turn : turns) {
            Vec3 spot = target.position().subtract(facing.yRot(turn * Mth.DEG_TO_RAD).scale(target.getBbWidth() / 2 + mob.getBbWidth() / 2 + gap));
            for (int up = 0; up <= 1; up++) {
                Vec3 to = spot.add(0, up, 0);
                BlockPos below = BlockPos.containing(to.x, to.y - 0.6, to.z);
                if (mob.level().noCollision(mob, mob.getDimensions(mob.getPose()).makeBoundingBox(to))
                        && !mob.level().getBlockState(below).getCollisionShape(mob.level(), below).isEmpty()) {
                    mob.teleportTo(to.x, to.y, to.z);
                    mob.setDeltaMovement(Vec3.ZERO);
                    Vec3 way = target.position().subtract(to);
                    float yaw = (float) Math.toDegrees(Mth.atan2(way.z, way.x)) - 90;
                    mob.setYRot(yaw);
                    mob.setYBodyRot(yaw);
                    mob.setYHeadRot(yaw);
                    return;
                }
            }
        }
    }

    private static WildAttack stomp() {
        return new WildAttack("overhead", 34, 13, 80, 0, 4.5, WildAttacks.at(17, (fight, target) -> {
            fight.sound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.2F, 0.6F);
            fight.slam(3, 2.8, 1.3F, dirt());
        }));
    }

    /** O chão treme onde o alvo está e, meio segundo depois, as raízes prendem quem ficou lá. */
    private static WildAttack roots() {
        return new WildAttack("roots", 40, GRAB, 110, 4, 12, (fight, target, age) -> {
            if (age == GRAB) {
                fight.aim(target.position());
                fight.sound(SoundEvents.ROOTED_DIRT_BREAK, 1.5F, 0.5F);
            }
            Vec3 at = fight.aimed();
            if (at == null || age <= GRAB) {
                return;
            }
            if (age < ERUPT) {
                fight.particles(dirt(), at.add(0, 0.1, 0), 8, 0.7);
            } else if (age == ERUPT) {
                ParticleOptions bark = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MANGROVE_ROOTS.defaultBlockState());
                for (int i = 0; i < 4; i++) {
                    fight.particles(bark, at.add(0, 0.3 + i * 0.5, 0), 24, 0.6 - i * 0.1);
                }
                fight.sound(SoundEvents.MANGROVE_ROOTS_BREAK, 1.5F, 0.5F);
                for (LivingEntity victim : fight.victims(AABB.ofSize(at, 3.2, 4, 3.2))) {
                    if (fight.hitFromAfar(victim, 0.9F)) {
                        victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 6, false, false, true));
                    }
                }
            }
        });
    }

    private static ParticleOptions dirt() {
        return new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ROOTED_DIRT.defaultBlockState());
    }

    /** A nuvem dura um segundo em volta dele e só envenena: sair de perto resolve. */
    private static WildAttack spores() {
        return new WildAttack("spores", 40, 12, 120, 0, 2.4, (fight, target, age) -> {
            if (age == GRAB) {
                fight.sound(SoundEvents.PUFFER_FISH_BLOW_UP, 1, 0.6F);
            }
            if (age < GRAB || age > GRAB + 20 || age % 4 != 0) {
                return;
            }
            Mob mob = fight.body();
            Vec3 middle = mob.position().add(0, 1, 0);
            fight.particles(ParticleTypes.SPORE_BLOSSOM_AIR, middle, 40, SPORES / 2);
            fight.particles(ParticleTypes.WARPED_SPORE, middle, 30, SPORES / 2);
            fight.particles(ParticleTypes.CAMPFIRE_COSY_SMOKE, middle, 2, SPORES / 3);
            for (LivingEntity victim : fight.victims(mob.getBoundingBox().inflate(SPORES, 0.5, SPORES))) {
                if (!victim.hasEffect(MobEffects.POISON) && victim.distanceTo(mob) <= SPORES + mob.getBbWidth()) {
                    victim.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 1), mob);
                }
            }
        });
    }

    private static WildAttack flask(WitchFlask.Brew brew) {
        return new WildAttack("throw", 26, THROW, 70, 2.5, 13, WildAttacks.at(THROW, (fight, target) -> {
            Mob mob = fight.body();
            fight.sound(SoundEvents.WITCH_THROW, 1, 0.8F);
            WitchFlask.toss(mob, brew, target, fight.power() * 0.9F);
        }));
    }
}
