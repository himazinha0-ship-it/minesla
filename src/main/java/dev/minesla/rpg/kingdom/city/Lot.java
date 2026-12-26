package dev.minesla.rpg.kingdom.city;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;

/**
 * Um terreno, em coordenadas da cidade. A frente do prédio olha para {@code facing}.
 *
 * @param level altura do piso em relação ao nível da cidade
 * @param landmark o prédio único, ou {@code null} em casas e lojas
 * @param shop o tipo de loja, ou {@code null}
 */
public record Lot(int id, int u, int v, int width, int depth, Direction facing, int level, District district, Landmark landmark,
        ShopKind shop, long seed) {
    /** Tamanho no eixo leste-oeste. */
    public int sizeU() {
        return facing.getAxis() == Direction.Axis.Z ? width : depth;
    }

    public int sizeV() {
        return facing.getAxis() == Direction.Axis.Z ? depth : width;
    }

    /** Do canto da frente à esquerda ({@code a} para a direita, {@code b} para dentro) para a cidade. */
    int toU(int a, int b) {
        return switch (facing) {
            case NORTH -> u + a;
            case SOUTH -> u + width - 1 - a;
            case EAST -> u + depth - 1 - b;
            default -> u + b;
        };
    }

    int toV(int a, int b) {
        return switch (facing) {
            case NORTH -> v + b;
            case SOUTH -> v + depth - 1 - b;
            case EAST -> v + a;
            default -> v + width - 1 - a;
        };
    }

    /** Quanto o prédio gira em relação ao desenho, que tem a frente para o norte. */
    public Rotation turn() {
        return switch (facing) {
            case EAST -> Rotation.CLOCKWISE_90;
            case SOUTH -> Rotation.CLOCKWISE_180;
            case WEST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    /** Posição no mundo de um ponto do terreno. */
    public BlockPos at(CityPlan plan, int a, int y, int b) {
        return new BlockPos(plan.site().minX() + toU(a, b), plan.site().y() + level + y, plan.site().minZ() + toV(a, b));
    }
}
