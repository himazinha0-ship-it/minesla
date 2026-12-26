package dev.minesla.rpg.finale;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** As partículas que o próprio corpo do dragão solta. Só roda no cliente, sem mandar nada pela rede. */
final class DragonEffects {
    private DragonEffects() {}

    static void tick(VoidDragon dragon) {
        RandomSource random = dragon.getRandom();
        int age = dragon.moveAge();
        for (var part : dragon.getParts()) {
            if (random.nextInt(dragon.stage() >= 3 ? 3 : 6) == 0) {
                puff(dragon, dragon.isScorched() ? ParticleTypes.FLAME : ParticleTypes.PORTAL, part.position().add(0, part.getBbHeight() / 2, 0), part.getBbWidth() * 0.6, 0.05);
            }
        }
        switch (dragon.move()) {
            case BREATH -> {
                Vec3 mouth = dragon.mouth(1);
                if (age < 22) {
                    gather(dragon, mouth, 5, 4);
                } else if (age < 92) {
                    for (int i = 0; i < 5; i++) {
                        puff(dragon, ParticleTypes.DRAGON_BREATH, dragon.aim().add(0, 0.4, 0), 1.6, 0.12);
                        puff(dragon, ParticleTypes.REVERSE_PORTAL, mouth.lerp(dragon.aim(), random.nextDouble()), 1, 0.05);
                    }
                }
            }
            case COLLAPSE -> {
                if (age < DragonAttacks.COLLAPSE_AT) {
                    gather(dragon, dragon.position().add(0, 8, 0), 34, 14);
                }
            }
            case DIVE -> {
                if (age > 44 && age < 90) {
                    for (int i = 0; i < 12; i++) {
                        puff(dragon, ParticleTypes.DRAGON_BREATH, dragon.position().add(0, 2, 0), 6, 0.1);
                    }
                }
            }
            default -> { }
        }
    }

    /** Pontos de luz que correm para o meio. */
    private static void gather(VoidDragon dragon, Vec3 middle, double radius, int count) {
        RandomSource random = dragon.getRandom();
        for (int i = 0; i < count; i++) {
            Vec3 way = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize().scale(radius);
            Vec3 at = middle.add(way);
            dragon.level().addAlwaysVisibleParticle(ParticleTypes.END_ROD, true, at.x, at.y, at.z, -way.x * 0.06, -way.y * 0.06, -way.z * 0.06);
        }
    }

    private static void puff(VoidDragon dragon, ParticleOptions kind, Vec3 at, double spread, double speed) {
        RandomSource random = dragon.getRandom();
        dragon.level().addAlwaysVisibleParticle(kind, true, at.x + random.nextGaussian() * spread * 0.5, at.y + random.nextGaussian() * spread * 0.5,
                at.z + random.nextGaussian() * spread * 0.5, random.nextGaussian() * speed, random.nextGaussian() * speed, random.nextGaussian() * speed);
    }
}
