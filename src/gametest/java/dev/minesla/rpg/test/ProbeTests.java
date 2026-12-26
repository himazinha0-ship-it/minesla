package dev.minesla.rpg.test;

import dev.minesla.rpg.kingdom.city.*;
import dev.minesla.rpg.kingdom.people.*;
import dev.minesla.rpg.kingdom.world.*;
import java.util.*;
import java.util.stream.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class ProbeTests {
    @GameTest(template = "platform", timeoutTicks = 2000)
    public static void probeCity(GameTestHelper helper) {
        for (int index = 0; index < 2; index++) for (long seed = 1; seed < 4; seed++) {
            Site site = new Site(Country.NEVARIA, index, (int) seed * 9000, 70, -5000 - index * 7000, seed * 7919);
            CityPlan plan = CityPlan.of(site);
            Map<Integer, Integer> steps = new TreeMap<>(), shops = new TreeMap<>(), marks = new TreeMap<>();
            for (Lot lot : plan.lots()) {
                int worst = 0;
                for (int b = -1; b >= -4; b--) {
                    BlockPos at = lot.at(plan, (lot.width() - 1) / 2, 0, b);
                    int diff = plan.floor(at.getX(), at.getZ()).getY() - at.getY();
                    if (Math.abs(diff) > Math.abs(worst)) worst = diff;
                }
                (lot.landmark() != null ? marks : lot.shop() != null ? shops : steps).merge(worst, 1, Integer::sum);
                if (lot.shop() != null && worst > 0) {
                    StringBuilder s = new StringBuilder();
                    for (int b = 4; b >= -6; b--) { BlockPos at = lot.at(plan, (lot.width() - 1) / 2, 0, b); s.append(plan.floor(at.getX(), at.getZ()).getY() - at.getY()).append(plan.ground(at.getX() - site.minX(), at.getZ() - site.minZ()).name().charAt(0)).append(' '); }
                    System.out.println("[probe] loja " + lot.shop() + " " + lot.facing() + " " + s);
                }
            }
            System.out.println("[probe] " + site.key() + " casas " + steps + " lojas " + shops + " predios " + marks);
            for (int hour : new int[] {2000, 5000, 7000, 10000, 13000}) {
                List<BlockPos> all = Residents.of(site).stream().filter(p -> !p.job().staysPut()).map(p -> p.where(hour)).filter(Objects::nonNull).toList();
                List<Integer> near = all.stream().map(p -> (int) all.stream().filter(o -> o.distManhattan(p) < 12).count()).sorted().toList();
                long distinct = all.stream().distinct().count();
                System.out.println("[probe]   " + hour + " na rua " + all.size() + " pontos " + distinct + " vizinhos mediana " + near.get(near.size() / 2) + " max " + near.getLast()
                        + " na praca " + all.stream().filter(p -> p.closerThan(site.center(), 50)).count());
            }
        }
        helper.succeed();
    }
}
