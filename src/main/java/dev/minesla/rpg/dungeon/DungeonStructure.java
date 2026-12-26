package dev.minesla.rpg.dungeon;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.minesla.rpg.dungeon.DungeonPiece.Part;
import dev.minesla.rpg.dungeon.DungeonTheme.Size;
import dev.minesla.rpg.registry.ModStructures;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;

/** Escolhe o lugar e sorteia a planta: quantas salas, como elas se ligam e onde fica a do boss. */
public final class DungeonStructure extends Structure {
    public static final MapCodec<DungeonStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance), DungeonTheme.CODEC.fieldOf("theme").forGetter(structure -> structure.theme))
            .apply(instance, DungeonStructure::new));

    static final int NORTH = 1;
    static final int EAST = 2;
    static final int SOUTH = 4;
    static final int WEST = 8;
    /** Em montanhas a cripta fica mais alta, para a escada não ter fim. */
    private static final int MAX_DEPTH = 55;
    private static final int[][] STEPS = {{0, -1, NORTH, SOUTH}, {1, 0, EAST, WEST}, {0, 1, SOUTH, NORTH}, {-1, 0, WEST, EAST}};
    /** Quantas salas o caminho direto entre duas escadas pode ter, por maior que seja o andar. */
    private static final int LONGEST_WAY = 10;
    private static final int CLEARANCE = 10;
    /** Folga entre o último andar e o fundo do mundo. */
    private static final int BOTTOM_MARGIN = 12;
    /**
     * O jogo só constrói as peças a até 8 chunks do chunk sorteado, e as salas crescem para o leste. Começar a oeste dele deixa a planta
     * inteira dentro desse limite.
     */
    public static final int WEST_SHIFT = 48;

    private record Cell(int x, int z) {}

    private final DungeonTheme theme;

    public DungeonStructure(StructureSettings settings, DungeonTheme theme) {
        super(settings);
        this.theme = theme;
    }

    public DungeonTheme theme() {
        return theme;
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.DUNGEON.get();
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        boolean wide = theme.layout != DungeonTheme.Layout.TOWER && theme.layout != DungeonTheme.Layout.RUIN;
        int x = context.chunkPos().getMiddleBlockX() - (wide ? WEST_SHIFT : 0);
        int z = context.chunkPos().getMiddleBlockZ();
        int ground = groundAt(context, x, z);
        if (ground == Integer.MIN_VALUE) {
            return Optional.empty();
        }
        int floor = theme.layout == DungeonTheme.Layout.BURIED
                ? Math.max(ground - MAX_DEPTH, Math.min(ground - 26, 30)) : ground;
        BlockPos start = new BlockPos(x, floor, z);
        int lowest = context.heightAccessor().getMinBuildHeight() + BOTTOM_MARGIN;
        return Optional.of(new GenerationStub(start, builder -> plan(theme, builder, context.random(), start, ground, lowest)));
    }

    /** Primeira altura livre sobre o chão; no Nether, dentro de uma caverna alta o bastante. */
    private static int groundAt(GenerationContext context, int x, int z) {
        boolean roofed = context.chunkGenerator().getMinY() == 0 && context.chunkGenerator().getSeaLevel() == 32;
        if (roofed) {
            NoiseColumn column = context.chunkGenerator().getBaseColumn(x, z, context.heightAccessor(), context.randomState());
            int free = 0;
            for (int y = 100; y > 32; y--) {
                if (column.getBlock(y).isAir()) {
                    free++;
                } else if (free >= 10 && column.getBlock(y).getFluidState().isEmpty()) {
                    return y + 1;
                } else {
                    free = 0;
                }
            }
            return Integer.MIN_VALUE;
        }
        int height = context.chunkGenerator().getFirstFreeHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG,
                context.heightAccessor(), context.randomState());
        int water = context.chunkGenerator().getFirstFreeHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG,
                context.heightAccessor(), context.randomState());
        // Nada no fundo do mar nem no vazio entre as ilhas do End.
        return water > height || height <= context.heightAccessor().getMinBuildHeight() + 20 ? Integer.MIN_VALUE : height;
    }

    /** Durante a geração do mundo: se há uma peça de dungeon a menos de {@link #CLEARANCE} blocos. */
    public static boolean isNear(WorldGenLevel level, BlockPos pos) {
        if (!(level instanceof WorldGenRegion region)) {
            return false;
        }
        return region.getLevel().structureManager().forWorldGenRegion(region)
                .startsForStructure(new ChunkPos(pos), structure -> structure instanceof DungeonStructure dungeon && dungeon.theme.isDungeon()).stream()
                .flatMap(start -> start.getPieces().stream())
                .anyMatch(piece -> piece.getBoundingBox().inflatedBy(CLEARANCE).isInside(pos));
    }

    /** O meio da entrada de uma dungeon já planejada. */
    public static BlockPos entrance(PiecesContainer pieces) {
        return pieces.pieces().stream().filter(piece -> piece instanceof DungeonPiece dungeon && dungeon.isFirst()).findFirst()
                .orElse(pieces.pieces().getFirst()).getBoundingBox().getCenter();
    }

    /** A planta de uma dungeon nesse lugar, sem conferir o terreno. Usada pelos testes. */
    public static PiecesContainer planAt(DungeonTheme theme, WorldgenRandom random, BlockPos start, int ground) {
        StructurePiecesBuilder builder = new StructurePiecesBuilder();
        plan(theme, builder, random, start, ground, Integer.MIN_VALUE / 2);
        return builder.build();
    }

    private static void plan(DungeonTheme theme, StructurePiecesBuilder builder, WorldgenRandom random, BlockPos start, int ground, int lowest) {
        switch (theme.layout) {
            case BURIED, HALLS, SANCTUM -> rooms(theme, builder, random, start, ground, lowest);
            case TOWER -> tower(theme, builder, random, start);
            case RUIN -> builder.addPiece(new DungeonPiece(theme, Part.RUIN, start, 0, 0, 0, random.nextLong()));
        }
    }

    /** Um andar: as salas, na ordem em que foram abertas, e as portas de cada uma. */
    private static final class Storey {
        private final Map<Cell, Integer> doors = new LinkedHashMap<>();
        private final List<Cell> order = new ArrayList<>();
        private final Cell first;

        private Storey(Cell first) {
            this.first = first;
            order.add(first);
            doors.put(first, 0);
        }

        /** Abre a passagem de uma sala para a vizinha, que pode ser nova. */
        private void link(Cell from, Cell to, int side, int back) {
            doors.merge(from, side, (a, b) -> a | b);
            if (doors.merge(to, back, (a, b) -> a | b) == back && !order.contains(to)) {
                order.add(to);
            }
        }

        /** As portas de cada sala que ficam no caminho mais curto da chegada até {@code goal}. Elas ganham uma marca. */
        private Map<Cell, Integer> way(Cell goal) {
            Map<Cell, Integer> steps = steps();
            Map<Cell, Integer> way = new HashMap<>();
            for (Cell at = goal; !at.equals(first); ) {
                Cell next = at;
                for (int[] step : STEPS) {
                    Cell to = new Cell(at.x + step[0], at.z + step[1]);
                    if (next.equals(at) && (doors.get(at) & step[2]) != 0 && steps.getOrDefault(to, Integer.MAX_VALUE) < steps.get(at)) {
                        way.merge(at, step[2], (a, b) -> a | b);
                        way.merge(to, step[3], (a, b) -> a | b);
                        next = to;
                    }
                }
                at = next;
            }
            return way;
        }

        /** Quantas salas é preciso atravessar desde a chegada até cada uma. */
        private Map<Cell, Integer> steps() {
            Map<Cell, Integer> steps = new LinkedHashMap<>(Map.of(first, 0));
            ArrayDeque<Cell> next = new ArrayDeque<>(List.of(first));
            while (!next.isEmpty()) {
                Cell at = next.poll();
                for (int[] step : STEPS) {
                    Cell to = new Cell(at.x + step[0], at.z + step[1]);
                    // A porta para o boss não leva a nenhuma outra sala.
                    if ((doors.get(at) & step[2]) != 0 && doors.containsKey(to) && steps.putIfAbsent(to, steps.get(at) + 1) == null) {
                        next.add(to);
                    }
                }
            }
            return steps;
        }
    }

    /**
     * Andares um embaixo do outro, todos sobre a mesma área. Cada um cresce a partir da escada por onde se chega; a descida fica longe dela, e
     * a sala do boss, a leste do último andar, fora de baixo dos outros, porque é mais alta que eles.
     */
    private static void rooms(DungeonTheme theme, StructurePiecesBuilder builder, WorldgenRandom random, BlockPos start, int ground, int lowest) {
        Size size = theme.size();
        int floors = Math.min(Mth.nextInt(random, size.minFloors(), size.maxFloors()),
                Math.max(size.minFloors(), 1 + (start.getY() - lowest) / DungeonPiece.STOREY));
        // Uma área com metade de sobra, um pouco mais comprida que larga, para o andar ter forma de caverna e não de quadrado.
        double area = (size.maxRooms() + 1) * 1.5;
        int side = Mth.clamp((int) Math.round((Math.sqrt(area * 0.9) - 1) / 2), 1, 5);
        int length = Math.max(3, Mth.ceil(area / (side * 2 + 1)));
        List<Storey> storeys = new ArrayList<>();
        Cell arrival = new Cell(0, 0);
        for (int floor = 0; floor < floors; floor++) {
            boolean last = floor == floors - 1;
            Storey storey = grow(random, arrival, floor == 0, Mth.nextInt(random, size.minRooms(), size.maxRooms()) + (last ? 0 : 1), length, side);
            storeys.add(storey);
            arrival = last ? reachArena(storey, floors > 1 ? length : 0) : descent(storey);
        }
        // De baixo para cima: assim as colunas de um andar param no teto do outro.
        int half = DungeonPiece.ROOM / 2;
        int bottom = floors - 1;
        BlockPos base = start.below(bottom * DungeonPiece.STOREY);
        builder.addPiece(new DungeonPiece(theme, Part.ARENA, base.offset(arrival.x * DungeonPiece.ROOM + half + 1 + DungeonPiece.ARENA / 2, 0,
                arrival.z * DungeonPiece.ROOM), WEST, 0, bottom, random.nextLong()));
        Map<Cell, Integer> belowWay = Map.of();
        for (int floor = bottom; floor >= 0; floor--) {
            Storey storey = storeys.get(floor);
            Storey below = floor == bottom ? null : storeys.get(floor + 1);
            BlockPos origin = start.below(floor * DungeonPiece.STOREY);
            int treasures = 1 + storey.order.size() / 10;
            Map<Cell, Integer> way = storey.way(below == null ? arrival : below.first);
            if (below == null) {
                way.merge(arrival, EAST, (a, b) -> a | b);
            }
            for (Cell cell : storey.order) {
                int open = storey.doors.get(cell);
                int marked = way.getOrDefault(cell, 0) << DungeonPiece.WAY;
                BlockPos center = origin.offset(cell.x * DungeonPiece.ROOM, 0, cell.z * DungeonPiece.ROOM);
                if (below != null && cell.equals(below.first)) {
                    // Uma peça só para os dois andares: as portas do de cima vão nos bits seguintes.
                    builder.addPiece(new DungeonPiece(theme, Part.STAIRS, center.below(DungeonPiece.STOREY),
                            below.doors.get(cell) | belowWay.getOrDefault(cell, 0) << DungeonPiece.WAY | (open | marked) << DungeonPiece.UPSTAIRS, 0, floor,
                            random.nextLong()));
                } else if (cell.equals(storey.first)) {
                    if (floor == 0) {
                        builder.addPiece(new DungeonPiece(theme, Part.ENTRANCE, center, open | marked, 0, floor, random.nextLong()));
                    }
                } else {
                    boolean treasure = Integer.bitCount(open) == 1 && (floors == 1 || treasures-- > 0);
                    boolean sealed = treasure || random.nextDouble() < size.sealed();
                    builder.addPiece(new DungeonPiece(theme, treasure ? Part.TREASURE : Part.ROOM, center, open | marked, sealed ? 0 : DungeonPiece.PASSAGE,
                            floor, random.nextLong()));
                }
            }
            belowWay = way;
        }
        if (theme.layout != DungeonTheme.Layout.BURIED) {
            builder.addPiece(new DungeonPiece(theme, Part.LANDING, start.west(DungeonPiece.ROOM), 0, 0, 0, random.nextLong()));
        }
        if (theme.layout == DungeonTheme.Layout.BURIED) {
            builder.addPiece(new DungeonPiece(theme, Part.SHAFT, start, 0, ground - start.getY(), 0, random.nextLong()));
            if (theme.isQuest()) {
                builder.addPiece(new DungeonPiece(theme, Part.PORCH, new BlockPos(start.getX() - 14, ground, start.getZ()), 0, 0, 0, random.nextLong()));
            }
        }
    }

    /** Sorteia um andar. No primeiro, a entrada fica na ponta oeste e só se liga à sala a leste dela. */
    private static Storey grow(WorldgenRandom random, Cell arrival, boolean entrance, int rooms, int length, int side) {
        Storey storey = new Storey(arrival);
        while (storey.order.size() < rooms) {
            // Quase sempre continua da última sala, para formar corredores com ramificações.
            Cell from = storey.order.get(random.nextInt(3) == 0 ? random.nextInt(storey.order.size()) : storey.order.size() - 1);
            int[] step = STEPS[entrance && from.equals(arrival) ? 1 : random.nextInt(4)];
            Cell to = new Cell(from.x + step[0], from.z + step[1]);
            if (to.x < 1 || to.x > length || Math.abs(to.z) > side || entrance && from.equals(arrival) && storey.order.size() > 1) {
                continue;
            }
            // Às vezes liga duas salas já abertas e cria uma volta.
            if (!storey.doors.containsKey(to) || random.nextInt(6) == 0) {
                storey.link(from, to, step[2], step[3]);
            }
        }
        return storey;
    }

    /** A sala da escada para baixo: a mais longe da chegada, mas sem passar do caminho mais longo permitido. */
    private static Cell descent(Storey storey) {
        Map<Cell, Integer> steps = storey.steps();
        return storey.order.stream().filter(cell -> !cell.equals(storey.first) && steps.get(cell) <= LONGEST_WAY)
                .max(Comparator.comparingInt(steps::get)).orElseThrow();
    }

    /** A sala que se abre para a do boss: a mais a leste, levada até a borda da área se houver andares em cima. */
    private static Cell reachArena(Storey storey, int edge) {
        Cell last = storey.order.getFirst();
        for (Cell cell : storey.order) {
            if (cell.x > last.x) {
                last = cell;
            }
        }
        while (last.x < edge) {
            Cell next = new Cell(last.x + 1, last.z);
            storey.link(last, next, EAST, WEST);
            last = next;
        }
        storey.doors.merge(last, EAST, (a, b) -> a | b);
        return last;
    }

    private static void tower(DungeonTheme theme, StructurePiecesBuilder builder, WorldgenRandom random, BlockPos start) {
        int floors = 4 + random.nextInt(2);
        for (int floor = 0; floor < floors; floor++) {
            builder.addPiece(new DungeonPiece(theme, Part.TOWER_FLOOR, start.above(floor * Towers.FLOOR), 0, floor, 0, random.nextLong()));
        }
        builder.addPiece(new DungeonPiece(theme, Part.TOWER_TOP, start.above(floors * Towers.FLOOR), 0, floors, 0, random.nextLong()));
    }
}
