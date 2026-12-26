package dev.minesla.rpg.dungeon;

import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** O que é só do Santuário do Vazio: salas fechadas de obsidiana e púrpura sobre uma rocha que flutua. */
final class SanctumDecor {
    private static final int LANDING_REACH = 7;

    private SanctumDecor() {}

    /** Frisos, colunas nas paredes, painéis de luz e o telhado em degraus. Vem antes das portas, que abrem por cima. */
    static void hall(DungeonBrush brush, int half, int ceiling) {
        boolean arena = ceiling > 8;
        for (int along = -half; along <= half; along++) {
            int from = Math.abs(along);
            boolean column = arena ? from % 5 == 0 : from == 3;
            boolean panel = arena ? from == 7 || from == 8 || from == 12 || from == 13 : from == 5;
            for (int y = 0; y < ceiling; y++) {
                Block block = null;
                if (y == 0 || y == ceiling - 1) {
                    block = brush.palette.wallBroken();
                } else if (column) {
                    block = brush.palette.accent();
                } else if (panel && arena && y >= 5 && y <= 10) {
                    block = Blocks.PURPLE_STAINED_GLASS;
                } else if (panel && !arena && (y == 2 || y == 4)) {
                    block = brush.palette.prop();
                } else if (panel && !arena && y == 3) {
                    block = brush.palette.light();
                }
                if (block != null) {
                    brush.set(along, y, -half, block);
                    brush.set(along, y, half, block);
                    brush.set(-half, y, along, block);
                    brush.set(half, y, along, block);
                }
            }
        }
        for (int layer = 1; layer <= (arena ? 2 : 1); layer++) {
            int reach = half - layer * 3;
            for (int x = -reach; x <= reach; x++) {
                for (int z = -reach; z <= reach; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) == reach) {
                        brush.set(x, ceiling + layer, z, brush.palette.wallBroken());
                    } else {
                        brush.wall(x, ceiling + layer, z);
                    }
                }
            }
        }
    }

    /** Rocha sob a sala, que afina para baixo: nas bordas das ilhas do End não há chão. */
    static void rock(DungeonBrush brush, int half) {
        for (int x = -half; x <= half; x++) {
            for (int z = -half; z <= half; z++) {
                double inward = 1 - Math.sqrt(x * x + z * z) / (half * 1.45);
                int thick = Mth.floor(inward * 6 + brush.noise(x, 1, z) * 2);
                for (int y = 0; y < thick; y++) {
                    brush.set(x, -4 - y, z, brush.noise(x, y, z) < 0.2 ? brush.palette.wall() : Blocks.END_STONE);
                }
            }
        }
    }

    /** Patamar e escada diante da única entrada, para dar para chegar à porta em qualquer terreno. */
    static void landing(DungeonBrush brush) {
        for (int x = -LANDING_REACH; x <= LANDING_REACH; x++) {
            // A porta fica a leste; os quatro primeiros blocos são planos e o resto desce um por bloco.
            int drop = Math.max(0, LANDING_REACH - 3 - x);
            for (int z = -3; z <= 3; z++) {
                boolean side = Math.abs(z) == 3;
                for (int y = -drop; y <= 5; y++) {
                    brush.air(x, y, z);
                }
                brush.set(x, -1 - drop, z, side ? brush.palette.wallBroken() : brush.palette.floor());
                brush.foundation(x, -2 - drop, z, 24);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int y = 0; y < 4; y++) {
                brush.set(LANDING_REACH - 3, y, side * 3, brush.palette.accent());
            }
            brush.lamp(LANDING_REACH - 3, 4, side * 3);
        }
    }
}
