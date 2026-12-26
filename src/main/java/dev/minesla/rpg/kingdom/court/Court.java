package dev.minesla.rpg.kingdom.court;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.finale.Alliance;
import dev.minesla.rpg.finale.LastBattle;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.KingdomData;
import dev.minesla.rpg.kingdom.border.BorderTalk;
import dev.minesla.rpg.kingdom.border.Wars;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.fame.Standing;
import dev.minesla.rpg.kingdom.fame.Title;
import dev.minesla.rpg.kingdom.guild.Guild;
import dev.minesla.rpg.kingdom.guild.Quest;
import dev.minesla.rpg.kingdom.guild.QuestDef;
import dev.minesla.rpg.kingdom.guild.QuestType;
import dev.minesla.rpg.kingdom.people.Citizen;
import dev.minesla.rpg.kingdom.people.Dialogue;
import dev.minesla.rpg.kingdom.world.Country;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** A audiência com o rei ou a rainha: conversa, a pergunta do dia, a história em cinco missões e o que cada posição dá direito. */
public final class Court {
    public static final int STORIES = 5;
    private static final int TOPICS = 3;
    private static final int QUESTIONS = 3;
    /** Reputação de quem responde como o rei gosta, uma vez por dia. */
    private static final int GOOD_ANSWER = 5;
    private static final int KNIGHT_GIFT = 200;
    private static final int[] STORY_REPUTATION = {30, 30, 40, 40, 60};
    /** O presente do fim de cada história. */
    private static final List<String> TREASURES = List.of("winter_oath", "bastion_hammer", "noon_saber", "last_secret", "masterpiece", "unasked");
    /** A experiência que o dragão daria a quem o vencesse. */
    public static final int DRAGON_XP = 12_000;
    private static final String EGG = "dragon_egg";

    private Court() {}

    private static String key(Country country, String rest) {
        return "court.minesla." + country.id() + "." + rest;
    }

    public static String story(Country country, int number) {
        return "story_" + country.id() + "_" + number;
    }

    private static String told(Country country) {
        return "story:" + country.id();
    }

    /** Quantas missões da história daquele reino o jogador já cumpriu. */
    public static int toldBy(ServerPlayer player, Country country) {
        return Reputation.of(player).feat(told(country));
    }

    public static Item treasure(Country country) {
        return BuiltInRegistries.ITEM.get(Minesla.id(TREASURES.get(country.ordinal())));
    }

    public static void open(ServerPlayer player, Citizen ruler) {
        Country country = ruler.resident().site().country();
        String standing = Reputation.standing(player, country).name().toLowerCase(Locale.ROOT);
        hall(player, ruler, Component.translatable(key(country, "greet." + standing), player.getDisplayName()));
    }

    /** A conversa principal, com tudo o que dá para fazer agora. */
    private static void hall(ServerPlayer player, Citizen ruler, Component text) {
        Country country = ruler.resident().site().country();
        Standing standing = Reputation.standing(player, country);
        Dialogue dialogue = new Dialogue(ruler, Component.translatable(key(country, "role")), text);
        Quest open = Guild.find(player, story(country, toldBy(player, country) + 1)).orElse(null);
        if (open != null) {
            dialogue.choice("deliver", "", Component.translatable("court.minesla.deliver", open.title()), Guild.isReady(player, open));
        } else if (toldBy(player, country) < STORIES) {
            dialogue.choice("story", "", Component.translatable(standing.atLeast(Standing.FRIEND) ? "court.minesla.story" : "court.minesla.story_locked"),
                    standing.atLeast(Standing.FRIEND));
        }
        if (standing.atLeast(Standing.KNIGHT) && Reputation.of(player).feat("knighted:" + country.id()) == 0) {
            dialogue.choice("knight", "", Component.translatable("court.minesla.knight"));
        }
        if (standing.atLeast(Standing.LORD) && KingdomData.of(player.serverLevel()).house(player.getUUID(), country) == null) {
            dialogue.choice("house", "", Component.translatable("court.minesla.house"));
        }
        if (mayTakeEgg(player, country)) {
            dialogue.choice("egg", "", Component.translatable("court.minesla.egg"));
        }
        Alliance.addChoice(player, country, dialogue);
        if (Wars.involves(player.serverLevel(), country)) {
            dialogue.choice("war", "", Component.translatable("border.minesla.war.ask"));
        }
        if (Journey.get(player).count(asked(country), Journey.today(player)) == 0) {
            dialogue.choice("ask", "", Component.translatable("court.minesla.ask"));
        }
        for (int i = 0; i < TOPICS; i++) {
            dialogue.choice("topic", String.valueOf(i), Component.translatable(key(country, "topic." + i)));
        }
        dialogue.open(player);
    }

    private static String asked(Country country) {
        return "asked:" + country.id();
    }

    public static void act(ServerPlayer player, Citizen ruler, String action, String detail) {
        Country country = ruler.resident().site().country();
        if (Reputation.isWanted(player, country) || RoyalScenes.isWatching(player) || LastBattle.isInParty(player)) {
            return;
        }
        if (Alliance.act(player, ruler, country, action)) {
            return;
        }
        Standing standing = Reputation.standing(player, country);
        switch (action) {
            case "topic" -> {
                if (detail.matches("[0-" + (TOPICS - 1) + "]")) {
                    hall(player, ruler, Component.translatable(key(country, "topic." + detail + ".answer")));
                }
            }
            case "ask" -> ask(player, ruler, country);
            case "answer" -> answer(player, ruler, country, detail);
            case "story" -> {
                int next = toldBy(player, country) + 1;
                if (next <= STORIES && standing.atLeast(Standing.FRIEND) && Guild.find(player, story(country, next)).isEmpty()) {
                    new Dialogue(ruler, Component.translatable(key(country, "role")), Component.translatable(key(country, "story." + next + ".offer")))
                            .choice("accept", "", Component.translatable("court.minesla.accept"))
                            .choice("back", "", Component.translatable("court.minesla.later")).open(player);
                }
            }
            case "accept" -> accept(player, ruler, country, standing);
            case "deliver" -> deliver(player, ruler, country);
            case "knight" -> knight(player, ruler, country, standing);
            case "egg" -> egg(player, ruler, country);
            case "house" -> house(player, ruler, country, standing);
            case "war", "war_side", "war_truce" -> BorderTalk.war(player, ruler, Component.translatable(key(country, "role")), action, detail);
            default -> open(player, ruler);
        }
    }

    /** Uma pergunta por dia, com duas respostas em ordem que muda. */
    private static void ask(ServerPlayer player, Citizen ruler, Country country) {
        long day = Journey.today(player);
        if (Journey.get(player).count(asked(country), day) > 0) {
            open(player, ruler);
            return;
        }
        int question = Math.floorMod(day + country.ordinal(), QUESTIONS);
        int first = (int) (day / 3 % 2);
        Dialogue dialogue = new Dialogue(ruler, Component.translatable(key(country, "role")), Component.translatable(key(country, "ask." + question)));
        for (int i = 0; i < 2; i++) {
            int answer = (i + first) % 2;
            dialogue.choice("answer", String.valueOf(answer), Component.translatable(key(country, "ask." + question + "." + answer)));
        }
        dialogue.open(player);
    }

    /** A resposta 0 é sempre a que combina com aquele rei. */
    private static void answer(ServerPlayer player, Citizen ruler, Country country, String detail) {
        long day = Journey.today(player);
        if (!detail.matches("[01]") || Journey.get(player).count(asked(country), day) > 0) {
            return;
        }
        int question = Math.floorMod(day + country.ordinal(), QUESTIONS);
        Journey.change(player, before -> before.counted(asked(country), 1, day));
        if (detail.equals("0")) {
            Reputation.add(player, country, GOOD_ANSWER);
        }
        hall(player, ruler, Component.translatable(key(country, "ask." + question + "." + detail + ".reply")));
    }

    private static void accept(ServerPlayer player, Citizen ruler, Country country, Standing standing) {
        String id = story(country, toldBy(player, country) + 1);
        if (!standing.atLeast(Standing.FRIEND) || QuestDef.get(id) == null || Guild.find(player, id).isPresent()) {
            return;
        }
        Quest quest = Guild.prepare(player, ruler.resident(), id, player.getRandom());
        if (quest != null) {
            Journey.change(player, before -> before.with(quest));
            hall(player, ruler, Component.translatable("court.minesla.accepted", quest.title(), quest.description()));
        }
    }

    private static void deliver(ServerPlayer player, Citizen ruler, Country country) {
        int number = toldBy(player, country) + 1;
        Quest quest = Guild.find(player, story(country, number)).orElse(null);
        QuestDef def = quest == null ? null : QuestDef.get(quest.id());
        if (def == null || !Guild.isReady(player, quest)) {
            return;
        }
        ItemStack given = given(def);
        if (quest.type() == QuestType.DELIVER) {
            Guild.take(player, def);
        }
        Reputation.feat(player, told(country), number);
        Guild.pay(player, quest, country);
        Reputation.add(player, country, STORY_REPUTATION[number - 1]);
        boolean last = number == STORIES;
        ItemStack prize = last ? new ItemStack(treasure(country)) : ItemStack.EMPTY;
        RoyalScenes.start(player, ruler, last ? RoyalScenes.Kind.REWARD : RoyalScenes.Kind.GIFT, given, prize,
                Component.translatable(key(country, "story." + number + ".thanks")));
    }

    /** O que aparece na mão durante a entrega, mesmo quando a missão não era de levar um item. */
    private static ItemStack given(QuestDef def) {
        return new ItemStack(switch (def.type()) {
            case DELIVER -> BuiltInRegistries.ITEM.get(ResourceLocation.parse(def.target()));
            case PARCEL -> Items.PAPER;
            case TREASURE -> Items.WRITTEN_BOOK;
            case RESCUE -> Items.POPPY;
            default -> Items.SKELETON_SKULL;
        });
    }

    private static void knight(ServerPlayer player, Citizen ruler, Country country, Standing standing) {
        String feat = "knighted:" + country.id();
        if (!standing.atLeast(Standing.KNIGHT) || Reputation.of(player).feat(feat) > 0) {
            return;
        }
        Reputation.feat(player, feat, 1);
        Reputation.wear(player, Title.of(country, Standing.KNIGHT).getSerializedName(), true);
        Journey.change(player, before -> before.withCoins(KNIGHT_GIFT));
        RoyalScenes.start(player, ruler, RoyalScenes.Kind.KNIGHT, new ItemStack(treasure(country)), ItemStack.EMPTY,
                Component.translatable(key(country, "knighted"), player.getDisplayName()));
    }

    private static boolean mayTakeEgg(ServerPlayer player, Country country) {
        return country == Country.ESTELARIA && Reputation.standing(player, country).atLeast(Standing.LORD) && Reputation.of(player).feat(EGG) == 0;
    }

    /** O ovo do dragão que ninguém mais vai enfrentar, com a experiência da vitória. Um por jogador, para sempre. */
    private static void egg(ServerPlayer player, Citizen ruler, Country country) {
        if (mayTakeEgg(player, country)) {
            Reputation.feat(player, EGG, 1);
            player.giveExperiencePoints(DRAGON_XP);
            player.sendSystemMessage(Component.translatable("message.minesla.dragon_egg", DRAGON_XP).withStyle(ChatFormatting.LIGHT_PURPLE));
            RoyalScenes.start(player, ruler, RoyalScenes.Kind.REWARD, new ItemStack(Items.POPPED_CHORUS_FRUIT), new ItemStack(Items.DRAGON_EGG),
                    Component.translatable("court.minesla.egg.words"));
        }
    }

    private static void house(ServerPlayer player, Citizen ruler, Country country, Standing standing) {
        if (!standing.atLeast(Standing.LORD)) {
            return;
        }
        BlockPos door = LordHouses.give(player, ruler.resident().site());
        hall(player, ruler, door == null ? Component.translatable("court.minesla.no_house")
                : Component.translatable("court.minesla.house_given", door.getX(), door.getZ()));
    }
}
