package dev.minesla.rpg.kingdom.guild;

import dev.minesla.rpg.dungeon.quest.SealBreakerItem;
import dev.minesla.rpg.enchant.EnchantBooks;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.adventure.Contracts;
import dev.minesla.rpg.kingdom.border.BorderData;
import dev.minesla.rpg.kingdom.border.Wars;
import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.city.Landmark;
import dev.minesla.rpg.kingdom.city.ShopKind;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.fame.Title;
import dev.minesla.rpg.kingdom.people.Job;
import dev.minesla.rpg.kingdom.people.Resident;
import dev.minesla.rpg.kingdom.people.Residents;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.party.SharedQuests;
import dev.minesla.rpg.stats.StatService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** As regras do balcão da guilda: o que é oferecido, aceitar, entregar, desistir e subir de rank. */
public final class Guild {
    public static final int OFFERS = 3;
    public static final int REWARDS_PER_DAY = 6;

    /** Contratos de caça cumpridos na vida toda. */
    public static final String CONTRACTS = "contracts";
    /** A semana em que o jogador pegou a última caçada lendária. */
    private static final String LEGEND_WEEK = "legend_week";

    private Guild() {}

    /** As missões de hoje daquele balcão. Dependem só do dia, da guilda e do rank, então reabrir a tela não muda nada. */
    public static List<Quest> offers(ServerPlayer player, Resident clerk) {
        Journey journey = Journey.get(player);
        long day = Journey.today(player);
        Country country = clerk.site().country();
        List<String> pool = new ArrayList<>();
        for (Map.Entry<String, QuestDef> entry : QuestDef.all().entrySet()) {
            QuestDef def = entry.getValue();
            if (def.isPosted() && def.rank().ordinal() <= journey.rank() && def.country().orElse(country) == country
                    && (def.type() != QuestType.LEGEND || journey.fame().feat(LEGEND_WEEK) != week(day))) {
                pool.add(entry.getKey());
            }
        }
        RandomSource random = RandomSource.create(clerk.site().seed() + clerk.id() * 31L + day * 7919);
        List<Quest> offers = new ArrayList<>();
        for (int i = 0; i < OFFERS && !pool.isEmpty(); i++) {
            // A primeira é sempre do rank do jogador, se houver.
            List<String> best = i > 0 ? pool : pool.stream().filter(id -> QuestDef.get(id).rank().ordinal() == journey.rank()).toList();
            String id = (best.isEmpty() ? pool : best).get(random.nextInt(best.isEmpty() ? pool.size() : best.size()));
            pool.remove(id);
            boolean open = journey.quests().stream().anyMatch(quest -> quest.id().equals(id));
            if (!open && journey.count(taken(clerk, id), day) == 0) {
                Quest quest = prepare(player, clerk, id, RandomSource.create(random.nextLong()));
                if (quest != null) {
                    offers.add(quest);
                }
            }
        }
        offers.addAll(contracts(player, clerk));
        offers.addAll(dungeons(player, clerk));
        offers.addAll(wars(player, clerk));
        return offers;
    }

    /** Em guerra, até duas missões para ajudar o país; depois de perder uma, até duas para reerguê-lo. */
    private static List<Quest> wars(ServerPlayer player, Resident clerk) {
        Journey journey = Journey.get(player);
        long day = Journey.today(player);
        Country country = clerk.site().country();
        BorderData data = BorderData.of(player.serverLevel());
        String wanted = data.war() != null && data.war().involves(country) ? "front" : data.isRebuilding(country) ? "rebuild" : "none";
        List<String> pool = new ArrayList<>();
        QuestDef.all().forEach((id, def) -> {
            if (def.war().equals(wanted) && def.rank().ordinal() <= journey.rank() && find(player, id).isEmpty() && journey.count(taken(clerk, id), day) == 0) {
                pool.add(id);
            }
        });
        java.util.Collections.shuffle(pool, new java.util.Random(clerk.site().seed() + clerk.id() * 53L + day * 32452843));
        List<Quest> offers = new ArrayList<>();
        for (String id : pool.subList(0, Math.min(pool.size(), 2))) {
            Quest quest = prepare(player, clerk, id, RandomSource.create(day * 41 + id.hashCode() + clerk.id()));
            if (quest != null) {
                offers.add(quest);
            }
        }
        return offers;
    }

    /** Os contratos de caça de hoje: três na sede, que ficam com os mais difíceis, e um em cada uma das outras. */
    private static List<Quest> contracts(ServerPlayer player, Resident clerk) {
        Journey journey = Journey.get(player);
        long day = Journey.today(player);
        boolean main = isMain(clerk);
        List<String> pool = new ArrayList<>();
        QuestDef.all().forEach((id, def) -> {
            if (def.contract() && def.rank().ordinal() <= journey.rank() && def.country().orElse(clerk.site().country()) == clerk.site().country()
                    && (main || def.rank().ordinal() <= GuildRank.B.ordinal()) && Contracts.isOpen(player.serverLevel(), def)) {
                pool.add(id);
            }
        });
        java.util.Collections.shuffle(pool, new java.util.Random(clerk.site().seed() + clerk.id() * 77L + day * 104729));
        if (main) {
            pool.sort(java.util.Comparator.comparingInt(id -> -QuestDef.get(id).rank().ordinal()));
        }
        List<Quest> offers = new ArrayList<>();
        for (String id : pool.subList(0, Math.min(pool.size(), main ? 3 : 1))) {
            if (find(player, id).isEmpty() && journey.count(taken(clerk, id), day) == 0) {
                Quest quest = prepare(player, clerk, id, RandomSource.create(day * 31 + id.hashCode()));
                if (quest != null) {
                    offers.add(quest);
                }
            }
        }
        return offers;
    }

    /** As dungeons de hoje: uma por balcão e duas na sede, do rank do jogador ou do anterior. Não há nenhuma para o rank F. */
    private static List<Quest> dungeons(ServerPlayer player, Resident clerk) {
        Journey journey = Journey.get(player);
        long day = Journey.today(player);
        List<String> pool = new ArrayList<>();
        QuestDef.all().forEach((id, def) -> {
            if (def.type() == QuestType.DUNGEON && def.rank().ordinal() <= journey.rank() && def.rank().ordinal() >= journey.rank() - 1) {
                pool.add(id);
            }
        });
        java.util.Collections.shuffle(pool, new java.util.Random(clerk.site().seed() + clerk.id() * 131L + day * 15485863));
        // As do próprio rank vêm antes.
        pool.sort(java.util.Comparator.comparingInt(id -> -QuestDef.get(id).rank().ordinal()));
        List<Quest> offers = new ArrayList<>();
        for (String id : pool.subList(0, Math.min(pool.size(), isMain(clerk) ? 2 : 1))) {
            if (find(player, id).isEmpty() && journey.count(taken(clerk, id), day) == 0) {
                offers.add(prepare(player, clerk, id, RandomSource.create(day * 37 + id.hashCode() + clerk.id())));
            }
        }
        return offers;
    }

    /** A missão de uma dungeon em um lugar escolhido, para os testes e o comando. */
    public static Quest dungeon(ServerPlayer player, String theme, int x, int z) {
        Site site = KingdomMap.sites(player.server.overworld()).getFirst();
        Resident clerk = Residents.of(site).stream().filter(person -> person.job() == Job.CLERK).findFirst().orElseThrow();
        return prepare(player, clerk, "dungeon_" + theme, player.getRandom()).at(x, z);
    }

    /** Se é o balcão da sede: a guilda do centro da capital. */
    private static boolean isMain(Resident clerk) {
        return clerk.site().isCapital() && CityPlan.of(clerk.site()).lots().stream().anyMatch(lot -> lot.landmark() == Landmark.GUILD_HQ
                && lot.at(CityPlan.of(clerk.site()), (lot.width() - 1) / 2, 1, lot.depth() - 5).equals(clerk.work()));
    }

    /** Uma missão comum pedida por um aventureiro, paga em qualquer guilda do país dele. */
    public static Quest favor(ServerPlayer player, Site site, int rank) {
        Journey journey = Journey.get(player);
        Resident clerk = Residents.of(site).stream().filter(person -> person.job() == Job.CLERK).findFirst().orElseThrow();
        int limit = Math.min(rank, journey.rank());
        List<String> pool = new ArrayList<>(QuestDef.all().entrySet().stream().filter(entry -> entry.getValue().isPosted()
                && entry.getValue().type() != QuestType.LEGEND && entry.getValue().rank().ordinal() <= limit && entry.getValue().rank().ordinal() >= limit - 2
                && entry.getValue().country().orElse(site.country()) == site.country() && find(player, entry.getKey()).isEmpty())
                .map(Map.Entry::getKey).toList());
        return pool.isEmpty() ? null : prepare(player, clerk, pool.get(player.getRandom().nextInt(pool.size())), player.getRandom());
    }

    /** Semana do jogo, contada a partir de 1. */
    private static int week(long day) {
        return (int) (day / 7) + 1;
    }

    private static String taken(Resident clerk, String id) {
        return taken(clerk.key(), id);
    }

    private static String taken(String clerk, String id) {
        return "q:" + clerk + ":" + id;
    }

    /** O teste que o jogador já pode fazer, ou {@code null}. */
    public static String trial(ServerPlayer player, Country country) {
        Journey journey = Journey.get(player);
        GuildRank next = journey.guildRank().next();
        if (next == null || journey.points() < next.points || journey.quests().stream().anyMatch(Quest::isTrial)) {
            return null;
        }
        return QuestDef.trials().stream().filter(id -> QuestDef.get(id).rank() == next)
                .min(java.util.Comparator.comparing((String id) -> QuestDef.get(id).country().orElse(null) != country)).orElse(null);
    }

    /** Uma missão pronta para ser aceita: escolhe o lugar e quem recebe. {@code null} se não houver nenhum. */
    public static Quest prepare(ServerPlayer player, Resident clerk, String id, RandomSource random) {
        QuestDef def = QuestDef.get(id);
        Site site = clerk.site();
        BlockPos where = null;
        String place = "";
        if (def.type() == QuestType.PARCEL) {
            Resident receiver = receiver(player, def, clerk, random);
            if (receiver == null) {
                return null;
            }
            where = receiver.work();
            place = receiver.key();
        } else if (def.type().isStaged()) {
            int reach = site.size() / 2 + (def.type() == QuestType.TRIAL ? 110 : 160 + random.nextInt(140) + 90 * def.rank().ordinal());
            if (def.place().equals("abroad") || !site.country().isLand()) {
                List<Site> abroad = KingdomMap.sites(player.server.overworld()).stream().filter(other -> other.country() != clerk.site().country()).toList();
                site = abroad.isEmpty() ? site : abroad.get(random.nextInt(abroad.size()));
                reach = site.size() / 2 + 260;
            }
            where = KingdomMap.of(player.server.overworld()).wild(player.server.overworld(), site, reach, random);
            place = site.key();
        }
        return new Quest(id, def.type(), def.rank().ordinal(), clerk.key(), where != null, where == null ? 0 : where.getX(),
                where == null ? 0 : where.getZ(), place, 0, def.needed(), def.basePoints(), def.baseCoins(), 0);
    }

    private static Resident receiver(ServerPlayer player, QuestDef def, Resident clerk, RandomSource random) {
        Site site = clerk.site();
        if (def.place().equals("town")) {
            List<Site> others = KingdomMap.sites(player.server.overworld()).stream()
                    .filter(other -> other.country() == clerk.site().country() && !other.equals(clerk.site())).toList();
            if (others.isEmpty()) {
                return null;
            }
            site = others.get(random.nextInt(others.size()));
        }
        if (def.place().equals("abroad")) {
            List<Site> others = KingdomMap.sites(player.server.overworld()).stream().filter(other -> other.country() != clerk.site().country()).toList();
            if (others.isEmpty()) {
                return null;
            }
            site = others.get(random.nextInt(others.size()));
        }
        ShopKind kind = null;
        for (ShopKind each : ShopKind.values()) {
            kind = def.place().equals("shop:" + each.id()) ? each : kind;
        }
        ShopKind wanted = kind;
        List<Resident> options = Residents.of(site).stream().filter(person -> person.id() != clerk.id() && (def.place().startsWith("shop")
                ? person.job() == Job.SHOPKEEPER && (wanted == null || person.shop() == wanted) : person.job() == Job.CLERK)).toList();
        return options.isEmpty() ? null : options.get(random.nextInt(options.size()));
    }

    public static void accept(ServerPlayer player, Resident clerk, String id) {
        Journey journey = Journey.get(player);
        if (id.equals(trial(player, clerk.site().country()))) {
            Quest quest = prepare(player, clerk, id, player.getRandom());
            if (quest != null) {
                Journey.change(player, before -> before.with(quest));
                note(player, Component.translatable("message.minesla.trial_accepted", quest.title(), QuestDef.get(id).minutes()));
            }
            return;
        }
        if (journey.quests().stream().filter(quest -> !quest.isTrial() && !quest.isStory()).count() >= Journey.MAX_QUESTS) {
            note(player, Component.translatable("message.minesla.too_many_quests", Journey.MAX_QUESTS));
            return;
        }
        offers(player, clerk).stream().filter(quest -> quest.id().equals(id)).findFirst().ifPresent(quest -> {
            Journey.change(player, before -> before.with(quest).counted(taken(clerk, id), 1, Journey.today(player)));
            if (Contracts.isContract(quest)) {
                Contracts.accepted(player, quest);
            }
            if (quest.type() == QuestType.LEGEND) {
                Reputation.feat(player, LEGEND_WEEK, week(Journey.today(player)));
            }
            player.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, 1);
        });
    }

    /** Entra na missão de um amigo do grupo, do começo. Vale qualquer rank, porque só o teste, que é sozinho, faz alguém subir. */
    public static boolean acceptShared(ServerPlayer player, Quest quest) {
        Journey journey = Journey.get(player);
        long day = Journey.today(player);
        QuestDef def = QuestDef.get(quest.id());
        boolean legend = quest.type() == QuestType.LEGEND;
        String problem = def == null || find(player, quest.id()).isPresent() || def.contract() && !Contracts.isOpen(player.server.overworld(), def) ? "quest_gone"
                : journey.count(taken(quest.giver(), quest.id()), day) > 0 || legend && journey.fame().feat(LEGEND_WEEK) == week(day) ? "quest_repeated"
                : journey.quests().stream().filter(open -> !open.isTrial() && !open.isStory()).count() >= Journey.MAX_QUESTS ? "quest_no_room" : null;
        if (problem != null) {
            player.sendSystemMessage(Component.translatable("message.minesla.party." + problem, Journey.MAX_QUESTS).withStyle(ChatFormatting.GRAY));
            return false;
        }
        Journey.change(player, before -> before.with(quest.withProgress(0)).counted(taken(quest.giver(), quest.id()), 1, day));
        if (legend) {
            Reputation.feat(player, LEGEND_WEEK, week(day));
        }
        player.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, 1);
        return true;
    }

    /** Muda o lugar de uma missão, sempre perto da mesma cidade, quando o de antes já foi usado por outra pessoa. */
    public static void moveElsewhere(ServerPlayer player, Quest quest) {
        ServerLevel level = player.server.overworld();
        KingdomMap.sites(level).stream().filter(site -> quest.place().equals(site.key())).findFirst().ifPresent(site -> {
            RandomSource random = player.getRandom();
            BlockPos next = KingdomMap.of(level).wild(level, site, site.size() / 2 + 160 + random.nextInt(140) + 90 * quest.rank(), random);
            Journey.change(player, before -> before.replace(quest, quest.at(next.getX(), next.getZ())));
            player.sendSystemMessage(Component.translatable("message.minesla.dungeon.moved", quest.title(), Component.keybind("key.minesla.quests")).withStyle(ChatFormatting.YELLOW));
        });
    }

    public static void abandon(ServerPlayer player, String id) {
        find(player, id).ifPresent(quest -> {
            Journey.change(player, before -> before.without(quest));
            QuestScenes.cancel(player, quest);
        });
    }

    public static java.util.Optional<Quest> find(ServerPlayer player, String id) {
        return Journey.get(player).quests().stream().filter(quest -> quest.id().equals(id)).findFirst();
    }

    /** Se o balcão já pode pagar. */
    public static boolean isReady(ServerPlayer player, Quest quest) {
        QuestDef def = QuestDef.get(quest.id());
        return def != null && (quest.type() == QuestType.DELIVER ? held(player, def) >= def.count() : quest.isDone());
    }

    public static void deliver(ServerPlayer player, Quest quest) {
        advance(player, quest, 1);
    }

    /** Como {@link #deliver}, e vale também para os amigos do grupo que estão perto com a mesma missão. */
    public static void deliverTogether(ServerPlayer player, Quest quest) {
        List<ServerPlayer> partners = SharedQuests.partners(player, quest);
        advance(player, quest, 1);
        partners.forEach(mate -> advance(mate, Objects.requireNonNull(SharedQuests.open(mate, quest)), 1));
    }

    /** Entrega em qualquer guilda do mesmo reino. */
    public static void claim(ServerPlayer player, Resident clerk, String id) {
        Quest quest = find(player, id).orElse(null);
        QuestDef def = QuestDef.get(id);
        if (quest == null || def == null || def.story() > 0 || !quest.giver().startsWith(clerk.site().country().id() + ":")) {
            return;
        }
        long day = Journey.today(player);
        String rewards = "r:" + clerk.site().country().id();
        if (!quest.isTrial() && Journey.get(player).count(rewards, day) >= REWARDS_PER_DAY) {
            note(player, Component.translatable("message.minesla.no_more_rewards", REWARDS_PER_DAY));
            return;
        }
        if (quest.type() == QuestType.DELIVER) {
            if (held(player, def) < def.count()) {
                note(player, Component.translatable("message.minesla.missing_items"));
                return;
            }
            take(player, def);
        } else if (!quest.isDone()) {
            return;
        }
        if (quest.isTrial()) {
            promote(player, quest);
            return;
        }
        Journey.change(player, before -> before.counted(rewards, 1, day));
        pay(player, quest, clerk.site().country());
        if (def.war().equals("front")) {
            Wars.helped(player, clerk.site().country());
        }
        int xp = StatService.scaled(quest.guildRank().questXp);
        StatService.addXp(player, xp);
        player.sendSystemMessage(Component.translatable("message.minesla.quest_xp", xp).withStyle(ChatFormatting.AQUA));
    }

    /** Um quebra-selos, no máximo do rank do jogador. */
    public static void buyBreaker(ServerPlayer player, String name) {
        for (GuildRank rank : GuildRank.values()) {
            int price = SealBreakerItem.price(rank);
            if (rank.name().equals(name) && price > 0 && rank.ordinal() <= Journey.get(player).rank() && Journey.get(player).coins() >= price) {
                Journey.change(player, before -> before.withCoins(-price));
                player.getInventory().placeItemBackInInventory(SealBreakerItem.of(rank));
                player.playNotifySound(SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1, 1.2F);
            }
        }
    }

    /** Tira a missão da lista e paga Coroas, pontos de guilda e reputação. */
    public static void pay(ServerPlayer player, Quest quest, Country country) {
        GuildRank rank = Journey.get(player).guildRank();
        int coins = quest.coins() * (100 + rank.extraCoins) / 100;
        Journey.change(player, before -> before.without(quest).withCoins(coins).withPoints(quest.points()));
        Reputation.add(player, country, Reputation.forQuest(quest.rank()));
        player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.5F);
        player.sendSystemMessage(Component.translatable("message.minesla.quest_paid", quest.title(), coins, quest.points())
                .withStyle(ChatFormatting.GOLD));
        EnchantBooks.reward(player, quest.rank());
        QuestDef def = QuestDef.get(quest.id());
        if (def != null && def.contract()) {
            int done = Reputation.of(player).feat(CONTRACTS) + 1;
            Reputation.feat(player, CONTRACTS, done);
            if (done >= Title.CONTRACTS) {
                Reputation.earn(player, Title.BOUNTY_HUNTER);
            }
        }
        GuildRank next = rank.next();
        if (next != null && Journey.get(player).points() >= next.points && Journey.get(player).points() - quest.points() < next.points) {
            player.sendSystemMessage(Component.translatable("message.minesla.trial_ready", next.displayName()).withStyle(ChatFormatting.AQUA));
        }
    }

    private static void promote(ServerPlayer player, Quest quest) {
        GuildRank reached = quest.guildRank();
        Journey.change(player, before -> before.without(quest).withRank(reached));
        player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 15));
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("message.minesla.rank_up.bonus", reached.bonus,
                reached.extraCoins)));
        player.connection.send(new ClientboundSetTitleTextPacket(
                Component.translatable("message.minesla.rank_up", reached.displayName()).withStyle(ChatFormatting.GOLD)));
        player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 1);
    }

    public static int held(net.minecraft.world.entity.player.Player player, QuestDef def) {
        int total = 0;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (def.matches(inventory.getItem(i))) {
                total += inventory.getItem(i).getCount();
            }
        }
        return total;
    }

    public static void take(ServerPlayer player, QuestDef def) {
        int left = def.count();
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize() && left > 0; i++) {
            ItemStack stack = inventory.getItem(i);
            if (def.matches(stack)) {
                int amount = Math.min(left, stack.getCount());
                stack.shrink(amount);
                left -= amount;
            }
        }
    }

    /** Soma o progresso e avisa. */
    static void advance(ServerPlayer player, Quest quest, int amount) {
        Quest updated = quest.withProgress(quest.progress() + amount);
        if (updated.progress() == quest.progress()) {
            return;
        }
        Journey.change(player, before -> before.replace(quest, updated));
        if (updated.isDone()) {
            player.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1, 1.4F);
            player.sendSystemMessage(Component.translatable("message.minesla.quest_done", quest.title()).withStyle(ChatFormatting.GREEN));
        } else {
            note(player, Component.translatable("message.minesla.quest_progress", quest.title(), updated.progress(), quest.needed()));
        }
    }

    static void note(ServerPlayer player, Component text) {
        player.displayClientMessage(text, true);
    }
}
