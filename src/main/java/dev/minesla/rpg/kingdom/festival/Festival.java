package dev.minesla.rpg.kingdom.festival;

import dev.minesla.rpg.kingdom.travel.Arrival;
import dev.minesla.rpg.kingdom.adventure.AdventureData;
import dev.minesla.rpg.kingdom.border.BorderData;
import dev.minesla.rpg.kingdom.border.War;
import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.network.MarkersPayload.Icon;
import dev.minesla.rpg.network.MarkersPayload.Mark;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Os festivais: a cada dez dias, um dos seis reinos passa um dia em festa na praça central da capital, em rodízio. A data é só uma conta
 * do dia, sem nada salvo. Reino em guerra não comemora. A praça enfeitada só existe com alguém por perto.
 */
public final class Festival {
    public static final int EVERY = 10;
    /** Quanto a festa muda os preços daquele reino, dentro do limite de sempre. */
    public static final float DISCOUNT = -0.15F;
    private static final int DAY = 24000;
    private static final int NEAR = 110;
    private static final int FAR = 150;
    private static final String NEWS = "festival";

    /** Uma festa que ainda vem, ou a de hoje. */
    public record Next(Country country, long day) {}

    private static final Map<Country, Fair> OPEN = new HashMap<>();
    /** Festa marcada à mão por um administrador, só até o fim daquele dia. */
    private static @Nullable Next called;

    private Festival() {}

    public static void clear() {
        OPEN.clear();
        called = null;
    }

    /** Quem festeja naquele dia, se nenhuma guerra atrapalhar. */
    public static @Nullable Country scheduled(long day) {
        return day <= 0 || day % EVERY != 0 ? null : Country.values()[(int) ((day / EVERY - 1) % Country.values().length)];
    }

    /** A próxima festa a partir daquele dia, contando com ele. */
    public static Next next(long day) {
        long at = Math.max(1, Math.ceilDiv(day, EVERY)) * EVERY;
        return new Next(scheduled(at), at);
    }

    private static long day(MinecraftServer server) {
        return server.overworld().getDayTime() / DAY;
    }

    /** Quem está em festa agora, ou {@code null}. */
    public static @Nullable Country today(MinecraftServer server) {
        long day = day(server);
        Country country = called != null && called.day == day ? called.country : scheduled(day);
        War war = country == null ? null : BorderData.of(server.overworld()).war();
        return war != null && war.involves(country) ? null : country;
    }

    /** Marca a festa de um reino para hoje. */
    public static void call(MinecraftServer server, Country country) {
        called = new Next(country, day(server));
    }

    public static @Nullable Site capital(MinecraftServer server, Country country) {
        return KingdomMap.everywhere(server).stream().filter(site -> site.isCapital() && site.country() == country).findFirst().orElse(null);
    }

    public static @Nullable Fair at(Country country) {
        return OPEN.get(country);
    }

    /** Leva até a beira da praça, de frente para a festa. */
    public static boolean visit(ServerPlayer player, Country country) {
        Site site = capital(player.server, country);
        if (site == null) {
            return false;
        }
        BlockPos at = CityPlan.of(site).floor(site.x() + 2, site.z() - 5).above();
        Arrival.go(player, player.server.getLevel(country.dimension), at.getBottomCenter(), 0, site);
        return true;
    }

    public static void tick(ServerLevel level) {
        Country today = today(level.getServer());
        if (level.dimension() == net.minecraft.world.level.Level.OVERWORLD && level.getGameTime() % 100 == 29) {
            announce(level, today);
        }
        for (Country country : Country.values()) {
            if (country.dimension != level.dimension()) {
                continue;
            }
            Fair fair = OPEN.get(country);
            if (fair != null) {
                if (country != today || nearest(level, fair.center()) > FAR) {
                    fair.close();
                    OPEN.remove(country);
                } else {
                    fair.tick();
                }
            } else if (country == today && level.getGameTime() % 20 == 9) {
                Site site = capital(level.getServer(), country);
                if (site != null && nearest(level, Vec3.atCenterOf(site.center())) < NEAR && isLoaded(level, site)) {
                    OPEN.put(country, new Fair(level, site));
                }
            }
        }
    }

    private static boolean isLoaded(ServerLevel level, Site site) {
        for (int dx = -40; dx <= 40; dx += 20) {
            for (int dz = -20; dz <= 40; dz += 20) {
                if (!level.isPositionEntityTicking(site.center().offset(dx, 0, dz))) {
                    return false;
                }
            }
        }
        return true;
    }

    private static double nearest(ServerLevel level, Vec3 at) {
        return level.players().stream().filter(player -> !player.isSpectator())
                .mapToDouble(player -> player.position().subtract(at).horizontalDistance()).min().orElse(Double.MAX_VALUE);
    }

    /** Uma linha no mural e um aviso para todos, uma vez por festa. */
    private static void announce(ServerLevel level, @Nullable Country country) {
        long day = day(level.getServer());
        AdventureData data = AdventureData.of(level);
        if (country == null || capital(level.getServer(), country) == null
                || data.news().stream().anyMatch(news -> news.day() == day && news.key().equals(NEWS))) {
            return;
        }
        data.tell(day, NEWS, "#country.minesla." + country.id());
        level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("message.minesla.festival", country.displayName()), false);
    }

    /** No Atlas, a festa de hoje ou a próxima, um pouco ao lado da coroa da capital. */
    public static List<Mark> marks(ServerPlayer player) {
        MinecraftServer server = player.server;
        long day = day(server);
        Country today = today(server);
        Next next = today != null ? new Next(today, day) : next(day + 1);
        Site site = capital(server, next.country);
        if (site == null) {
            return List.of();
        }
        Component name = today != null ? Component.translatable("marker.minesla.festival.today", next.country.displayName())
                : Component.translatable("marker.minesla.festival", next.country.displayName(), next.day - day);
        return List.of(new Mark(Icon.FESTIVAL, name, site.x(), site.z() + 90, next.country.color, next.country.dimension));
    }
}
