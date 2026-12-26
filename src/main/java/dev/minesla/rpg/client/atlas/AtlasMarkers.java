package dev.minesla.rpg.client.atlas;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * Alvos extras no Atlas. Cada sistema (missões, caçadas, aventureiros) usa o próprio {@code id} e troca a lista inteira dele quando
 * algo muda. Use só na thread do cliente. Tudo é esquecido ao sair do mundo.
 */
public final class AtlasMarkers {
    /** @param color em RGB */
    public record Marker(Component name, double x, double z, int color, AtlasIcon icon, ResourceKey<Level> dimension) {
        /** Um alvo no mundo normal. */
        public Marker(Component name, double x, double z, int color, AtlasIcon icon) {
            this(name, x, z, color, icon, Level.OVERWORLD);
        }
    }

    private static final Map<String, List<Marker>> LISTS = new LinkedHashMap<>();

    private AtlasMarkers() {}

    /** Troca os alvos de {@code id}. Uma lista vazia apaga. */
    public static void set(String id, List<Marker> markers) {
        if (markers.isEmpty()) {
            LISTS.remove(id);
        } else {
            LISTS.put(id, List.copyOf(markers));
        }
    }

    public static List<Marker> in(ResourceKey<Level> dimension) {
        return LISTS.values().stream().flatMap(Collection::stream).filter(marker -> marker.dimension() == dimension).toList();
    }

    public static void clear() {
        LISTS.clear();
    }
}
