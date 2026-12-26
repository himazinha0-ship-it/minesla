package dev.minesla.rpg.kingdom.adventure;

import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.adventure.Journeyer.Task;
import dev.minesla.rpg.kingdom.trade.Market;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.kingdom.world.Weather;
import dev.minesla.rpg.network.NewsPayload;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** O que o quadro da praça conta: o que aconteceu, quem está solto, como está o tempo e quanto mudaram os preços. */
public final class NewsBoard {
    private static final int EVENTS = 14;
    private static final int PRICES = 6;

    private NewsBoard() {}

    public static void open(ServerPlayer player, BlockPos at) {
        ServerLevel level = player.server.overworld();
        Site site = KingdomMap.sites(level).stream().min(Comparator.comparingDouble(each -> each.distance(at.getX(), at.getZ()))).orElse(null);
        player.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1, 1);
        PacketDistributor.sendToPlayer(player, read(level, site, Journey.today(player)));
    }

    static NewsPayload read(ServerLevel level, @Nullable Site site, long today) {
        AdventureData data = AdventureData.of(level);
        List<Component> events = data.news().stream().limit(EVENTS).map(news -> (Component) Component.translatable("gui.minesla.news.when",
                when(today - news.day()).withStyle(ChatFormatting.GRAY), news.text())).toList();
        Component city = site == null ? Component.empty() : site.displayName();
        List<Component> wanted = new ArrayList<>();
        data.outlaws.forEach((outlaw, state) -> {
            if (site == null || outlaw.home == site.country()) {
                wanted.add(Component.translatable("gui.minesla.news.wanted", outlaw.fullName, outlaw.level, outlaw.rank.name(), whereabouts(level, state)));
            }
        });
        return new NewsPayload(city, events, wanted, site == null ? Component.empty() : weather(site.country(), level.getDayTime()),
                site == null ? List.of() : prices(level, site.country()));
    }

    private static net.minecraft.network.chat.MutableComponent when(long days) {
        return days <= 0 ? Component.translatable("gui.minesla.news.today") : days == 1 ? Component.translatable("gui.minesla.news.yesterday")
                : Component.translatable("gui.minesla.news.days_ago", days);
    }

    /** Só a região: o lugar certo é de quem pega o contrato. */
    private static Component whereabouts(ServerLevel level, Journeyer state) {
        if (state.task == Task.JAILED) {
            return Component.translatable("gui.minesla.news.jailed");
        }
        return KingdomMap.sites(level).stream().min(Comparator.comparingDouble(each -> each.distance((int) state.x, (int) state.z)))
                .<Component>map(near -> Component.translatable("gui.minesla.news.seen", near.displayName())).orElse(Component.empty());
    }

    private static Component weather(Country country, long time) {
        String now = Weather.storm(country, time) ? "storm" : Weather.clouds(country, time) > 0 ? "clouds" : "clear";
        return Component.translatable("gui.minesla.news.weather." + country.id() + "." + now);
    }

    /** Os preços que mais saíram do normal naquele país. */
    private static List<Component> prices(ServerLevel level, Country country) {
        Market market = Market.of(level);
        return Market.known(country).stream().map(item -> java.util.Map.entry(item, market.trend(country, item))).filter(entry -> entry.getValue() != 0)
                .sorted(Comparator.comparingInt(entry -> -Math.abs(entry.getValue()))).limit(PRICES)
                .map(entry -> (Component) Component.translatable("gui.minesla.news.price", BuiltInRegistries.ITEM.get(entry.getKey()).getDescription(),
                        Component.literal((entry.getValue() > 0 ? "+" : "") + entry.getValue() + "%")
                                .withStyle(entry.getValue() > 0 ? ChatFormatting.RED : ChatFormatting.GREEN))).toList();
    }
}
