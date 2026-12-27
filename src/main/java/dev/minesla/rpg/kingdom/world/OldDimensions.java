package dev.minesla.rpg.kingdom.world;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;

/**
 * Um Nether ou um End que o jogador já visitou antes dos reinos fica como estava, porque metade da cidade nasceria cortada. Um arquivo
 * vazio na pasta do mundo diz quais já nasceram com reino. Quem quiser pode pedir para recriar a dimensão, com cópia de segurança.
 */
public final class OldDimensions {
    /** Regiões de 512 blocos que a capital, a ponte e os túneis ocupam. */
    private static final int REGIONS = 2;
    private static final Logger LOGGER = LogUtils.getLogger();

    private OldDimensions() {}

    private static Path folder(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("minesla");
    }

    private static Path request(MinecraftServer server, Country country) {
        return folder(server).resolve("recriar_" + country.id());
    }

    /** Se a dimensão tem ou pode ter o reino. Chamado uma vez, antes de o mundo abrir. */
    static boolean settle(MinecraftServer server, Country country) {
        Path dimension = DimensionType.getStorageFolder(country.dimension, server.getWorldPath(LevelResource.ROOT));
        Path mark = folder(server).resolve(country.id());
        try {
            Files.createDirectories(folder(server));
            if (Files.exists(request(server, country))) {
                if (Files.exists(dimension)) {
                    Path copies = Files.createDirectories(folder(server).resolve("copias"));
                    Path copy = copies.resolve(country.id() + "_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")));
                    Files.move(dimension, copy);
                    LOGGER.info("A dimensão de {} foi guardada em {} e será recriada", country.id(), copy);
                }
                Files.delete(request(server, country));
            } else if (!Files.exists(mark) && isVisited(dimension.resolve("region"))) {
                return false;
            }
            if (!Files.exists(mark)) {
                Files.createFile(mark);
            }
            return true;
        } catch (IOException error) {
            // Sem conseguir ler a pasta, é mais seguro não mexer em nada.
            LOGGER.error("Não deu para preparar a dimensão de {}", country.id(), error);
            return false;
        }
    }

    private static boolean isVisited(Path regions) {
        for (int x = -REGIONS; x < REGIONS; x++) {
            for (int z = -REGIONS; z < REGIONS; z++) {
                if (Files.exists(regions.resolve("r." + x + "." + z + ".mca"))) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Pede que a dimensão seja recriada na próxima vez em que o mundo abrir. */
    public static void ask(MinecraftServer server, Country country) {
        try {
            Files.createDirectories(folder(server));
            if (!Files.exists(request(server, country))) {
                Files.createFile(request(server, country));
            }
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }
}
