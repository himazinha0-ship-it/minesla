package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.BossTests.later;
import static dev.minesla.rpg.test.BossTests.whenTicking;
import static dev.minesla.rpg.test.StatTests.finish;
import static dev.minesla.rpg.test.StatTests.near;
import static dev.minesla.rpg.test.StatTests.player;

import com.mojang.serialization.JsonOps;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.KingdomData;
import dev.minesla.rpg.kingdom.city.ShopKind;
import dev.minesla.rpg.kingdom.court.Court;
import dev.minesla.rpg.kingdom.court.Emissary;
import dev.minesla.rpg.kingdom.court.RoyalScenes;
import dev.minesla.rpg.kingdom.fame.Fame;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.fame.Standing;
import dev.minesla.rpg.kingdom.fame.Title;
import dev.minesla.rpg.kingdom.guild.Quest;
import dev.minesla.rpg.kingdom.guild.QuestDef;
import dev.minesla.rpg.kingdom.guild.QuestType;
import dev.minesla.rpg.kingdom.people.Citizen;
import dev.minesla.rpg.kingdom.people.Job;
import dev.minesla.rpg.kingdom.people.Resident;
import dev.minesla.rpg.kingdom.people.Residents;
import dev.minesla.rpg.kingdom.trade.Shop;
import dev.minesla.rpg.kingdom.trade.ShopStock;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.Site;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Reputação, títulos, audiências e a história de cada reino. */
@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class FameTests {
    private static final String PLATFORM = "platform";
    private static final Country NEVARIA = Country.NEVARIA;
    private static final Site CAPITAL = new Site(NEVARIA, 0, 0, 70, -5000, 11);

    private static Resident first(Job job) {
        return Residents.of(CAPITAL).stream().filter(person -> person.job() == job).findFirst().orElseThrow();
    }

    /** Alguém da capital, em pé na plataforma do teste. */
    private static Citizen citizen(GameTestHelper helper, Resident resident) {
        Citizen citizen = ModEntities.CITIZEN.get().create(helper.getLevel());
        citizen.become(resident);
        citizen.moveTo(helper.absolutePos(new BlockPos(3, 1, 2)), 0, 0);
        return citizen;
    }

    private static int fame(ServerPlayer player) {
        return Reputation.of(player).in(NEVARIA);
    }

    @GameTest(template = PLATFORM)
    public static void reputationGivesAndTakesTitles(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        helper.assertTrue(Reputation.standing(player, NEVARIA) == Standing.STRANGER, "todos comecam como forasteiros");
        Reputation.add(player, NEVARIA, 320);
        helper.assertTrue(Reputation.standing(player, NEVARIA) == Standing.KNIGHT, "320 ja e cavaleiro");
        helper.assertTrue(Reputation.of(player).titles().equals(java.util.Set.of(Title.NEVARIA_FRIEND, Title.NEVARIA_KNIGHT)), "os dois primeiros titulos");
        Reputation.add(player, NEVARIA, -319);
        helper.assertTrue(Reputation.of(player).titles().size() == 2, "cair ate 0 nao tira titulos");
        Reputation.add(player, NEVARIA, -2);
        helper.assertTrue(Reputation.of(player).titles().isEmpty() && Reputation.isWanted(player, NEVARIA), "procurado perde os titulos do reino");
        Reputation.add(player, NEVARIA, -5000);
        near(helper, fame(player), Fame.LOWEST, "piso");
        Reputation.add(player, NEVARIA, 5000);
        near(helper, fame(player), Fame.HIGHEST, "teto");
        for (Country country : Country.values()) {
            Reputation.add(player, country, -2000);
        }
        helper.assertTrue(Reputation.of(player).titles().contains(Title.PUBLIC_ENEMY), "procurado em tres reinos");
        Fame forgiven = Reputation.of(player);
        for (Country country : Country.values()) {
            forgiven = forgiven.with(country, 50);
        }
        helper.assertTrue(forgiven.wantedIn() == 0 && forgiven.titles().equals(java.util.Set.of(Title.PUBLIC_ENEMY)), "quem foi Inimigo Publico e lembrado para sempre");
        near(helper, Reputation.of(player).on(1).on(4).in(NEVARIA), Fame.LOWEST + 3 * Fame.DAILY_PARDON, "o tempo perdoa um pouco");
        near(helper, Fame.NONE.with(NEVARIA, -5).on(1).on(90).in(NEVARIA), 0, "mas nunca passa de zero");
        Fame fame = Reputation.of(player).wearing(Title.PUBLIC_ENEMY).withFeat("x", 3);
        helper.assertTrue(Fame.CODEC.parse(JsonOps.INSTANCE, Fame.CODEC.encodeStart(JsonOps.INSTANCE, fame).getOrThrow()).getOrThrow().equals(fame),
                "salvar e carregar muda a fama");
        var old = Fame.CODEC.encodeStart(JsonOps.INSTANCE, fame).getOrThrow().getAsJsonObject();
        old.addProperty("title", "public_enemy");
        helper.assertTrue(Fame.CODEC.parse(JsonOps.INSTANCE, old).getOrThrow().equals(fame), "um mundo da 0.9.3 perde o titulo em uso");
        finish(helper, player);
    }

    /** Só os títulos em uso dão bônus, no máximo dois, e ninguém usa um que não ganhou. Nenhum dá Defesa. */
    @GameTest(template = PLATFORM)
    public static void onlyTitlesInUseCount(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        double before = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double health = player.getMaxHealth();
        Reputation.wear(player, "bounty_hunter", true);
        helper.assertTrue(Reputation.of(player).worn().isEmpty(), "usou um titulo que nao tem");
        Reputation.earn(player, Title.BOUNTY_HUNTER);
        near(helper, player.getAttributeValue(Attributes.ATTACK_DAMAGE), before, "ganhar nao basta");
        Reputation.wear(player, "bounty_hunter", true);
        near(helper, player.getAttributeValue(Attributes.ATTACK_DAMAGE) / before, 1.3, "+30% de Forca");
        Reputation.earn(player, Title.DUNGEON_LORD);
        Reputation.wear(player, "dungeon_lord", true);
        near(helper, player.getAttributeValue(Attributes.ATTACK_DAMAGE) / before, 1.75, "os dois titulos se somam");
        near(helper, player.getMaxHealth(), (health + 4) * 1.45, "dois coracoes e +45%");
        Reputation.add(player, NEVARIA, 320);
        Reputation.wear(player, "nevaria_knight", true);
        helper.assertTrue(Reputation.of(player).worn().equals(List.of(Title.DUNGEON_LORD, Title.NEVARIA_KNIGHT)), "o terceiro tira o mais antigo");
        near(helper, player.getAttributeValue(Attributes.ATTACK_DAMAGE) / before, 1.65, "45 e 20");
        for (Title title : Title.values()) {
            helper.assertTrue(!title.stats.contains(dev.minesla.rpg.stats.Stat.DEFENSE), title + " da Defesa");
        }
        Reputation.wear(player, "dungeon_lord", false);
        near(helper, player.getMaxHealth() / health, 1.2, "so o de Cavaleiro");
        Reputation.wear(player, "nevaria_knight", false);
        near(helper, player.getAttributeValue(Attributes.ATTACK_DAMAGE), before, "sem titulo");
        near(helper, player.getMaxHealth(), health, "vida sem titulo");
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void emissaryClearsTheName(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Citizen emissary = citizen(helper, first(Job.EMISSARY));
        Reputation.add(player, NEVARIA, -120);
        Emissary.act(player, emissary, "fine", "");
        near(helper, fame(player), -120, "sem Coroas nao ha multa");
        Journey.change(player, journey -> journey.withCoins(40));
        Emissary.act(player, emissary, "fine", "");
        near(helper, fame(player), -100, "paga so o que da");
        near(helper, Journey.get(player).coins(), 0, "Coroas da multa");
        for (Item item : List.of(Items.IRON_INGOT, Items.GOLD_INGOT, Items.BREAD, Items.LEATHER, Items.COAL, Items.ARROW, Items.WHITE_WOOL,
                Items.COOKED_BEEF, Items.GUNPOWDER, Items.LAPIS_LAZULI, Items.BONE, Items.STRING)) {
            player.getInventory().add(new ItemStack(item, 64));
        }
        Emissary.act(player, emissary, "pardon", "0");
        Emissary.act(player, emissary, "pardon", "0");
        near(helper, fame(player), -50, "cada pedido vale uma vez por dia");
        Emissary.act(player, emissary, "pardon", "9");
        Emissary.act(player, emissary, "pardon", "1");
        near(helper, fame(player), 0, "nome limpo");
        Emissary.act(player, emissary, "pardon", "2");
        near(helper, fame(player), 0, "o perdao para em zero");
        finish(helper, player);
    }

    /** Procurado não compra, amigo paga menos e a guarda só vende o equipamento dela a cavaleiros. */
    @GameTest(template = PLATFORM)
    public static void shopsKnowWhoYouAre(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Citizen jeweler = citizen(helper, Residents.of(CAPITAL).stream().filter(person -> person.shop() == ShopKind.JEWELS).findFirst().orElseThrow());
        ShopStock.Line line = ShopStock.of(ShopKind.JEWELS).sells().getFirst();
        Item item = BuiltInRegistries.ITEM.get(line.item());
        Journey.change(player, journey -> journey.withCoins(100_000));
        Reputation.add(player, NEVARIA, -1);
        Shop.trade(player, jeweler, "buy", "0", 1);
        near(helper, player.getInventory().countItem(item), 0, "loja fechada para procurados");
        Reputation.add(player, NEVARIA, 101);
        Shop.trade(player, jeweler, "buy", "0", 1);
        near(helper, 100_000 - Journey.get(player).coins(), Shop.discounted(line.price()), "desconto de amigo");
        helper.assertTrue(Shop.discounted(line.price()) < line.price(), "o desconto existe");

        Citizen smith = citizen(helper, Residents.of(CAPITAL).stream().filter(person -> person.shop() == ShopKind.ARMOR).findFirst().orElseThrow());
        List<ShopStock.Line> sells = ShopStock.of(ShopKind.ARMOR).sells();
        int guard = 0;
        while (!sells.get(guard).item().getPath().startsWith("nevaria")) {
            guard++;
        }
        Item piece = BuiltInRegistries.ITEM.get(sells.get(guard).item());
        Shop.trade(player, smith, "buy", Integer.toString(guard), 1);
        near(helper, player.getInventory().countItem(piece), 0, "amigo ainda nao compra a armadura da guarda");
        Reputation.add(player, NEVARIA, 200);
        Shop.trade(player, smith, "buy", Integer.toString(guard), 1);
        near(helper, player.getInventory().countItem(piece), 1, "cavaleiro compra");
        finish(helper, player);
    }

    /** Cada reino tem cinco missões da história, com fala, entrega e um presente que existe. */
    @GameTest(template = PLATFORM)
    public static void everyCourtIsComplete(GameTestHelper helper) {
        Language language = Language.getInstance();
        for (Country country : Country.values()) {
            for (int i = 1; i <= Court.STORIES; i++) {
                QuestDef def = QuestDef.get(Court.story(country, i));
                helper.assertTrue(def != null && def.story() == i && def.country().orElse(null) == country, "falta a historia " + Court.story(country, i));
                for (String text : List.of("offer", "thanks")) {
                    helper.assertTrue(language.has("court.minesla." + country.id() + ".story." + i + "." + text), "sem fala: " + country + i + text);
                }
            }
            helper.assertTrue(Court.treasure(country) != Items.AIR, "sem presente: " + country);
            for (int i = 0; i < 3; i++) {
                String ask = "court.minesla." + country.id() + ".ask." + i;
                helper.assertTrue(Arrays.stream(new String[] {"", ".0", ".1", ".0.reply", ".1.reply"}).allMatch(end -> language.has(ask + end)), "pergunta: " + ask);
                helper.assertTrue(language.has("court.minesla." + country.id() + ".topic." + i + ".answer"), "assunto: " + country + i);
            }
            for (Standing standing : Standing.values()) {
                helper.assertTrue(standing == Standing.WANTED || language.has("court.minesla." + country.id() + ".greet."
                        + standing.name().toLowerCase(java.util.Locale.ROOT)), "saudacao: " + country + standing);
            }
        }
        for (Title title : Title.values()) {
            helper.assertTrue(language.has("title.minesla." + title.getSerializedName()), "titulo sem nome: " + title);
        }
        helper.succeed();
    }

    /** Do pedido do rei até o presente: aceitar, cumprir, entregar uma vez só e ver a cena. */
    @GameTest(template = PLATFORM)
    public static void storyIsToldOnce(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Citizen ruler = citizen(helper, Residents.of(new Site(Country.UMBRALIA, 0, 0, 70, 5000, 11)).stream()
                .filter(person -> person.job() == Job.RULER).findFirst().orElseThrow());
        // Uma caçada, porque o mundo de testes não tem cidades nem lugares para as outras.
        Country country = Country.UMBRALIA;
        String id = Court.story(country, 2);
        Reputation.feat(player, "story:umbralia", 1);
        Court.act(player, ruler, "accept", "");
        helper.assertTrue(Journey.get(player).quests().isEmpty(), "um forasteiro nao recebe missoes do rei");
        Reputation.add(player, country, 150);
        Court.act(player, ruler, "accept", "");
        Court.act(player, ruler, "accept", "");
        near(helper, Journey.get(player).quests().size(), 1, "missao aceita uma vez");
        Court.act(player, ruler, "deliver", "");
        near(helper, Court.toldBy(player, country), 1, "sem cumprir nao conta");
        Quest open = Journey.get(player).quests().getFirst();
        helper.assertTrue(open.id().equals(id) && open.isStory(), "a segunda da historia");
        Journey.change(player, journey -> journey.replace(open, open.withProgress(open.needed())));
        Court.act(player, ruler, "deliver", "");
        near(helper, Court.toldBy(player, country), 2, "historia contada");
        near(helper, Journey.get(player).quests().size(), 0, "a missao sai do diario");
        helper.assertTrue(RoyalScenes.isWatching(player), "a cena comecou");
        int after = Reputation.of(player).in(country);
        Court.act(player, ruler, "deliver", "");
        near(helper, Reputation.of(player).in(country), after, "entregar de novo nao paga");
        player.hurt(helper.getLevel().damageSources().generic(), 5);
        near(helper, player.getHealth(), player.getMaxHealth(), "ninguem se fere durante a cena");
        RoyalScenes.skip(player);
        helper.assertTrue(!RoyalScenes.isWatching(player), "pular termina a cena");
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void lastStoryGivesTheTreasure(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Citizen ruler = citizen(helper, first(Job.RULER));
        Reputation.add(player, NEVARIA, 150);
        Reputation.feat(player, "story:nevaria", Court.STORIES - 1);
        QuestDef def = QuestDef.get(Court.story(NEVARIA, Court.STORIES));
        Quest quest = new Quest(Court.story(NEVARIA, Court.STORIES), def.type(), def.rank().ordinal(), ruler.resident().key(), false, 0, 0, "", 1, 1, 10, 10, 0);
        Journey.change(player, journey -> journey.with(quest));
        if (def.type() == QuestType.DELIVER) {
            player.getInventory().add(new ItemStack(BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(def.target())), def.count()));
        }
        Court.act(player, ruler, "deliver", "");
        near(helper, player.getInventory().countItem(Court.treasure(NEVARIA)), 0, "o rei ainda esta com o presente");
        RoyalScenes.skip(player);
        near(helper, player.getInventory().countItem(Court.treasure(NEVARIA)), 1, "o presente chega no fim da cena");
        Court.act(player, ruler, "accept", "");
        helper.assertTrue(Journey.get(player).quests().isEmpty(), "a historia acabou");
        finish(helper, player);
    }

    /** Cavaleiro e Lorde: a cerimônia uma vez só, e uma casa por capital. */
    @GameTest(template = PLATFORM)
    public static void knightsAndLords(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Citizen ruler = citizen(helper, first(Job.RULER));
        Reputation.add(player, NEVARIA, 299);
        Court.act(player, ruler, "knight", "");
        near(helper, Journey.get(player).coins(), 0, "ainda nao e cavaleiro");
        Reputation.add(player, NEVARIA, 1);
        Court.act(player, ruler, "knight", "");
        int gift = Journey.get(player).coins();
        helper.assertTrue(gift > 0 && Reputation.of(player).worn().contains(Title.NEVARIA_KNIGHT), "cerimonia de cavaleiro");
        RoyalScenes.skip(player);
        Court.act(player, ruler, "knight", "");
        near(helper, Journey.get(player).coins(), gift, "so uma cerimonia");
        KingdomData data = KingdomData.of(helper.getLevel());
        Court.act(player, ruler, "house", "");
        helper.assertTrue(data.house(player.getUUID(), NEVARIA) == null, "casa so para Lorde");
        Reputation.add(player, NEVARIA, 400);
        Court.act(player, ruler, "house", "");
        Integer house = data.house(player.getUUID(), NEVARIA);
        helper.assertTrue(house != null && data.isTaken(NEVARIA, house), "o Lorde ganha uma casa");
        Court.act(player, ruler, "house", "");
        helper.assertTrue(house.equals(data.house(player.getUUID(), NEVARIA)), "a casa nao muda");
        finish(helper, player);
    }

    /** Uma pergunta por dia, e respostas inventadas não valem nada. */
    @GameTest(template = PLATFORM)
    public static void rulerAsksOnceADay(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Citizen ruler = citizen(helper, first(Job.RULER));
        Court.act(player, ruler, "answer", "7");
        near(helper, fame(player), 0, "resposta invalida");
        Court.act(player, ruler, "answer", "0");
        near(helper, fame(player), 5, "boa resposta");
        Court.act(player, ruler, "answer", "0");
        near(helper, fame(player), 5, "so uma por dia");
        finish(helper, player);
    }

    /** Reis e rainhas não morrem, e bater em alguém do reino custa reputação. */
    @GameTest(template = PLATFORM)
    public static void crimesHaveAPrice(GameTestHelper helper) {
        whenTicking(helper, () -> {
            ServerPlayer player = player(helper);
            Citizen ruler = citizen(helper, first(Job.RULER));
            helper.getLevel().addFreshEntity(ruler);
            float health = ruler.getHealth();
            ruler.hurt(helper.getLevel().damageSources().playerAttack(player), 1000);
            helper.assertTrue(ruler.isAlive() && ruler.getHealth() == health, "o rei se feriu");
            near(helper, fame(player), Reputation.HIT_A_RULER, "atacar o rei");
            Citizen walker = citizen(helper, first(Job.NOBLE));
            helper.getLevel().addFreshEntity(walker);
            walker.hurt(helper.getLevel().damageSources().playerAttack(player), 1);
            near(helper, fame(player), Reputation.HIT_A_RULER + Reputation.HURT_SOMEONE, "ferir alguem");
            ruler.discard();
            walker.discard();
            finish(helper, player);
        });
    }

    /** Um guarda vai atrás de um procurado, mas só dentro da cidade. */
    @GameTest(template = PLATFORM, timeoutTicks = 200)
    public static void guardsArrestTheWanted(GameTestHelper helper) {
        whenTicking(helper, () -> CombatTests.withFighter(helper, Items.AIR, Items.AIR, player -> {
            // As barreiras em volta do teste tapam a vista.
            BossTests.floor(helper, 6);
            player.setInvulnerable(true);
            BlockPos at = helper.absolutePos(new BlockPos(2, 1, 2));
            Site here = new Site(NEVARIA, 2, at.getX(), at.getY() - 1, at.getZ(), 12);
            Resident post = Residents.of(here).stream().filter(person -> person.job() == Job.GUARD
                    // Um guarda de folga iria para casa e sumiria antes do fim do teste.
                    && person.errand(helper.getLevel().getDayTime()) != null).findFirst().orElseThrow();
            Citizen guard = citizen(helper, post);
            // Parado: a rotina o levaria para fora da plataforma do teste.
            guard.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
            helper.getLevel().addFreshEntity(guard);
            boolean[] attacked = {false};
            later(helper, 50, () -> {
                helper.assertTrue(guard.getTarget() == null, "atacou quem nao deve nada");
                Reputation.add(player, NEVARIA, -10);
                for (int tick = 1; tick < 60; tick++) {
                    later(helper, tick, () -> attacked[0] |= guard.getTarget() == player);
                }
                later(helper, 60, () -> {
                    helper.assertTrue(attacked[0], "o guarda ignorou um procurado");
                    guard.discard();
                    finish(helper, player);
                });
            });
        }));
    }

    /** As três etapas da caçada lendária, uma de cada vez. */
    @GameTest(template = PLATFORM, timeoutTicks = 900, batch = "cena_lendaria")
    public static void legendHasThreeStages(GameTestHelper helper) {
        String id = QuestDef.all().entrySet().stream().filter(entry -> entry.getValue().type() == QuestType.LEGEND).findFirst().orElseThrow().getKey();
        whenTicking(helper, () -> {
            ServerPlayer player = player(helper);
            player.setInvulnerable(true);
            BlockPos at = helper.absolutePos(new BlockPos(2, 1, 2));
            Quest quest = new Quest(id, QuestType.LEGEND, 6, first(Job.CLERK).key(), true, at.getX(), at.getZ(), CAPITAL.key(), 0, 3, 10, 10, 0);
            Journey.change(player, journey -> journey.with(quest));
            clear(helper, player, 0, 0);
        });
    }

    private static void clear(GameTestHelper helper, ServerPlayer player, int before, int waited) {
        int stage = Journey.get(player).quests().getFirst().progress();
        helper.assertTrue(stage == before || stage == before + 1, "pulou uma etapa: de " + before + " para " + stage);
        if (stage == 3) {
            finish(helper, player);
            return;
        }
        helper.assertTrue(waited < 400, "parou na etapa " + stage);
        helper.getLevel().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(40),
                entity -> entity.getTags().contains("minesla_quest") && entity.isAlive()).stream().findFirst().ifPresent(foe -> {
                    foe.hurt(helper.getLevel().damageSources().playerAttack(player), 100_000);
                    if (foe.isAlive()) {
                        foe.kill();
                    }
                });
        later(helper, 2, () -> clear(helper, player, stage, waited + 2));
    }
}
