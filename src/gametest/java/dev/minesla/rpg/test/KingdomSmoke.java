package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.SmokeClient.command;
import static dev.minesla.rpg.test.SmokeClient.shot;
import static dev.minesla.rpg.test.SmokeClient.step;

import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.city.Landmark;
import dev.minesla.rpg.kingdom.city.Lot;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.kingdom.world.Site;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Passeio pelos reinos: cidade vista de cima, prédios por fora e por dentro. */
final class KingdomSmoke {
    private static List<Site> sites = List.of();

    private KingdomSmoke() {}

    static void script(String name) {
        SmokeClient.prepareStudio();
        command(1, "gamemode spectator");
        command(1, "difficulty peaceful");
        command(1, "effect give @s night_vision infinite 0 true");
        step(1, () -> {
            var level = Minecraft.getInstance().getSingleplayerServer().overworld();
            sites = KingdomMap.sites(level);
            for (Site site : sites) {
                CityPlan plan = CityPlan.of(site);
                System.out.printf(Locale.ROOT, "[reino] %s: %d predios, %d lojas, %d especiais%n", site, plan.lots().size(),
                        plan.lots().stream().filter(lot -> lot.shop() != null).count(), plan.lots().stream().filter(lot -> lot.landmark() != null).count());
            }
        });
        String part = name.contains(":") ? name.substring(name.indexOf(':') + 1) : "capital";
        switch (part) {
            case "cidades" -> {
                for (int i = 1; i <= 5; i++) {
                    int index = i;
                    look(200, () -> above(sites.get(index), 0.5, -0.3, 95));
                    shot(400, "cidade-" + i);
                    look(1, () -> landmark(sites.get(index), Landmark.TOWNS[index - 1]));
                    shot(60, "cidade-" + i + "-especial");
                    look(1, () -> street(sites.get(index)));
                    shot(40, "cidade-" + i + "-rua");
                }
            }
            case "predios" -> {
                for (Landmark landmark : Landmark.values()) {
                    if (landmark != Landmark.WALL_TOWER && !List.of(Landmark.TOWNS).contains(landmark)) {
                        look(1, () -> landmark(sites.getFirst(), landmark));
                        shot(160, "predio-" + landmark.name().toLowerCase(Locale.ROOT));
                    }
                }
            }
            default -> {
                look(1, () -> above(sites.getFirst(), 0.5, -0.12, 120));
                shot(900, "capital-1-portao");
                look(1, () -> above(sites.getFirst(), 0.5, 0.3, 90));
                shot(600, "capital-2-centro");
                look(1, () -> street(sites.getFirst()));
                shot(200, "capital-3-rua");
                look(1, () -> landmark(sites.getFirst(), Landmark.CASTLE));
                shot(300, "capital-4-castelo");
                look(1, () -> landmark(sites.getFirst(), Landmark.GUILD_HQ));
                shot(300, "capital-5-guilda");
            }
        }
    }

    private static void look(int wait, Runnable action) {
        step(wait, action);
    }

    private static void above(Site site, double u, double v, int up) {
        double x = site.minX() + u * site.size();
        double z = site.minZ() + v * site.size();
        SmokeClient.view(new Vec3(x, site.y() + up, z), BlockPos.containing(x, site.y() + 5, z + up * 1.6));
    }

    private static void landmark(Site site, Landmark landmark) {
        Lot lot = CityPlan.of(site).lots().stream().filter(each -> each.landmark() == landmark).findFirst().orElse(null);
        if (lot == null) {
            System.out.println("[reino] faltou " + landmark);
            return;
        }
        double x = site.minX() + lot.u() + lot.sizeU() / 2.0;
        double z = site.minZ() + lot.v() + lot.sizeV() / 2.0;
        int y = site.y() + lot.level();
        double far = Math.max(lot.width(), lot.depth()) * 0.5 + 18;
        SmokeClient.view(new Vec3(x + lot.facing().getStepX() * far + 14, y + 16 + far * 0.3, z + lot.facing().getStepZ() * far + 14),
                BlockPos.containing(x, y + 8, z));
    }

    private static void street(Site site) {
        BlockPos at = CityPlan.of(site).streetPoints().stream().min(java.util.Comparator.comparingDouble(
                point -> point.distSqr(new BlockPos(site.x() - site.size() / 6, point.getY(), site.z())))).orElseThrow();
        SmokeClient.view(Vec3.atBottomCenterOf(at).add(0, 3, 0), at.offset(30, 4, 3));
    }
}
