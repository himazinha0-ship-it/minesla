package dev.minesla.rpg.kingdom.city;

import dev.minesla.rpg.kingdom.home.HomeKind;
import dev.minesla.rpg.kingdom.people.Resident;
import dev.minesla.rpg.kingdom.people.Residents;
import dev.minesla.rpg.kingdom.world.Hash;
import dev.minesla.rpg.kingdom.world.Site;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;

/**
 * Uma casa em que ninguém mora, e que por isso pode ser vendida. Sai da planta, como tudo na cidade; só quem comprou é salvo.
 *
 * @param area metros quadrados de piso, somando os andares
 */
public record HomeListing(HomeKind kind, Lot lot, int floors, int area) {
    private static final Map<Site, List<HomeListing>> VACANT = new ConcurrentHashMap<>();

    public static void clear() {
        VACANT.clear();
    }

    /** Uma casa de cada tipo que ainda esteja livre, da mais barata para a mais cara. */
    public static List<HomeListing> offers(Site site, Predicate<Lot> isTaken) {
        List<HomeListing> offers = new ArrayList<>();
        for (HomeListing home : vacant(site)) {
            if ((offers.isEmpty() || offers.getLast().kind != home.kind) && !isTaken.test(home.lot)) {
                offers.add(home);
            }
        }
        return offers;
    }

    /** Todas as casas vazias da cidade, por tipo. */
    static List<HomeListing> vacant(Site site) {
        return VACANT.computeIfAbsent(site, HomeListing::find);
    }

    private static List<HomeListing> find(Site site) {
        CityPlan plan = CityPlan.of(site);
        Set<BlockPos> lived = Residents.of(site).stream().map(Resident::home).collect(Collectors.toSet());
        List<HomeListing> homes = new ArrayList<>();
        for (Lot lot : plan.lots()) {
            if (lot.landmark() == null && lot.shop() == null && !lived.contains(plan.doorstep(lot))) {
                Houses.Shape shape = Houses.shape(lot, site.country());
                int floor = (shape.a1() - shape.a0() - 1) * (shape.b1() - shape.b0() - 1);
                homes.add(new HomeListing(kind(shape.model()), lot, shape.floors(), floor * shape.floors()));
            }
        }
        plan.estates().forEach(lot -> homes.add(new HomeListing(HomeKind.MANSION, lot, 3, Mansion.area())));
        // As maiores de cada tipo primeiro, para o preço valer; a ordem entre iguais muda de uma cidade para outra.
        homes.sort(Comparator.comparing((HomeListing home) -> home.kind).thenComparing(home -> -home.area)
                .thenComparing(home -> Hash.mix(site.seed(), home.lot.id(), 17)));
        return List.copyOf(homes);
    }

    /** O tipo da casa de um terreno. */
    public static HomeKind kind(Site site, Lot lot) {
        return lot.id() >= CityPlan.ESTATE ? HomeKind.MANSION : kind(Houses.shape(lot, site.country()).model());
    }

    private static HomeKind kind(Houses.Model model) {
        return switch (model) {
            case SHACK -> HomeKind.SHACK;
            case COTTAGE -> HomeKind.COTTAGE;
            case PORCH -> HomeKind.PORCH;
            case LONGHOUSE -> HomeKind.LONGHOUSE;
            case TOWNHOUSE, OVERHANG, WING -> HomeKind.TOWNHOUSE;
            case TALL -> HomeKind.TALL;
            case TOWER -> HomeKind.TOWER;
            case MANSION -> HomeKind.NOBLE;
        };
    }

    /** A rua em frente à porta. */
    public static BlockPos front(CityPlan plan, Lot lot) {
        return plan.doorstep(lot);
    }
}
