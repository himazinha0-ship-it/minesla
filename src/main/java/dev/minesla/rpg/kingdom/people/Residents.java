package dev.minesla.rpg.kingdom.people;

import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.city.Landmark;
import dev.minesla.rpg.kingdom.city.Landmarks;
import dev.minesla.rpg.kingdom.city.Lot;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.Isles;
import dev.minesla.rpg.kingdom.world.Site;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;

/** A lista de moradores de cada cidade. Sai da planta, então é sempre a mesma e não precisa ser salva. */
public final class Residents {
    public static final int CAPITAL_PEOPLE = 400;
    public static final int CAPITAL_GUARDS = 100;
    public static final int TOWN_PEOPLE = 60;
    public static final int TOWN_GUARDS = 15;
    /** Quantas aparências existem para cada profissão. */
    public static final int LOOKS = 4;

    /** Ninguém mora longe de onde passa o dia: dá para ir a pé. */
    private static final int WALK = 110;

    /** A guarda da ponte de Estelária: (x, blocos para fora da muralha). */
    private static final int[][] GATE_POSTS = {{-4, 56}, {4, 56}, {-4, 40}, {4, 40}, {-5, 6}, {5, 6}, {-5, 18}, {5, 18}};

    private static final Map<Site, List<Resident>> LISTS = new ConcurrentHashMap<>();
    private static final Set<Site> PREPARING = ConcurrentHashMap.newKeySet();

    private Residents() {}

    public static List<Resident> of(Site site) {
        return LISTS.computeIfAbsent(site, Residents::settle);
    }

    /** Faz a lista em segundo plano, se ainda não existe. A da capital leva mais de meio segundo com a planta. */
    public static void prepare(Site site) {
        if (!LISTS.containsKey(site) && PREPARING.add(site)) {
            Util.backgroundExecutor().execute(() -> of(site));
        }
    }

    public static void clear() {
        PREPARING.clear();
        LISTS.clear();
    }

    private static List<Resident> settle(Site site) {
        CityPlan plan = CityPlan.of(site);
        RandomSource random = RandomSource.create(site.seed() + 77);
        List<Resident> people = new ArrayList<>();
        // Milhares de contas repetem as mesmas portas: cada uma é medida uma vez só.
        Map<Lot, BlockPos> doors = new IdentityHashMap<>();
        plan.lots().forEach(lot -> doors.put(lot, plan.doorstep(lot)));
        List<Lot> homes = plan.lots().stream().filter(lot -> lot.landmark() == null && lot.shop() == null).toList();
        for (Lot lot : plan.lots()) {
            if (lot.shop() != null) {
                BlockPos behind = lot.at(plan, lot.width() / 2, 1, 6);
                add(people, site, random, Job.SHOPKEEPER, doors.get(lot), behind, lot, -1);
            } else if (lot.landmark() == Landmark.GUILD || lot.landmark() == Landmark.GUILD_HQ) {
                BlockPos behind = lot.at(plan, (lot.width() - 1) / 2, 1, lot.depth() - 5);
                add(people, site, random, Job.CLERK, doors.get(lot), behind, lot, -1);
            } else if (lot.landmark() == Landmark.BANK) {
                add(people, site, random, Job.BANKER, doors.get(lot), lot.at(plan, lot.width() / 2, 1, Landmarks.BANK_KEEPER_B), lot, -1);
            }
        }
        for (CityPlan.Stop stop : plan.stops()) {
            // Ao lado da frente da carruagem.
            BlockPos beside = stop.pos().relative(stop.facing().getClockWise(), 3).relative(stop.facing(), 2);
            int look = random.nextInt(LOOKS);
            people.add(new Resident(site, people.size(), Job.COACHMAN, look, Names.pick(site.country(), look, random),
                    beside, beside, stop.facing().getClockWise(), null, stop.id(), List.of()));
        }
        List<BlockPos> hubs = hubs(plan);
        List<Lot> places = plan.lots().stream().filter(lot -> lot.shop() != null || lot.landmark() != null && lot.landmark() != Landmark.WALL_TOWER
                && lot.landmark() != Landmark.CASTLE).toList();
        int total = site.isCapital() ? CAPITAL_PEOPLE : TOWN_PEOPLE;
        int weights = 0;
        for (Job job : Job.values()) {
            weights += job.weight;
        }
        while (people.size() < total) {
            int roll = random.nextInt(weights);
            Job job = Job.SMITH;
            for (Job each : Job.values()) {
                roll -= each.weight;
                if (roll < 0) {
                    job = each;
                    break;
                }
            }
            // Metade mora perto do prédio do ofício; os outros se espalham pela cidade e trabalham no próprio bairro.
            Lot place = random.nextBoolean() ? workplace(plan, job) : null;
            Lot home;
            if (place == null) {
                home = homes.get(random.nextInt(homes.size()));
                BlockPos door = doors.get(home);
                List<Lot> close = places.stream().filter(lot -> doors.get(lot).closerThan(door, WALK)).toList();
                place = close.isEmpty() ? home : close.get(random.nextInt(close.size()));
            } else {
                BlockPos door = doors.get(place);
                List<Lot> close = homes.stream().filter(lot -> doors.get(lot).closerThan(door, WALK)).toList();
                home = close.isEmpty() ? homes.stream().min(Comparator.comparingDouble(lot -> doors.get(lot).distSqr(door))).orElseThrow()
                        : close.get(random.nextInt(close.size()));
            }
            BlockPos work = doors.get(place);
            add(people, site, random, job, doors.get(home), work, home, -1);
        }
        int guards = site.isCapital() ? CAPITAL_GUARDS : TOWN_GUARDS;
        List<BlockPos> streets = plan.streetPoints();
        for (int i = 0; i < guards; i++) {
            // Dois em cada cinco guardam as praças e os portões; os outros se espalham pela cidade.
            BlockPos post = i % 5 < 2 ? hubs.get((i / 5 * 2 + i % 5) % hubs.size())
                    : streets.get((int) ((i + 0.5) * streets.size() / guards));
            add(people, site, random, Job.GUARD, post, post, homes.get(random.nextInt(homes.size())), -1);
        }
        court(people, plan, random);
        patrons(people, plan, random);
        BlockPos desk = plan.realtor();
        int look = random.nextInt(LOOKS);
        people.add(new Resident(site, people.size(), Job.REALTOR, look, Names.pick(site.country(), look, random), desk, desk, Direction.SOUTH, null, -1, List.of()));
        Routines routines = new Routines(plan, doors, RandomSource.create(site.seed() + 78));
        people.replaceAll(person -> person.job().isFixed() || person.job() == Job.SENTINEL || person.job() == Job.PATRON ? person : routines.plan(person));
        return List.copyOf(people);
    }

    /** Sempre por último, para os números de quem já existia não mudarem. */
    private static void court(List<Resident> people, CityPlan plan, RandomSource random) {
        Site site = plan.site();
        Direction out = Direction.SOUTH;
        boolean stars = site.country() == Country.ESTELARIA;
        BlockPos outside = stars ? Isles.pavilion(site) : new BlockPos(site.x() + 9, site.y() + 1, site.minZ() + site.size() + 14);
        int look = random.nextInt(LOOKS);
        people.add(new Resident(site, people.size(), Job.EMISSARY, look, Names.pick(site.country(), look, random), outside, outside, out, null, -1, List.of()));
        for (int[] post : stars ? GATE_POSTS : new int[0][]) {
            BlockPos at = new BlockPos(site.x() + post[0], Isles.deck(site) + 1, site.minZ() + site.size() + post[1]);
            people.add(new Resident(site, people.size(), Job.SENTINEL, random.nextInt(LOOKS), Names.pick(site.country(), 0, random), at, at, out, null, -1, List.of()));
        }
        for (Lot lot : plan.lots()) {
            if (lot.landmark() == Landmark.CASTLE) {
                int middle = lot.width() / 2;
                BlockPos throne = lot.at(plan, middle, 2, Landmarks.throne(lot.depth()) - 2);
                people.add(new Resident(site, people.size(), Job.RULER, 0, Names.ruler(site.country()), throne, throne, lot.facing(), null, -1, List.of()));
                for (int[] post : new int[][] {{-8, -3}, {8, -3}, {-5, -18}, {5, -18}}) {
                    BlockPos at = lot.at(plan, middle + post[0], 1, Landmarks.throne(lot.depth()) + post[1]);
                    add(people, site, random, Job.SENTINEL, at, at, lot, -1);
                }
            }
        }
    }

    /** Quem ocupa as cadeiras das tavernas e das guildas: pelo menos um em cada lugar. */
    private static void patrons(List<Resident> people, CityPlan plan, RandomSource random) {
        for (Lot lot : plan.lots()) {
            boolean empty = true;
            for (Landmarks.Chair chair : Landmarks.chairs(lot)) {
                if (empty || random.nextInt(3) == 0) {
                    BlockPos seat = lot.at(plan, chair.a(), 1, chair.b());
                    int look = random.nextInt(LOOKS);
                    people.add(new Resident(plan.site(), people.size(), Job.PATRON, look, Names.pick(plan.site().country(), look, random), seat, seat,
                            lot.turn().rotate(chair.facing()), null, -1, List.of()));
                    empty = false;
                }
            }
        }
    }

    /** Onde a cidade se junta: a praça central (que conta por quatro), as guildas e as paradas de carruagem. */
    private static List<BlockPos> hubs(CityPlan plan) {
        List<BlockPos> hubs = new ArrayList<>();
        BlockPos center = plan.site().center();
        for (int i = 0; i < 4; i++) {
            hubs.add(plan.streetAt(center.getX(), center.getZ()));
        }
        for (Lot lot : plan.lots()) {
            if (lot.landmark() == Landmark.GUILD || lot.landmark() == Landmark.GUILD_HQ) {
                hubs.add(plan.doorstep(lot));
            }
        }
        for (CityPlan.Stop stop : plan.stops()) {
            hubs.add(plan.streetAt(stop.pos().getX(), stop.pos().getZ()));
        }
        return hubs;
    }

    private static Lot workplace(CityPlan plan, Job job) {
        for (Landmark place : job.places) {
            for (Lot lot : plan.lots()) {
                if (lot.landmark() == place) {
                    return lot;
                }
            }
        }
        return null;
    }

    private static void add(List<Resident> people, Site site, RandomSource random, Job job, BlockPos home, BlockPos work, Lot lot, int stop) {
        Direction facing = lot.facing();
        int look = random.nextInt(LOOKS);
        people.add(new Resident(site, people.size(), job, look, Names.pick(site.country(), look, random), home, work, facing,
                lot.shop(), stop, List.of()));
    }
}
