package dev.minesla.rpg.kingdom.adventure;

import dev.minesla.rpg.finale.Alliance;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.adventure.Journeyer.Task;
import dev.minesla.rpg.kingdom.border.Borders;
import dev.minesla.rpg.kingdom.court.LordHouses;
import dev.minesla.rpg.kingdom.festival.Festival;
import dev.minesla.rpg.kingdom.guild.Quest;
import dev.minesla.rpg.kingdom.guild.QuestDef;
import dev.minesla.rpg.kingdom.guild.QuestType;
import dev.minesla.rpg.kingdom.home.Homes;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.network.MarkersPayload;
import dev.minesla.rpg.network.MarkersPayload.Icon;
import dev.minesla.rpg.network.MarkersPayload.Mark;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/** O que muda de lugar no Atlas de cada jogador. Só é enviado quando alguém andou o bastante para aparecer. */
final class Markers {
    private static final int RED = 0xFF5A4A;
    private static final int ORANGE = 0xFFA040;
    private static final int GREEN = 0x7FD08A;
    private static final int GOLD = 0xFFD84A;

    private static final Map<UUID, List<Mark>> SENT = new HashMap<>();

    private Markers() {}

    static void clear() {
        SENT.clear();
    }

    static void send(ServerLevel level, AdventureData data) {
        SENT.keySet().removeIf(player -> level.getServer().getPlayerList().getPlayer(player) == null);
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            List<Mark> marks = of(level, data, player);
            if (!marks.equals(SENT.put(player.getUUID(), marks))) {
                PacketDistributor.sendToPlayer(player, new MarkersPayload(marks));
            }
        }
    }

    static List<Mark> of(ServerLevel level, AdventureData data, ServerPlayer player) {
        List<Mark> marks = new ArrayList<>();
        List<Hero> rivals = new ArrayList<>();
        for (Quest quest : Journey.get(player).quests()) {
            QuestDef def = QuestDef.get(quest.id());
            if (def == null || quest.isDone() || !Contracts.isContract(quest)) {
                continue;
            }
            if (def.type() == QuestType.BOUNTY) {
                Journeyer target = data.outlaws.get(Outlaw.byId(def.target()));
                if (target != null && target.task != Task.JAILED) {
                    marks.add(mark(Icon.TARGET, quest.title(), target, RED));
                }
            }
            Hero rival = Contracts.rival(data, player, quest);
            if (rival != null) {
                rivals.add(rival);
                Journeyer state = data.heroes.get(rival);
                marks.add(mark(Icon.ADVENTURER, Component.translatable("marker.minesla.rival", rival.fullName,
                        (int) state.distance() / 50 * 50), state, ORANGE));
            }
        }
        for (Hero hero : Hero.values()) {
            if (!rivals.contains(hero) && HeroTalk.knows(player, hero)) {
                Journeyer state = data.heroes.get(hero);
                marks.add(mark(Icon.ADVENTURER, Component.translatable("marker.minesla.hero", hero.fullName,
                        Component.translatable("task.minesla." + state.task.id())), state, GREEN));
            }
        }
        for (Site site : KingdomMap.everywhere(level.getServer())) {
            BlockPos house = site.isCapital() ? LordHouses.of(player, site) : null;
            if (house != null) {
                marks.add(new Mark(Icon.HOME, Component.translatable("marker.minesla.house"), house.getX(), house.getZ(), GOLD, site.country().dimension));
            }
        }
        for (Homes.Owned home : Homes.of(player)) {
            marks.add(new Mark(Icon.HOME, home.kind().displayName(), home.door().getX(), home.door().getZ(), GOLD, home.site().country().dimension));
        }
        marks.addAll(Borders.marks(level, player));
        marks.addAll(Festival.marks(player));
        marks.addAll(Alliance.marks(player));
        return marks;
    }

    private static Mark mark(Icon icon, Component name, Journeyer someone, int color) {
        return new Mark(icon, name, (int) someone.x >> 2 << 2, (int) someone.z >> 2 << 2, color, Level.OVERWORLD);
    }
}
