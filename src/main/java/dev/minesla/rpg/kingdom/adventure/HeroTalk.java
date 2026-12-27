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

/** Conversas com aventureiros: negócios, dungeons, um favor, um duelo, o contrato por um dia e o que resta depois de uma briga. */
public final class HeroTalk {
    private static final int LINES = 2;
    /** Reputação de quem vence um duelo, uma vez por dia com cada um. */
    private static final int DUEL_RESPECT = 5;
    private static final int SPARED = 5;
    private static final int ROBBED = -15;

    private HeroTalk() {}

    private static String met(Hero hero) {
        return "met:" + hero.id();
    }

    /** Se o jogador já conversou com ele alguma vez. */
    static boolean knows(ServerPlayer player, Hero hero) {
        return Reputation.of(player).feat(met(hero)) > 0;
    }

    static MutableComponent voice(Hero hero, String line, Object... args) {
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
        if (adventurer.isAtMercyOf(player)) {
            mercy(player, adventurer);
            return;
        }
        Component text = isWronged(player, hero) ? voice(hero, "angry") : adventurer.state().task == Task.INJURED ? voice(hero, "injured")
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
        if (!mine && isWronged(player, hero)) {
            dialogue.choice("sorry", "", Component.translatable("hero.minesla.sorry", apology(hero)), Journey.get(player).coins() >= apology(hero));
            if (task != Task.INJURED) {
                dialogue.choice("duel", "", Component.translatable("hero.minesla.ask.duel"));
            }
            dialogue.open(player);
            return;
        }
        if (mine) {
            for (Order order : Order.values()) {
                dialogue.choice("order", order.id(), Component.translatable("hero.minesla.order." + order.id()), adventurer.order() != order);
            }
            dialogue.choice("dismiss", "", Component.translatable("hero.minesla.dismiss"));
        } else {
            dialogue.choice("doing", "", Component.translatable("hero.minesla.ask.doing"));
        }
        dialogue.choice("trade", "", Component.translatable("hero.minesla.ask.trade"));
        HeroTrade.Swap swap = HeroTrade.swap(player, adventurer);
        if (swap != null) {
            dialogue.choice("swap", "", swap.label(), HeroTrade.canSwap(player, swap));
        }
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
        adventurer.listen();
        boolean mine = player.getUUID().equals(AdventureData.of(player.serverLevel()).patrons.get(hero));
        if (adventurer.isAtMercyOf(player)) {
            decide(player, adventurer, action, detail);
            return;
        }
        if (!mine && isWronged(player, hero) && !action.equals("duel") && !action.equals("sorry")) {
            open(player, adventurer);
            return;
        }
        boolean injured = adventurer.state().task == Task.INJURED;
        switch (action) {
            case "doing" -> hall(player, adventurer, doing(adventurer.state()));
            case "sorry" -> {
                if (isWronged(player, hero) && Journey.get(player).coins() >= apology(hero)) {
                    Journey.change(player, before -> before.withCoins(-apology(hero)));
                    AdventureData.of(player.serverLevel()).pack(hero).coins += apology(hero);
                    forgive(player, hero);
                    hall(player, adventurer, voice(hero, "forgiven"));
                }
            }
            case "trade" -> {
                SpeechPayload.say(adventurer, voice(hero, "finds"));
                HeroTrade.open(player, adventurer);
            }
            case "buy", "sell" -> HeroTrade.trade(player, adventurer, action, detail);
            case "swap" -> {
                if (HeroTrade.doSwap(player, adventurer)) {
                    hall(player, adventurer, voice(hero, "sold"));
                }
            }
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

    // Ofensas e rendição

    private static int today(ServerPlayer player, Hero hero, String what) {
        return Journey.get(player).count(what + ":" + hero.id(), Journey.today(player));
    }

    /** Atacado hoje por este jogador, e ainda sem um pedido de desculpas. */
    static boolean isWronged(ServerPlayer player, Hero hero) {
        return today(player, hero, "wrong") > today(player, hero, "forgiven");
    }

    static void wrong(ServerPlayer player, Hero hero) {
        if (!isWronged(player, hero)) {
            mark(player, hero, "wrong");
        }
    }

    private static void forgive(ServerPlayer player, Hero hero) {
        if (isWronged(player, hero)) {
            mark(player, hero, "forgiven");
        }
    }

    /** Coroas para ele esquecer a briga antes do dia seguinte. */
    private static int apology(Hero hero) {
        return 20 + hero.level;
    }

    private static void mercy(ServerPlayer player, Adventurer adventurer) {
        Hero hero = adventurer.hero();
        Pack pack = AdventureData.of(player.serverLevel()).pack(hero);
        Dialogue dialogue = new Dialogue(adventurer, role(hero), voice(hero, "yield")).choice("spare", "", Component.translatable("hero.minesla.spare"));
        if (pack.coins > 0) {
            dialogue.choice("rob", "coins", Component.translatable("hero.minesla.rob_coins", pack.coins));
        }
        pack.goods().stream().limit(4).forEach(goods -> dialogue.choice("rob", goods.item(),
                Component.translatable("hero.minesla.rob", goods.count(), goods.stack().getHoverName())));
        dialogue.open(player);
    }

    /** O que fazer com quem se rendeu: poupar recupera o respeito perdido; tomar algo custa mais. */
    private static void decide(ServerPlayer player, Adventurer adventurer, String action, String detail) {
        Hero hero = adventurer.hero();
        AdventureData data = AdventureData.of(player.serverLevel());
        Pack pack = data.pack(hero);
        if (action.equals("spare")) {
            forgive(player, hero);
            if (once(player, hero, "spared")) {
                mark(player, hero, "spared");
                Reputation.add(player, hero.home, SPARED);
            }
            SpeechPayload.say(adventurer, voice(hero, "spared"));
        } else if (action.equals("rob")) {
            Goods goods = Goods.of(detail);
            if (detail.equals("coins") && pack.coins > 0) {
                int coins = pack.coins;
                pack.coins = 0;
                Journey.change(player, before -> before.withCoins(coins));
            } else if (goods != null && pack.lots(goods) > 0) {
                pack.take(goods);
                Bank.give(player, goods.stack().getItem(), goods.count());
            } else {
                return;
            }
            data.setDirty();
            Reputation.add(player, hero.home, ROBBED);
            SpeechPayload.say(adventurer, voice(hero, "robbed"));
        } else {
            mercy(player, adventurer);
            return;
        }
        adventurer.release();
        close(player);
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
