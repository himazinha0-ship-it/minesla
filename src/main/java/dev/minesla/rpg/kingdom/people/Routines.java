package dev.minesla.rpg.kingdom.people;

import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.city.Landmark;
import dev.minesla.rpg.kingdom.city.Lot;
import dev.minesla.rpg.kingdom.city.ShopKind;
import dev.minesla.rpg.kingdom.people.Errand.Doing;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * As três rotinas de cada morador: um dia de trabalho, um de recados e um de folga; a guarda tem três rondas. Cada compromisso fica perto
 * de casa e tem um lugar só daquela pessoa, para ninguém ficar em cima de ninguém.
 */
final class Routines {
    static final int COUNT = 3;
    /** Até onde alguém vai a pé por um compromisso. */
    private static final int WALK = 130;
    /** De mais longe que isto, a praça central dá lugar à do bairro. */
    private static final int TO_SQUARE = 290;
    /** Cada hora marcada varia até isto para mais ou para menos. */
    private static final int LATE = 260;
    private static final int LAP = 1500;
    private static final int SHIFT = 12000;

    private final CityPlan plan;
    private final Map<Lot, BlockPos> doors;
    private final RandomSource random;
    private final Set<BlockPos> taken = new HashSet<>();
    private final List<Lot> shops;
    private final List<Lot> homes;
    private final List<Lot> sights;
    private final List<BlockPos> parks;

    Routines(CityPlan plan, Map<Lot, BlockPos> doors, RandomSource random) {
        this.plan = plan;
        this.doors = doors;
        this.random = random;
        shops = plan.lots().stream().filter(lot -> lot.shop() != null).toList();
        homes = plan.lots().stream().filter(lot -> lot.shop() == null && lot.landmark() == null).toList();
        sights = plan.lots().stream().filter(lot -> lot.landmark() != null && lot.landmark() != Landmark.WALL_TOWER && lot.landmark() != Landmark.GATE).toList();
        parks = plan.streetPoints().stream().filter(point -> plan.isPark(point.getX() + 5, point.getZ()) || plan.isPark(point.getX() - 5, point.getZ())
                || plan.isPark(point.getX(), point.getZ() + 5) || plan.isPark(point.getX(), point.getZ() - 5)).toList();
    }

    Resident plan(Resident person) {
        List<List<Errand>> days = new ArrayList<>();
        for (int i = 0; i < COUNT; i++) {
            days.add(person.job() == Job.GUARD ? patrol(person) : day(person, i));
        }
        return person.with(days);
    }

    private List<Errand> day(Resident person, int kind) {
        List<Errand> day = new ArrayList<>();
        switch (kind) {
            case 0 -> {
                bread(day, person, 700);
                work(day, person, 2300);
                square(day, person, 4300);
                work(day, person, 7300);
                shopping(day, person, 10600);
                evening(day, person, 12700);
                home(day, person, 14900);
            }
            case 1 -> {
                work(day, person, 1100);
                shopping(day, person, 3700);
                outing(day, person, 5700);
                work(day, person, 7900);
                visit(day, person, 10300);
                park(day, person, 12400);
                home(day, person, 14600);
            }
            default -> {
                bread(day, person, 2400);
                park(day, person, 4300);
                shopping(day, person, 6600);
                visit(day, person, 8800);
                square(day, person, 10900);
                evening(day, person, 13000);
                home(day, person, 15200);
            }
        }
        return List.copyOf(day);
    }

    /** Uma volta de oito paradas em torno do posto, sempre no mesmo sentido. */
    private List<Errand> patrol(Resident guard) {
        List<Errand> lap = new ArrayList<>();
        double turn = random.nextDouble() * Math.PI * 2;
        int way = random.nextBoolean() ? 1 : -1;
        for (int i = 0; i < SHIFT / LAP; i++) {
            double angle = turn + way * Math.PI * 2 * i / (SHIFT / LAP);
            double reach = 18 + random.nextInt(26);
            BlockPos near = guard.work().offset(Mth.floor(Math.cos(angle) * reach), 0, Mth.floor(Math.sin(angle) * reach));
            lap.add(new Errand(Doing.PATROL, i * LAP, spot(near, 9), Direction.fromYRot(Math.toDegrees(angle) - 90)));
        }
        lap.add(new Errand(Doing.HOME, SHIFT, guard.home(), Direction.NORTH));
        return List.copyOf(lap);
    }

    private void add(List<Errand> day, Doing doing, int hour, BlockPos at, Direction facing) {
        day.add(new Errand(doing, hour + random.nextInt(LATE * 2) - LATE, at, facing));
    }

    /** Em volta de um ponto, virado para ele. */
    private void around(List<Errand> day, Doing doing, int hour, BlockPos center, int reach) {
        BlockPos at = spot(center, reach);
        add(day, doing, hour, at, toward(at, center));
    }

    private static Direction toward(BlockPos from, BlockPos to) {
        return Direction.getNearest(to.getX() - from.getX(), 0, to.getZ() - from.getZ());
    }

    private void home(List<Errand> day, Resident person, int hour) {
        add(day, Doing.HOME, hour, person.home(), Direction.NORTH);
    }

    private void work(List<Errand> day, Resident person, int hour) {
        around(day, Doing.WORK, hour, person.work(), 13);
    }

    private void bread(List<Errand> day, Resident person, int hour) {
        store(day, Doing.BREAD, hour, person, shops.stream().filter(lot -> lot.shop() == ShopKind.BAKERY).toList(), 2);
    }

    private void shopping(List<Errand> day, Resident person, int hour) {
        store(day, Doing.SHOP, hour, person, shops, 6);
    }

    /** Uma das lojas mais próximas de casa: dentro, no balcão, enquanto couber gente; senão, olhando a vitrine. */
    private void store(List<Errand> day, Doing doing, int hour, Resident person, Collection<Lot> options, int choices) {
        Lot shop = near(person, options, choices);
        if (shop == null) {
            square(day, person, hour);
            return;
        }
        int middle = shop.width() / 2;
        int start = random.nextInt(3);
        for (int i = 0; i < 6 && random.nextInt(4) > 0; i++) {
            BlockPos inside = shop.at(plan, middle - 1 + (start + i) % 3, 1, 4 - i / 3);
            if (taken.add(inside)) {
                add(day, doing, hour, inside, shop.facing().getOpposite());
                return;
            }
        }
        BlockPos at = spot(doors.get(shop), 5);
        add(day, doing, hour, at, shop.facing().getOpposite());
    }

    private void square(List<Errand> day, Resident person, int hour) {
        BlockPos center = plan.site().center();
        if (flat(person.home(), center) < TO_SQUARE) {
            around(day, Doing.SQUARE, hour, center, plan.site().isCapital() ? 40 : 22);
        } else {
            Lot sight = near(person, sights, 1);
            around(day, Doing.SQUARE, hour, sight == null ? person.home() : doors.get(sight), 14);
        }
    }

    private void evening(List<Errand> day, Resident person, int hour) {
        Lot tavern = near(person, sights.stream().filter(lot -> lot.landmark() == Landmark.INN).toList(), 1);
        if (tavern != null) {
            around(day, Doing.TAVERN, hour, doors.get(tavern), 9);
        } else if (random.nextBoolean()) {
            visit(day, person, hour);
        } else {
            square(day, person, hour);
        }
    }

    /** O templo ou a guilda, o que houver por perto. */
    private void outing(List<Errand> day, Resident person, int hour) {
        Lot place = near(person, sights.stream().filter(lot -> lot.landmark() == Landmark.CATHEDRAL || lot.landmark() == Landmark.GUILD
                || lot.landmark() == Landmark.GUILD_HQ).toList(), 2);
        if (place == null) {
            shopping(day, person, hour);
        } else {
            around(day, place.landmark() == Landmark.CATHEDRAL ? Doing.PRAYER : Doing.GUILD, hour, doors.get(place), 8);
        }
    }

    private void park(List<Errand> day, Resident person, int hour) {
        List<BlockPos> close = parks.stream().filter(point -> flat(point, person.home()) < WALK).toList();
        if (close.isEmpty()) {
            square(day, person, hour);
            return;
        }
        BlockPos at = spot(close.get(random.nextInt(close.size())), 4);
        Direction green = Direction.Plane.HORIZONTAL.stream().filter(side -> plan.isPark(at.getX() + side.getStepX() * 5, at.getZ() + side.getStepZ() * 5))
                .findFirst().orElse(Direction.NORTH);
        add(day, Doing.PARK, hour, at, green);
    }

    /** Na porta de um conhecido, virado para ela. */
    private void visit(List<Errand> day, Resident person, int hour) {
        Lot friend = near(person, homes, 30);
        BlockPos at = spot(doors.get(friend), 3);
        add(day, Doing.VISIT, hour, at, friend.facing().getOpposite());
    }

    /** Um dos {@code choices} lugares mais perto de casa, se der para ir a pé. */
    private Lot near(Resident person, Collection<Lot> options, int choices) {
        List<Lot> close = options.stream().filter(lot -> flat(doors.get(lot), person.home()) < WALK)
                .sorted(Comparator.comparingDouble(lot -> flat(doors.get(lot), person.home()))).limit(choices).toList();
        return close.isEmpty() ? null : close.get(random.nextInt(close.size()));
    }

    private static double flat(BlockPos one, BlockPos two) {
        return Math.hypot(one.getX() - two.getX(), one.getZ() - two.getZ());
    }

    /** Um lugar vazio na rua que ainda não é de ninguém. */
    private BlockPos spot(BlockPos center, int reach) {
        for (int i = 0; i < 40; i++) {
            int wide = reach + i / 10 * 3;
            BlockPos at = plan.standing(center.getX() + random.nextInt(wide * 2 + 1) - wide, center.getZ() + random.nextInt(wide * 2 + 1) - wide);
            if (at != null && taken.add(at)) {
                return at;
            }
        }
        return plan.streetAt(center.getX(), center.getZ());
    }
}
