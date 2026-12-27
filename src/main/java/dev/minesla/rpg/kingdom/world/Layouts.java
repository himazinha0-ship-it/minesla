package dev.minesla.rpg.kingdom.world;

import com.mojang.logging.LogUtils;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;

/**
 * Qual versão da planta cada cidade segue. Uma cidade que já começou a ser construída fica na versão em que nasceu, porque metade dela
 * mudaria de altura no meio de uma casa. A escolha é feita uma vez por cidade, olhando os arquivos do mundo, e guardada em
 * {@code minesla/cidades.txt}.
 */
final class Layouts {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Cada arquivo de região começa com 1.024 números: onde está cada pedaço, ou 0 se ele não existe. */
    private static final int CHUNKS = 32;

    private Layouts() {}

    static List<Site> settle(MinecraftServer server, List<Site> sites) {
        Path file = server.getWorldPath(LevelResource.ROOT).resolve("minesla").resolve("cidades.txt");
        Map<String, Integer> known = new TreeMap<>();
        try {
            if (Files.exists(file)) {
                for (String line : Files.readAllLines(file)) {
                    String[] parts = line.split("=");
                    known.put(parts[0], Integer.parseInt(parts[1]));
                }
            }
            int before = known.size();
            Map<Path, int[]> read = new HashMap<>();
            for (Site site : sites) {
                if (!known.containsKey(site.key())) {
                    Path regions = DimensionType.getStorageFolder(site.country().dimension, server.getWorldPath(LevelResource.ROOT)).resolve("region");
                    known.put(site.key(), isStarted(regions, site, read) ? Site.FIRST_LAYOUT : Site.LAYOUT);
                }
            }
            if (known.size() > before) {
                Files.createDirectories(file.getParent());
                Files.write(file, known.entrySet().stream().map(entry -> entry.getKey() + "=" + entry.getValue()).toList());
            }
        } catch (IOException | RuntimeException error) {
            // Sem saber o que já existe, a planta antiga é a que não estraga nada.
            LOGGER.error("Não deu para ler a versão das cidades", error);
            return sites.stream().map(site -> site.with(known.getOrDefault(site.key(), Site.FIRST_LAYOUT))).toList();
        }
        return sites.stream().map(site -> site.with(known.get(site.key()))).toList();
    }

    /** Se algum pedaço da cidade, ou da margem em volta dela, já foi salvo. */
    private static boolean isStarted(Path regions, Site site, Map<Path, int[]> read) throws IOException {
        int reach = site.size() / 2 + Site.MARGIN;
        for (int x = site.x() - reach >> 4; x <= site.x() + reach >> 4; x++) {
            for (int z = site.z() - reach >> 4; z <= site.z() + reach >> 4; z++) {
                Path region = regions.resolve("r." + (x >> 5) + "." + (z >> 5) + ".mca");
                int[] places = read.get(region);
                if (places == null) {
                    places = places(region);
                    read.put(region, places);
                }
                if (places.length > 0 && places[(x & 31) + (z & 31) * CHUNKS] != 0) {
                    return true;
                }
            }
        }
        return false;
    }

    private static int[] places(Path region) throws IOException {
        if (!Files.exists(region) || Files.size(region) < CHUNKS * CHUNKS * 4) {
            return new int[0];
        }
        int[] places = new int[CHUNKS * CHUNKS];
        try (DataInputStream input = new DataInputStream(new java.io.BufferedInputStream(Files.newInputStream(region)))) {
            for (int i = 0; i < places.length; i++) {
                places[i] = input.readInt();
            }
        }
        return places;
    }
}
