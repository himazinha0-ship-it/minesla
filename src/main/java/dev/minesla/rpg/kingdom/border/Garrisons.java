package dev.minesla.rpg.kingdom.border;

import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.kingdom.border.Soldier.Duty;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.kingdom.world.Outpost;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Quem vive nos postos de fronteira: os guardas dos dois lados, um comandante de cada país e três vendedores. */
final class Garrisons {
    private static final int NEAR = 88;
    private static final int FAR = 120;

    /** @param first se serve ao primeiro país do posto */
    private record Place(boolean first, Duty duty, int a, int b, Direction facing) {}

    private static final List<Place> PLACES = List.of(
            new Place(true, Duty.COMMANDER, -9, -8, Direction.EAST), new Place(false, Duty.COMMANDER, 12, 9, Direction.NORTH),
            new Place(true, Duty.GARRISON, -4, -31, Direction.NORTH), new Place(true, Duty.GARRISON, 4, -31, Direction.NORTH),
            new Place(true, Duty.GARRISON, 14, -19, Direction.EAST), new Place(true, Duty.GARRISON, 4, -9, Direction.SOUTH),
            new Place(false, Duty.GARRISON, 31, -4, Direction.EAST), new Place(false, Duty.GARRISON, 31, 4, Direction.EAST),
            new Place(false, Duty.GARRISON, 21, 7, Direction.WEST), new Place(false, Duty.GARRISON, 9, 4, Direction.WEST),
            new Place(true, Duty.VENDOR, -20, 21, Direction.NORTH), new Place(false, Duty.VENDOR, -12, 21, Direction.NORTH),
            new Place(true, Duty.VENDOR, -4, 21, Direction.NORTH));

    private static final Map<Integer, List<Soldier>> ACTIVE = new HashMap<>();

    private Garrisons() {}

    static void clear() {
        ACTIVE.clear();
    }

    static List<Soldier> at(int post) {
        return ACTIVE.getOrDefault(post, List.of());
    }

    static void leave(int post) {
        List<Soldier> gone = ACTIVE.remove(post);
        if (gone != null) {
            gone.forEach(Soldier::discard);
        }
    }

    static void tick(ServerLevel level, BorderData data) {
        for (Outpost post : KingdomMap.outposts(level)) {
            ServerPlayer near = level.players().stream().filter(player -> player.isAlive() && !player.isSpectator())
                    .min(java.util.Comparator.comparingDouble(player -> Convoys.flat(player, post.x(), post.z()))).orElse(null);
            double distance = near == null ? Double.MAX_VALUE : Convoys.flat(near, post.x(), post.z());
            boolean here = ACTIVE.containsKey(post.index());
            if (here && (distance > FAR || Wars.isFighting(post.index()))) {
                leave(post.index());
            } else if (!here && distance < NEAR && !Wars.isFighting(post.index()) && level.isPositionEntityTicking(post.at(0, 1, 0))
                    && level.isPositionEntityTicking(post.at(-Outpost.HALF, 1, -Outpost.HALF)) && level.isPositionEntityTicking(post.at(Outpost.HALF, 1, Outpost.HALF))) {
                arrive(level, post, Soldier.levelFor(near));
            }
        }
    }

    private static void arrive(ServerLevel level, Outpost post, int strength) {
        List<Soldier> all = new ArrayList<>();
        int number = 0;
        for (Place place : PLACES) {
            Country country = place.first ? post.first() : post.second();
            BlockPos at = post.at(place.a, 1, place.b);
            Soldier soldier = ModEntities.SOLDIER.get().create(level);
            float yaw = post.turn().rotate(place.facing).toYRot();
            soldier.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw, 0);
            soldier.setYBodyRot(yaw);
            soldier.setYHeadRot(yaw);
            soldier.become(country, place.duty, post.index(), place.duty == Duty.COMMANDER ? strength * 5 / 4 : strength, number++);
            level.addFreshEntity(soldier);
            all.add(soldier);
        }
        ACTIVE.put(post.index(), all);
    }
}
