package dev.minesla.rpg.kingdom.wild;

import java.util.EnumSet;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * O nado da Serpente de Lava, no servidor. Na lava ela boia com as costas de fora e encosta na margem mais perto do alvo. Depois de um
 * salto fica um tempo em terra, ao alcance de quem luta a pé, e só então procura a lava de novo. Sem lava por perto, luta em terra.
 */
final class LavaSwim {
    /** Ticks em terra, com alguém para atacar, antes de voltar para a lava. */
    static final int ASHORE = 80;
    /** Quanto do corpo fica abaixo da superfície, em blocos. */
    private static final double SUNK = 0.6;
    private static final double HUNT_SPEED = 0.3;
    private static final double DRIFT_SPEED = 0.1;
    /** Subindo mais rápido que isto, ela está saltando e não deve boiar. */
    private static final double LEAPING = 0.25;
    /** Até onde ela procura lava, para os lados e para cima ou para baixo. */
    private static final int SEARCH = 14;
    private static final int SEARCH_UP = 5;
    private static final double HOP = 7;
    /** Ticks que um salto leva até o ponto escolhido. */
    private static final int FLIGHT = 15;
    private static final int[] TURNS = {0, 30, -30, 60, -60};

    private final WildMonster mob;
    private int ashore;
    private @Nullable BlockPos home;
    private int nextSearch;
    private Vec3 heading = Vec3.ZERO;
    private int flight;
    private Vec3 glide = Vec3.ZERO;

    LavaSwim(WildMonster mob) {
        this.mob = mob;
    }

    /** A cada tick, mesmo atordoada: é o que a mantém na superfície. */
    void tick() {
        Vec3 motion = mob.getDeltaMovement();
        if (flight > 0) {
            // Encostada na margem, ela bate na pedra ao subir e perderia o impulso para a frente.
            flight = mob.onGround() && flight < FLIGHT - 2 ? 0 : flight - 1;
            motion = new Vec3(glide.x, motion.y, glide.z);
            mob.setDeltaMovement(motion);
        }
        if (!mob.isInLava()) {
            ashore++;
            mob.setNoGravity(false);
            return;
        }
        ashore = 0;
        home = null;
        if (motion.y > LEAPING) {
            return;
        }
        mob.setNoGravity(true);
        mob.resetFallDistance();
        mob.setDeltaMovement(motion.x, Mth.clamp((surface() - SUNK - mob.getY()) * 0.2, -0.2, 0.2), motion.z);
    }

    private double surface() {
        BlockPos.MutableBlockPos pos = mob.blockPosition().mutable();
        for (int i = 0; i < 16 && isLava(pos.above()); i++) {
            pos.move(0, 1, 0);
        }
        return pos.getY() + mob.level().getFluidState(pos).getHeight(mob.level(), pos);
    }

    private boolean isLava(BlockPos pos) {
        return mob.level().getFluidState(pos).is(FluidTags.LAVA);
    }

    /** Um passo na direção do alvo ou, sem ele, à toa. Devolve falso quando ela deve andar em terra como os outros. */
    boolean move(@Nullable LivingEntity target) {
        if (!mob.isInLava()) {
            return (target == null || ashore > ASHORE) && goHome();
        }
        mob.getNavigation().stop();
        if (target == null) {
            RandomSource random = mob.getRandom();
            if (heading == Vec3.ZERO || random.nextInt(80) == 0 || !swim(heading, DRIFT_SPEED)) {
                heading = Vec3.directionFromRotation(0, random.nextFloat() * 360);
            }
            return true;
        }
        Vec3 way = target.position().subtract(mob.position()).multiply(1, 0, 1);
        if (mob.fight().distanceTo(target) <= WildFightGoal.CLOSE || !swim(way.normalize(), HUNT_SPEED)) {
            mob.fight().turnTo(target.position());
        }
        return true;
    }

    /** Nada para lá, contornando o que não for lava. */
    private boolean swim(Vec3 way, double speed) {
        double ahead = mob.getBbWidth() / 2 + 0.6;
        double level = surface() - 0.5;
        for (int turn : TURNS) {
            Vec3 turned = way.yRot(turn * Mth.DEG_TO_RAD);
            if (isLava(BlockPos.containing(mob.getX() + turned.x * ahead, level, mob.getZ() + turned.z * ahead))) {
                Vec3 motion = mob.getDeltaMovement();
                mob.setDeltaMovement(Mth.lerp(0.15, motion.x, turned.x * speed), motion.y, Mth.lerp(0.15, motion.z, turned.z * speed));
                mob.fight().turnTo(mob.position().add(turned));
                return true;
            }
        }
        return false;
    }

    private boolean isShallow(BlockPos pos) {
        return isLava(pos) && mob.level().getBlockState(pos.above()).isAir();
    }

    private @Nullable BlockPos nearest(Predicate<BlockPos> wanted) {
        return BlockPos.findClosestMatch(mob.blockPosition(), SEARCH, SEARCH_UP, wanted).map(BlockPos::immutable).orElse(null);
    }

    /** De preferência onde ela cabe inteira: na beirada, ficaria apoiada na pedra. */
    private boolean goHome() {
        if (mob.tickCount >= nextSearch) {
            home = nearest(pos -> isShallow(pos) && Direction.Plane.HORIZONTAL.stream().allMatch(way -> isLava(pos.relative(way))));
            if (home == null) {
                home = nearest(this::isShallow);
            }
            nextSearch = mob.tickCount + (home == null ? 100 : 30);
        }
        if (home == null) {
            return false;
        }
        Vec3 to = home.getCenter();
        if (to.subtract(mob.position()).horizontalDistance() > HOP) {
            mob.getNavigation().moveTo(to.x, to.y, to.z, 1);
        } else if (mob.onGround()) {
            mob.getNavigation().stop();
            mob.fight().turnTo(to);
            leapTo(to);
        }
        return true;
    }

    void leapTo(Vec3 to) {
        Vec3 way = to.subtract(mob.position());
        glide = way.multiply(1, 0, 1).scale(1.0 / FLIGHT);
        flight = FLIGHT;
        mob.setNoGravity(false);
        mob.setDeltaMovement(glide.x, 0.55 + Mth.clamp(way.y, 0, 4) * 0.1, glide.z);
        mob.hasImpulse = true;
    }

    /** O que ela faz sem ninguém para atacar. */
    final class Drift extends Goal {
        Drift() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return mob.getTarget() == null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            move(null);
        }
    }
}
