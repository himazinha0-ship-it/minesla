package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.StatTests.finish;
import static dev.minesla.rpg.test.StatTests.near;
import static dev.minesla.rpg.test.StatTests.player;

import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.KingdomData;
import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.city.HomeListing;
import dev.minesla.rpg.kingdom.city.Lot;
import dev.minesla.rpg.kingdom.home.HomeKind;
import dev.minesla.rpg.kingdom.home.Homes;
import dev.minesla.rpg.kingdom.people.Resident;
import dev.minesla.rpg.kingdom.people.Residents;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.registry.ModComponents;
import dev.minesla.rpg.registry.ModItems;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class HomeTests {
    private static final String PLATFORM = "platform";
    private static final Site CAPITAL = new Site(Country.NEVARIA, 0, 0, 70, -5000, 11);

    /** Toda capital vende de casebre a mansão, toda cidade vende alguma coisa, e ninguém mora em uma casa à venda. */
    @GameTest(template = PLATFORM)
    public static void everyCitySellsHomes(GameTestHelper helper) {
        for (Country country : Country.values()) {
            for (int index = 0; index < (country.isLand() ? 6 : 1); index++) {
                for (int layout = Site.FIRST_LAYOUT; layout <= Site.LAYOUT; layout++) {
                    Site site = new Site(country, index, 0, 70, -5000, 77 * index + country.ordinal(), layout);
                    CityPlan plan = CityPlan.of(site);
                    List<HomeListing> offers = HomeListing.offers(site, lot -> false);
                    helper.assertTrue(offers.size() >= (site.isCapital() ? HomeKind.values().length : 2), site.key() + " vende so " + offers.size());
                    Set<BlockPos> lived = Residents.of(site).stream().map(Resident::home).collect(Collectors.toSet());
                    for (HomeListing home : offers) {
                        helper.assertFalse(lived.contains(plan.doorstep(home.lot())), "mora gente na casa a venda");
                        helper.assertTrue(home.area() > 8 && HomeListing.kind(site, home.lot()) == home.kind(), "medidas da casa");
                        helper.assertTrue(plan.property(home.lot().id()).equals(home.lot()), "numero do terreno");
                        BlockPos inside = home.lot().at(plan, home.lot().width() / 2, 1, home.lot().depth() / 2);
                        helper.assertTrue(home.lot().equals(plan.propertyAt(inside.getX(), inside.getZ())), "dono daquele ponto");
                    }
                }
            }
        }
        helper.succeed();
    }

    /** As mansões cabem inteiras em parques, sem tocar em rua nem em casa. */
    @GameTest(template = PLATFORM)
    public static void mansionsFitInParks(GameTestHelper helper) {
        CityPlan plan = CityPlan.of(CAPITAL);
        helper.assertTrue(!plan.estates().isEmpty(), "sem mansao na capital");
        for (Lot lot : plan.estates()) {
            for (int u = lot.u(); u < lot.u() + lot.sizeU(); u++) {
                for (int v = lot.v(); v < lot.v() + lot.sizeV(); v++) {
                    helper.assertTrue(plan.ground(u, v) == CityPlan.Ground.PARK, "mansao fora do parque");
                }
            }
        }
        helper.succeed();
    }

    /** Comprar cobra uma vez, dá as chaves, tira a casa da lista e põe outra igual no lugar. */
    @GameTest(template = PLATFORM)
    public static void buyingAHome(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Set<Integer> before = new HashSet<>(Homes.offers(player, CAPITAL).stream().map(home -> home.lot().id()).toList());
        HomeListing home = Homes.offers(player, CAPITAL).getFirst();
        int lot = home.lot().id();
        helper.assertFalse(Homes.buy(player, CAPITAL, lot), "comprou sem dinheiro");
        Journey.change(player, journey -> journey.withCoins(home.kind().price + 5));
        helper.assertFalse(Homes.buy(player, CAPITAL, CityPlan.of(CAPITAL).lots().getFirst().id()), "comprou o que nao esta a venda");
        helper.assertTrue(Homes.buy(player, CAPITAL, lot), "nao comprou");
        near(helper, Journey.get(player).coins(), 5, "preco");
        helper.assertTrue(player.getUUID().equals(KingdomData.of(helper.getLevel()).owner(CAPITAL, lot)), "dono");
        Journey.change(player, journey -> journey.withCoins(100_000));
        helper.assertFalse(Homes.buy(player, CAPITAL, lot), "vendeu duas vezes");
        long keys = player.getInventory().items.stream().filter(stack -> stack.is(ModItems.HOUSE_KEY.get()) && stack.get(ModComponents.HOUSE_KEY).lot() == lot)
                .mapToInt(stack -> stack.getCount()).sum();
        near(helper, keys, 2, "duas chaves");
        List<HomeListing> after = Homes.offers(player, CAPITAL);
        helper.assertTrue(after.size() == before.size() && after.getFirst().kind() == home.kind() && after.getFirst().lot().id() != lot, "outra casa entra no lugar");
        KingdomData saved = KingdomData.load(KingdomData.of(helper.getLevel()).save(new net.minecraft.nbt.CompoundTag(), helper.getLevel().registryAccess()),
                helper.getLevel().registryAccess());
        helper.assertTrue(player.getUUID().equals(saved.owner(CAPITAL, lot)), "a compra e salva");
        finish(helper, player);
    }
}
