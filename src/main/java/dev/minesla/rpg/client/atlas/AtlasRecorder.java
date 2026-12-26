package dev.minesla.rpg.client.atlas;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.network.AtlasWorldPayload;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.FastColor;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.event.GameShuttingDownEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import org.slf4j.Logger;

/**
 * Grava o mundo no Atlas conforme os chunks chegam ao cliente. A thread do jogo só lê 16 cores por chunk, poucos chunks por
 * tick; juntar, desenhar e gravar em disco fica com uma thread separada.
 */
public final class AtlasRecorder {
    private static final int CHUNKS_PER_TICK = 4;
    /** De tempos em tempos, os chunks em volta do jogador são lidos de novo, para mostrar o que foi construído. */
    private static final int REFRESH_TICKS = 40;
    private static final int SAVE_TICKS = 1200;
    /** O nada: fundo do vazio no End. Já visto, mas sem chão. */
    private static final int EMPTY = AtlasTiles.pack(0x120E1E, -200);
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "Minesla Atlas");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        return thread;
    });

    private static final LongArrayFIFOQueue PENDING = new LongArrayFIFOQueue();
    /** Blocos de mapa que mudaram com a tela aberta. */
    static final Set<AtlasTiles.Key> CHANGED = ConcurrentHashMap.newKeySet();
    static volatile boolean watching;

    private static ClientLevel level;
    private static AtlasTiles tiles;
    private static List<Site> sites = List.of();
    private static long nanos;
    private static long chunks;

    private AtlasRecorder() {}

    public static List<Site> sites() {
        return sites;
    }

    public static void onWorld(AtlasWorldPayload payload) {
        close();
        sites = payload.sites();
        tiles = new AtlasTiles(Minecraft.getInstance().gameDirectory.toPath().resolve("minesla_atlas").resolve(payload.world().toString()), key -> {
            if (watching) {
                CHANGED.add(key);
            }
        });
    }

    public static void onChunk(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ClientLevel from) {
            follow(from);
            PENDING.enqueue(event.getChunk().getPos().toLong());
        }
    }

    private static void follow(ClientLevel now) {
        if (now != level) {
            level = now;
            PENDING.clear();
        }
    }

    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        close();
    }

    private static void close() {
        if (tiles != null) {
            submit(tiles::flush);
        }
        tiles = null;
        sites = List.of();
        level = null;
        PENDING.clear();
        AtlasMarkers.clear();
    }

    public static void onShutdown(GameShuttingDownEvent event) {
        if (tiles != null) {
            submit(tiles::flush);
        }
        try {
            // Espera o que já está na fila. Um disco travado não pode impedir o jogo de fechar.
            WORKER.submit(() -> { }).get(5, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        } catch (Exception exception) {
            LOGGER.warn("O Atlas não terminou de gravar", exception);
        }
    }

    private static void submit(Runnable task) {
        WORKER.execute(() -> {
            try {
                task.run();
            } catch (RuntimeException exception) {
                LOGGER.error("Erro no Atlas", exception);
            }
        });
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (tiles == null || minecraft.level == null || minecraft.player == null) {
            return;
        }
        follow(minecraft.level);
        long time = level.getGameTime();
        if (time % REFRESH_TICKS == 0 && PENDING.isEmpty()) {
            ChunkPos.rangeClosed(minecraft.player.chunkPosition(), 1).forEach(pos -> PENDING.enqueue(pos.toLong()));
        }
        for (int i = 0; i < CHUNKS_PER_TICK && !PENDING.isEmpty(); i++) {
            long pos = PENDING.dequeueLong();
            if (level.getChunkSource().getChunk(ChunkPos.getX(pos), ChunkPos.getZ(pos), ChunkStatus.FULL, false) instanceof LevelChunk chunk) {
                record(chunk);
            }
        }
        if (time % SAVE_TICKS == 0) {
            submit(tiles::flush);
        }
    }

    private static void record(LevelChunk chunk) {
        long start = System.nanoTime();
        int[] colors = new int[AtlasTiles.CHUNK * AtlasTiles.CHUNK];
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int step = SectionPos.SECTION_SIZE / AtlasTiles.CHUNK;
        for (int i = 0; i < colors.length; i++) {
            int x = i % AtlasTiles.CHUNK * step + step / 2;
            int z = i / AtlasTiles.CHUNK * step + step / 2;
            colors[i] = color(chunk, cursor, x, z);
        }
        AtlasTiles into = tiles;
        String dimension = level.dimension().location().toString();
        ChunkPos pos = chunk.getPos();
        submit(() -> into.write(dimension, pos.x, pos.z, colors));
        nanos += System.nanoTime() - start;
        chunks++;
    }

    /** Tempo médio gasto na thread do jogo por chunk, em microssegundos. Para medições. */
    public static double averageMicros() {
        return chunks == 0 ? 0 : nanos / 1e3 / chunks;
    }

    private static int color(LevelChunk chunk, BlockPos.MutableBlockPos cursor, int x, int z) {
        int bottom = chunk.getMinBuildHeight();
        int y = level.dimensionType().hasCeiling() ? floorUnderCeiling(chunk, cursor, x, z) : chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        BlockState state = Blocks.AIR.defaultBlockState();
        MapColor map = MapColor.NONE;
        // Vidro e barreiras não têm cor de mapa: vale o que está embaixo.
        while (y >= bottom && (map = (state = chunk.getBlockState(cursor.set(x, y, z))).getMapColor(level, cursor)) == MapColor.NONE) {
            y--;
        }
        if (y < bottom) {
            return EMPTY;
        }
        if (chunk.getBlockState(cursor.set(x, y + 1, z)).is(Blocks.SNOW)) {
            return AtlasTiles.pack(MapColor.SNOW.col, y);
        }
        Biome biome = chunk.getNoiseBiome(x >> 2, y >> 2, z >> 2).value();
        if (state.getFluidState().is(FluidTags.WATER) && map == MapColor.WATER) {
            int depth = 0;
            while (depth < 12 && chunk.getFluidState(cursor.set(x, y - depth - 3, z)).is(FluidTags.WATER)) {
                depth += 3;
            }
            return AtlasTiles.pack(AtlasTiles.shade(biome.getWaterColor(), 0.95F - depth * 0.03F), y);
        }
        if (map == MapColor.GRASS) {
            return AtlasTiles.pack(AtlasTiles.shade(biome.getGrassColor(chunk.getPos().getBlockX(x), chunk.getPos().getBlockZ(z)), 0.85F), y);
        }
        if (map == MapColor.PLANT && state.is(BlockTags.LEAVES)) {
            int leaves = state.is(Blocks.SPRUCE_LEAVES) ? 0x619961 : state.is(Blocks.BIRCH_LEAVES) ? 0x80A755 : biome.getFoliageColor();
            return AtlasTiles.pack(AtlasTiles.shade(leaves, 0.62F), y);
        }
        return AtlasTiles.pack(map.col, y);
    }

    /** O Nether tem teto: desce até a primeira caverna com altura de uma pessoa e para no chão dela. */
    private static int floorUnderCeiling(LevelChunk chunk, BlockPos.MutableBlockPos cursor, int x, int z) {
        int free = 0;
        int bottom = chunk.getMinBuildHeight();
        for (int y = bottom + level.dimensionType().logicalHeight() - 1; y >= bottom; y--) {
            if (chunk.getBlockState(cursor.set(x, y, z)).isAir()) {
                free++;
            } else if (free >= 3 && y < bottom + 122) {
                return y;
            } else {
                free = 0;
            }
        }
        return bottom - 1;
    }

    /** Prepara a imagem fora da thread do jogo; {@code ready} recebe {@code null} se nada ali foi visto. */
    static void request(AtlasTiles.Key key, Consumer<NativeImage> ready) {
        AtlasTiles from = tiles;
        if (from == null) {
            return;
        }
        submit(() -> {
            int[] picture = from.picture(key);
            NativeImage image = null;
            if (picture != null) {
                image = new NativeImage(AtlasTiles.SIZE, AtlasTiles.SIZE, false);
                for (int i = 0; i < picture.length; i++) {
                    image.setPixelRGBA(i % AtlasTiles.SIZE, i / AtlasTiles.SIZE, FastColor.ABGR32.fromArgb32(picture[i]));
                }
            }
            ready.accept(image);
        });
    }
}
