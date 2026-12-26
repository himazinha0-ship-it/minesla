package dev.minesla.rpg.kingdom.wild;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** O voo de quem vive no ar das ilhas do End: anda sem pressa e nunca se perde no vazio. */
final class Sky {
    /** O raio, em blocos, da ilha central, que é do reino: nada selvagem nasce nem passeia por lá. */
    static final double KINGDOM = 1000;
    /** Distância em que procura uma borda de ilha por perto. */
    private static final int EDGE = 10;
    /** Longe de qualquer ilha, não desce mais que isto acima do fundo do mundo. */
    private static final int ABYSS = 50;

    private Sky() {}

    static boolean isInKingdom(Level level, double x, double z) {
        return level.dimension() == Level.END && x * x + z * z < KINGDOM * KINGDOM;
    }

    /** O topo do terreno naquela coluna, ou {@link Integer#MIN_VALUE} se só há vazio ou se ela não está carregada. */
    static int ground(Level level, double x, double z) {
        BlockPos pos = BlockPos.containing(x, 0, z);
        if (!level.hasChunkAt(pos)) {
            return Integer.MIN_VALUE;
        }
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
        return top <= level.getMinBuildHeight() ? Integer.MIN_VALUE : top;
    }

    static boolean isOverLand(Mob mob) {
        return ground(mob.level(), mob.getX(), mob.getZ()) != Integer.MIN_VALUE;
    }

    /** Sobre o vazio, sobe se estiver abaixo da ilha mais próxima; senão, entraria debaixo dela e não acharia a saída. */
    static void keepAloft(Mob mob) {
        if (!mob.isAlive() || isOverLand(mob)) {
            return;
        }
        double floor = mob.level().getMinBuildHeight() + ABYSS;
        for (int i = 0; i < 8; i++) {
            double angle = i * Mth.HALF_PI / 2;
            floor = Math.max(floor, ground(mob.level(), mob.getX() + Math.cos(angle) * EDGE, mob.getZ() + Math.sin(angle) * EDGE));
        }
        if (mob.getY() < floor) {
            Vec3 motion = mob.getDeltaMovement();
            mob.setDeltaMovement(motion.x, Math.max(motion.y, 0.15), motion.z);
        }
    }

    /** Vai devagar até o ponto, virando o corpo para onde anda. */
    static void drift(Mob mob, Vec3 goal, double speed) {
        Vec3 way = goal.subtract(mob.position());
        // Uma encosta no caminho: passa por cima.
        Vec3 wanted = way.normalize().scale(speed).add(0, mob.horizontalCollision ? speed : 0, 0);
        mob.setDeltaMovement(mob.getDeltaMovement().lerp(wanted, 0.08));
        if (way.horizontalDistance() > 1) {
            float yaw = (float) Math.toDegrees(Mth.atan2(way.z, way.x)) - 90;
            yaw = Mth.approachDegrees(mob.getYRot(), yaw, 3);
            mob.setYRot(yaw);
            mob.setYBodyRot(yaw);
            mob.setYHeadRot(yaw);
        }
    }
}
