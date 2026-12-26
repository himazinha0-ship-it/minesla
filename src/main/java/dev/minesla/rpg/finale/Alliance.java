package dev.minesla.rpg.finale;

import dev.minesla.rpg.kingdom.travel.Arrival;
import dev.minesla.rpg.artifact.Artifacts;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.adventure.AdventureData;
import dev.minesla.rpg.kingdom.border.BorderData;
import dev.minesla.rpg.kingdom.border.War;
import dev.minesla.rpg.kingdom.border.Wars;
import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.fame.Standing;
import dev.minesla.rpg.kingdom.fame.Title;
import dev.minesla.rpg.kingdom.festival.Festival;
import dev.minesla.rpg.kingdom.guild.Guild;
import dev.minesla.rpg.kingdom.guild.GuildRank;
import dev.minesla.rpg.kingdom.guild.Quest;
import dev.minesla.rpg.kingdom.people.Citizen;
import dev.minesla.rpg.kingdom.people.Dialogue;
import dev.minesla.rpg.kingdom.people.Job;
import dev.minesla.rpg.kingdom.people.Resident;
import dev.minesla.rpg.kingdom.people.Residents;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.network.MarkersPayload.Icon;
import dev.minesla.rpg.network.MarkersPayload.Mark;
import dev.minesla.rpg.registry.ModItems;
import dev.minesla.rpg.stats.StatService;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/**
 * A história de unir os seis reis: Orin conta da escuridão, Rubra é a primeira, os quatro do mundo normal vêm em qualquer ordem e tudo termina
 * de volta no trono de Orin. Quem aceitou não volta atrás. Guardado como feitos em {@link dev.minesla.rpg.kingdom.fame.Fame}.
 */
public final class Alliance {
    public static final int FIRST_COINS = 5000;
    public static final int AGAIN_COINS = 1500;
    private static final int REPUTATION = 60;
    private static final int FIRST_XP = 20_000;
    private static final int AGAIN_XP = 6_000;
    private static final int PURPLE = 0xB44CFF;
    /** Quem está a esta distância de Orin vai junto. */
    private static final double TOGETHER = 24;
    private static final String SLAIN = "void_dragon";
    private static final String FELL = "void_dragon_fell";
    private static final String NEWS = "dragon";

    private Alliance() {}

    private static String feat(Country country) {
        return "unite:" + country.id();
    }

    public static boolean accepted(ServerPlayer player, Country country) {
        return Reputation.of(player).feat(feat(country)) > 0;
    }

    public static boolean isUnited(ServerPlayer player) {
        return Arrays.stream(Country.values()).allMatch(country -> accepted(player, country));
    }

    /** Já começou a juntar os reis e ainda não venceu com eles: enquanto isso, qualquer um pode levar uma carta de paz. */
    public static boolean isUniting(ServerPlayer player) {
        return accepted(player, Country.ESTELARIA) && Reputation.of(player).feat(SLAIN) == 0;
    }

    public static void accept(ServerPlayer player, Country country) {
        Reputation.feat(player, feat(country), 1);
        if (isUnited(player) && Reputation.of(player).feat(SLAIN) == 0) {
            BorderData.of(player.server.overworld()).setTruce(true);
        }
    }

    /** Se é a vez de falar com aquele rei. */
    private static boolean isNext(ServerPlayer player, Country country) {
        return switch (country) {
            case ESTELARIA -> !accepted(player, country) || isUnited(player);
            case CINDARIA -> accepted(player, Country.ESTELARIA) && !accepted(player, country);
            default -> accepted(player, Country.CINDARIA) && !accepted(player, country);
        };
    }

    /** Mais uma resposta na conversa com o rei, quando é a vez dele. */
    public static void addChoice(ServerPlayer player, Country country, Dialogue dialogue) {
        if (isNext(player, country)) {
            String key = country != Country.ESTELARIA ? "finale.minesla.ask" : isUnited(player) ? "finale.minesla.ask_gather" : "finale.minesla.ask_dark";
            dialogue.choice("unite", "", Component.translatable(key));
        }
    }

    private static Dialogue say(Citizen ruler, Country country, Component text) {
        return new Dialogue(ruler, Component.translatable("court.minesla." + country.id() + ".role"), text);
    }

    private static Component line(Country country, String key, Object... args) {
        return Component.translatable("finale.minesla." + country.id() + "." + key, args);
    }

    /** @return se a ação era desta história */
    public static boolean act(ServerPlayer player, Citizen ruler, Country country, String action) {
        if (!action.startsWith("unite")) {
            return false;
        }
        if (!isNext(player, country)) {
            return true;
        }
        switch (action) {
            case "unite" -> ask(player, ruler, country);
            case "unite_yes" -> {
                if (!isUnited(player) && refusal(player, country) == null) {
                    accept(player, country);
                    player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7F, 0.9F);
                    say(ruler, country, line(country, "accepted")).open(player);
                    int left = (int) Arrays.stream(Country.values()).filter(each -> !accepted(player, each)).count();
                    player.sendSystemMessage((left == 0 ? Component.translatable("finale.minesla.united")
                            : Component.translatable("finale.minesla.joined", country.displayName(), Country.values().length - left)).withStyle(ChatFormatting.LIGHT_PURPLE));
                }
            }
            case "unite_favor" -> favor(player, ruler, country);
            case "unite_go" -> go(player, ruler, country);
            default -> { }
        }
        return true;
    }

    private static void ask(ServerPlayer player, Citizen ruler, Country country) {
        if (isUnited(player)) {
            gather(player, ruler, country);
            return;
        }
        Component refusal = refusal(player, country);
        if (refusal == null) {
            say(ruler, country, line(country, "plea")).choice("unite_yes", "", Component.translatable("finale.minesla.promise"))
                    .choice("back", "", Component.translatable("court.minesla.later")).open(player);
            return;
        }
        Dialogue dialogue = say(ruler, country, refusal);
        if (Wars.involves(player.server.overworld(), country)) {
            dialogue.choice("war", "", Component.translatable("finale.minesla.ask_peace"));
        } else {
            dialogue.choice("unite_favor", "", Component.translatable("finale.minesla.ask_favor"));
        }
        dialogue.choice("back", "", Component.translatable("court.minesla.later")).open(player);
    }

    /** Por que o rei ainda não aceita, ou {@code null}. */
    private static Component refusal(ServerPlayer player, Country country) {
        War war = BorderData.of(player.server.overworld()).war();
        if (war != null && war.involves(country)) {
            return Component.translatable("finale.minesla.at_war", war.against(country).displayName());
        }
        int points = Reputation.of(player).in(country);
        return points >= Standing.FRIEND.from ? null : Component.translatable("finale.minesla.stranger", Standing.FRIEND.from - points, points);
    }

    /** Uma missão da guilda dada ali mesmo, para quem ainda precisa de reputação. */
    private static void favor(ServerPlayer player, Citizen ruler, Country country) {
        if (Journey.get(player).quests().size() >= Journey.MAX_QUESTS) {
            say(ruler, country, Component.translatable("finale.minesla.favor_full")).open(player);
            return;
        }
        Quest quest = Guild.favor(player, ruler.resident().site(), Journey.get(player).rank());
        if (quest == null) {
            say(ruler, country, Component.translatable("finale.minesla.favor_none")).open(player);
            return;
        }
        Journey.change(player, before -> before.with(quest));
        say(ruler, country, Component.translatable("finale.minesla.favor", quest.title(), quest.description())).open(player);
    }

    // A reunião

    /** Leva até diante do trono de Orin. Para o comando. */
    public static boolean visit(ServerPlayer player) {
        Site site = Festival.capital(player.server, Country.ESTELARIA);
        Resident ruler = site == null ? null : Residents.of(site).stream().filter(person -> person.job() == Job.RULER).findFirst().orElse(null);
        if (ruler == null) {
            return false;
        }
        BlockPos at = ruler.work().relative(ruler.facing(), 6).below();
        Arrival.go(player, player.server.getLevel(site.country().dimension), at.getBottomCenter().add(0, 0.1, 0), ruler.facing().getOpposite().toYRot(), site);
        return true;
    }

    private static List<ServerPlayer> around(Citizen ruler) {
        return ruler.level().players().stream().filter(each -> each instanceof ServerPlayer && each.isAlive() && !each.isSpectator()
                && each.distanceTo(ruler) < TOGETHER).map(ServerPlayer.class::cast).toList();
    }

    private static Component notYet(ServerPlayer player) {
        War war = BorderData.of(player.server.overworld()).war();
        if (war != null) {
            return line(Country.ESTELARIA, "war", war.first().displayName(), war.second().displayName());
        }
        if (LastBattle.current() != null) {
            return line(Country.ESTELARIA, "busy");
        }
        return Reputation.of(player).feat(FELL) == Journey.today(player) + 1 ? line(Country.ESTELARIA, "tomorrow") : null;
    }

    private static void gather(ServerPlayer player, Citizen ruler, Country country) {
        Component wait = notYet(player);
        if (wait != null) {
            say(ruler, country, wait).choice("back", "", Component.translatable("court.minesla.later")).open(player);
            return;
        }
        boolean again = Reputation.of(player).feat(SLAIN) > 0;
        say(ruler, country, line(country, again ? "again" : "gather", around(ruler).size())).choice("unite_go", "", Component.translatable("finale.minesla.go"))
                .choice("back", "", Component.translatable("finale.minesla.prepare")).open(player);
    }

    private static void go(ServerPlayer player, Citizen ruler, Country country) {
        if (country != Country.ESTELARIA || !isUnited(player)) {
            return;
        }
        if (notYet(player) != null) {
            gather(player, ruler, country);
            return;
        }
        List<ServerPlayer> party = new ArrayList<>(around(ruler));
        party.remove(player);
        party.addFirst(player);
        LastBattle.start(party, ruler);
    }

    // O resultado

    /** Quem cai só pode tentar de novo no dia seguinte do jogo. */
    static void fell(ServerPlayer player) {
        Reputation.feat(player, FELL, (int) Journey.today(player) + 1);
    }

    static void reward(ServerPlayer player) {
        int before = Reputation.of(player).feat(SLAIN);
        boolean first = before == 0;
        Reputation.feat(player, SLAIN, before + 1);
        fell(player);
        Reputation.earn(player, Title.HERO_OF_SIX);
        Journey.change(player, journey -> journey.withCoins(first ? FIRST_COINS : AGAIN_COINS));
        StatService.addXp(player, first ? FIRST_XP : AGAIN_XP);
        for (Country country : Country.values()) {
            if (!Reputation.isWanted(player, country)) {
                Reputation.add(player, country, first ? REPUTATION : REPUTATION / 6);
            }
        }
        List<ItemStack> prizes = new ArrayList<>(Artifacts.forDungeon(player.getRandom(), GuildRank.S));
        if (first) {
            prizes.addFirst(new ItemStack(ModItems.dragonsDusk()));
        }
        prizes.forEach(player.getInventory()::placeItemBackInInventory);
        player.sendSystemMessage(Component.translatable("finale.minesla.prize", first ? FIRST_COINS : AGAIN_COINS).withStyle(ChatFormatting.GOLD));
        BorderData.of(player.server.overworld()).setTruce(false);
        AdventureData.of(player.server.overworld()).tell(Journey.today(player), NEWS, player.getScoreboardName());
    }

    /** No Atlas, a capital de cada rei que falta. */
    public static List<Mark> marks(ServerPlayer player) {
        if (!isUniting(player)) {
            return List.of();
        }
        List<Mark> marks = new ArrayList<>();
        for (Country country : Country.values()) {
            Site site = isNext(player, country) ? Festival.capital(player.server, country) : null;
            if (site != null) {
                var gate = CityPlan.castleGate(site);
                marks.add(new Mark(Icon.TARGET, Component.translatable(country == Country.ESTELARIA ? "marker.minesla.gather" : "marker.minesla.unite", country.displayName()),
                        (int) gate.x, (int) gate.y - 80, PURPLE, country.dimension));
            }
        }
        return marks;
    }
}
