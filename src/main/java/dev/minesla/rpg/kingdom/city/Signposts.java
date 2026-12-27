package dev.minesla.rpg.kingdom.city;

import com.google.common.collect.MapMaker;
import dev.minesla.rpg.kingdom.city.CityPlan.Ground;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.Site;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * As placas de direção das ruas. Cada poste tem uma placa em cada lado, com a seta contada a partir de quem está lendo, e segue o
 * caminho de verdade pelas ruas, com preferência pelas avenidas.
 */
public final class Signposts {
    /** Um lugar que as placas indicam: a chave do nome e o ponto da rua em frente a ele, medido no plano. */
    public record Goal(String key, int u, int v) {}

    /** Um poste no plano e, para cada destino, o lado para onde se deve ir. */
    public record Post(int u, int v, Map<Goal, Direction> ways) {}

    /** Blocos por casa da grade em que o caminho é procurado. */
    private static final int STEP = 2;
    /** Quantas casas seguidas na mesma direção já contam como um trecho do caminho. */
    private static final int LEG = 8;
    /** Custo de cada passo: pelo caminho principal de um destino, pelas avenidas e praças e pelas ruas. */
    private static final int ROUTE_COST = 1;
    private static final int AVENUE_COST = 2;
    private static final int STREET_COST = 6;
    private static final int FAR = Integer.MAX_VALUE;
    private static final int TEXT = 0xFFF1D0;
    private static final int GOLD = 0xFFD257;
    /** Só existem enquanto a planta da cidade existir. */
    private static final Map<CityPlan, Signposts> KNOWN = new MapMaker().weakKeys().makeMap();

    private final CityPlan plan;
    private final int side;
    private final List<Goal> goals = new ArrayList<>();
    private final Map<Goal, int[]> costs = new LinkedHashMap<>();
    private final List<Post> posts = new ArrayList<>();

    private Signposts(CityPlan plan) {
        this.plan = plan;
        side = plan.size() / STEP;
        findGoals();
        placePosts();
        // A grade só serve para montar as placas, e é grande.
        costs.clear();
    }

    public static Signposts of(CityPlan plan) {
        return KNOWN.computeIfAbsent(plan, Signposts::new);
    }

    public List<Post> posts() {
        return posts;
    }

    public List<Goal> goals() {
        return goals;
    }

    private void findGoals() {
        Site site = plan.site();
        for (Lot lot : plan.lots()) {
            if (lot.landmark() == null) {
                continue;
            }
            String key = switch (lot.landmark()) {
                case CASTLE -> "castle";
                case GUILD_HQ -> "guild";
                case GUILD -> site.isCapital() ? null : "guild";
                case MARKET_HALL -> "market";
                case STATION -> "station";
                case GATE, WALL_TOWER -> null;
                default -> site.isCapital() ? null : lot.landmark().name().toLowerCase(Locale.ROOT);
            };
            if (key != null) {
                BlockPos front = lot.at(plan, lot.width() / 2, 1, -2);
                goals.add(new Goal(key, front.getX() - site.minX(), front.getZ() - site.minZ()));
            }
        }
        List<String> order = List.of("castle", "guild", "market", "station");
        goals.sort(Comparator.comparingInt(goal -> order.contains(goal.key) ? order.indexOf(goal.key) : order.size()));
        for (Goal goal : goals) {
            costs.put(goal, spread(goal, new BitSet()));
            // O caminho da praça até lá é o que ganha placas nas curvas, então quem vem de outro lado é levado até ele.
            BitSet route = new BitSet();
            start().map(start -> path(goal, node(start.u, start.v))).orElse(List.of()).forEach(point -> route.set(point[0] / STEP * side + point[1] / STEP));
            costs.put(goal, spread(goal, route));
        }
    }

    private Optional<Goal> start() {
        return goals.stream().filter(each -> each.key.equals("guild")).findFirst();
    }

    private void placePosts() {
        int middle = plan.size() / 2;
        int half = plan.avenue() / 2;
        int plaza = plan.site().isCapital() ? 44 : 24;
        // Na praça central, de um lado e do outro, longe da carruagem, do quadro de notícias e dos portais.
        place(middle - plaza, middle - half - 3, 5);
        place(middle + plaza, middle - half - 3, 5);
        if (plan.site().isCapital()) {
            place(middle + 24, middle + 19, 5);
            for (int column = 1; column < 4; column++) {
                for (int row = 1; row < 4; row++) {
                    if (column != 2 || row != 2) {
                        int u = plan.line(column);
                        int v = plan.line(row);
                        place(u - half - 1, v - half - 1, 6);
                        place(u + half, v + half, 6);
                    }
                }
            }
        }
        // Quem entra por um portão encontra a primeira placa do lado oposto ao da guilda dali.
        int near = 40;
        int far = plan.size() - 1 - near;
        place(middle - half - 1, near, 8);
        place(middle - half - 1, far, 8);
        place(near, middle - half - 1, 8);
        place(far, middle - half - 1, 8);
        for (Goal goal : goals) {
            if (!goal.key.equals("guild")) {
                markTurns(goal);
            }
        }
    }

    /** Da praça até o destino, uma placa onde o caminho sai da avenida e em cada curva depois disso. */
    private void markTurns(Goal goal) {
        Goal start = start().orElseThrow();
        List<int[]> path = path(goal, node(start.u, start.v));
        Direction last = null;
        for (int from = 0; from < path.size() - 1; from = legEnd(path, from)) {
            Direction way = heading(path, from);
            if (legEnd(path, from) - from < LEG) {
                continue;
            }
            int[] corner = path.get(from);
            if (last != null && way != last && isStreet(path, from + LEG / 2)) {
                place(corner[0], corner[1], 8);
            }
            last = way;
        }
    }

    private boolean isStreet(List<int[]> path, int index) {
        return plan.ground(path.get(index)[0], path.get(index)[1]) == Ground.STREET;
    }

    /** Onde acaba o trecho reto que começa ali. */
    private static int legEnd(List<int[]> path, int from) {
        int at = from + 1;
        while (at < path.size() - 1 && heading(path, at) == heading(path, from)) {
            at++;
        }
        return at;
    }

    private static Direction heading(List<int[]> path, int index) {
        return toward(path.get(index + 1)[0] - path.get(index)[0], path.get(index + 1)[1] - path.get(index)[1]);
    }

    /** Põe um poste no lugar livre mais perto do ponto, se houver um e nenhum outro poste estiver ao lado. */
    private void place(int u, int v, int reach) {
        int[] best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (int du = -reach; du <= reach; du++) {
            for (int dv = -reach; dv <= reach; dv++) {
                int distance = du * du + dv * dv;
                if (distance < bestDistance && isFree(u + du, v + dv)) {
                    best = new int[] {u + du, v + dv};
                    bestDistance = distance;
                }
            }
        }
        if (best == null) {
            return;
        }
        for (Post other : posts) {
            if (Math.abs(other.u - best[0]) + Math.abs(other.v - best[1]) < 16) {
                return;
            }
        }
        Map<Goal, Direction> ways = new LinkedHashMap<>();
        for (Goal goal : goals) {
            Direction way = way(goal, best[0], best[1]);
            if (way != null) {
                ways.put(goal, way);
            }
        }
        posts.add(new Post(best[0], best[1], ways));
    }

    /** Fora do meio da avenida, sem poste de luz encostado e longe de onde a carruagem para. */
    private boolean isFree(int u, int v) {
        if (plan.ground(u, v) == Ground.AVENUE) {
            return false;
        }
        for (int du = -1; du <= 1; du++) {
            for (int dv = -1; dv <= 1; dv++) {
                Ground kind = plan.ground(u + du, v + dv);
                if (!isPaved(kind) || CityBuilder.hasLamp(plan, kind, u + du, v + dv)) {
                    return false;
                }
            }
        }
        for (CityPlan.Stop stop : plan.stops()) {
            if (Math.abs(stop.pos().getX() - plan.site().minX() - u) < 9 && Math.abs(stop.pos().getZ() - plan.site().minZ() - v) < 9) {
                return false;
            }
        }
        return true;
    }

    private static boolean isPaved(Ground kind) {
        return kind == Ground.STREET || kind == Ground.AVENUE || kind == Ground.PLAZA;
    }

    /** O lado para onde sair daquele ponto, ou {@code null} se não houver caminho. */
    private Direction way(Goal goal, int u, int v) {
        List<int[]> path = path(goal, node(u, v));
        if (path.isEmpty()) {
            return null;
        }
        // Passos curtos são só atravessar a avenida ou contornar uma esquina.
        for (int from = 0; from < path.size() - 1; from = legEnd(path, from)) {
            if (legEnd(path, from) - from >= LEG) {
                return heading(path, from);
            }
        }
        return toward(goal.u - u, goal.v - v);
    }

    private static Direction toward(int du, int dv) {
        return Math.abs(du) > Math.abs(dv) ? du > 0 ? Direction.EAST : Direction.WEST : dv > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    /** O caminho até o destino, em pontos do plano. */
    private List<int[]> path(Goal goal, int from) {
        int[] cost = costs.get(goal);
        List<int[]> path = new ArrayList<>();
        if (from < 0 || cost[from] == FAR) {
            return path;
        }
        int at = from;
        path.add(new int[] {at / side * STEP, at % side * STEP});
        Direction heading = null;
        while (cost[at] > 0) {
            int best = at;
            Direction chosen = null;
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                int next = step(at, direction);
                // Entre caminhos iguais, segue reto.
                if (next >= 0 && (cost[next] < cost[best] || cost[next] == cost[best] && next != at && best != at && direction == heading)) {
                    best = next;
                    chosen = direction;
                }
            }
            if (best == at) {
                break;
            }
            at = best;
            heading = chosen;
            path.add(new int[] {at / side * STEP, at % side * STEP});
        }
        return path;
    }

    private int step(int node, Direction direction) {
        int u = node / side + direction.getStepX();
        int v = node % side + direction.getStepZ();
        return u < 0 || v < 0 || u >= side || v >= side ? -1 : u * side + v;
    }

    /** A casa de rua mais perto de um ponto do plano, ou -1. */
    private int node(int u, int v) {
        int best = -1;
        int bestDistance = Integer.MAX_VALUE;
        for (int du = -3; du <= 3; du++) {
            for (int dv = -3; dv <= 3; dv++) {
                int a = u / STEP + du;
                int b = v / STEP + dv;
                int distance = du * du + dv * dv;
                if (a >= 0 && b >= 0 && a < side && b < side && distance < bestDistance && isPaved(plan.ground(a * STEP, b * STEP))) {
                    best = a * side + b;
                    bestDistance = distance;
                }
            }
        }
        return best;
    }

    /** Quanto custa chegar ao destino a partir de cada casa da grade. */
    private int[] spread(Goal goal, BitSet route) {
        int[] cost = new int[side * side];
        Arrays.fill(cost, FAR);
        // Uma fila por custo: como cada passo custa no máximo STREET_COST, poucas bastam, em roda.
        List<ArrayDeque<Integer>> queues = new ArrayList<>();
        for (int i = 0; i <= STREET_COST; i++) {
            queues.add(new ArrayDeque<>());
        }
        int start = node(goal.u, goal.v);
        if (start < 0) {
            return cost;
        }
        cost[start] = 0;
        queues.getFirst().add(start);
        int empty = 0;
        for (int current = 0; empty <= STREET_COST; current++) {
            ArrayDeque<Integer> queue = queues.get(current % queues.size());
            empty = queue.isEmpty() ? empty + 1 : 0;
            while (!queue.isEmpty()) {
                int at = queue.poll();
                if (cost[at] != current) {
                    continue;
                }
                for (Direction direction : Direction.Plane.HORIZONTAL) {
                    int next = step(at, direction);
                    if (next < 0) {
                        continue;
                    }
                    Ground kind = plan.ground(next / side * STEP, next % side * STEP);
                    int total = current + (route.get(next) ? ROUTE_COST : kind == Ground.STREET ? STREET_COST : AVENUE_COST);
                    if (isPaved(kind) && total < cost[next]) {
                        cost[next] = total;
                        queues.get(total % queues.size()).add(next);
                    }
                }
            }
        }
        return cost;
    }

    /** A seta de quem lê a placa daquele lado do poste, olhando para ela. */
    public static String arrow(Direction face, Direction way) {
        Direction looking = face.getOpposite();
        return way == looking ? "↑" : way == looking.getClockWise() ? "→" : way == looking.getOpposite() ? "↓" : "←";
    }

    static void build(ChunkAccess chunk, CityPlan plan) {
        Site site = plan.site();
        int minU = chunk.getPos().getMinBlockX() - site.minX();
        int minV = chunk.getPos().getMinBlockZ() - site.minZ();
        if (minU < -17 || minV < -17 || minU > plan.size() || minV > plan.size()) {
            return;
        }
        for (Post post : of(plan).posts) {
            if (post.u < minU - 1 || post.u > minU + 16 || post.v < minV - 1 || post.v > minV + 16) {
                continue;
            }
            BlockPos ground = new BlockPos(site.minX() + post.u, site.y() + plan.streetY(post.u, post.v), site.minZ() + post.v);
            Palette palette = Palette.of(site.country());
            if (holds(chunk, ground)) {
                Canvas.put(chunk, ground.above(), palette.apply(Blocks.CHISELED_STONE_BRICKS.defaultBlockState()));
                Canvas.put(chunk, ground.above(2), palette.apply(Blocks.SPRUCE_LOG.defaultBlockState()));
                Canvas.put(chunk, ground.above(3), palette.apply(Blocks.SPRUCE_LOG.defaultBlockState()));
                Canvas.put(chunk, ground.above(4), palette.apply(Blocks.LANTERN.defaultBlockState()));
            }
            for (Direction face : Direction.Plane.HORIZONTAL) {
                BlockPos at = ground.relative(face);
                if (holds(chunk, at)) {
                    sign(chunk, at.above(3), face, site, place(plan, post));
                    sign(chunk, at.above(2), face, site, ways(post, face));
                }
            }
        }
    }

    private static boolean holds(ChunkAccess chunk, BlockPos pos) {
        return pos.getX() >> 4 == chunk.getPos().x && pos.getZ() >> 4 == chunk.getPos().z;
    }

    /** O nome do bairro ou da cidade. As duas linhas vêm prontas dos textos, porque uma placa corta o que não cabe. */
    private static List<Component> place(CityPlan plan, Post post) {
        Site site = plan.site();
        District district = plan.districtAt(post.u, post.v);
        String key = "signpost.minesla." + (!site.isCapital() ? site.country().id() + "." + site.index()
                : district == District.THEATER && site.country() == Country.ESTELARIA ? "portals" : district.name().toLowerCase(Locale.ROOT));
        return List.of(Component.empty(), Component.translatable(key + ".1").withColor(GOLD), Component.translatable(key + ".2").withColor(GOLD));
    }

    private static List<Component> ways(Post post, Direction face) {
        List<Component> lines = new ArrayList<>();
        post.ways.forEach((goal, way) -> lines.add(Component.literal(arrow(face, way) + " ")
                .append(Component.translatable("signpost.minesla.to." + goal.key)).withColor(TEXT)));
        return lines;
    }

    private static void sign(ChunkAccess chunk, BlockPos pos, Direction face, Site site, List<Component> lines) {
        Block wood = switch (site.country()) {
            case NEVARIA -> Blocks.SPRUCE_WALL_SIGN;
            case TROVALIA, UMBRALIA -> Blocks.DARK_OAK_WALL_SIGN;
            case SOLARIA -> Blocks.ACACIA_WALL_SIGN;
            case CINDARIA -> Blocks.CRIMSON_WALL_SIGN;
            case ESTELARIA -> Blocks.WARPED_WALL_SIGN;
        };
        chunk.setBlockState(pos, wood.defaultBlockState().setValue(WallSignBlock.FACING, face), false);
        SignText text = new SignText().setColor(DyeColor.WHITE);
        for (int i = 0; i < Math.min(4, lines.size()); i++) {
            text = text.setMessage(i, lines.get(i));
        }
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:sign");
        tag.putInt("x", pos.getX());
        tag.putInt("y", pos.getY());
        tag.putInt("z", pos.getZ());
        // Encerada: ninguém reescreve a placa da cidade sem querer.
        tag.putBoolean("is_waxed", true);
        tag.put("front_text", SignText.DIRECT_CODEC.encodeStart(NbtOps.INSTANCE, text).getOrThrow());
        chunk.setBlockEntityNbt(tag);
    }
}
