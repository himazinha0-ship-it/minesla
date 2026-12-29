package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.StatTests.finish;
import static dev.minesla.rpg.test.StatTests.near;
import static dev.minesla.rpg.test.StatTests.player;

import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.city.ShopKind;
import dev.minesla.rpg.kingdom.court.Court;
import dev.minesla.rpg.kingdom.court.RoyalScenes;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.fame.Title;
import dev.minesla.rpg.kingdom.gateway.Gateways;
import dev.minesla.rpg.kingdom.gateway.Watch;
import dev.minesla.rpg.kingdom.guild.Quest;
import dev.minesla.rpg.kingdom.guild.QuestDef;
import dev.minesla.rpg.kingdom.guild.QuestType;
import dev.minesla.rpg.kingdom.people.Citizen;
import dev.minesla.rpg.kingdom.people.Job;
import dev.minesla.rpg.kingdom.people.Resident;
import dev.minesla.rpg.kingdom.people.Residents;
import dev.minesla.rpg.kingdom.trade.Services;
import dev.minesla.rpg.kingdom.trade.Shop;
import dev.minesla.rpg.kingdom.travel.Arrival;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.registry.ModComponents;
import dev.minesla.rpg.entity.ModEntities;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Os reinos do Nether e do End: quem mora lá, a entrada de Estelária, os serviços e o ovo. */
@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class AbroadTests {
    private static final String PLATFORM = "platform";
    private static final Site CINDARIA = new Site(Country.CINDARIA, 0, 0, 40, 0, 21);
    private static final Site ESTELARIA = new Site(Country.ESTELARIA, 0, 0, 64, 0, 22);

    private static Resident keeper(Site site, ShopKind kind) {
        return Residents.of(site).stream().filter(person -> person.shop() == kind).findFirst().orElseThrow();
    }

    private static Citizen citizen(GameTestHelper helper, Resident resident) {
        Citizen citizen = ModEntities.CITIZEN.get().create(helper.getLevel());
        citizen.become(resident);
        citizen.moveTo(helper.absolutePos(new BlockPos(3, 1, 2)), 0, 0);
        return citizen;
    }

    @GameTest(template = PLATFORM)
    public static void bothCitiesHaveTheirPeople(GameTestHelper helper) {
        for (Site site : List.of(CINDARIA, ESTELARIA)) {
            List<Resident> people = Residents.of(site);
            for (Job job : List.of(Job.RULER, Job.GUARD, Job.CLERK, Job.BANKER, Job.EMISSARY)) {
                helper.assertTrue(people.stream().anyMatch(person -> person.job() == job), "falta " + job + " em " + site.key());
            }
            near(helper, people.stream().map(Resident::key).distinct().count(), people.size(), "ninguem repetido em " + site.key());
            for (ShopKind kind : ShopKind.values()) {
                helper.assertTrue(people.stream().anyMatch(person -> person.shop() == kind), "falta a loja " + kind + " em " + site.key());
            }
            helper.assertTrue(!CityPlan.of(site).lots().isEmpty(), "sem predios em " + site.key());
        }
        helper.succeed();
    }

    /** O portal de Cindária deixa cada um no meio da praça central, com o caminho livre. */
    @GameTest(template = PLATFORM)
    public static void theGatewayEndsInTheMainPlaza(GameTestHelper helper) {
        for (Country country : Country.LANDS) {
            for (long seed = 1; seed <= 20; seed++) {
                Site site = new Site(country, 0, 5000, 70, -5000, seed);
                BlockPos at = Gateways.center(site);
                helper.assertTrue(at.equals(CityPlan.of(site).standing(at.getX(), at.getZ())), "centro ocupado em " + site);
            }
        }
        ServerPlayer player = player(helper);
        var before = player.position();
        helper.assertTrue(Gateways.act(player, Gateways.ACTION, "nevaria"), "a acao e do portal");
        helper.assertFalse(Arrival.isPending(player), "longe de um portal, o pedido nao vale");
        near(helper, player.position().distanceTo(before), 0, "ficou no lugar");
        finish(helper, player);
    }

    /** Dois minutos de tolerância só para quem já tinha entrado; perseguido fica perseguido. */
    @GameTest(template = PLATFORM)
    public static void theWatchDecidesWhoEnters(GameTestHelper helper) {
        near(helper, Watch.next(Watch.OUTSIDE, true, false), Watch.HUNTED, "entrou sem os titulos");
        near(helper, Watch.next(Watch.OUTSIDE, true, true), Watch.ADMITTED, "entrou com os titulos");
        near(helper, Watch.next(Watch.OUTSIDE, false, false), Watch.OUTSIDE, "ficou na ilha de entrada");
        near(helper, Watch.next(Watch.HUNTED, false, false), Watch.HUNTED, "sair da ilha nao basta");
        int state = Watch.next(Watch.ADMITTED, true, false);
        near(helper, state, Watch.GRACE, "perdeu os titulos la dentro");
        near(helper, Watch.next(state, true, true), Watch.ADMITTED, "recuperou os titulos");
        near(helper, Watch.next(state, false, false), Watch.OUTSIDE, "saiu a tempo");
        for (int second = 1; second <= Watch.GRACE; second++) {
            helper.assertTrue(state > 0, "o prazo acabou cedo: " + second);
            state = Watch.next(state, true, false);
        }
        near(helper, state, Watch.HUNTED, "o prazo acabou");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void twoKnighthoodsOpenTheGate(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        helper.assertFalse(Watch.mayEnter(player), "ninguem entra sem titulos");
        Reputation.add(player, Country.NEVARIA, 300);
        // A reputação com a própria Estelária não conta.
        Reputation.add(player, Country.ESTELARIA, 300);
        helper.assertFalse(Watch.mayEnter(player), "um titulo so nao basta");
        Reputation.add(player, Country.CINDARIA, 300);
        near(helper, Watch.knightedIn(Reputation.of(player)), 2, "titulos de cavaleiro");
        helper.assertTrue(Watch.mayEnter(player), "dois titulos abrem o portao");
        Reputation.add(player, Country.NEVARIA, -400);
        helper.assertFalse(Watch.mayEnter(player), "virar procurado tira o titulo e fecha o portao");
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void titlesOfBothKingdoms(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Reputation.add(player, Country.CINDARIA, 700);
        Reputation.add(player, Country.ESTELARIA, 700);
        var held = Reputation.of(player).titles();
        helper.assertTrue(held.containsAll(List.of(Title.CINDARIA_FRIEND, Title.CINDARIA_KNIGHT, Title.CINDARIA_LORD, Title.ESTELARIA_FRIEND,
                Title.ESTELARIA_KNIGHT, Title.ESTELARIA_LORD)), "titulos: " + held);
        finish(helper, player);
    }

    /** O ovo e a experiência saem uma vez só, mesmo pedindo de novo. */
    @GameTest(template = PLATFORM)
    public static void theEggIsGivenOnce(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Citizen orin = citizen(helper, Residents.of(ESTELARIA).stream().filter(person -> person.job() == Job.RULER).findFirst().orElseThrow());
        Reputation.add(player, Country.ESTELARIA, 699);
        Court.act(player, orin, "egg", "");
        RoyalScenes.skip(player);
        near(helper, player.getInventory().countItem(Items.DRAGON_EGG), 0, "so para o posto maximo");
        Reputation.add(player, Country.ESTELARIA, 1);
        int before = player.totalExperience;
        for (int i = 0; i < 2; i++) {
            Court.act(player, orin, "egg", "");
            RoyalScenes.skip(player);
        }
        near(helper, player.getInventory().countItem(Items.DRAGON_EGG), 1, "um ovo");
        near(helper, player.totalExperience - before, Court.DRAGON_XP, "experiencia do dragao");
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void theForgeRepairsAndImproves(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Citizen smith = citizen(helper, keeper(CINDARIA, ShopKind.WEAPONS));
        var sharpness = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(sharpness, 5);
        sword.setDamageValue(sword.getMaxDamage() / 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        Shop.trade(player, smith, "repair", "", 0);
        helper.assertTrue(sword.isDamaged(), "sem coroas nao ha conserto");
        Journey.change(player, journey -> journey.withCoins(10_000));
        int price = Services.repairPrice(sword);
        Shop.trade(player, smith, "repair", "", 0);
        helper.assertFalse(sword.isDamaged(), "consertada");
        near(helper, 10_000 - Journey.get(player).coins(), price, "preco do conserto");
        Shop.trade(player, smith, "improve", "", 0);
        near(helper, sword.getEnchantmentLevel(sharpness), 6, "um nivel acima do maximo");
        helper.assertTrue(sword.has(ModComponents.TEMPERED), "marcada como reforcada");
        int left = Journey.get(player).coins();
        Shop.trade(player, smith, "improve", "", 0);
        Shop.trade(player, smith, "enchant", "", 0);
        near(helper, sword.getEnchantmentLevel(sharpness), 6, "so uma vez");
        near(helper, Journey.get(player).coins(), left, "sem cobrar de novo");
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void theStarsEnchant(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Citizen mage = citizen(helper, keeper(ESTELARIA, ShopKind.MAGIC));
        Journey.change(player, journey -> journey.withCoins(1000));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOOK));
        Shop.trade(player, mage, "enchant", "", 0);
        near(helper, Journey.get(player).coins(), 1000, "livro nao");
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        Shop.trade(player, mage, "enchant", "", 0);
        helper.assertTrue(sword.isEnchanted(), "encantada");
        Shop.trade(player, mage, "enchant", "", 0);
        near(helper, Journey.get(player).coins(), 1000 - Services.ENCHANT, "cobrado uma vez");
        // O mesmo pedido em uma loja comum não faz nada.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
        Shop.trade(player, citizen(helper, keeper(ESTELARIA, ShopKind.FOOD)), "enchant", "", 0);
        helper.assertFalse(player.getMainHandItem().isEnchanted(), "a loja de comida nao encanta");
        finish(helper, player);
    }

    /** Uma encomenda para lá aponta para o mundo certo; o resto acontece sempre no mundo normal. */
    @GameTest(template = PLATFORM)
    public static void questsKnowTheirWorld(GameTestHelper helper) {
        for (Country country : List.of(Country.CINDARIA, Country.ESTELARIA)) {
            near(helper, QuestDef.all().values().stream().filter(def -> def.country().orElse(null) == country && def.story() == 0 && !def.contract()
                    && def.type() != QuestType.TRIAL && def.type() != QuestType.DUNGEON).count(), 12, "missoes de " + country);
            Quest parcel = new Quest("x", QuestType.PARCEL, 0, "", true, 0, 0, country.id() + ":0:5", 0, 1, 0, 0, 0);
            helper.assertTrue(parcel.dimension() == country.dimension, "encomenda para " + country);
            Quest camp = new Quest("x", QuestType.CAMP, 0, "", true, 0, 0, country.id() + ":0", 0, 1, 0, 0, 0);
            helper.assertTrue(camp.dimension() == Level.OVERWORLD, "acampamento de " + country);
        }
        helper.succeed();
    }
}
