package dev.minesla.rpg.dungeon;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.minesla.rpg.dungeon.DungeonPiece.Part;
import dev.minesla.rpg.registry.ModStructures;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.NoiseColumn;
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
    private static final int MIN_ROOMS = 9;
    private static final int EXTRA_ROOMS = 5;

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
        int x = context.chunkPos().getMiddleBlockX();
        int z = context.chunkPos().getMiddleBlockZ();
        int ground = groundAt(context, x, z);
        if (ground == Integer.MIN_VALUE) {
            return Optional.empty();
        }
        int floor = theme.layout == DungeonTheme.Layout.BURIED
                ? Math.max(ground - MAX_DEPTH, Math.min(ground - 26, 30)) : ground;
        BlockPos start = new BlockPos(x, floor, z);
        return Optional.of(new GenerationStub(start, builder -> plan(theme, builder, context.random(), start, ground)));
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

    /** A planta de uma dungeon nesse lugar, sem conferir o terreno. Usada pelos testes. */
    public static PiecesContainer planAt(DungeonTheme theme, WorldgenRandom random, BlockPos start, int ground) {
        StructurePiecesBuilder builder = new StructurePiecesBuilder();
        plan(theme, builder, random, start, ground);
        return builder.build();
    }

    private static void plan(DungeonTheme theme, StructurePiecesBuilder builder, WorldgenRandom random, BlockPos start, int ground) {
        switch (theme.layout) {
            case BURIED, HALLS, SANCTUM -> rooms(theme, builder, random, start, ground);
            case TOWER -> tower(theme, builder, random, start);
            case RUIN -> builder.addPiece(new DungeonPiece(theme, Part.RUIN, start, 0, 0, random.nextLong()));
        }
    }

    /** Cresce a partir da entrada, sempre para o leste ou para os lados, e põe o boss além da sala mais a leste. */
    private static void rooms(DungeonTheme theme, StructurePiecesBuilder builder, WorldgenRandom random, BlockPos start, int ground) {
        Map<Cell, Integer> doors = new LinkedHashMap<>();
        List<Cell> order = new ArrayList<>();
        Cell first = new Cell(0, 0);
        doors.put(first, 0);
        order.add(first);
        // As das missões crescem com o rank: de 4 salas no E a 9 no S, contando a entrada.
        int rooms = theme.isQuest() ? 3 + theme.rank().ordinal() : MIN_ROOMS + random.nextInt(EXTRA_ROOMS);
        while (order.size() < rooms) {
            // Quase sempre continua da última sala, para formar corredores com ramificações.
            Cell from = order.get(random.nextInt(3) == 0 ? random.nextInt(order.size()) : order.size() - 1);
            int[] step = STEPS[from.equals(first) ? 1 : random.nextInt(4)];
            Cell to = new Cell(from.x + step[0], from.z + step[1]);
            if (to.x < 1 && !to.equals(first) || Math.abs(to.z) > 3 || from.equals(first) && order.size() > 1) {
                continue;
            }
            boolean isNew = !doors.containsKey(to);
            // Às vezes liga duas salas já abertas e cria uma volta.
            if (!isNew && (to.equals(first) || random.nextInt(6) != 0)) {
                continue;
            }
            doors.merge(from, step[2], (a, b) -> a | b);
            doors.merge(to, step[3], (a, b) -> a | b);
            if (isNew) {
                order.add(to);
            }
        }
        Cell last = first;
        for (Cell cell : order) {
            if (cell.x > last.x) {
                last = cell;
            }
        }
        doors.merge(last, EAST, (a, b) -> a | b);
        for (Cell cell : order) {
            int open = doors.get(cell);
            Part part = cell.equals(first) ? Part.ENTRANCE : Integer.bitCount(open) == 1 ? Part.TREASURE : Part.ROOM;
            builder.addPiece(new DungeonPiece(theme, part, start.offset(cell.x * DungeonPiece.ROOM, 0, cell.z * DungeonPiece.ROOM),
                    open, 0, random.nextLong()));
        }
        int half = DungeonPiece.ROOM / 2;
        if (theme.layout == DungeonTheme.Layout.SANCTUM) {
            builder.addPiece(new DungeonPiece(theme, Part.LANDING, start.west(DungeonPiece.ROOM), 0, 0, random.nextLong()));
        }
        builder.addPiece(new DungeonPiece(theme, Part.ARENA, start.offset(last.x * DungeonPiece.ROOM + half + 1 + DungeonPiece.ARENA / 2, 0,
                last.z * DungeonPiece.ROOM), WEST, 0, random.nextLong()));
        if (theme.layout == DungeonTheme.Layout.BURIED) {
            builder.addPiece(new DungeonPiece(theme, Part.SHAFT, start, 0, ground - start.getY(), random.nextLong()));
            if (theme.isQuest()) {
                builder.addPiece(new DungeonPiece(theme, Part.PORCH, new BlockPos(start.getX() - 14, ground, start.getZ()), 0, 0, random.nextLong()));
            }
        }
    }

    private static void tower(DungeonTheme theme, StructurePiecesBuilder builder, WorldgenRandom random, BlockPos start) {
        int floors = 4 + random.nextInt(2);
        for (int floor = 0; floor < floors; floor++) {
            builder.addPiece(new DungeonPiece(theme, Part.TOWER_FLOOR, start.above(floor * DungeonPiece.FLOOR), 0, floor, random.nextLong()));
        }
        builder.addPiece(new DungeonPiece(theme, Part.TOWER_TOP, start.above(floors * DungeonPiece.FLOOR), 0, floors, random.nextLong()));
    }
}
