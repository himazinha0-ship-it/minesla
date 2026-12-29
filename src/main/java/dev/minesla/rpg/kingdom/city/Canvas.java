package dev.minesla.rpg.kingdom.city;

import dev.minesla.rpg.decor.DecorBlock;
import dev.minesla.rpg.decor.DecorBlocks;
import dev.minesla.rpg.kingdom.world.Brush;
import dev.minesla.rpg.kingdom.world.Site;
import java.util.Collection;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * Desenha um prédio em coordenadas próprias: {@code a} da esquerda para a direita e {@code b} da frente para o fundo, com a frente
 * virada para o norte. O terreno gira tudo para a rua certa, e só o que cai no chunk que está sendo gerado vira bloco.
 */
final class Canvas {
    /** Onde os blocos vão parar: um chunk que está nascendo ou o mundo já pronto. */
    private interface Sink {
        void put(BlockPos pos, BlockState state);
    }

    private final ChunkPos chunk;
    private final Sink sink;
    /** Põe um bloco sem a entidade dele. */
    private final Sink hearthFire;
    private final CityPlan plan;
    private final Lot lot;
    private final Rotation rotation;
    final Palette palette;
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
    final int w;
    final int d;

    Canvas(ChunkAccess chunk, CityPlan plan, Lot lot) {
        this(chunk.getPos(), (pos, state) -> put(chunk, pos, state), (pos, state) -> chunk.setBlockState(pos, state, false), plan, lot);
    }

    /**
     * Constrói em um mundo já pronto, um chunk por vez. Quem depende dos vizinhos, como cercas e vidros, entra em {@code joins}, para ser
     * acertado quando tudo estiver no lugar.
     */
    Canvas(ServerLevel level, ChunkPos chunk, CityPlan plan, Lot lot, Collection<BlockPos> joins) {
        this(chunk, (pos, state) -> {
            level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            if (Brush.isJoined(state)) {
                joins.add(pos.immutable());
            }
        }, (pos, state) -> level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE), plan, lot);
    }

    private Canvas(ChunkPos chunk, Sink sink, Sink hearthFire, CityPlan plan, Lot lot) {
        this.chunk = chunk;
        this.sink = sink;
        this.hearthFire = hearthFire;
        this.plan = plan;
        this.lot = lot;
        palette = Palette.of(plan.site().country());
        w = lot.width();
        d = lot.depth();
        rotation = lot.turn();
    }

    /** O sorteio recomeça igual em cada chunk que o prédio ocupa. */
    RandomSource random() {
        return RandomSource.create(lot.seed());
    }

    /** Um sorteio à parte para os enfeites, para mudá-los sem mudar as casas que já existem. */
    RandomSource taste() {
        return RandomSource.create(lot.seed() + 99);
    }

    /** O bloco de uma peça: a versão do país, a comum ou, com {@code minecraft:} na frente, um bloco do próprio jogo. */
    Block piece(String piece) {
        if (piece.indexOf(':') >= 0) {
            return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(piece));
        }
        String own = palette.country.id() + "_" + piece;
        return DecorBlocks.get(DecorBlocks.has(own) ? own : piece);
    }

    /** As células que a peça ocupa, contadas a partir da primeira. */
    static List<BlockPos> cells(Block piece, Direction facing) {
        return piece instanceof DecorBlock block
                ? IntStream.range(0, block.spec().cells()).mapToObj(cell -> block.spec().offset(cell, facing)).toList() : List.of(BlockPos.ZERO);
    }

    /** Uma peça de decoração, com a célula 0 em (a, y, b), virada para {@code facing}. */
    void decor(String piece, int a, int y, int b, Direction facing) {
        Block chosen = piece(piece);
        if (chosen instanceof DecorBlock block) {
            BlockPos main = new BlockPos(a, y, b);
            block.build(main, block.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing), (pos, state) -> raw(pos.getX(), pos.getY(), pos.getZ(), state));
        } else if (piece.indexOf(':') >= 0) {
            facing(a, y, b, chosen, facing);
        } else {
            raw(a, y, b, chosen.defaultBlockState());
        }
    }

    void set(int a, int y, int b, BlockState state) {
        raw(a, y, b, palette.apply(state));
    }

    /** Põe o bloco como ele é, sem trocar pelo do país. */
    void raw(int a, int y, int b, BlockState state) {
        int x = plan.site().minX() + lot.toU(a, b);
        int z = plan.site().minZ() + lot.toV(a, b);
        if (x >> 4 == chunk.x && z >> 4 == chunk.z) {
            sink.put(cursor.set(x, plan.site().y() + lot.level() + y, z), rotation == Rotation.NONE ? state : state.rotate(rotation));
        }
    }

    /** Se a cidade segue a planta atual, e não a de antes da versão 0.16. */
    boolean isCurrent() {
        return plan.site().layout() > Site.FIRST_LAYOUT;
    }

    /** O caminho da rua até a porta, por cima da terra da frente, com meio degrau onde a rua é mais baixa. */
    void path(int door) {
        if (!isCurrent()) {
            return;
        }
        for (int a = door - 1; a <= door + 1; a++) {
            for (int b = -2; b < 0; b++) {
                if (plan.ground(lot.toU(a, b), lot.toV(a, b)) != CityPlan.Ground.YARD) {
                    continue;
                }
                int drop = lot.level() - plan.streetY(lot.toU(a, b), lot.toV(a, b));
                if (drop <= 0) {
                    set(a, -drop, b, Blocks.STONE_BRICKS);
                } else {
                    if (drop > 1) {
                        box(a, 1 - drop, b, a, -1, b, Blocks.STONE_BRICKS);
                    }
                    slab(a, 0, b, Blocks.STONE_BRICK_SLAB, false);
                }
            }
        }
    }

    /** O fogo de dentro de uma casa. Sem a entidade da fogueira ele não solta fumaça, que somava milhares de partículas na capital. */
    void hearth(int a, int y, int b) {
        BlockPos pos = new BlockPos(plan.site().minX() + lot.toU(a, b), plan.site().y() + lot.level() + y, plan.site().minZ() + lot.toV(a, b));
        if (pos.getX() >> 4 == chunk.x && pos.getZ() >> 4 == chunk.z) {
            hearthFire.put(pos, palette.apply(Blocks.CAMPFIRE.defaultBlockState()));
        }
    }

    static void put(ChunkAccess chunk, BlockPos pos, BlockState state) {
        Brush.put(chunk, pos, state);
    }

    void set(int a, int y, int b, Block block) {
        set(a, y, b, block.defaultBlockState());
    }

    void box(int a0, int y0, int b0, int a1, int y1, int b1, Block block) {
        BlockState state = block.defaultBlockState();
        for (int a = a0; a <= a1; a++) {
            for (int b = b0; b <= b1; b++) {
                for (int y = y0; y <= y1; y++) {
                    set(a, y, b, state);
                }
            }
        }
    }

    /** Só as quatro paredes. */
    void walls(int a0, int y0, int b0, int a1, int y1, int b1, Block block) {
        box(a0, y0, b0, a1, y1, b0, block);
        box(a0, y0, b1, a1, y1, b1, block);
        box(a0, y0, b0, a0, y1, b1, block);
        box(a1, y0, b0, a1, y1, b1, block);
    }

    void stair(int a, int y, int b, Block block, Direction facing, boolean upside) {
        set(a, y, b, block.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, upside ? Half.TOP : Half.BOTTOM));
    }

    void slab(int a, int y, int b, Block block, boolean top) {
        set(a, y, b, block.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM));
    }

    void log(int a, int y, int b, Block block, Direction.Axis axis) {
        set(a, y, b, block.defaultBlockState().hasProperty(RotatedPillarBlock.AXIS)
                ? block.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis) : block.defaultBlockState());
    }

    /** Porta que abre para dentro; {@code facing} é para onde olha quem entra. */
    void door(int a, int y, int b, Block block, Direction facing) {
        BlockState state = block.defaultBlockState().setValue(DoorBlock.FACING, facing);
        set(a, y, b, state);
        set(a, y + 1, b, state.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    void lantern(int a, int y, int b, boolean hanging) {
        set(a, y, b, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, hanging));
    }

    void facing(int a, int y, int b, Block block, Direction facing) {
        BlockState state = block.defaultBlockState();
        if (state.hasProperty(HorizontalDirectionalBlock.FACING)) {
            state = state.setValue(HorizontalDirectionalBlock.FACING, facing);
        } else if (state.hasProperty(BlockStateProperties.FACING)) {
            state = state.setValue(BlockStateProperties.FACING, facing);
        }
        set(a, y, b, state);
    }

    void shutter(int a, int y, int b, Block block, Direction facing) {
        set(a, y, b, block.defaultBlockState().setValue(TrapDoorBlock.FACING, facing).setValue(TrapDoorBlock.OPEN, true));
    }

    /** Cama com a cabeceira em direção a {@code facing}. */
    void bed(int a, int y, int b, Block block, Direction facing) {
        if (!palette.country.isLand()) {
            // No Nether e no End as camas do jogo explodem, então aqui são estrados baixos com um travesseiro.
            slab(a, y, b, Blocks.SPRUCE_SLAB, false);
            slab(a + facing.getStepX(), y, b + facing.getStepZ(), Blocks.QUARTZ_SLAB, false);
            return;
        }
        BlockState state = block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        set(a, y, b, state.setValue(BlockStateProperties.BED_PART, BedPart.FOOT));
        set(a + facing.getStepX(), y, b + facing.getStepZ(),
                state.setValue(BlockStateProperties.BED_PART, BedPart.HEAD));
    }

    /** Fundação: preenche de {@code y0} até o chão de verdade. */
    void foundation(int a0, int b0, int a1, int b1, Block block) {
        box(a0, -4, b0, a1, -1, b1, block);
    }

    /**
     * Telhado de duas águas. {@code along} põe a cumeeira na largura; {@code steep} dobra a subida, como nos telhados altos de Nevária.
     * As empenas são fechadas com {@code gable}. Devolve a altura da cumeeira.
     */
    int gable(int a0, int b0, int a1, int b1, int y, boolean along, boolean steep, Block stairs, Block full, Block gable, int eaves) {
        if (palette.roof == Palette.Roof.FLAT) {
            return terrace(a0, b0, a1, b1, y, full, gable);
        }
        steep |= palette.roof == Palette.Roof.TALL && (along ? b1 - b0 : a1 - a0) <= 13;
        int near = (along ? b0 : a0) - eaves;
        int far = (along ? b1 : a1) + eaves;
        int start = (along ? a0 : b0) - eaves;
        int end = (along ? a1 : b1) + eaves;
        int rise = steep ? 2 : 1;
        int top = y;
        Direction up = along ? Direction.SOUTH : Direction.EAST;
        for (int i = 0; near + i <= far - i; i++) {
            int low = y - eaves * rise + i * rise;
            boolean ridge = near + i == far - i;
            top = low + rise - 1;
            for (int s = start; s <= end; s++) {
                boolean inside = s >= start + eaves && s <= end - eaves;
                boolean face = inside && (s == start + eaves || s == end - eaves);
                for (int side = 0; side < (ridge ? 1 : 2); side++) {
                    int p = side == 0 ? near + i : far - i;
                    Direction slope = side == 0 ? up : up.getOpposite();
                    for (int step = 0; step < rise; step++) {
                        boolean last = step == rise - 1;
                        if (ridge && last) {
                            put(along, p, low + step, s, full.defaultBlockState());
                        } else if (last) {
                            put(along, p, low + step, s, stairs.defaultBlockState().setValue(StairBlock.FACING, slope));
                        } else {
                            put(along, p, low + step, s, full.defaultBlockState());
                        }
                    }
                    if (face && p >= near + eaves && p <= far - eaves) {
                        for (int fill = y; fill < low; fill++) {
                            put(along, p, fill, s, gable.defaultBlockState());
                        }
                    }
                }
            }
        }
        if (palette.roof == Palette.Roof.RODS) {
            for (int s : new int[] {start + eaves, end - eaves}) {
                put(along, (near + far) / 2, top + 1, s, Blocks.LIGHTNING_ROD.defaultBlockState());
            }
        }
        return top;
    }

    /** Cobertura plana com mureta. Os salões grandes ganham uma cúpula no meio. */
    private int terrace(int a0, int b0, int a1, int b1, int y, Block full, Block gable) {
        box(a0, y, b0, a1, y, b1, gable);
        for (int a = a0; a <= a1; a++) {
            for (int b : new int[] {b0, b1}) {
                set(a, y + 1, b, (a - a0) % 4 == 0 ? full : gable);
            }
        }
        for (int b = b0; b <= b1; b++) {
            for (int a : new int[] {a0, a1}) {
                set(a, y + 1, b, (b - b0) % 4 == 0 ? full : gable);
            }
        }
        for (int[] corner : new int[][] {{a0, b0}, {a0, b1}, {a1, b0}, {a1, b1}}) {
            set(corner[0], y + 2, corner[1], full);
        }
        int span = Math.min(a1 - a0, b1 - b0);
        if (span < 18) {
            return y + 1;
        }
        int radius = Math.min(span / 2 - 3, 10);
        int middleA = (a0 + a1) / 2;
        int middleB = (b0 + b1) / 2;
        cylinder(middleA, middleB, radius + 1, y + 1, y + 2, gable, true);
        return dome(middleA, middleB, radius, y + 3, Blocks.DARK_PRISMARINE);
    }

    /** Meia esfera com uma ponta dourada. Devolve a altura da ponta. */
    int dome(int ca, int cb, double radius, int y, Block block) {
        int high = (int) Math.floor(radius);
        for (int i = 0; i <= high; i++) {
            cylinder(ca, cb, Math.max(0.5, Math.sqrt(radius * radius - i * i)), y + i, y + i, block, true);
        }
        box(ca, y + high + 1, cb, ca, y + high + 2, cb, Blocks.GOLD_BLOCK);
        return y + high + 3;
    }

    private void put(boolean along, int p, int y, int s, BlockState state) {
        if (along) {
            set(s, y, p, state);
        } else {
            set(p, y, s, state);
        }
    }

    /** Telhado de quatro águas ou pináculo, conforme {@code rise}. */
    int hip(int a0, int b0, int a1, int b1, int y, int rise, Block stairs, Block full) {
        if (palette.roof == Palette.Roof.FLAT && a1 - a0 < 12) {
            return dome((a0 + a1) / 2, (b0 + b1) / 2, Math.min(a1 - a0, b1 - b0) / 2.0, y, Blocks.DARK_PRISMARINE);
        }
        int i = 0;
        while (a0 + i <= a1 - i && b0 + i <= b1 - i) {
            for (int step = 0; step < rise; step++) {
                boolean last = step == rise - 1;
                for (int a = a0 + i; a <= a1 - i; a++) {
                    for (int b = b0 + i; b <= b1 - i; b++) {
                        boolean west = a == a0 + i;
                        boolean east = a == a1 - i;
                        boolean north = b == b0 + i;
                        boolean south = b == b1 - i;
                        if (!(west || east || north || south)) {
                            continue;
                        }
                        boolean tip = a0 + i == a1 - i || b0 + i == b1 - i;
                        if (!last || tip) {
                            set(a, y + i * rise + step, b, full);
                        } else {
                            stair(a, y + i * rise + step, b, stairs,
                                    north ? Direction.SOUTH : south ? Direction.NORTH : west ? Direction.EAST : Direction.WEST, false);
                        }
                    }
                }
            }
            i++;
        }
        return y + i * rise;
    }

    /** Torre redonda, com paredes de um bloco. */
    void cylinder(int ca, int cb, double radius, int y0, int y1, Block block, boolean solid) {
        int reach = (int) Math.ceil(radius);
        for (int a = -reach; a <= reach; a++) {
            for (int b = -reach; b <= reach; b++) {
                double distance = Math.sqrt(a * a + b * b);
                if (distance <= radius && (solid || distance > radius - 1.15)) {
                    box(ca + a, y0, cb + b, ca + a, y1, cb + b, block);
                }
            }
        }
    }

    /** Telhado de torre, na forma do país. Devolve a altura logo acima da ponta. */
    int cone(int ca, int cb, double radius, int y, double steepness, Block block) {
        if (palette.roof == Palette.Roof.FLAT && steepness >= 1) {
            return dome(ca, cb, radius, y, block);
        }
        double rise = palette.roof == Palette.Roof.TALL && steepness >= 1 ? steepness * 1.4 : steepness;
        int i = 0;
        for (; radius - i / rise > 0; i++) {
            cylinder(ca, cb, radius - i / rise, y + i, y + i, block, i == 0);
        }
        return y + i;
    }
}
