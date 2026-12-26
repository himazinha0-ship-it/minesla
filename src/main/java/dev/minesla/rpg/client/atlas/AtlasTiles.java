package dev.minesla.rpg.client.atlas;

import com.mojang.logging.LogUtils;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;
import org.slf4j.Logger;

/**
 * Os mapas gravados de um mundo, em blocos de 256 × 256 pixels e quatro tamanhos: 1 pixel vale 4, 16, 64 ou 256 blocos. Cada
 * tamanho sai da média do anterior. Um pixel guarda a cor nos 24 bits de baixo e a altura nos 8 de cima; 0 é "nunca visto".
 * Só pode ser usado por uma thread de cada vez.
 */
public final class AtlasTiles {
    public static final int SIZE = 256;
    public static final int LEVELS = 4;
    /** Pixels de um pedaço do mundo (chunk) no tamanho mais detalhado, por lado. */
    public static final int CHUNK = 4;
    private static final int MAGIC = 0x4D415431;
    private static final int IN_MEMORY = 24;
    private static final Logger LOGGER = LogUtils.getLogger();

    /** @param x posição em blocos de mapa, não em blocos do mundo */
    public record Key(String dimension, int level, int x, int z) {}

    private static final class Tile {
        private final int[] pixels;
        private boolean dirty;

        private Tile(int[] pixels) {
            this.pixels = pixels;
        }
    }

    private final Path root;
    private final Consumer<Key> onChange;
    private final LinkedHashMap<Key, Tile> loaded = new LinkedHashMap<>(IN_MEMORY * 2, 0.75F, true);

    /** @param onChange chamado para cada bloco de mapa que mudou */
    public AtlasTiles(Path root, Consumer<Key> onChange) {
        this.root = root;
        this.onChange = onChange;
    }

    /** Blocos do mundo por pixel. */
    public static int blocksPerPixel(int level) {
        return 4 << 2 * level;
    }

    /** Blocos do mundo por bloco de mapa. */
    public static int span(int level) {
        return SIZE * blocksPerPixel(level);
    }

    public static int pack(int color, int y) {
        return Math.clamp((y + 70) / 2, 2, 255) << 24 | color & 0xFFFFFF;
    }

    /** Grava as 16 cores de um chunk, linha por linha, e refaz só os pixels que dependem delas nos outros tamanhos. */
    public void write(String dimension, int chunkX, int chunkZ, int[] colors) {
        Key key = new Key(dimension, 0, chunkX >> 6, chunkZ >> 6);
        Tile tile = tile(key);
        int left = (chunkX & 63) * CHUNK;
        int top = (chunkZ & 63) * CHUNK;
        boolean changed = false;
        for (int i = 0; i < colors.length; i++) {
            int at = (top + i / CHUNK) * SIZE + left + i % CHUNK;
            changed |= tile.pixels[at] != colors[i];
            tile.pixels[at] = colors[i];
        }
        int x = chunkX;
        int z = chunkZ;
        for (int level = 1; changed; level++) {
            tile.dirty = true;
            onChange.accept(key);
            if (level == LEVELS) {
                break;
            }
            int color = average(tile.pixels, (x & 63) * 4, (z & 63) * 4);
            key = new Key(dimension, level, x >> 8, z >> 8);
            tile = tile(key);
            int at = (z & 255) * SIZE + (x & 255);
            changed = tile.pixels[at] != color;
            tile.pixels[at] = color;
            x >>= 2;
            z >>= 2;
        }
    }

    private static int average(int[] pixels, int left, int top) {
        int count = 0;
        int height = 0;
        int red = 0;
        int green = 0;
        int blue = 0;
        for (int z = top; z < top + 4; z++) {
            for (int x = left; x < left + 4; x++) {
                int pixel = pixels[z * SIZE + x];
                if (pixel != 0) {
                    count++;
                    height += pixel >>> 24;
                    red += pixel >> 16 & 255;
                    green += pixel >> 8 & 255;
                    blue += pixel & 255;
                }
            }
        }
        return count == 0 ? 0 : height / count << 24 | red / count << 16 | green / count << 8 | blue / count;
    }

    /** Uma cópia pronta para desenhar, em ARGB e com a luz vindo do noroeste, ou {@code null} se nada ali foi visto. */
    public int[] picture(Key key) {
        Tile tile = loaded.get(key);
        // Ler para a tela não ocupa o lugar dos blocos que estão sendo gravados.
        int[] pixels = tile != null ? tile.pixels : read(key);
        if (pixels == null) {
            return null;
        }
        int[] picture = new int[pixels.length];
        for (int z = 0; z < SIZE; z++) {
            for (int x = 0; x < SIZE; x++) {
                int pixel = pixels[z * SIZE + x];
                if (pixel != 0) {
                    // Na primeira linha e coluna falta o vizinho do noroeste, então vale a inclinação para o outro lado.
                    boolean edge = x == 0 || z == 0;
                    int other = edge ? pixels[Math.min(z + 1, SIZE - 1) * SIZE + Math.min(x + 1, SIZE - 1)] : pixels[(z - 1) * SIZE + x - 1];
                    int slope = other == 0 ? 0 : (pixel >>> 24) - (other >>> 24);
                    picture[z * SIZE + x] = 0xFF000000 | shade(pixel, 1 + 0.07F * Math.clamp(edge ? -slope : slope, -4, 4));
                }
            }
        }
        return picture;
    }

    static int shade(int color, float light) {
        int red = Math.min(255, (int) ((color >> 16 & 255) * light));
        int green = Math.min(255, (int) ((color >> 8 & 255) * light));
        int blue = Math.min(255, (int) ((color & 255) * light));
        return red << 16 | green << 8 | blue;
    }

    /** Grava em disco o que mudou. */
    public void flush() {
        loaded.forEach(this::save);
    }

    private Tile tile(Key key) {
        Tile tile = loaded.get(key);
        if (tile == null) {
            int[] pixels = read(key);
            tile = new Tile(pixels == null ? new int[SIZE * SIZE] : pixels);
            loaded.put(key, tile);
            if (loaded.size() > IN_MEMORY) {
                Map.Entry<Key, Tile> oldest = List.copyOf(loaded.entrySet()).getFirst();
                save(oldest.getKey(), oldest.getValue());
                loaded.remove(oldest.getKey());
            }
        }
        return tile;
    }

    public Path file(Key key) {
        return root.resolve(key.dimension().replaceAll("[^a-z0-9_.-]", "_")).resolve(String.valueOf(blocksPerPixel(key.level())))
                .resolve(key.x() + "_" + key.z() + ".map");
    }

    private int[] read(Key key) {
        Path file = file(key);
        if (!Files.isRegularFile(file)) {
            return null;
        }
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
            if (in.readInt() != MAGIC) {
                throw new IOException("formato desconhecido");
            }
            byte[] bytes = new InflaterInputStream(in).readNBytes(SIZE * SIZE * 4);
            if (bytes.length != SIZE * SIZE * 4) {
                throw new IOException("arquivo incompleto");
            }
            int[] pixels = new int[SIZE * SIZE];
            ByteBuffer.wrap(bytes).asIntBuffer().get(pixels);
            return pixels;
        } catch (IOException exception) {
            // Um mapa estragado volta a ser desenhado quando o jogador passar por lá.
            LOGGER.warn("Mapa do Atlas ilegível: {}", file, exception);
            return null;
        }
    }

    private void save(Key key, Tile tile) {
        if (!tile.dirty) {
            return;
        }
        // Mesmo se a gravação falhar, tentar de novo a cada vez só encheria o registro.
        tile.dirty = false;
        Path file = file(key);
        Path draft = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.createDirectories(file.getParent());
            ByteBuffer bytes = ByteBuffer.allocate(SIZE * SIZE * 4);
            bytes.asIntBuffer().put(tile.pixels);
            Deflater deflater = new Deflater(Deflater.BEST_SPEED);
            try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(draft)))) {
                out.writeInt(MAGIC);
                try (DeflaterOutputStream packed = new DeflaterOutputStream(out, deflater)) {
                    packed.write(bytes.array());
                }
            } finally {
                deflater.end();
            }
            Files.move(draft, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            LOGGER.warn("Não deu para gravar o mapa do Atlas: {}", file, exception);
        }
    }
}
