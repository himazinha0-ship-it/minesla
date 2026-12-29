package dev.minesla.rpg.party;

import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.guild.Guild;
import dev.minesla.rpg.kingdom.guild.Quest;
import dev.minesla.rpg.kingdom.guild.QuestType;
import dev.minesla.rpg.network.PartyPayload;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * Missões feitas em grupo. Cada amigo tem a própria cópia, com o mesmo lugar, e recebe o próprio prêmio no balcão. Nada liga uma cópia à outra:
 * duas missões iguais, no mesmo lugar e de gente do mesmo grupo, andam juntas quando os dois estão perto.
 */
public final class SharedQuests {
    private record Offer(UUID from, Quest quest, int until) {}

    /** O que foi oferecido a cada jogador, pelo id da missão. */
    private static final Map<UUID, Map<String, Offer>> OFFERS = new HashMap<>();

    private SharedQuests() {}

    static void clear() {
        OFFERS.clear();
    }

    static void forget(UUID player) {
        OFFERS.remove(player);
        OFFERS.values().forEach(mine -> mine.values().removeIf(offer -> offer.from.equals(player)));
    }

    /** O teste de rank é sozinho, e as do trono contam a história de cada um. */
    public static boolean canBeShared(Quest quest) {
        return !quest.isTrial() && !quest.isStory() && !quest.id().startsWith("war_truce");
    }

    /** Se as duas são a mesma missão, no mesmo lugar. */
    public static boolean isSame(Quest one, Quest other) {
        return one.id().equals(other.id()) && canBeShared(one)
                && (!one.located() || one.x() == other.x() && one.z() == other.z() && one.place().equals(other.place()));
    }

    /** A cópia do jogador daquela missão, se ele ainda não terminou. */
    public static Quest open(ServerPlayer player, Quest quest) {
        return Guild.find(player, quest.id()).filter(mine -> isSame(mine, quest) && !mine.isDone()).orElse(null);
    }

    /** Os amigos perto que têm esta missão aberta, sem contar o próprio jogador. */
    public static List<ServerPlayer> partners(ServerPlayer player, Quest quest) {
        return Parties.near(player).stream().filter(mate -> open(mate, quest) != null).toList();
    }

    /** As missões dos dois que andam juntas, para o diário. */
    static List<String> inCommon(ServerPlayer viewer, ServerPlayer mate) {
        return viewer == mate ? List.of() : Journey.get(viewer).quests().stream().filter(quest -> quest.type() != QuestType.DELIVER && !quest.isDone()
                && open(mate, quest) != null).map(Quest::id).toList();
    }

    // Convidar

    public static void share(ServerPlayer player, String id) {
        Quest quest = Guild.find(player, id).orElse(null);
        if (quest == null || !canBeShared(quest)) {
            return;
        }
        if (quest.progress() > 0) {
            Parties.tell(player, "quest_started");
            return;
        }
        int now = player.server.getTickCount();
        int sent = 0;
        for (ServerPlayer mate : Parties.mates(player.server, player.getUUID())) {
            if (Guild.find(mate, id).isPresent()) {
                continue;
            }
            Offer before = OFFERS.computeIfAbsent(mate.getUUID(), key -> new LinkedHashMap<>())
                    .put(id, new Offer(player.getUUID(), quest, now + Parties.INVITE_TICKS));
            sent++;
            if (before == null || before.until < now || !isSame(before.quest, quest)) {
                mate.sendSystemMessage(Parties.text("quest_invite", player.getDisplayName(), quest.title()).withStyle(ChatFormatting.AQUA).append(" ")
                        .append(Parties.button("yes", "missao " + id, ChatFormatting.GREEN)));
                mate.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, 1);
            }
        }
        Parties.tell(player, sent > 0 ? "quest_sent" : "quest_nobody", quest.title());
    }

    static List<PartyPayload.QuestOffer> offers(ServerPlayer player) {
        return OFFERS.getOrDefault(player.getUUID(), Map.of()).values().stream().filter(offer -> isValid(player, offer))
                .map(offer -> new PartyPayload.QuestOffer(player.server.getPlayerList().getPlayer(offer.from).getGameProfile().getName(), offer.quest)).toList();
    }

    /** Vale enquanto quem chamou continua no grupo com a mesma missão, no mesmo lugar. */
    private static boolean isValid(ServerPlayer player, Offer offer) {
        return offer.until >= player.server.getTickCount() && Parties.areMates(player.server, player.getUUID(), offer.from)
                && player.server.getPlayerList().getPlayer(offer.from) instanceof ServerPlayer host && open(host, offer.quest) != null;
    }

    public static void join(ServerPlayer player, String id) {
        Offer offer = OFFERS.getOrDefault(player.getUUID(), Map.of()).get(id);
        if (offer == null || !isValid(player, offer)) {
            Parties.tell(player, "quest_gone");
        } else if (Guild.acceptShared(player, offer.quest)) {
            OFFERS.get(player.getUUID()).remove(id);
            Parties.tell(player, "quest_joined", offer.quest.title());
            if (player.server.getPlayerList().getPlayer(offer.from) instanceof ServerPlayer host) {
                Parties.tell(host, "quest_mate", player.getDisplayName(), offer.quest.title());
            }
        }
    }

    public static void decline(ServerPlayer player, String id) {
        Map<String, Offer> mine = OFFERS.get(player.getUUID());
        if (mine != null) {
            mine.remove(id);
        }
    }
}
