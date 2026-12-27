package dev.minesla.rpg.kingdom.city;

import dev.minesla.rpg.decor.CurtainBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;

/**
 * Um cômodo que sabe onde ainda cabe um móvel. Nada tapa a porta, a escada nem as janelas (só móveis baixos ficam embaixo delas), e
 * cada peça só entra se ainda der para andar até todos os cantos livres. As medidas são só do vão, sem as paredes.
 */
final class Room {
    private static final int FREE = 0;
    private static final int KEPT = 1;
    private static final int FULL = 2;

    private final Canvas c;
    private final RandomSource taste;
    final int a0;
    final int b0;
    final int a1;
    final int b1;
    final int y;
    private final int[][] floor;
    /** Paredes ocupadas acima dos móveis baixos, por célula do piso e lado. */
    private final boolean[][][] walls;
    private final boolean[][] curtains;

    Room(Canvas c, RandomSource taste, int a0, int b0, int a1, int b1, int y) {
        this.c = c;
        this.taste = taste;
        this.a0 = a0;
        this.b0 = b0;
        this.a1 = a1;
        this.b1 = b1;
        this.y = y;
        floor = new int[a1 - a0 + 1][b1 - b0 + 1];
        walls = new boolean[a1 - a0 + 1][b1 - b0 + 1][4];
        curtains = new boolean[a1 - a0 + 1][b1 - b0 + 1];
    }

    int width() {
        return a1 - a0 + 1;
    }

    int depth() {
        return b1 - b0 + 1;
    }

    private boolean isInside(int a, int b) {
        return a >= a0 && a <= a1 && b >= b0 && b <= b1;
    }

    boolean isFree(int a, int b) {
        return isInside(a, b) && floor[a - a0][b - b0] == FREE;
    }

    /** Lugar de passagem: ninguém põe nada ali. */
    void keep(int a, int b) {
        if (isFree(a, b)) {
            floor[a - a0][b - b0] = KEPT;
        }
    }

    void block(int a, int b) {
        if (isInside(a, b)) {
            floor[a - a0][b - b0] = FULL;
        }
    }

    /** Uma janela na parede daquele lado: nada alto na frente dela. */
    void window(int a, int b, Direction side) {
        if (isInside(a, b)) {
            walls[a - a0][b - b0][side.get2DDataValue()] = true;
        }
    }

    /** Cortina aberta em uma janela, na altura dela. Embaixo só ficam móveis sem nada em cima. */
    void curtain(int a, int b, Direction side) {
        if (isInside(a, b)) {
            curtains[a - a0][b - b0] = true;
            c.raw(a, y + 1, b, c.piece("curtain").defaultBlockState().setValue(CurtainBlock.FACING, side.getOpposite()).setValue(CurtainBlock.OPEN, true));
        }
    }

    /** Ocupa as células se todas estiverem livres e o resto do cômodo continuar ligado. */
    private boolean claim(List<BlockPos> cells) {
        for (BlockPos cell : cells) {
            if (!isFree(cell.getX(), cell.getZ())) {
                return false;
            }
        }
        cells.forEach(cell -> floor[cell.getX() - a0][cell.getZ() - b0] = FULL);
        if (isConnected()) {
            return true;
        }
        cells.forEach(cell -> floor[cell.getX() - a0][cell.getZ() - b0] = FREE);
        return false;
    }

    private boolean isConnected() {
        boolean[][] seen = new boolean[width()][depth()];
        int parts = 0;
        for (int i = 0; i < width(); i++) {
            for (int j = 0; j < depth(); j++) {
                if (floor[i][j] != FULL && !seen[i][j]) {
                    parts++;
                    if (parts > 1) {
                        return false;
                    }
                    walk(seen, i, j);
                }
            }
        }
        return true;
    }

    private void walk(boolean[][] seen, int i, int j) {
        if (i < 0 || j < 0 || i >= seen.length || j >= seen[0].length || seen[i][j] || floor[i][j] == FULL) {
            return;
        }
        seen[i][j] = true;
        walk(seen, i + 1, j);
        walk(seen, i - 1, j);
        walk(seen, i, j + 1);
        walk(seen, i, j - 1);
    }

    /** Um lugar junto à parede e a parede em que ele encosta. */
    private record Spot(int a, int b, Direction wall) {
        Direction out() {
            return wall.getOpposite();
        }
    }

    private Spot spot(int index) {
        if (index < width()) {
            return new Spot(a0 + index, b1, Direction.SOUTH);
        }
        index -= width();
        if (index < width()) {
            return new Spot(a0 + index, b0, Direction.NORTH);
        }
        index -= width();
        return index < depth() ? new Spot(a0, b0 + index, Direction.WEST) : new Spot(a1, b0 + index - depth(), Direction.EAST);
    }

    private int spots() {
        return 2 * (width() + depth());
    }

    private boolean isOpen(int a, int b, Direction wall) {
        return isInside(a, b) && !walls[a - a0][b - b0][wall.get2DDataValue()];
    }

    /** Encosta um móvel em uma parede, com {@code top} em cima dele, se houver. Devolve se coube. */
    boolean stand(String piece, String top) {
        int start = taste.nextInt(spots());
        for (int i = 0; i < spots(); i++) {
            if (stand(piece, top, spot((start + i) % spots()))) {
                return true;
            }
        }
        return false;
    }

    boolean stand(String piece) {
        return stand(piece, null);
    }

    /** O mesmo, em um ponto escolhido da parede do fundo. */
    boolean standBack(String piece, String top, int a) {
        return stand(piece, top, new Spot(a, b1, Direction.SOUTH));
    }

    private boolean stand(String piece, String top, Spot spot) {
        List<BlockPos> cells = Canvas.cells(c.piece(piece), spot.out());
        boolean tall = top != null || cells.stream().anyMatch(cell -> cell.getY() > 0);
        List<BlockPos> ground = cells.stream().filter(cell -> cell.getY() == 0).map(cell -> cell.offset(spot.a, 0, spot.b)).toList();
        if (tall && top == null && ground.stream().anyMatch(cell -> !isOpen(cell.getX(), cell.getZ(), spot.wall))) {
            return false;
        }
        if (top != null && isInside(spot.a, spot.b) && curtains[spot.a - a0][spot.b - b0] || !claim(ground)) {
            return false;
        }
        c.decor(piece, spot.a, y, spot.b, spot.out());
        if (top != null) {
            c.decor(top, spot.a, y + 1, spot.b, spot.out());
        }
        if (tall) {
            ground.forEach(cell -> window(cell.getX(), cell.getZ(), spot.wall));
        }
        return true;
    }

    /** Duas estantes, uma em cima da outra. */
    boolean stack(String piece) {
        int start = taste.nextInt(spots());
        for (int i = 0; i < spots(); i++) {
            Spot spot = spot((start + i) % spots());
            if (isOpen(spot.a, spot.b, spot.wall) && stand(piece, piece, spot)) {
                return true;
            }
        }
        return false;
    }

    /** Pendura na parede, na altura dos olhos. Pode ficar acima de um móvel baixo. */
    boolean hang(String piece) {
        int start = taste.nextInt(spots());
        for (int i = 0; i < spots(); i++) {
            Spot spot = spot((start + i) % spots());
            if (isOpen(spot.a, spot.b, spot.wall) && !(floor[spot.a - a0][spot.b - b0] == KEPT)) {
                window(spot.a, spot.b, spot.wall);
                c.decor(piece, spot.a, y + 1, spot.b, spot.out());
                return true;
            }
        }
        return false;
    }

    /** Mesa encostada na parede com uma cadeira na frente. */
    boolean desk(String top) {
        int start = taste.nextInt(spots());
        for (int i = 0; i < spots(); i++) {
            Spot spot = spot((start + i) % spots());
            BlockPos table = new BlockPos(spot.a, 0, spot.b);
            BlockPos chair = table.relative(spot.out());
            if (isInside(spot.a, spot.b) && !curtains[spot.a - a0][spot.b - b0] && claim(List.of(table, chair))) {
                c.decor("table", spot.a, y, spot.b, spot.out());
                c.decor(top, spot.a, y + 1, spot.b, spot.out());
                c.decor("chair", chair.getX(), y, chair.getZ(), spot.wall);
                return true;
            }
        }
        return false;
    }

    /** Cama com a cabeceira na parede. As do jogo ocupam 1 x 2; a de casal, 2 x 2. */
    boolean bed(Block single) {
        int start = taste.nextInt(spots());
        for (int i = 0; i < spots(); i++) {
            Spot spot = spot((start + i) % spots());
            BlockPos head = new BlockPos(spot.a, 0, spot.b);
            if (single != null) {
                BlockPos foot = head.relative(spot.out());
                if (claim(List.of(head, foot))) {
                    c.bed(foot.getX(), y, foot.getZ(), single, spot.wall);
                    return true;
                }
            } else if (claim(Canvas.cells(c.piece("double_bed"), spot.wall).stream().map(head::offset).toList())) {
                c.decor("double_bed", spot.a, y, spot.b, spot.wall);
                return true;
            }
        }
        return false;
    }

    /** Mesa de jantar perto do meio, com cadeiras dos dois lados. */
    boolean dine(int length, String seat, String[] meals) {
        int ma = (a0 + a1) / 2;
        int mb = (b0 + b1) / 2;
        for (int turn = 0; turn < 9; turn++) {
            int a = ma + new int[] {1, 0, 2, -1, 1, 0, -2, 2, -1}[turn];
            int b = mb + new int[] {0, 1, 1, 0, -1, -1, 1, -1, 1}[turn];
            List<BlockPos> tables = IntStream.range(0, length).mapToObj(i -> new BlockPos(a, 0, b + i)).toList();
            List<BlockPos> all = new ArrayList<>(tables);
            tables.forEach(table -> {
                all.add(table.west());
                all.add(table.east());
            });
            if (claim(all)) {
                for (BlockPos table : tables) {
                    c.decor("table", table.getX(), y, table.getZ(), Direction.NORTH);
                    c.decor(meals[taste.nextInt(meals.length)], table.getX(), y + 1, table.getZ(), Direction.NORTH);
                    c.decor(seat, table.getX() - 1, y, table.getZ(), Direction.EAST);
                    c.decor(seat, table.getX() + 1, y, table.getZ(), Direction.WEST);
                }
                return true;
            }
        }
        return false;
    }

    /** Tapete no que sobrou do meio do piso. Não atrapalha a passagem. */
    void rug(Block carpet, int reachA, int reachB) {
        int ma = (a0 + a1) / 2;
        int mb = (b0 + b1) / 2;
        for (int a = ma - reachA; a <= ma + reachA; a++) {
            for (int b = mb - reachB; b <= mb + reachB; b++) {
                if (isFree(a, b)) {
                    c.set(a, y, b, carpet);
                }
            }
        }
    }

    /** Uma pele no chão, onde houver duas células livres lado a lado. */
    void fur() {
        int start = taste.nextInt(width() * depth());
        for (int i = 0; i < width() * depth(); i++) {
            int at = (start + i) % (width() * depth());
            int a = a0 + at % width();
            int b = b0 + at / width();
            if (isFree(a, b) && isFree(a + 1, b)) {
                c.decor("fur_rug", a, y, b, Direction.NORTH);
                floor[a - a0][b - b0] = KEPT;
                floor[a + 1 - a0][b - b0] = KEPT;
                return;
            }
        }
    }
}
