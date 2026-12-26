package dev.minesla.rpg.kingdom.adventure;

import dev.minesla.rpg.dungeon.DungeonTheme;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.adventure.Adventurer.Order;
import dev.minesla.rpg.kingdom.adventure.Journeyer.Task;
import dev.minesla.rpg.kingdom.atlas.Discoveries;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.fame.Title;
import dev.minesla.rpg.kingdom.guild.Guild;
import dev.minesla.rpg.kingdom.guild.Quest;
import dev.minesla.rpg.kingdom.people.Dialogue;
import dev.minesla.rpg.kingdom.trade.Bank;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.network.DialoguePayload;
import dev.minesla.rpg.network.SpeechPayload;
import dev.minesla.rpg.registry.ModAttachments;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/** Conversas com aventureiros: comprar achados, dungeons, um favor, um duelo e o contrato por um dia. */
public final class HeroTalk {
    /** O que um aventureiro vende, conforme o nível: item, quantidade e preço. */
    private record Find(String item, int count, int price, int level) {
        private ItemStack stack() {
            ItemStack stack = Hero.item(item);
            stack.setCount(count);
            return stack;
        }
    }

    private static final List<Find> FINDS = List.of(
            new Find("minecraft:arrow", 32, 40, 0), new Find("minecraft:cooked_beef", 12, 50, 0), new Find("minecraft:torch", 32, 30, 0),
            new Find("minecraft:iron_ingot", 8, 70, 0), new Find("minecraft:ender_pearl", 2, 90, 0), new Find("mithril_ingot", 2, 180, 20),
            new Find("mana_crystal", 3, 180, 20), new Find("minecraft:golden_apple", 1, 160, 20), new Find("minecraft:diamond", 2, 320, 40),
            new Find("orichalcum_ingot", 2, 380, 40), new Find("minecraft:experience_bottle", 12, 200, 40), new Find("minecraft:blaze_rod", 4, 260, 80),
            new Find("ember_crystal", 3, 480, 80), new Find("infernite_ingot", 2, 620, 100), new Find("sangrite_ingot", 2, 620, 100),
            new Find("arcane_core", 1, 700, 100), new Find("voidite_ingot", 2, 950, 170), new Find("star_crystal", 2, 950, 170),
            new Find("astralite_ingot", 2, 1100, 170), new Find("minecraft:netherite_scrap", 1, 1200, 170),
            new Find("minecraft:totem_of_undying", 1, 1800, 220), new Find("minecraft:enchanted_golden_apple", 1, 2600, 220));
    private static final int FOR_SALE = 3;
    private static final int LINES = 2;
    /** Reputação de quem vence um duelo, uma vez por dia com cada um. */
    private static final int DUEL_RESPECT = 5;

    private HeroTalk() {}

    private static String met(Hero hero) {
        return "met:" + hero.id();
    }

    /** Se o jogador já conversou com ele alguma vez. */
    static boolean knows(ServerPlayer player, Hero hero) {
        return Reputation.of(player).feat(met(hero)) > 0;
    }

    private static MutableComponent voice(Hero hero, String line, Object... args) {
        return Component.translatable("hero.minesla." + hero.manner.id() + "." + line, args);
    }

    private static boolean once(ServerPlayer player, Hero hero, String what) {
        return Journey.get(player).count(what + ":" + hero.id(), Journey.today(player)) == 0;
    }

    private static void mark(ServerPlayer player, Hero hero, String what) {
        Journey.change(player, before -> before.counted(what + ":" + hero.id(), 1, Journey.today(player)));
    }

    static void open(ServerPlayer player, Adventurer adventurer) {
        Hero hero = adventurer.hero();
        boolean first = !knows(player, hero);
        if (first) {
            Reputation.feat(player, met(hero), 1);
        }
        AdventureData data = AdventureData.of(player.serverLevel());
        Component text = adventurer.state().task == Task.INJURED ? voice(hero, "injured")
                : player.getUUID().equals(data.patrons.get(hero)) ? voice(hero, "hired")
                : adventurer.state().quarry.startsWith(player.getUUID() + "/") ? voice(hero, "rival")
                : first ? Component.translatable("hero.minesla.bio." + hero.id()) : voice(hero, "greet." + player.getRandom().nextInt(LINES));
        hall(player, adventurer, text);
    }

    private static Component role(Hero hero) {
        return Component.translatable("hero.minesla.role", hero.style.displayName(), hero.rank().displayName());
    }

    private static void hall(ServerPlayer player, Adventurer adventurer, Component text) {
        Hero hero = adventurer.hero();
        Task task = adventurer.state().task;
        boolean mine = player.getUUID().equals(AdventureData.of(player.serverLevel()).patrons.get(hero));
        Dialogue dialogue = new Dialogue(adventurer, role(hero), text);
        if (mine) {
            for (Order order : Order.values()) {
                dialogue.choice("order", order.id(), Component.translatable("hero.minesla.order." + order.id()), adventurer.order() != order);
            }
            dialogue.choice("dismiss", "", Component.translatable("hero.minesla.dismiss"));
        } else {
            dialogue.choice("doing", "", Component.translatable("hero.minesla.ask.doing"));
        }
        dialogue.choice("finds", "", Component.translatable("hero.minesla.ask.finds"));
        if (task == Task.INJURED) {
            dialogue.open(player);
            return;
        }
        dialogue.choice("dungeon", "", Component.translatable("hero.minesla.ask.dungeon"), once(player, hero, "tip"));
        if (!mine) {
            dialogue.choice("favor", "", Component.translatable("hero.minesla.ask.favor"), once(player, hero, "favor"));
            dialogue.choice("duel", "", Component.translatable("hero.minesla.ask.duel"));
            dialogue.choice("hire", "", Component.translatable("hero.minesla.ask.hire", hero.price()), task != Task.HIRED && task != Task.HUNTING);
        }
        dialogue.open(player);
    }

    public static void act(ServerPlayer player, Adventurer adventurer, String action, String detail) {
        Hero hero = adventurer.hero();
        if (hero == null || !adventurer.isAlive() || adventurer.getTarget() != null || adventurer.isDueling()) {
            return;
        }
        boolean mine = player.getUUID().equals(AdventureData.of(player.serverLevel()).patrons.get(hero));
        boolean injured = adventurer.state().task == Task.INJURED;
        switch (action) {
            case "doing" -> hall(player, adventurer, doing(adventurer.state()));
            case "finds" -> finds(player, adventurer, voice(hero, "finds"));
            case "buy" -> buy(player, adventurer, detail);
            case "order" -> {
                if (mine) {
                    for (Order order : Order.values()) {
                        if (order.id().equals(detail)) {
                            adventurer.command(order);
                            SpeechPayload.say(adventurer, voice(hero, "order"));
                            close(player);
                        }
                    }
                }
            }
            case "dismiss" -> {
                if (mine) {
                    Adventures.release(player.serverLevel(), hero, false);
                    SpeechPayload.say(adventurer, voice(hero, "farewell"));
                    close(player);
                }
            }
            case "dungeon" -> {
                if (!injured) {
                    tip(player, adventurer);
                }
            }
            case "favor" -> {
                if (!injured && !mine) {
                    favor(player, adventurer);
                }
            }
            case "duel" -> {
                if (!injured && !mine && !player.isCreative()) {
                    close(player);
                    adventurer.duel(player);
                }
            }
            case "hire" -> {
                if (!injured && !mine) {
                    hire(player, adventurer);
                }
            }
            default -> open(player, adventurer);
        }
    }

    /** Fecha a conversa no cliente. */
    private static void close(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, DialoguePayload.CLOSE);
    }

    /** O que a simulação diz que ele está fazendo, em uma frase. */
    static Component doing(Journeyer state) {
        return Component.translatable("doing.minesla." + state.task.id(), Component.translatable(state.goal.isEmpty() ? "wild.minesla.nevaria" : state.goal));
    }

    // Achados

    private static List<Integer> fitting(int owner) {
        List<Integer> options = new ArrayList<>();
        for (int i = 0; i < FINDS.size(); i++) {
            int level = FINDS.get(i).level;
            if (level <= owner && level >= owner * 0.35 - 20) {
                options.add(i);
            }
        }
        return options;
    }

    /** O que alguém daquele nível levava na bolsa. */
    static ItemStack find(int level, RandomSource random) {
        List<Integer> options = fitting(level);
        return FINDS.get(options.get(random.nextInt(options.size()))).stack();
    }

    /** Os achados de hoje. Os de aventureiros fortes são melhores. */
    static List<Integer> today(ServerPlayer player, Hero hero) {
        List<Integer> options = fitting(hero.level);
        Collections.shuffle(options, new Random(Journey.today(player) * 131 + hero.ordinal()));
        return options.subList(0, Math.min(FOR_SALE, options.size()));
    }

    /** Nomes da tabela que não existem no jogo. Deve ser sempre vazia. */
    public static List<String> missingFinds() {
        return FINDS.stream().filter(find -> find.stack().isEmpty()).map(Find::item).toList();
    }

    private static void finds(ServerPlayer player, Adventurer adventurer, Component text) {
        Hero hero = adventurer.hero();
        Dialogue dialogue = new Dialogue(adventurer, role(hero), text);
        for (int index : today(player, hero)) {
            Find find = FINDS.get(index);
            dialogue.choice("buy", String.valueOf(index), Component.translatable("hero.minesla.buy", find.count, find.stack().getHoverName(), find.price),
                    once(player, hero, "find" + index) && Journey.get(player).coins() >= find.price);
        }
        dialogue.choice("back", "", Component.translatable("hero.minesla.back")).open(player);
    }

    private static void buy(ServerPlayer player, Adventurer adventurer, String detail) {
        Hero hero = adventurer.hero();
        int index = detail.matches("\\d{1,2}") ? Integer.parseInt(detail) : -1;
        if (!today(player, hero).contains(index) || !once(player, hero, "find" + index) || Journey.get(player).coins() < FINDS.get(index).price) {
            return;
        }
        Find find = FINDS.get(index);
        mark(player, hero, "find" + index);
        Journey.change(player, before -> before.withCoins(-find.price));
        Bank.give(player, find.stack().getItem(), find.count);
        player.playNotifySound(SoundEvents.VILLAGER_TRADE, SoundSource.PLAYERS, 0.8F, 1);
        finds(player, adventurer, voice(hero, "sold"));
    }

    // Dungeons

    /** Marca no Atlas a dungeon mais próxima que o jogador ainda não conhece. */
    private static void tip(ServerPlayer player, Adventurer adventurer) {
        Hero hero = adventurer.hero();
        if (!once(player, hero, "tip")) {
            return;
        }
        Discoveries known = player.getData(ModAttachments.DISCOVERIES);
        RandomSource random = RandomSource.create(Journey.today(player) + hero.ordinal());
        Realm.Place place = Adventures.life(player.serverLevel()).realm().dungeon(adventurer.getX(), adventurer.getZ(), random);
        DungeonTheme theme = place == null ? null : Arrays.stream(DungeonTheme.values())
                .filter(each -> place.name().endsWith("." + each.getSerializedName())).findFirst().orElse(null);
        if (theme == null || known.dungeons().stream().anyMatch(each -> Math.abs(each.x() - place.x()) < 100 && Math.abs(each.z() - place.z()) < 100)) {
            hall(player, adventurer, voice(hero, "no_dungeon"));
            return;
        }
        mark(player, hero, "tip");
        player.setData(ModAttachments.DISCOVERIES, known.with(new Discoveries.Dungeon(theme, Level.OVERWORLD, place.x(), place.z())));
        hall(player, adventurer, voice(hero, "dungeon", theme.displayName(), place.x(), place.z()));
    }

    // Favores

    private static void favor(ServerPlayer player, Adventurer adventurer) {
        Hero hero = adventurer.hero();
        Journey journey = Journey.get(player);
        if (!once(player, hero, "favor") || journey.quests().stream().filter(quest -> !quest.isTrial() && !quest.isStory()).count() >= Journey.MAX_QUESTS) {
            hall(player, adventurer, voice(hero, "no_favor"));
            return;
        }
        ServerLevel level = player.serverLevel();
        Site site = KingdomMap.sites(level).stream().filter(each -> each.country() == hero.home)
                .min(Comparator.comparingDouble(each -> each.distance(adventurer.getBlockX(), adventurer.getBlockZ()))).orElse(null);
        Quest quest = site == null ? null : Guild.favor(player, site, hero.rank().ordinal());
        if (quest == null) {
            hall(player, adventurer, voice(hero, "no_favor"));
            return;
        }
        mark(player, hero, "favor");
        Journey.change(player, before -> before.with(quest));
        hall(player, adventurer, voice(hero, "favor", quest.title(), quest.description()));
    }

    // Duelo

    static void duelEnded(ServerPlayer player, Adventurer adventurer, boolean playerWon) {
        Hero hero = adventurer.hero();
        player.sendSystemMessage(Component.translatable(playerWon ? "message.minesla.duel_won" : "message.minesla.duel_lost", hero.fullName)
                .withStyle(playerWon ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        player.playNotifySound(playerWon ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.7F, 1);
        if (playerWon && once(player, hero, "duel")) {
            mark(player, hero, "duel");
            Journey.change(player, before -> before.withCoins(20 + hero.level));
            Reputation.add(player, hero.home, DUEL_RESPECT);
            AdventureData.of(player.serverLevel()).tell(Journey.today(player), "duel", player.getGameProfile().getName(), hero.fullName);
        }
    }

    // Contrato

    private static void hire(ServerPlayer player, Adventurer adventurer) {
        Hero hero = adventurer.hero();
        AdventureData data = AdventureData.of(player.serverLevel());
        Journeyer state = adventurer.state();
        String refusal = state.task == Task.HUNTING || !state.quarry.isEmpty() ? "refuse_rival" : Reputation.of(player).wantedIn() >= Title.WANTED_IN ? "refuse_wanted"
                : data.hiredBy(player.getUUID()) != null || data.patrons.containsKey(hero) ? "refuse_busy"
                : Journey.get(player).coins() < hero.price() ? "refuse_poor" : null;
        if (refusal != null) {
            hall(player, adventurer, voice(hero, refusal));
            return;
        }
        Journey.change(player, before -> before.withCoins(-hero.price()));
        data.patrons.put(hero, player.getUUID());
        state.stay(Task.HIRED, Life.DAY);
        data.setDirty();
        adventurer.command(Order.FOLLOW);
        player.playNotifySound(SoundEvents.VILLAGER_CELEBRATE, SoundSource.PLAYERS, 0.8F, 1);
        hall(player, adventurer, voice(hero, "join"));
    }
}
