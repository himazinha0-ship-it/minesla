package dev.minesla.rpg.kingdom;

import com.mojang.serialization.Codec;
import dev.minesla.rpg.kingdom.court.LordHouses;
import dev.minesla.rpg.kingdom.crime.Locks;
import dev.minesla.rpg.registry.ModAttachments;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.LongStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.DropperBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.BlockGrowFeatureEvent;
import net.neoforged.neoforge.event.level.PistonEvent;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;

/**
 * O que os jogadores colocaram dentro das cidades, anotado em cada chunk. Só isso pode ser quebrado lá; o resto é da cidade. Uma anotação
 * que sobra em um lugar vazio não faz mal, porque a cidade nunca reconstrói nada.
 */
public final class PlayerBlocks {
    public static final Codec<LongOpenHashSet> CODEC = Codec.LONG_STREAM.xmap(saved -> new LongOpenHashSet(saved.toArray()), marks -> LongStream.of(marks.toLongArray()));
    private static final String FALLING = "minesla_placed";

    private PlayerBlocks() {}

    /** Se um jogador colocou o que há ali. */
    public static boolean isPlaced(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel) || !level.isLoaded(pos)) {
            return false;
        }
        LevelChunk chunk = level.getChunkAt(pos);
        return chunk.hasData(ModAttachments.PLAYER_BLOCKS) && chunk.getData(ModAttachments.PLAYER_BLOCKS).contains(pos.asLong());
    }

    /** Se aquele bloco é da própria cidade. */
    public static boolean isCitys(Level level, BlockPos pos) {
        return KingdomEvents.isCity(level, pos) && !isPlaced(level, pos);
    }

    /** Anota um bloco de jogador. Fora das cidades não é preciso. */
    public static void mark(Level level, BlockPos pos) {
        if (KingdomEvents.isTown(level, pos)) {
            LevelChunk chunk = level.getChunkAt(pos);
            chunk.getData(ModAttachments.PLAYER_BLOCKS).add(pos.asLong());
            chunk.setUnsaved(true);
        }
    }

    public static void forget(Level level, BlockPos pos) {
        if (isPlaced(level, pos)) {
            LevelChunk chunk = level.getChunkAt(pos);
            chunk.getData(ModAttachments.PLAYER_BLOCKS).remove(pos.asLong());
            chunk.setUnsaved(true);
        }
    }

    /** Se aquele bloco fica na casa de outro jogador, ganha do rei ou comprada. */
    private static boolean isOthersHouse(ServerPlayer player, BlockPos pos) {
        UUID owner = LordHouses.ownerAt(player.serverLevel(), pos);
        return owner != null && !owner.equals(player.getUUID());
    }

    /** Se um jogador colocou algo entre dois cantos, em chunks já carregados. */
    public static boolean anyBetween(ServerLevel level, BlockPos from, BlockPos to) {
        return ChunkPos.rangeClosed(new ChunkPos(from), new ChunkPos(to)).anyMatch(at -> {
            LevelChunk chunk = level.getChunkSource().getChunkNow(at.x, at.z);
            return chunk != null && chunk.hasData(ModAttachments.PLAYER_BLOCKS) && chunk.getData(ModAttachments.PLAYER_BLOCKS).longStream().mapToObj(BlockPos::of)
                    .anyMatch(pos -> pos.getX() >= from.getX() && pos.getX() <= to.getX() && pos.getZ() >= from.getZ() && pos.getZ() <= to.getZ()
                            && !level.isEmptyBlock(pos));
        });
    }

    /** Se o jogador pode quebrar um bloco dentro de uma cidade. */
    public static boolean canBreak(ServerPlayer player, BlockPos pos) {
        return isPlaced(player.level(), pos) && !isOthersHouse(player, pos);
    }

    /** O que foi colocado e o que havia antes, uma vez por posição. */
    public static List<BlockSnapshot> changes(BlockEvent.EntityPlaceEvent event) {
        Set<BlockPos> seen = new HashSet<>();
        List<BlockSnapshot> all = event instanceof BlockEvent.EntityMultiPlaceEvent many ? many.getReplacedBlockSnapshots() : List.of(event.getBlockSnapshot());
        return all.stream().filter(each -> seen.add(each.getPos())).toList();
    }

    /**
     * Se o jogador pode colocar aquilo dentro de uma cidade: nada que tome o lugar de um bloco dela (juntar lajes, descascar toras, tapar a
     * fonte), se ligue a um baú dela, queime ou dispare coisas.
     */
    public static boolean canPlace(ServerPlayer player, BlockPos pos, BlockState before, BlockState after) {
        Level level = player.level();
        if (after.getBlock() instanceof BaseFireBlock || after.getBlock() instanceof DispenserBlock && !(after.getBlock() instanceof DropperBlock)) {
            return false;
        }
        if (after.getBlock() instanceof ChestBlock && after.getValue(ChestBlock.TYPE) != ChestType.SINGLE
                && isCitys(level, pos.relative(ChestBlock.getConnectedDirection(after)))) {
            return false;
        }
        boolean drains = before.getFluidState().isSource() && !after.getFluidState().isSource();
        return (isPlaced(level, pos) || before.canBeReplaced() && !drains) && !isOthersHouse(player, pos);
    }

    /** Blocos que caem levam a anotação com eles. */
    @SubscribeEvent
    public static void onFall(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof FallingBlockEntity falling && !event.loadedFromDisk() && isPlaced(event.getLevel(), falling.getStartPos())) {
            forget(event.getLevel(), falling.getStartPos());
            falling.getPersistentData().putBoolean(FALLING, true);
        }
    }

    @SubscribeEvent
    public static void onLand(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof FallingBlockEntity falling && falling.getRemovalReason() == Entity.RemovalReason.DISCARDED
                && falling.getPersistentData().getBoolean(FALLING) && event.getLevel().isLoaded(falling.blockPosition())
                && event.getLevel().getBlockState(falling.blockPosition()).is(falling.getBlockState().getBlock())) {
            mark(event.getLevel(), falling.blockPosition());
        }
    }

    /** O que cresce de uma planta do jogador também é dele. */
    @SubscribeEvent
    public static void onGrow(CropGrowEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (isPlaced(level, pos)) {
            if (state.getBlock() instanceof AttachedStemBlock) {
                mark(level, pos.relative(state.getValue(AttachedStemBlock.FACING)));
            } else if (level.getBlockState(pos.above()).is(state.getBlock())) {
                mark(level, pos.above());
            }
        } else if (isPlaced(level, pos.below()) && level.getBlockState(pos.below()).is(state.getBlock())) {
            mark(level, pos);
        }
    }

    /** Uma árvore cresceria com blocos que ninguém poderia tirar: nas cidades, as mudas ficam mudas. */
    @SubscribeEvent
    public static void onTree(BlockGrowFeatureEvent event) {
        if (KingdomEvents.isCity(event.getLevel(), event.getPos())) {
            event.setCanceled(true);
        }
    }

    /** Pistões só mexem no que é dos jogadores, e nunca no que está trancado. */
    @SubscribeEvent
    public static void onPiston(PistonEvent.Pre event) {
        var moved = event.getStructureHelper();
        if (!(event.getLevel() instanceof ServerLevel level) || moved == null || !moved.resolve()) {
            return;
        }
        List<BlockPos> touched = Stream.concat(moved.getToPush().stream(), moved.getToDestroy().stream()).toList();
        if (touched.stream().anyMatch(pos -> isCitys(level, pos) || Locks.isLocked(level, pos))) {
            event.setCanceled(true);
            return;
        }
        Direction way = moved.getPushDirection();
        moved.getToPush().forEach(pos -> mark(level, pos.relative(way)));
        if (event.getPistonMoveType().isExtend) {
            mark(level, event.getFaceOffsetPos());
        }
    }
}
