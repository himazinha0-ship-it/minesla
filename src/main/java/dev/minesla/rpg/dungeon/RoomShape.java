package dev.minesla.rpg.dungeon;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Formato do espaço que um selo fecha. O selo fica no centro, no nível do piso. */
public enum RoomShape {
    /** Sala com paredes: só as portas precisam ser fechadas. */
    ROOM(7, 7, 3),
    /** Plataforma ao ar livre: a caixa inteira em volta dela. Só existe em santuários gerados até a 0.9.4. */
    ISLAND(7, 8, 6),
    /** Andar redondo e estreito. Só existe em torres geradas até a 0.10. */
    TOWER(11, 7, 1, 9.2),
    /** Andar redondo: porta e os dois vãos da escada. */
    WIDE_TOWER(17, 7, 1, Towers.INNER);

    private static final double TOWER_WALL = 1.2;

    private final int half;
    /** Blocos livres acima do piso. */
    private final int height;
    private final int below;
    /** Raio livre dos andares redondos, ou 0 nas salas quadradas. */
    private final double inner;

    RoomShape(int half, int height, int below) {
        this(half, height, below, 0);
    }

    RoomShape(int half, int height, int below, double inner) {
        this.inner = inner;
        this.half = half;
        this.height = height;
        this.below = below;
    }

    /** Tudo o que não pode ser quebrado, com paredes, piso e teto. */
    AABB shell(BlockPos seal) {
        return new AABB(seal.getX() - half, seal.getY() - below, seal.getZ() - half,
                seal.getX() + half + 1, seal.getY() + height + 2, seal.getZ() + half + 1);
    }

    /** @param margin folga até a parede; negativa para aceitar quem está encostado nela */
    boolean contains(BlockPos seal, Vec3 point, double margin) {
        double x = point.x - seal.getX() - 0.5;
        double y = point.y - seal.getY() - 1;
        double z = point.z - seal.getZ() - 0.5;
        // Alguém pode estar dentro do fosso de uma sala, um pouco abaixo do piso.
        if (y < (this == ROOM ? -2 : -0.1) - Math.max(0, -margin) || y > height) {
            return false;
        }
        return round() ? Math.sqrt(x * x + z * z) <= inner - margin
                : Math.max(Math.abs(x), Math.abs(z)) <= half - 0.5 - margin;
    }

    /** Os vãos da casca, por onde alguém passaria. */
    List<BlockPos> gaps(Level level, BlockPos seal) {
        List<BlockPos> gaps = new ArrayList<>();
        int top = this == ROOM ? height - 1 : height;
        for (int x = -half; x <= half; x++) {
            for (int z = -half; z <= half; z++) {
                double distance = Math.sqrt(x * x + z * z);
                boolean side = round() ? distance > inner && distance <= inner + TOWER_WALL
                        : Math.max(Math.abs(x), Math.abs(z)) == half;
                boolean column = round() ? distance <= inner : this == ISLAND;
                for (int y = -1; y <= top; y++) {
                    if (side && (y >= 0 || this == ISLAND) || column && (y == -1 || y == top)) {
                        BlockPos pos = seal.offset(x, y + 1, z);
                        if (passable(level, pos)) {
                            gaps.add(pos);
                        } else if (round() && y == top && passable(level, pos.above()) && halfOpen(level, pos)) {
                            // O último degrau é uma laje: daria para passar por cima dela.
                            gaps.add(pos.above());
                        }
                    }
                }
            }
        }
        return gaps;
    }

    private static boolean halfOpen(Level level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).max(Direction.Axis.Y) < 1;
    }

    private static boolean passable(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getCollisionShape(level, pos).isEmpty() && !state.hasBlockEntity();
    }

    /** Todo lugar da casca em que um portão pode estar. */
    Iterable<BlockPos> around(BlockPos seal) {
        return BlockPos.betweenClosed(seal.offset(-half, 0, -half), seal.offset(half, height + 2, half));
    }

    /** Alcance, a partir do centro, em que os mobs aparecem. */
    int reach() {
        return switch (this) {
            case ROOM -> 5;
            case ISLAND -> 4;
            case TOWER -> 8;
            case WIDE_TOWER -> 13;
        };
    }

    /** Mobs a mais em cada onda, porque os andares das torres são bem maiores que uma sala. */
    int extraMobs(boolean lastWave) {
        return (this == WIDE_TOWER ? 2 : 0) + (round() && lastWave ? 1 : 0);
    }

    private boolean round() {
        return inner > 0;
    }
}
