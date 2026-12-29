package dev.minesla.rpg.dungeon.quest;

import dev.minesla.rpg.dungeon.DungeonPiece;
import dev.minesla.rpg.dungeon.DungeonStructure;
import dev.minesla.rpg.dungeon.DungeonTheme;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Clearable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

/** Uma dungeon de missão no mundo. A planta sai sempre da semente; só o andamento muda. */
public final class QuestDungeon {
    public enum State {
        /** Sendo construída, um pedaço por tick. */
        BUILDING, OPEN,
        /** O boss caiu: a sala treme, e depois todos fogem. */
        FALLING,
        /** Enchendo de entulho. */
        COLLAPSING,
        /** Só para tirar de dentro quem saiu do jogo lá e volta mais tarde. */
        RUINS
    }

    /** Uma peça e o chunk dela que se faz de uma vez. */
    record Part(DungeonPiece piece, BoundingBox box, ChunkPos chunk) {}

    /** De quem é a missão. Se ele desistir, passa para um amigo do grupo que ainda a tem. */
    UUID owner;
    private final String quest;
    private final DungeonTheme theme;
    private final BlockPos start;
    private final int ground;
    private final long seed;
    private final List<Part> parts = new ArrayList<>();
    private final List<DungeonPiece> pieces;
    private final BlockPos arena;
    private final BoundingBox bounds;
    State state = State.BUILDING;
    int step;
    /** O dono já recebeu a vitória na missão. */
    boolean credited;
    boolean won;
    /** Alguém usou um quebra-selos: nenhuma sala tranca mais. */
    boolean unsealed;
    /** Há quantos ticks a sala treme. Não é salvo: depois de reabrir o mundo, treme de novo. */
    int shaking;

    public QuestDungeon(UUID owner, String quest, DungeonTheme theme, BlockPos start, int ground, long seed) {
        this.owner = owner;
        this.quest = quest;
        this.theme = theme;
        this.start = start;
        this.ground = ground;
        this.seed = seed;
        pieces = DungeonStructure.planAt(theme, new WorldgenRandom(new LegacyRandomSource(seed)), start, ground).pieces().stream()
                .map(piece -> (DungeonPiece) piece).toList();
        arena = pieces.stream().filter(DungeonPiece::isArena).findFirst().orElseThrow().center();
        bounds = BoundingBox.encapsulatingBoxes(pieces.stream().map(DungeonPiece::getBoundingBox).toList()).orElseThrow();
        // A entrada fica por último: ela só abre quando o resto já existe.
        for (boolean entrance : new boolean[] {false, true}) {
            for (DungeonPiece piece : pieces) {
                if (piece.isEntrance() == entrance) {
                    BoundingBox box = piece.getBoundingBox();
                    ChunkPos.rangeClosed(new ChunkPos(box.minX() >> 4, box.minZ() >> 4), new ChunkPos(box.maxX() >> 4, box.maxZ() >> 4))
                            .forEach(chunk -> parts.add(new Part(piece, new BoundingBox(chunk.getMinBlockX(), box.minY(), chunk.getMinBlockZ(),
                                    chunk.getMaxBlockX(), box.maxY(), chunk.getMaxBlockZ()), chunk)));
                }
            }
        }
    }

    static QuestDungeon load(CompoundTag tag) {
        QuestDungeon dungeon = new QuestDungeon(tag.getUUID("Owner"), tag.getString("Quest"), DungeonTheme.valueOf(tag.getString("Theme")),
                NbtUtils.readBlockPos(tag, "Start").orElseThrow(), tag.getInt("Ground"), tag.getLong("Seed"));
        dungeon.state = State.valueOf(tag.getString("State"));
        dungeon.step = tag.getInt("Step");
        dungeon.credited = tag.getBoolean("Credited");
        dungeon.won = tag.getBoolean("Won");
        dungeon.unsealed = tag.getBoolean("Unsealed");
        return dungeon;
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Owner", owner);
        tag.putString("Quest", quest);
        tag.putString("Theme", theme.name());
        tag.put("Start", NbtUtils.writeBlockPos(start));
        tag.putInt("Ground", ground);
        tag.putLong("Seed", seed);
        tag.putString("State", state.name());
        tag.putInt("Step", step);
        tag.putBoolean("Credited", credited);
        tag.putBoolean("Won", won);
        tag.putBoolean("Unsealed", unsealed);
        return tag;
    }

    public UUID owner() {
        return owner;
    }

    public String quest() {
        return quest;
    }

    public DungeonTheme theme() {
        return theme;
    }

    public BlockPos start() {
        return start;
    }

    public State state() {
        return state;
    }

    public List<DungeonPiece> pieces() {
        return pieces;
    }

    List<Part> parts() {
        return parts;
    }

    /** O altar, no centro da sala do boss. */
    public BlockPos altar() {
        return arena.below();
    }

    /** O chão no centro da sala do boss. */
    public Vec3 arena() {
        return Vec3.atBottomCenterOf(arena);
    }

    /** Na segunda sala do primeiro andar, que sempre se liga à escada pelo oeste. É onde a fuga continua. */
    Vec3 corridor() {
        return Vec3.atBottomCenterOf(start).add(20.5, 0, 0);
    }

    /** Tira o que estiver no caminho da segunda sala até a escada, para ninguém correr através dos móveis. */
    void clearWay(ServerLevel level) {
        for (BlockPos pos : BlockPos.betweenClosed(start.offset(3, -1, -1), start.offset(21, 3, 1))) {
            BlockState found = level.getBlockState(pos);
            boolean floor = pos.getY() < start.getY();
            if (floor ? !found.isSolidRender(level, pos) : !found.isAir()) {
                Clearable.tryClear(level.getBlockEntity(pos));
                level.setBlock(pos, floor ? theme.debris().getFirst().defaultBlockState() : Blocks.AIR.defaultBlockState(),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
            }
        }
    }

    /** Dentro da entrada, diante da porta. */
    public Vec3 door() {
        return new Vec3(start.getX() - 3.5, ground, start.getZ() + 0.5);
    }

    /** Na clareira, a salvo. */
    public Vec3 exit() {
        return new Vec3(start.getX() - 15.5, ground, start.getZ() + 0.5);
    }

    public boolean contains(BlockPos pos) {
        return bounds.isInside(pos) && pieces.stream().anyMatch(piece -> piece.holds(pos));
    }

    /** Se o ponto está nas salas ou na escada, abaixo da superfície. */
    boolean isBuried(BlockPos pos) {
        return pos.getY() < ground - 1 && contains(pos);
    }

    public BoundingBox bounds() {
        return bounds;
    }

    void build(ServerLevel level, Part part) {
        part.piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), RandomSource.create(seed), part.box,
                part.chunk, start);
    }

    /** Derruba o que aparece na superfície, de uma vez. */
    void breakEntrance(ServerLevel level) {
        for (Part part : parts) {
            if (part.piece.isEntrance() && level.getChunkSource().getChunkNow(part.chunk.x, part.chunk.z) != null) {
                BoundingBox box = part.box;
                part.piece.collapse(level, new BoundingBox(box.minX(), ground - 2, box.minZ(), box.maxX(), box.maxY(), box.maxZ()));
            }
        }
    }
}
