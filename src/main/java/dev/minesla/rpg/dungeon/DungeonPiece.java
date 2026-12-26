package dev.minesla.rpg.dungeon;

import dev.minesla.rpg.dungeon.DungeonTheme.Layout;
import dev.minesla.rpg.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Clearable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * Uma sala, andar ou ruína. As coordenadas são relativas ao centro, com y = 0 logo acima do chão.
 *
 * <p>O jogo chama a construção uma vez por chunk tocado, sempre com a mesma semente, então o sorteio não pode
 * depender do que já existe no mundo.
 */
public final class DungeonPiece extends StructurePiece {
    enum Part {
        ENTRANCE(7, 3, 8), ROOM(7, 3, 8), TREASURE(7, 3, 8), ARENA(17, 6, 16), SHAFT(7, 2, 12),
        TOWER_FLOOR(12, 3, 8), TOWER_TOP(18, 7, 18), RUIN(9, 6, 17),
        /** Escada entre dois andares: a sala de baixo e a de cima em uma peça só. */
        STAIRS(7, 3, 20),
        /** Terreno limpo diante da entrada das dungeons de missão. */
        PORCH(7, 9, 10);

        private final int half;
        private final int below;
        private final int above;

        Part(int half, int below, int above) {
            this.half = half;
            this.below = below;
            this.above = above;
        }
    }

    /** Largura de uma sala, contando as paredes. */
    static final int ROOM = 15;
    static final int ARENA = 33;
    /** Altura de um andar da torre. */
    static final int FLOOR = 8;
    /** Do piso de um andar de salas ao do seguinte. */
    static final int STOREY = 12;
    /** Valor de {@code extra} das salas de passagem, que não trancam. */
    static final int PASSAGE = 1;
    private static final int WALL = 7;
    private static final int CEILING = 7;
    private static final int ARENA_RADIUS = 15;
    private static final int ARENA_HEIGHT = 14;
    private static final int TOP_RADIUS = 14;
    static final double TOWER_RADIUS = 10.4;
    private static final double STAIR_INNER = 6.4;
    private static final double STAIR_OUTER = 9.4;
    private static final double STAIR_SPAN = 1.9;

    private final DungeonTheme theme;
    private final Part part;
    private final BlockPos center;
    private final int doors;
    /** Andar da torre, profundidade da escada ou {@link #PASSAGE}, conforme a parte. */
    private final int extra;
    /** Andar das salas: 0 é o de cima. */
    private final int floor;
    private final long seed;

    DungeonPiece(DungeonTheme theme, Part part, BlockPos center, int doors, int extra, int floor, long seed) {
        super(ModStructures.PIECE.get(), 0, new BoundingBox(center.getX() - part.half, center.getY() - part.below, center.getZ() - part.half,
                center.getX() + part.half, center.getY() + part.above + (part == Part.SHAFT ? extra : 0), center.getZ() + part.half));
        this.theme = theme;
        this.part = part;
        this.center = center;
        this.doors = doors;
        this.extra = extra;
        this.floor = floor;
        this.seed = seed;
    }

    public DungeonPiece(CompoundTag tag) {
        super(ModStructures.PIECE.get(), tag);
        theme = DungeonTheme.valueOf(tag.getString("Theme"));
        part = Part.valueOf(tag.getString("Part"));
        center = new BlockPos(tag.getInt("X"), tag.getInt("Y"), tag.getInt("Z"));
        doors = tag.getInt("Doors");
        extra = tag.getInt("Extra");
        floor = tag.getInt("Floor");
        seed = tag.getLong("Seed");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("Theme", theme.name());
        tag.putString("Part", part.name());
        tag.putInt("X", center.getX());
        tag.putInt("Y", center.getY());
        tag.putInt("Z", center.getZ());
        tag.putInt("Doors", doors);
        tag.putInt("Extra", extra);
        tag.putInt("Floor", floor);
        tag.putLong("Seed", seed);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource chunkRandom,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        RandomSource random = RandomSource.create(seed);
        DungeonBrush brush = new DungeonBrush(level, box, center, theme, seed);
        boolean open = theme.layout == Layout.ISLANDS;
        switch (part) {
            case ENTRANCE, ROOM, TREASURE -> {
                if (open) {
                    island(brush, 6.2, 5);
                    bridges(brush);
                } else {
                    shell(brush, WALL, CEILING);
                    doorways(brush, WALL, doors);
                }
                furnish(brush, random, open);
            }
            case ARENA -> {
                arena(brush, random, open);
                if (theme.isQuest()) {
                    QuestDecor.arena(brush, theme);
                }
            }
            case STAIRS -> stairs(brush, new DungeonBrush(level, box, center.above(STOREY), theme, seed + 1));
            case SHAFT -> shaft(brush);
            case TOWER_FLOOR -> towerFloor(brush, random);
            case TOWER_TOP -> towerTop(brush, random);
            case RUIN -> Ruins.build(brush, theme, random);
            case PORCH -> QuestDecor.porch(brush);
        }
    }

    /** Se este ponto está dentro da peça. A clareira da frente não conta. */
    public boolean holds(BlockPos pos) {
        return part != Part.PORCH && boundingBox.isInside(pos);
    }

    public boolean isArena() {
        return part == Part.ARENA;
    }

    /** 0 é o andar de cima. */
    public int floor() {
        return floor;
    }

    /** A escada e o que aparece na superfície. */
    public boolean isEntrance() {
        return part == Part.SHAFT || part == Part.PORCH;
    }

    public BlockPos center() {
        return center;
    }

    /** Enche a peça de entulho, só dentro de {@code box}. Da entrada sobra um monte de ruínas. */
    public void collapse(ServerLevel level, BoundingBox box) {
        if (part == Part.PORCH) {
            return;
        }
        DungeonBrush brush = new DungeonBrush(level, box, center, theme, seed ^ 0x5EED);
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
        int surface = part == Part.SHAFT ? center.getY() + extra : Integer.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(Math.max(box.minX(), boundingBox.minX()), Math.max(box.minY(), boundingBox.minY()),
                Math.max(box.minZ(), boundingBox.minZ()), Math.min(box.maxX(), boundingBox.maxX()), Math.min(box.maxY(), boundingBox.maxY()),
                Math.min(box.maxZ(), boundingBox.maxZ()))) {
            BlockState found = level.getBlockState(pos);
            BlockEntity entity = level.getBlockEntity(pos);
            boolean hollow = entity != null || !found.getFluidState().isEmpty() || !found.blocksMotion();
            double noise = brush.noise(pos.getX() - center.getX(), pos.getY() - center.getY(), pos.getZ() - center.getZ());
            BlockState rubble = (noise * 10 % 1 < 0.5 ? theme.palette.wall() : noise * 10 % 1 < 0.75 ? Blocks.COBBLESTONE : theme.palette.wallBroken())
                    .defaultBlockState();
            int above = pos.getY() - surface;
            BlockState wanted;
            if (above >= 0) {
                // Na superfície o monte baixa para as bordas.
                int ring = Math.max(Math.abs(pos.getX() - center.getX()), Math.abs(pos.getZ() - center.getZ()));
                boolean stays = noise < 1.15 - above * 0.38 - ring * 0.05;
                wanted = !stays ? Blocks.AIR.defaultBlockState() : hollow ? rubble : found;
            } else {
                wanted = hollow && (noise < 0.93 || above >= -3) ? rubble : hollow ? Blocks.AIR.defaultBlockState() : found;
            }
            if (wanted != found) {
                Clearable.tryClear(entity);
                level.setBlock(pos, wanted, flags);
            }
        }
    }

    // Salas

    private void shell(DungeonBrush brush, int half, int ceiling) {
        for (int x = -half; x <= half; x++) {
            for (int z = -half; z <= half; z++) {
                boolean edge = Math.abs(x) == half || Math.abs(z) == half;
                brush.wall(x, -3, z);
                brush.wall(x, -2, z);
                brush.floor(x, -1, z);
                for (int y = 0; y < ceiling; y++) {
                    if (edge) {
                        brush.wall(x, y, z);
                    } else {
                        brush.air(x, y, z);
                    }
                }
                brush.wall(x, ceiling, z);
                // Colunas de apoio nos cantos, para as salas sobre um vão não flutuarem.
                if (theme.layout == Layout.HALLS && Math.abs(x) >= half - 1 && Math.abs(z) >= half - 1) {
                    brush.foundation(x, -4, z, 40);
                }
            }
        }
        // Cantos reforçados quebram a parede lisa.
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                for (int y = 0; y < ceiling; y++) {
                    brush.set(sx * (half - 1), y, sz * (half - 1), y == ceiling - 2 ? brush.palette.accent() : brush.palette.wall());
                }
            }
        }
    }

    private boolean hasDoor(int doors, int side) {
        // A entrada das dungeons sem escada abre para fora, a oeste.
        return (doors & side) != 0 || part == Part.ENTRANCE && side == DungeonStructure.WEST && theme.layout != Layout.BURIED;
    }

    private void doorways(DungeonBrush brush, int half, int doors) {
        for (int along = -2; along <= 2; along++) {
            for (int y = 0; y <= 4; y++) {
                boolean frame = Math.abs(along) == 2 || y == 4;
                if (hasDoor(doors, DungeonStructure.NORTH)) {
                    brush.door(along, y, -half, frame);
                }
                if (hasDoor(doors, DungeonStructure.SOUTH)) {
                    brush.door(along, y, half, frame);
                }
                if (hasDoor(doors, DungeonStructure.WEST)) {
                    brush.door(-half, y, along, frame);
                }
                if (hasDoor(doors, DungeonStructure.EAST)) {
                    brush.door(half, y, along, frame);
                }
            }
        }
        if (part == Part.ENTRANCE && theme.layout == Layout.HALLS) {
            // Um patamar do lado de fora, para dar para chegar à porta.
            for (int x = half + 1; x <= half + 4; x++) {
                for (int z = -3; z <= 3; z++) {
                    brush.wall(-x, -1, z);
                    brush.foundation(-x, -2, z, 30);
                    for (int y = 0; y <= 4; y++) {
                        brush.air(-x, y, z);
                    }
                }
            }
            brush.set(-half - 2, 0, -3, brush.palette.light());
            brush.set(-half - 2, 0, 3, brush.palette.light());
        }
    }

    /** Plataforma flutuante de borda irregular, que afina para baixo. */
    private void island(DungeonBrush brush, double radius, int depth) {
        int reach = Mth.ceil(radius) + 1;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                double distance = Math.sqrt(x * x + z * z) + brush.noise(x, 0, z) * 1.2;
                if (distance > radius) {
                    continue;
                }
                brush.floor(x, -1, z);
                int thick = (int) (1 + depth * (1 - distance / radius) + brush.noise(x, 1, z) * 2);
                for (int y = 0; y < thick; y++) {
                    brush.wall(x, -2 - y, z);
                }
                for (int y = 0; y < 8; y++) {
                    brush.air(x, y, z);
                }
            }
        }
    }

    private void bridges(DungeonBrush brush) {
        for (int along = 3; along <= WALL; along++) {
            for (int side = -1; side <= 1; side++) {
                int[][] ends = {{side, -along, DungeonStructure.NORTH}, {along, side, DungeonStructure.EAST},
                        {side, along, DungeonStructure.SOUTH}, {-along, side, DungeonStructure.WEST}};
                for (int[] end : ends) {
                    if ((doors & end[2]) != 0) {
                        brush.set(end[0], -1, end[1], side == 0 ? brush.palette.floorAlt() : brush.palette.wall());
                    }
                }
            }
        }
    }

    /** Quatro luzes no teto. */
    private void lights(DungeonBrush brush) {
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                // Lanternas pendem do teto; os outros blocos de luz ficam embutidos nele.
                boolean lantern = brush.hangs(brush.palette.light());
                brush.set(sx * 4, CEILING, sz * 4, lantern ? brush.palette.accent() : brush.palette.light());
                if (lantern) {
                    brush.lantern(sx * 4, CEILING - 1, sz * 4);
                }
            }
        }
    }

    private void furnish(DungeonBrush brush, RandomSource random, boolean open) {
        if (!open) {
            lights(brush);
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                if (open) {
                    int tall = 2 + random.nextInt(4);
                    for (int y = 0; y < tall; y++) {
                        brush.set(sx * 3, y, sz * 3, brush.palette.accent());
                    }
                    brush.set(sx * 3, tall, sz * 3, brush.palette.light());
                }
            }
        }
        if (part == Part.ENTRANCE) {
            return;
        }
        if (extra == PASSAGE) {
            // Sem luta não há prêmio, menos em uma a cada quatro.
            brush.hasChests = random.nextInt(4) == 0;
        } else {
            brush.seal(open ? RoomShape.ISLAND : RoomShape.ROOM, part == Part.TREASURE);
        }
        if (part == Part.TREASURE) {
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    boolean top = Math.abs(x) <= 1 && Math.abs(z) <= 1;
                    brush.set(x, 0, z, top ? brush.palette.wall() : brush.palette.slab());
                }
            }
            brush.chest(0, 1, 0, random, true);
            brush.set(-1, 1, -1, brush.palette.accent());
            brush.set(1, 1, 1, brush.palette.accent());
            if (theme.isQuest()) {
                QuestDecor.trim(brush, theme);
            }
            return;
        }
        if (open) {
            islandRoom(brush, random);
            return;
        }
        if (theme.isQuest()) {
            // Metade das salas é montada só para aquela dungeon.
            QuestDecor.trim(brush, theme);
            if (random.nextBoolean()) {
                QuestDecor.room(brush, theme, random);
                return;
            }
        }
        switch (random.nextInt(6)) {
            case 0 -> pillars(brush, random);
            case 1 -> pit(brush, random);
            case 2 -> tombs(brush, random);
            case 3 -> gallery(brush, random);
            case 4 -> maze(brush, random);
            default -> shrine(brush, random);
        }
    }

    private void islandRoom(DungeonBrush brush, RandomSource random) {
        switch (random.nextInt(3)) {
            case 0 -> brush.chest(3, 0, -1, random, false);
            case 1 -> {
                for (int i = 0; i < 5; i++) {
                    int x = random.nextInt(5) - 2;
                    int z = random.nextInt(5) - 2;
                    int tall = 1 + random.nextInt(3);
                    for (int y = 0; y < tall; y++) {
                        brush.set(x, y, z, brush.palette.prop());
                    }
                }
            }
            default -> {
                for (int x = -1; x <= 1; x++) {
                    brush.set(x, 0, 0, brush.palette.accent());
                }
                brush.set(0, 1, 0, brush.palette.light());
                brush.chest(0, 0, 2, random, false);
            }
        }
    }

    private void pillars(DungeonBrush brush, RandomSource random) {
        for (int x : new int[] {-3, 3}) {
            for (int z : new int[] {-3, 3}) {
                int tall = random.nextInt(4) == 0 ? 2 + random.nextInt(3) : CEILING;
                for (int y = 0; y < tall; y++) {
                    brush.set(x, y, z, y == 0 || y == CEILING - 1 ? brush.palette.accent() : brush.palette.wall());
                }
            }
        }
        brush.rubble(random, 6);
    }

    /** Fosso com uma ponte em cruz; o baú fica na borda. */
    private void pit(DungeonBrush brush, RandomSource random) {
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                if (Math.abs(x) <= 1 || Math.abs(z) <= 1) {
                    continue;
                }
                brush.air(x, -1, z);
                if (brush.palette.fluid() != null) {
                    brush.set(x, -2, z, brush.palette.fluid());
                }
            }
        }
        brush.chest(-5, 0, 5, random, false);
    }

    /** Fileiras de túmulos, bigornas ou altares, conforme o tema. */
    private void tombs(DungeonBrush brush, RandomSource random) {
        for (int z = -4; z <= 4; z += 4) {
            for (int side = -1; side <= 1; side += 2) {
                for (int x = 3; x <= 5; x++) {
                    brush.set(side * x, 0, z, x == 5 ? brush.palette.accent() : brush.palette.wall());
                    if (x < 5) {
                        brush.set(side * x, 1, z, brush.palette.slab());
                    }
                }
                brush.set(side * 5, 1, z, brush.palette.accent());
            }
        }
        brush.chest(random.nextBoolean() ? 5 : -5, 0, 2, random, false);
    }

    /** Estantes ou outros enfeites do tema encostados nas paredes. */
    private void gallery(DungeonBrush brush, RandomSource random) {
        for (int along = -5; along <= 5; along++) {
            if (Math.abs(along) <= 2) {
                continue;
            }
            int tall = 1 + random.nextInt(4);
            for (int y = 0; y < tall; y++) {
                brush.prop(along, y, -6, random);
                brush.prop(along, y, 6, random);
            }
        }
        for (int y = 0; y < 3; y++) {
            brush.set(0, y, 0, brush.palette.accent());
        }
        brush.chest(-3, 0, 0, random, false);
    }

    private void maze(DungeonBrush brush, RandomSource random) {
        for (int x = -4; x <= 4; x += 4) {
            for (int z = -5; z <= 5; z++) {
                if (Math.abs(z) > 1 && random.nextInt(4) != 0) {
                    int tall = 2 + random.nextInt(2);
                    for (int y = 0; y < tall; y++) {
                        brush.wall(x, y, z);
                    }
                }
            }
        }
        brush.chest(2, 0, -4, random, false);
    }

    private void shrine(DungeonBrush brush, RandomSource random) {
        for (int i = 0; i < 8; i++) {
            int x = Mth.floor(Math.cos(i * Math.PI / 4) * 3.5 + 0.5);
            int z = Mth.floor(Math.sin(i * Math.PI / 4) * 3.5 + 0.5);
            brush.set(x, 0, z, brush.palette.accent());
            if (i % 2 == 0) {
                brush.set(x, 1, z, brush.palette.slab());
            }
        }
        brush.set(0, 0, 0, brush.palette.accent());
        brush.chest(0, 1, 0, random, false);
        brush.rubble(random, 8);
    }

    // Sala do boss

    private void arena(DungeonBrush brush, RandomSource random, boolean open) {
        int half = ARENA_RADIUS + 1;
        if (open) {
            island(brush, 18, 5);
            for (int x = -half; x <= -11; x++) {
                for (int z = -1; z <= 1; z++) {
                    brush.set(x, -1, z, brush.palette.wall());
                }
            }
            for (int x = -ARENA_RADIUS; x <= ARENA_RADIUS; x++) {
                for (int z = -ARENA_RADIUS; z <= ARENA_RADIUS; z++) {
                    for (int y = 8; y <= ARENA_HEIGHT; y++) {
                        brush.air(x, y, z);
                    }
                }
            }
        } else {
            shell(brush, half, ARENA_HEIGHT);
            doorways(brush, half, doors);
        }
        rings(brush);
        for (int i = 0; i < 8; i++) {
            double angle = (i + 0.5) * Math.PI / 4;
            int x = Mth.floor(Math.cos(angle) * 12.5 + 0.5);
            int z = Mth.floor(Math.sin(angle) * 12.5 + 0.5);
            int tall = open ? 5 + random.nextInt(7) : ARENA_HEIGHT;
            for (int dx = 0; dx <= 1; dx++) {
                for (int dz = 0; dz <= 1; dz++) {
                    for (int y = 0; y < tall; y++) {
                        brush.set(x + dx, y, z + dz, y % 5 == 0 ? brush.palette.accent() : brush.palette.wall());
                    }
                }
            }
            int toward = x > 0 ? -1 : 2;
            brush.set(x + toward, 4, z, brush.palette.accent());
            if (brush.hangs(brush.palette.light())) {
                brush.lantern(x + toward, 3, z);
            } else {
                brush.set(x + toward, 5, z, brush.palette.light());
            }
        }
        if (!open) {
            for (int x = -9; x <= 9; x += 6) {
                for (int z = -9; z <= 9; z += 6) {
                    brush.set(x, ARENA_HEIGHT, z, brush.hangs(brush.palette.light()) ? brush.palette.accent() : brush.palette.light());
                    if (brush.hangs(brush.palette.light())) {
                        brush.lantern(x, ARENA_HEIGHT - 1, z);
                    }
                }
            }
        }
        // Trono contra a parede do fundo.
        for (int z = -2; z <= 2; z++) {
            for (int y = 0; y < 7 - Math.abs(z); y++) {
                brush.set(ARENA_RADIUS, y, z, Math.abs(z) == 2 ? brush.palette.accent() : brush.palette.wallAlt());
            }
            brush.set(ARENA_RADIUS - 1, 0, z, brush.palette.wall());
        }
        brush.altar(theme.boss, ARENA_RADIUS, ARENA_HEIGHT);
    }

    /** Desenho no chão em volta do altar. */
    private static void rings(DungeonBrush brush) {
        for (int x = -11; x <= 11; x++) {
            for (int z = -11; z <= 11; z++) {
                double distance = Math.sqrt(x * x + z * z);
                if (Math.abs(distance - 4) < 0.55 || Math.abs(distance - 10) < 0.55 || distance < 10 && distance > 4 && (x == 0 || z == 0)) {
                    brush.set(x, -1, z, brush.palette.accent());
                } else if (distance < 4) {
                    brush.set(x, -1, z, brush.palette.wall());
                }
            }
        }
    }

    // Escada entre os andares

    /** Caracol em volta de uma coluna, da sala de baixo ao vão no piso da de cima. */
    private void stairs(DungeonBrush brush, DungeonBrush above) {
        for (DungeonBrush each : new DungeonBrush[] {brush, above}) {
            shell(each, WALL, CEILING);
            doorways(each, WALL, each == brush ? doors & 15 : doors >> 4);
            lights(each);
            if (theme.isQuest()) {
                QuestDecor.trim(each, theme);
            }
        }
        for (int y = 0; y < STOREY + CEILING - 1; y++) {
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) {
                    int ring = Math.max(Math.abs(x), Math.abs(z));
                    if (ring < 2 && y < STOREY) {
                        brush.set(x, y, z, y % 5 == 4 ? brush.palette.accent() : brush.palette.wall());
                    } else if (ring < 3) {
                        brush.air(x, y, z);
                    } else if (y >= CEILING && y < STOREY - 1) {
                        brush.wall(x, y, z);
                    }
                }
            }
        }
        for (int step = 1; step <= STOREY * 2; step++) {
            int[] cell = ringCell((step - 1) % 16);
            brush.halfStep(cell[0], cell[1], step);
        }
        for (int y = 2; y < STOREY; y += 5) {
            brush.set(1, y, 0, brush.solidLight());
            brush.set(-1, y, 0, brush.solidLight());
        }
        // Em cima, a coluna termina em um marco com luz e quatro postes avisam do vão.
        above.set(0, 0, 0, above.palette.accent());
        above.lamp(0, 1, 0);
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                above.set(sx * 3, 0, sz * 3, above.palette.accent());
                above.set(sx * 3, 1, sz * 3, above.palette.slab());
            }
        }
    }

    // Escada da cripta

    private void shaft(DungeonBrush brush) {
        int top = extra;
        for (int y = 0; y < top; y++) {
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) {
                    int ring = Math.max(Math.abs(x), Math.abs(z));
                    if (ring == 2) {
                        brush.air(x, y, z);
                    } else if (ring < 2 || y >= CEILING) {
                        brush.wall(x, y, z);
                    }
                }
            }
        }
        mausoleum(brush, top);
        for (int step = 1; step <= top * 2; step++) {
            int[] cell = ringCell((step - 1) % 16);
            brush.halfStep(cell[0], cell[1], step);
        }
        for (int y = 5; y < top; y += 6) {
            brush.set(1, y, 0, brush.palette.accent());
            brush.set(3, y, 0, Blocks.SEA_LANTERN);
        }
    }

    private static int[] ringCell(int index) {
        int side = index / 4;
        int along = index % 4 - 2;
        return switch (side) {
            case 0 -> new int[] {along, -2};
            case 1 -> new int[] {2, along};
            case 2 -> new int[] {-along, 2};
            default -> new int[] {-2, -along};
        };
    }

    private void mausoleum(DungeonBrush brush, int top) {
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                int ring = Math.max(Math.abs(x), Math.abs(z));
                if (ring > 2) {
                    brush.wall(x, top - 1, z);
                    brush.foundation(x, top - 2, z, 12);
                }
                boolean door = x == -6 && Math.abs(z) <= 1;
                for (int y = 0; y < 9; y++) {
                    if (ring == 6 && y < 5 && !(door && y < 3)) {
                        // As paredes caíram em alguns pontos.
                        if (y < 2 || brush.noise(x, top + y, z) > 0.16) {
                            brush.wall(x, top + y, z);
                        } else {
                            brush.air(x, top + y, z);
                        }
                    } else if (y >= 5 && ring == 6 - (y - 5) && (ring > 2 || brush.noise(x, y, z) > 0.4)) {
                        brush.wall(x, top + y, z);
                    } else if (y < 5 || ring < 6 - (y - 5)) {
                        brush.air(x, top + y, z);
                    }
                }
            }
        }
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                brush.set(x, top, z, x == 0 && z == 0 ? brush.palette.accent() : brush.palette.slab());
            }
        }
        brush.lamp(0, top + 1, 0);
        for (int side = -1; side <= 1; side += 2) {
            for (int y = 0; y < 4; y++) {
                brush.set(-7, top + y, side * 2, brush.palette.accent());
            }
            brush.foundation(-7, top - 1, side * 2, 8);
        }
    }

    // Torre

    private static double stairProgress(int floor, int x, int z) {
        double turn = (Math.atan2(z, x) - floor * 2.4) % (Math.PI * 2);
        return (turn < 0 ? turn + Math.PI * 2 : turn) / STAIR_SPAN;
    }

    private static boolean onStairPath(double distance) {
        return distance >= STAIR_INNER && distance < STAIR_OUTER;
    }

    /** O vão por onde chega a escada do andar de baixo. */
    private void stairwell(DungeonBrush brush) {
        for (int x = -10; x <= 10; x++) {
            for (int z = -10; z <= 10; z++) {
                double progress = stairProgress(extra - 1, x, z);
                if (onStairPath(Math.sqrt(x * x + z * z)) && progress > 0.45 && progress < 1) {
                    int step = (int) (progress * FLOOR * 2) + 1;
                    for (int y = -4; y < 0; y++) {
                        if (y * 2 + FLOOR * 2 >= step) {
                            brush.air(x, y, z);
                        }
                    }
                    brush.halfStep(x, z, step - FLOOR * 2);
                }
            }
        }
    }

    private void towerFloor(DungeonBrush brush, RandomSource random) {
        for (int x = -11; x <= 11; x++) {
            for (int z = -11; z <= 11; z++) {
                double distance = Math.sqrt(x * x + z * z);
                if (distance > TOWER_RADIUS) {
                    continue;
                }
                boolean ring = distance > TOWER_RADIUS - 1.2;
                if (ring) {
                    brush.wall(x, -1, z);
                } else {
                    brush.floor(x, -1, z);
                }
                if (extra == 0) {
                    brush.foundation(x, -2, z, 24);
                }
                double angle = Math.atan2(z, x);
                boolean window = Math.abs(Math.sin(angle * 4 + extra)) < 0.22;
                for (int y = 0; y < FLOOR - 1; y++) {
                    if (ring && window && y >= 2 && y <= 4) {
                        brush.set(x, y, z, theme.boss.color() == 0xA070FF ? Blocks.PURPLE_STAINED_GLASS : Blocks.AIR);
                    } else if (ring) {
                        brush.wall(x, y, z);
                    } else {
                        brush.air(x, y, z);
                    }
                }
            }
        }
        if (extra > 0) {
            stairwell(brush);
        } else {
            for (int x = -11; x <= -8; x++) {
                for (int z = -2; z <= 2; z++) {
                    if (x == -11) {
                        brush.wall(x, -1, z);
                        brush.foundation(x, -2, z, 24);
                    }
                    for (int y = 0; y <= 4; y++) {
                        if (Math.abs(z) < 2 && y < 4) {
                            brush.air(x, y, z);
                        } else if (x == -11) {
                            brush.set(x, y, z, brush.palette.accent());
                        }
                    }
                }
            }
        }
        for (int x = -10; x <= 10; x++) {
            for (int z = -10; z <= 10; z++) {
                double progress = stairProgress(extra, x, z);
                if (onStairPath(Math.sqrt(x * x + z * z)) && progress < 1) {
                    brush.halfStep(x, z, (int) (progress * FLOOR * 2) + 1);
                }
            }
        }
        // Coluna central com luz, e o conteúdo do andar em volta dela, longe da escada.
        for (int y = 0; y < FLOOR - 1; y++) {
            brush.set(0, y, 0, y == 3 ? brush.solidLight() : brush.palette.accent());
        }
        for (int i = 0; i < 3; i++) {
            double angle = extra * 2.4 + 3.4 + i * 0.55;
            int x = Mth.floor(Math.cos(angle) * 8 + 0.5);
            int z = Mth.floor(Math.sin(angle) * 8 + 0.5);
            // O primeiro andar tem a porta deste lado.
            if (extra > 0 || Math.abs(z) > 3) {
                for (int y = 0; y < 3; y++) {
                    brush.prop(x, y, z, random);
                }
            }
        }
        brush.seal(RoomShape.TOWER, false);
        switch (random.nextInt(3)) {
            case 0 -> {
                brush.chest(-3, 0, -3, random, false);
            }
            case 1 -> {
                brush.chest(2, 0, 4, random, extra >= 2);
            }
            default -> {
                for (int side = -1; side <= 1; side += 2) {
                    for (int y = 0; y < 3; y++) {
                        brush.prop(side * 3, y, 2, random);
                        brush.prop(side * 3, y, 3, random);
                    }
                }
                brush.chest(0, 0, 4, random, extra >= 2);
            }
        }
    }

    private void towerTop(DungeonBrush brush, RandomSource random) {
        boolean dome = theme == DungeonTheme.BROKEN_OBSERVATORY;
        for (int x = -18; x <= 18; x++) {
            for (int z = -18; z <= 18; z++) {
                double distance = Math.sqrt(x * x + z * z);
                if (distance > 17.4) {
                    continue;
                }
                brush.floor(x, -1, z);
                // Mísulas: o topo alarga aos poucos a partir da torre.
                for (int y = 0; y < 6; y++) {
                    if (distance > TOWER_RADIUS - 1.2 && distance < TOWER_RADIUS + 6.6 - y * 1.3) {
                        brush.wall(x, -2 - y, z);
                    }
                }
                for (int y = 0; y < 17; y++) {
                    brush.air(x, y, z);
                }
                if (distance > 16.2) {
                    boolean merlon = Math.sin(Math.atan2(z, x) * 14) > 0;
                    int tall = merlon ? 3 : 1;
                    for (int y = 0; y < tall; y++) {
                        brush.wall(x, y, z);
                    }
                }
            }
        }
        rings(brush);
        if (dome) {
            // Só metade da cúpula ainda está de pé.
            for (int x = -17; x <= 17; x++) {
                for (int z = -17; z <= 17; z++) {
                    for (int y = 1; y <= 17; y++) {
                        double distance = Math.sqrt(x * x + y * y + z * z);
                        if (distance > 16.3 && distance < 17.4 && x + z * 0.4 + brush.noise(x, y, z) * 8 > 7) {
                            brush.set(x, y, z, brush.noise(z, y, x) > 0.8 ? Blocks.BLUE_STAINED_GLASS : brush.palette.wall());
                        }
                    }
                }
            }
        }
        for (int i = 0; i < 6; i++) {
            double angle = i * Math.PI / 3 + 0.3;
            int x = Mth.floor(Math.cos(angle) * 14.6 + 0.5);
            int z = Mth.floor(Math.sin(angle) * 14.6 + 0.5);
            int tall = 3 + random.nextInt(5);
            for (int y = 0; y < tall; y++) {
                brush.set(x, y, z, brush.palette.accent());
            }
            brush.lamp(x, tall, z);
        }
        stairwell(brush);
        brush.altar(theme.boss, TOP_RADIUS, ARENA_HEIGHT);
    }
}
