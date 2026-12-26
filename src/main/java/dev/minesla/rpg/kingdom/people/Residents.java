package dev.minesla.rpg.kingdom.people;

import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.city.Landmark;
import dev.minesla.rpg.kingdom.city.Lot;
import dev.minesla.rpg.kingdom.world.Site;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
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

    private static final Map<Site, List<Resident>> LISTS = new ConcurrentHashMap<>();

    private Residents() {}

    public static List<Resident> of(Site site) {
        return LISTS.computeIfAbsent(site, Residents::settle);
    }

    public static void clear() {
        LISTS.clear();
    }

    private static List<Resident> settle(Site site) {
        CityPlan plan = CityPlan.of(site);
        RandomSource random = RandomSource.create(site.seed() + 77);
        List<Resident> people = new ArrayList<>();
        List<Lot> homes = plan.lots().stream().filter(lot -> lot.landmark() == null && lot.shop() == null).toList();
        for (Lot lot : plan.lots()) {
            if (lot.shop() != null) {
                BlockPos behind = lot.at(plan, lot.width() / 2, 1, 6);
                add(people, site, random, Job.SHOPKEEPER, front(plan, lot), behind, lot, -1);
            } else if (lot.landmark() == Landmark.GUILD || lot.landmark() == Landmark.GUILD_HQ) {
                BlockPos behind = lot.at(plan, (lot.width() - 1) / 2, 1, lot.depth() - 5);
                add(people, site, random, Job.CLERK, front(plan, lot), behind, lot, -1);
            }
        }
        for (CityPlan.Stop stop : plan.stops()) {
            // Ao lado da frente da carruagem.
            BlockPos beside = stop.pos().relative(stop.facing().getClockWise(), 3).relative(stop.facing(), 2);
            people.add(new Resident(site, people.size(), Job.COACHMAN, random.nextInt(LOOKS), Names.pick(site.country(), random),
                    beside, beside, stop.facing().getClockWise(), null, stop.id()));
        }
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
            Lot home = homes.get(random.nextInt(homes.size()));
            Lot place = workplace(plan, job);
            add(people, site, random, job, front(plan, home), place == null ? site.center().above() : front(plan, place), home, -1);
        }
        int guards = site.isCapital() ? CAPITAL_GUARDS : TOWN_GUARDS;
        List<BlockPos> streets = plan.streetPoints();
        for (int i = 0; i < guards; i++) {
            BlockPos post = streets.get((int) ((i + 0.5) * streets.size() / guards));
            add(people, site, random, Job.GUARD, post, post, homes.get(random.nextInt(homes.size())), -1);
        }
        return List.copyOf(people);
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

    private static BlockPos front(CityPlan plan, Lot lot) {
        BlockPos door = lot.at(plan, lot.width() / 2, 1, -2);
        return plan.streetAt(door.getX(), door.getZ());
    }

    private static void add(List<Resident> people, Site site, RandomSource random, Job job, BlockPos home, BlockPos work, Lot lot, int stop) {
        Direction facing = lot.facing();
        people.add(new Resident(site, people.size(), job, random.nextInt(LOOKS), Names.pick(site.country(), random), home, work, facing,
                lot.shop(), stop));
    }
}
