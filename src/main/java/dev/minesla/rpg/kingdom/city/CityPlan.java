package dev.minesla.rpg.kingdom.city;

import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.Hash;
import dev.minesla.rpg.kingdom.world.Site;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/**
 * A planta de uma cidade: ruas, bairros, terrenos e o relevo das ruas. Sai inteira da semente do {@link Site}, então o servidor,
 * o cliente (para o Atlas) e cada pedaço gerado chegam sempre à mesma planta. Coordenadas (u, v) começam no canto noroeste.
 */
public final class CityPlan {
    /** O que existe no chão de cada coluna. */
    public enum Ground { YARD, STREET, AVENUE, PLAZA, LOT, PARK, WALL }

    static final int WALL_OUTER = 4;
    static final int WALL_INNER = 11;
    /** Onde acaba a rua que corre por dentro da muralha. */
    private static final int INSIDE = 18;
    private static final Map<Site, CityPlan> PLANS = new ConcurrentHashMap<>();

    private record Rect(int u, int v, int w, int d) {
        int u1() {
            return u + w;
        }

        int v1() {
            return v + d;
        }
    }

    private final Site site;
    private final int size;
    private final int cells;
    private final Ground[] ground;
    private final List<Lot> lots = new ArrayList<>();
    private final List<List<Lot>> byChunk = new ArrayList<>();
    private final List<BlockPos> streetPoints = new ArrayList<>();

    private final Map<Integer, List<BlockPos>> streetCells = new java.util.HashMap<>();
    private final List<Stop> stops = new ArrayList<>();

    private CityPlan(Site site) {
        this.site = site;
        size = site.size();
        cells = site.isCapital() ? 4 : 2;
        ground = new Ground[size * size];
        java.util.Arrays.fill(ground, Ground.YARD);
        RandomSource random = RandomSource.create(site.seed());
        fill(new Rect(0, 0, size, size), Ground.WALL);
        fill(new Rect(WALL_INNER + 1, WALL_INNER + 1, size - 2 * WALL_INNER - 2, size - 2 * WALL_INNER - 2), Ground.STREET);
        layDistricts(random);
        raiseWall(random);
        openGates();
        placeBank(random);
        index();
        placeStops();
    }

    public static CityPlan of(Site site) {
        return PLANS.computeIfAbsent(site, CityPlan::new);
    }

    /** Esquece as plantas do mundo que fechou. */
    public static void clear() {
        PLANS.clear();
    }

    public Site site() {
        return site;
    }

    public int size() {
        return size;
    }

    public List<Lot> lots() {
        return lots;
    }

    /** Pontos de rua espalhados pela cidade, por onde as pessoas passeiam. */
    public List<BlockPos> streetPoints() {
        return streetPoints;
    }

    /** Pontos de rua a até {@code radius} blocos, medidos no plano. */
    public List<BlockPos> streetsNear(double x, double z, int radius) {
        List<BlockPos> found = new ArrayList<>();
        int cells = STREET_CELLS;
        for (int cu = cell(x - radius - site.minX()); cu <= cell(x + radius - site.minX()); cu++) {
            for (int cv = cell(z - radius - site.minZ()); cv <= cell(z + radius - site.minZ()); cv++) {
                for (BlockPos point : streetCells.getOrDefault(cu * cells + cv, List.of())) {
                    if (Mth.square(point.getX() - x) + Mth.square(point.getZ() - z) <= radius * radius) {
                        found.add(point);
                    }
                }
            }
        }
        return found;
    }

    /** O ponto de rua mais perto. */
    public BlockPos streetAt(double x, double z) {
        for (int radius = 12; radius < size * 2; radius *= 2) {
            BlockPos best = streetsNear(x, z, radius).stream().min(Comparator.comparingDouble(
                    point -> Mth.square(point.getX() - x) + Mth.square(point.getZ() - z))).orElse(null);
            if (best != null) {
                return best;
            }
        }
        return site.center().above();
    }

    /** A próxima esquina de quem vai a pé até {@code aim}. {@code noise} espalha as escolhas, para ninguém andar em fila. */
    public BlockPos cornerToward(Vec3 from, BlockPos aim, int noise, RandomSource random) {
        BlockPos next = aim;
        double best = Double.MAX_VALUE;
        for (BlockPos corner : streetsNear(from.x, from.z, 17)) {
            double score = Math.sqrt(corner.distSqr(aim)) + random.nextInt(noise);
            if (score < best && corner.distToCenterSqr(from) > 36) {
                best = score;
                next = corner;
            }
        }
        return next;
    }

    /** A rua em frente ao prédio daquele tipo mais próximo do ponto, ou à praça se não houver nenhum. */
    public BlockPos frontOf(double x, double z, Landmark... kinds) {
        List<Landmark> wanted = List.of(kinds);
        return lots.stream().filter(lot -> lot.landmark() != null && wanted.contains(lot.landmark())).map(lot -> lot.at(this, lot.width() / 2, 1, -2))
                .min(Comparator.comparingDouble(front -> Mth.square(front.getX() - x) + Mth.square(front.getZ() - z)))
                .map(front -> streetAt(front.getX(), front.getZ())).orElse(site.center().above());
    }

    private static final int STREET_CELLS = 64;

    private static int cell(double offset) {
        return Math.clamp(Mth.floor(offset) >> 5, 0, STREET_CELLS - 1);
    }

    /** Onde a carruagem para. A primeira é a estação; na capital há também uma em cada portão e uma na praça central. */
    public record Stop(int id, BlockPos pos, Direction facing) {}

    public List<Stop> stops() {
        return stops;
    }

    private void placeStops() {
        for (Lot lot : lots) {
            if (lot.landmark() == Landmark.STATION) {
                stops.addFirst(new Stop(0, lot.at(this, lot.width() / 2, 1, 10), lot.facing()));
            } else if (lot.landmark() == Landmark.GATE && site.isCapital()) {
                // Do lado de dentro do portão, na beira da avenida.
                Direction inward = lot.facing().getOpposite();
                Direction side = inward.getClockWise();
                int u = lot.u() + lot.sizeU() / 2 + inward.getStepX() * 34 + side.getStepX() * 3;
                int v = lot.v() + lot.sizeV() / 2 + inward.getStepZ() * 34 + side.getStepZ() * 3;
                stops.add(new Stop(1 + lot.facing().get2DDataValue(),
                        new BlockPos(site.minX() + u, site.y() + streetY(u, v) + 1, site.minZ() + v), side));
            }
        }
        if (site.isCapital()) {
            int u = size / 2 - 22;
            int v = size / 2 + 18;
            stops.add(new Stop(5, new BlockPos(site.minX() + u, site.y() + streetY(u, v) + 1, site.minZ() + v), Direction.EAST));
        }
    }

    int avenue() {
        return site.isCapital() ? 12 : 8;
    }

    /** O meio da avenida de número {@code index}, contado a partir de 1. */
    int line(int index) {
        return INSIDE + index * cellSize();
    }

    /**
     * A porta da guilda da praça central, em x e z. É uma conta fixa porque o Atlas não recebe a semente da cidade e não pode
     * montar a planta dela.
     */
    public static Vec2 guildDoor(Site site) {
        return new Vec2(site.x(), site.isCapital() ? site.z() - 46 + 4 + Landmark.GUILD_HQ.depth : site.z() - 26 + 4 + Landmark.GUILD.depth);
    }

    /** O portão do castelo de uma capital, em x e z. Também é uma conta fixa, pelo mesmo motivo. */
    public static Vec2 castleGate(Site capital) {
        Vec2 center = District.CASTLE.center(capital);
        // O bairro começa na rua da muralha, mas perde meia avenida ao sul, então o meio dele fica um pouco ao norte.
        return new Vec2(center.x, center.y - 3 + Landmark.CASTLE.depth / 2F);
    }

    private int cellSize() {
        return (size - 2 * INSIDE) / cells;
    }

    private void layDistricts(RandomSource random) {
        int cell = cellSize();
        int half = avenue() / 2;
        // As avenidas ocupam os vãos entre os bairros.
        for (int i = 1; i < cells; i++) {
            int line = line(i);
            fill(new Rect(line - half, WALL_INNER, half * 2, size - 2 * WALL_INNER), Ground.AVENUE);
            fill(new Rect(WALL_INNER, line - half, size - 2 * WALL_INNER, half * 2), Ground.AVENUE);
        }
        int plaza = site.isCapital() ? 46 : 26;
        int middle = size / 2;
        for (int row = 0; row < cells; row++) {
            for (int column = 0; column < cells; column++) {
                District district = site.isCapital() ? District.CAPITAL[row][column] : District.TOWN;
                int u0 = INSIDE + column * cell + (column == 0 ? 0 : half);
                int v0 = INSIDE + row * cell + (row == 0 ? 0 : half);
                int u1 = INSIDE + (column + 1) * cell - (column == cells - 1 ? 0 : half);
                int v1 = INSIDE + (row + 1) * cell - (row == cells - 1 ? 0 : half);
                district(random, district, new Rect(u0, v0, u1 - u0, v1 - v0), row * cells + column, plaza);
            }
        }
        // A praça central passa por cima dos quatro bairros que se encontram nela, e já nasce sem terrenos.
        fill(new Rect(middle - plaza, middle - plaza, plaza * 2, plaza * 2), Ground.PLAZA);
        Landmark guild = site.isCapital() ? Landmark.GUILD_HQ : Landmark.GUILD;
        add(random, new Rect(middle - guild.width / 2, middle - plaza + 4, guild.width, guild.depth), Direction.SOUTH,
                site.isCapital() ? District.MARKET : District.TOWN, guild, null);
        if (site.isCapital()) {
            // As quatro guildas das pontas ficam ao lado dos portões.
            int near = INSIDE + 2;
            int w = Landmark.GUILD.width;
            int d = Landmark.GUILD.depth;
            int side = middle + half + 2;
            gateGuild(random, new Rect(side, near, w, d), Direction.SOUTH);
            gateGuild(random, new Rect(side, size - near - d, w, d), Direction.NORTH);
            gateGuild(random, new Rect(near, side, d, w), Direction.EAST);
            gateGuild(random, new Rect(size - near - d, side, d, w), Direction.WEST);
        }
        assignShops();
    }

    /** O meio do quadro de notícias, ao lado da guilda da praça central: o bloco do chão. */
    public BlockPos newsBoard() {
        int u = size / 2 + (site.isCapital() ? Landmark.GUILD_HQ : Landmark.GUILD).width / 2 + 6;
        int v = size / 2 - (site.isCapital() ? 6 : 1);
        return new BlockPos(site.minX() + u, site.y() + streetY(u, v), site.minZ() + v);
    }

    /** Onde o corretor atende: na praça central, do outro lado da guilda em relação ao quadro de notícias. */
    public BlockPos realtor() {
        int u = size / 2 - (site.isCapital() ? Landmark.GUILD_HQ : Landmark.GUILD).width / 2 - 6;
        int v = size / 2 - (site.isCapital() ? 6 : 1);
        BlockPos at = standing(site.minX() + u, site.minZ() + v);
        return at == null ? streetAt(site.minX() + u, site.minZ() + v) : at;
    }

    /** O meio da Praça dos Portais de Estelária, um bloco acima do chão, ou {@code null} nas outras cidades. */
    public BlockPos portalSquare() {
        return lots.stream().filter(lot -> lot.landmark() == Landmark.PORTAL_SQUARE).findFirst()
                .map(lot -> lot.at(this, lot.width() / 2, 1, lot.depth() / 2)).orElse(null);
    }

    /** O banco da capital, do outro lado da praça central, de frente para a sede da guilda. */
    private void placeBank(RandomSource random) {
        if (site.isCapital()) {
            Landmark bank = Landmark.BANK;
            add(random, new Rect(size / 2 - bank.width / 2, size / 2 + 42 - bank.depth, bank.width, bank.depth), Direction.NORTH,
                    District.MARKET, bank, null);
        }
    }

    private void gateGuild(RandomSource random, Rect rect, Direction facing) {
        lots.removeIf(lot -> lot.u() < rect.u1() + 3 && lot.u() + lot.sizeU() > rect.u() - 3
                && lot.v() < rect.v1() + 3 && lot.v() + lot.sizeV() > rect.v() - 3);
        fill(new Rect(rect.u() - 3, rect.v() - 3, rect.w() + 6, rect.d() + 6), Ground.PLAZA);
        add(random, rect, facing, districtAt(rect.u(), rect.v()), Landmark.GUILD, null);
    }

    private void district(RandomSource random, District district, Rect area, int index, int plaza) {
        Landmark landmark = district.landmark;
        if (landmark == Landmark.THEATER && site.country() == Country.ESTELARIA) {
            landmark = Landmark.PORTAL_SQUARE;
        }
        if (!site.isCapital()) {
            landmark = switch (index) {
                case 0 -> Landmark.ofTown(site.country(), site.index());
                case 3 -> Landmark.STATION;
                default -> null;
            };
        }
        if (landmark == null) {
            split(random, district, area, plaza);
            return;
        }
        // O prédio principal fica no meio, com uma praça em volta, e o resto do bairro gira em torno dele.
        int border = landmark == Landmark.CASTLE ? 5 : site.isCapital() ? 7 : 4;
        int w = Math.min(landmark.width, area.w() - 2 * border);
        int d = Math.min(landmark.depth, area.d() - 2 * border);
        int u = area.u() + (area.w() - w) / 2;
        int v = area.v() + (area.d() - d) / 2;
        if (!site.isCapital()) {
            // Nas cidades menores, encostado na muralha, para sobrar espaço para as casas.
            u = index == 0 ? area.u() + border : area.u1() - w - border;
            v = index == 0 ? area.v() + border : area.v1() - d - border;
        }
        Rect open = new Rect(u - border, v - border, w + 2 * border, d + 2 * border);
        fill(open, landmark == Landmark.GARDEN ? Ground.PARK : Ground.PLAZA);
        add(random, new Rect(u, v, w, d), index == 0 && !site.isCapital() ? Direction.SOUTH : index == 3 && !site.isCapital()
                ? Direction.NORTH : Direction.SOUTH, district, landmark, null);
        split(random, district, new Rect(area.u(), area.v(), open.u1() - area.u(), open.v() - area.v()), plaza);
        split(random, district, new Rect(open.u1(), area.v(), area.u1() - open.u1(), open.v1() - area.v()), plaza);
        split(random, district, new Rect(open.u(), open.v1(), area.u1() - open.u(), area.v1() - open.v1()), plaza);
        split(random, district, new Rect(area.u(), open.v(), open.u() - area.u(), area.v1() - open.v()), plaza);
    }

    /** Divide o bairro em quarteirões tortos, com ruas entre eles. */
    private void split(RandomSource random, District district, Rect area, int plaza) {
        int target = 2 * lotDepth(district) + 6;
        int street = area.w() * area.d() > 9000 ? 6 : 4;
        boolean across = area.w() >= area.d();
        int length = across ? area.w() : area.d();
        if (area.w() < 12 || area.d() < 12) {
            return;
        }
        if (length > target * 1.55 || length > 74) {
            int cut = Mth.floor(length * (0.4 + 0.2 * random.nextDouble()));
            if (across) {
                split(random, district, new Rect(area.u(), area.v(), cut - street / 2, area.d()), plaza);
                split(random, district, new Rect(area.u() + cut + street / 2, area.v(), area.w() - cut - street / 2, area.d()), plaza);
            } else {
                split(random, district, new Rect(area.u(), area.v(), area.w(), cut - street / 2), plaza);
                split(random, district, new Rect(area.u(), area.v() + cut + street / 2, area.w(), area.d() - cut - street / 2), plaza);
            }
            return;
        }
        block(random, district, new Rect(area.u() + 2, area.v() + 2, area.w() - 4, area.d() - 4), plaza);
    }

    private static int lotDepth(District district) {
        return Math.clamp(district.lotWidth, 11, 19);
    }

    /** Um quarteirão: duas fileiras de casas de costas uma para a outra, com quintais no meio. */
    private void block(RandomSource random, District district, Rect area, int plaza) {
        int middle = size / 2;
        if (area.u() < middle + plaza + 2 && area.u1() > middle - plaza - 2 && area.v() < middle + plaza + 2 && area.v1() > middle - plaza - 2) {
            // Quarteirão cortado pela praça central: vira parque onde sobrar.
            fill(area, Ground.PARK);
            return;
        }
        boolean park = random.nextFloat() < (district == District.FARMS ? 0.45F : district == District.GARDENS ? 0.35F : 0.08F);
        fill(area, park ? Ground.PARK : Ground.YARD);
        if (park) {
            return;
        }
        boolean across = area.w() >= area.d();
        int length = across ? area.w() : area.d();
        int thick = across ? area.d() : area.w();
        int rows = thick >= 2 * 9 + 2 ? 2 : 1;
        int depth = Math.min(lotDepth(district), rows == 2 ? (thick - 2) / 2 : thick);
        for (int row = 0; row < rows; row++) {
            int at = 0;
            while (length - at >= 8) {
                int width = Math.min(length - at, Math.clamp(district.lotWidth - 3 + random.nextInt(7), 8, 26));
                if (length - at - width < 8) {
                    width = Math.min(length - at, 26);
                }
                boolean gap = random.nextFloat() < 0.07F;
                Rect lot = across ? new Rect(area.u() + at, row == 0 ? area.v() : area.v1() - depth, width, depth)
                        : new Rect(row == 0 ? area.u() : area.u1() - depth, area.v() + at, depth, width);
                Direction facing = across ? row == 0 ? Direction.NORTH : Direction.SOUTH : row == 0 ? Direction.WEST : Direction.EAST;
                if (gap) {
                    fill(lot, Ground.PARK);
                } else {
                    add(random, lot, facing, district, null, null);
                }
                at += width + (district == District.POOR || district == District.MARKET ? 0 : 1);
            }
        }
    }

    private void add(RandomSource random, Rect rect, Direction facing, District district, Landmark landmark, ShopKind shop) {
        boolean northSouth = facing.getAxis() == Direction.Axis.Z;
        int width = northSouth ? rect.w() : rect.d();
        int depth = northSouth ? rect.d() : rect.w();
        int doorU = Mth.clamp(rect.u() + rect.w() / 2 + facing.getStepX() * (rect.w() / 2 + 1), 0, size - 1);
        int doorV = Mth.clamp(rect.v() + rect.d() / 2 + facing.getStepZ() * (rect.d() / 2 + 1), 0, size - 1);
        // Na planta antiga, um quarto das portas ficava meio bloco abaixo da rua. Portões e torres seguem o chão da muralha.
        boolean wall = landmark == Landmark.GATE || landmark == Landmark.WALL_TOWER;
        int level = Mth.floor(height(doorU, doorV) + (site.layout() == Site.FIRST_LAYOUT || wall ? 0.25 : 0.5));
        fill(rect, Ground.LOT);
        lots.add(new Lot(lots.size(), rect.u(), rect.v(), width, depth, facing, level, district, landmark, shop, random.nextLong()));
    }

    /** Tipos de loja que existiam na primeira planta. */
    private static final int FIRST_KINDS = 12;
    /** Lojas de cada quarto de uma cidade menor. */
    private static final int[] TOWN_STORES = {2, 3, 3, 2};

    private boolean isFirst() {
        return site.layout() == Site.FIRST_LAYOUT;
    }

    /** Pão, comida e utilidades existem em toda cidade; o resto muda de uma para outra. */
    private List<ShopKind> townStores() {
        List<ShopKind> stores = new ArrayList<>(District.TOWN.stores());
        for (int i = 0; stores.size() < java.util.Arrays.stream(TOWN_STORES).sum(); i++) {
            ShopKind next = ShopKind.values()[(site.index() * 3 + i) % ShopKind.values().length];
            if (!stores.contains(next)) {
                stores.add(next);
            }
        }
        return stores;
    }

    /** As lojas ficam nas casas mais perto do prédio principal do bairro. */
    private void assignShops() {
        List<ShopKind> town = townStores();
        int kind = site.isCapital() ? 0 : site.index() * 3;
        for (int index = 0; index < cells * cells; index++) {
            District district = site.isCapital() ? District.CAPITAL[index / cells][index % cells] : District.TOWN;
            int cell = cellSize();
            int u = site.isCapital() ? INSIDE + index % cells * cell + cell / 2 : size / 2;
            int v = site.isCapital() ? INSIDE + index / cells * cell + cell / 2 : size / 2;
            int column = index % cells;
            int row = index / cells;
            List<Lot> candidates = lots.stream().filter(lot -> lot.landmark() == null && lot.width() >= 9 && lot.depth() >= 9
                            && column == Math.min(cells - 1, (lot.u() - INSIDE) / cell) && row == Math.min(cells - 1, (lot.v() - INSIDE) / cell))
                    .sorted(Comparator.comparingInt(lot -> Mth.square(lot.u() + lot.sizeU() / 2 - u) + Mth.square(lot.v() + lot.sizeV() / 2 - v)))
                    .limit(isFirst() ? district.shops : site.isCapital() ? district.stores().size() : TOWN_STORES[index]).toList();
            for (int i = 0; i < candidates.size(); i++) {
                Lot lot = candidates.get(i);
                ShopKind shop = !isFirst() ? site.isCapital() ? district.stores().get(i) : town.get(kind - site.index() * 3) : switch (district) {
                    case MAGES -> kind % 2 == 0 ? ShopKind.MAGIC : ShopKind.POTIONS;
                    case FORGES -> new ShopKind[] {ShopKind.WEAPONS, ShopKind.ARMOR, ShopKind.TOOLS, ShopKind.WEAPONS}[kind % 4];
                    case TAVERNS -> kind % 2 == 0 ? ShopKind.FOOD : ShopKind.BAKERY;
                    case NOBLES -> kind % 2 == 0 ? ShopKind.JEWELS : ShopKind.ARMOR;
                    case STATION -> kind % 2 == 0 ? ShopKind.TRAVEL : ShopKind.HUNTER;
                    case GARDENS -> ShopKind.FARM;
                    case UNIVERSITY -> ShopKind.MAGIC;
                    default -> ShopKind.values()[kind % FIRST_KINDS];
                };
                kind++;
                int at = lots.indexOf(lot);
                lots.set(at, new Lot(lot.id(), lot.u(), lot.v(), lot.width(), lot.depth(), lot.facing(), lot.level(), lot.district(), null,
                        shop, lot.seed()));
            }
        }
    }

    /** Torres a cada 60 blocos e um portão no meio de cada lado. */
    private void raiseWall(RandomSource random) {
        int far = size - 17;
        int middle = size / 2;
        int count = Math.max(2, Math.round((size - 17) / 62.0F));
        for (int i = 0; i <= count; i++) {
            int at = far * i / count;
            boolean byGate = Math.abs(at + 8 - middle) < 34;
            if (byGate) {
                continue;
            }
            add(random, new Rect(at, 0, 17, 17), Direction.NORTH, districtAt(at, 0), Landmark.WALL_TOWER, null);
            add(random, new Rect(at, far, 17, 17), Direction.SOUTH, districtAt(at, far), Landmark.WALL_TOWER, null);
            if (i > 0 && i < count) {
                add(random, new Rect(0, at, 17, 17), Direction.WEST, districtAt(0, at), Landmark.WALL_TOWER, null);
                add(random, new Rect(far, at, 17, 17), Direction.EAST, districtAt(far, at), Landmark.WALL_TOWER, null);
            }
        }
        int width = Landmark.GATE.width;
        add(random, new Rect(middle - width / 2, 0, width, 17), Direction.NORTH, districtAt(middle, 0), Landmark.GATE, null);
        add(random, new Rect(middle - width / 2, far, width, 17), Direction.SOUTH, districtAt(middle, far), Landmark.GATE, null);
        add(random, new Rect(0, middle - width / 2, 17, width), Direction.WEST, districtAt(0, middle), Landmark.GATE, null);
        add(random, new Rect(far, middle - width / 2, 17, width), Direction.EAST, districtAt(far, middle), Landmark.GATE, null);
    }

    private void openGates() {
        int half = avenue() / 2;
        int middle = size / 2;
        fill(new Rect(middle - half, 0, half * 2, INSIDE), Ground.AVENUE);
        fill(new Rect(middle - half, size - INSIDE, half * 2, INSIDE), Ground.AVENUE);
        fill(new Rect(0, middle - half, INSIDE, half * 2), Ground.AVENUE);
        fill(new Rect(size - INSIDE, middle - half, INSIDE, half * 2), Ground.AVENUE);
    }

    private void index() {
        int chunks = chunks();
        for (int i = 0; i < chunks * chunks; i++) {
            byChunk.add(new ArrayList<>(4));
        }
        // Os ids voltam a ser a posição na lista, porque alguns terrenos saíram para dar lugar às guildas.
        for (int i = 0; i < lots.size(); i++) {
            Lot lot = lots.get(i);
            lot = new Lot(i, lot.u(), lot.v(), lot.width(), lot.depth(), lot.facing(), lot.level(), lot.district(), lot.landmark(),
                    lot.shop(), lot.seed());
            lots.set(i, lot);
            // Beirais e copas passam um pouco do terreno.
            for (int cu = Math.max(0, chunkU(lot.u() - 3)); cu <= Math.min(chunks - 1, chunkU(lot.u() + lot.sizeU() + 3)); cu++) {
                for (int cv = Math.max(0, chunkV(lot.v() - 3)); cv <= Math.min(chunks - 1, chunkV(lot.v() + lot.sizeV() + 3)); cv++) {
                    byChunk.get(cu * chunks + cv).add(lot);
                }
            }
        }
        for (int u = 16; u < size - 16; u += 7) {
            for (int v = 16; v < size - 16; v += 7) {
                Ground here = ground(u, v);
                if (here == Ground.STREET || here == Ground.AVENUE || here == Ground.PLAZA) {
                    BlockPos point = new BlockPos(site.minX() + u, site.y() + streetY(u, v) + 1, site.minZ() + v);
                    streetPoints.add(point);
                    streetCells.computeIfAbsent(cell(u) * STREET_CELLS + cell(v), key -> new ArrayList<>()).add(point);
                }
            }
        }
    }

    /** O número do primeiro terreno de mansão. Os outros terrenos nunca chegam perto disso. */
    public static final int ESTATE = 10_000;
    private List<Lot> estates;

    /** Os terrenos em que cabe uma mansão, em parques que dão para a rua. É uma conta à parte, então vale também em cidades antigas. */
    public synchronized List<Lot> estates() {
        if (estates == null) {
            estates = List.copyOf(findEstates());
        }
        return estates;
    }

    private List<Lot> findEstates() {
        // parks[u][v]: quantas colunas de parque há de (0, 0) até ali. Diz na hora se um retângulo é todo parque.
        int[] parks = new int[(size + 1) * (size + 1)];
        for (int u = 0; u < size; u++) {
            for (int v = 0; v < size; v++) {
                parks[(u + 1) * (size + 1) + v + 1] = parks[u * (size + 1) + v + 1] + parks[(u + 1) * (size + 1) + v] - parks[u * (size + 1) + v]
                        + (ground(u, v) == Ground.PARK ? 1 : 0);
            }
        }
        record Place(Rect rect, Direction facing, long order) {}
        List<Place> places = new ArrayList<>();
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            boolean northSouth = facing.getAxis() == Direction.Axis.Z;
            int w = northSouth ? Mansion.WIDTH : Mansion.DEPTH;
            int d = northSouth ? Mansion.DEPTH : Mansion.WIDTH;
            for (int u = INSIDE; u + w < size - INSIDE; u++) {
                for (int v = INSIDE; v + d < size - INSIDE; v++) {
                    int doorU = u + w / 2 + facing.getStepX() * (w / 2 + 1);
                    int doorV = v + d / 2 + facing.getStepZ() * (d / 2 + 1);
                    Ground front = ground(doorU, doorV);
                    int row = size + 1;
                    if ((front == Ground.STREET || front == Ground.AVENUE) && parks[(u + w) * row + v + d] - parks[u * row + v + d]
                            - parks[(u + w) * row + v] + parks[u * row + v] == w * d) {
                        places.add(new Place(new Rect(u, v, w, d), facing, Hash.mix(site.seed() + 611, u * 4L + facing.get2DDataValue(), v)));
                    }
                }
            }
        }
        places.sort(Comparator.comparingLong(Place::order));
        List<Lot> found = new ArrayList<>();
        for (Place place : places) {
            Rect rect = place.rect();
            boolean clear = found.stream().allMatch(lot -> rect.u() > lot.u() + lot.sizeU() + 8 || lot.u() > rect.u1() + 8
                    || rect.v() > lot.v() + lot.sizeV() + 8 || lot.v() > rect.v1() + 8);
            if (clear && found.size() < (site.isCapital() ? 3 : 1)) {
                Direction facing = place.facing();
                int level = Mth.floor(height(rect.u() + rect.w() / 2 + facing.getStepX() * (rect.w() / 2 + 1),
                        rect.v() + rect.d() / 2 + facing.getStepZ() * (rect.d() / 2 + 1)) + 0.5);
                found.add(new Lot(ESTATE + found.size(), rect.u(), rect.v(), Mansion.WIDTH, Mansion.DEPTH, facing, level, districtAt(rect.u(), rect.v()),
                        null, null, place.order()));
            }
        }
        return found;
    }

    /** O terreno ou a mansão naquele ponto do mundo, ou {@code null}. */
    public Lot propertyAt(int x, int z) {
        Lot lot = lotAt(x, z);
        if (lot != null) {
            return lot;
        }
        int u = x - site.minX();
        int v = z - site.minZ();
        for (Lot estate : estates()) {
            if (u >= estate.u() && u < estate.u() + estate.sizeU() && v >= estate.v() && v < estate.v() + estate.sizeV()) {
                return estate;
            }
        }
        return null;
    }

    public Lot property(int id) {
        List<Lot> list = id >= ESTATE ? estates() : lots;
        int at = id >= ESTATE ? id - ESTATE : id;
        return at >= 0 && at < list.size() ? list.get(at) : null;
    }

    private int chunks() {
        return (size >> 4) + 2;
    }

    private int chunkU(int u) {
        return (site.minX() + u >> 4) - (site.minX() >> 4);
    }

    private int chunkV(int v) {
        return (site.minZ() + v >> 4) - (site.minZ() >> 4);
    }

    /** Os prédios que tocam aquele chunk. */
    List<Lot> lotsIn(int chunkX, int chunkZ) {
        int cu = chunkX - (site.minX() >> 4);
        int cv = chunkZ - (site.minZ() >> 4);
        int chunks = chunks();
        return cu < 0 || cv < 0 || cu >= chunks || cv >= chunks ? List.of() : byChunk.get(cu * chunks + cv);
    }

    private void fill(Rect rect, Ground kind) {
        for (int u = Math.max(0, rect.u()); u < Math.min(size, rect.u1()); u++) {
            for (int v = Math.max(0, rect.v()); v < Math.min(size, rect.v1()); v++) {
                ground[u * size + v] = kind;
            }
        }
    }

    public Ground ground(int u, int v) {
        return u < 0 || v < 0 || u >= size || v >= size ? Ground.YARD : ground[u * size + v];
    }

    public District districtAt(int u, int v) {
        if (!site.isCapital()) {
            return District.TOWN;
        }
        int column = Mth.clamp((u - INSIDE) / cellSize(), 0, cells - 1);
        int row = Mth.clamp((v - INSIDE) / cellSize(), 0, cells - 1);
        return District.CAPITAL[row][column];
    }

    /** Onde uma pessoa pode ficar parada naquela coluna, ou {@code null} fora da rua, em um poste, no quadro de notícias ou na vaga da carruagem. */
    public BlockPos standing(int x, int z) {
        int u = x - site.minX();
        int v = z - site.minZ();
        Ground here = ground(u, v);
        if (here != Ground.STREET && here != Ground.AVENUE && here != Ground.PLAZA || CityBuilder.hasLamp(this, here, u, v)) {
            return null;
        }
        BlockPos at = floor(x, z).above();
        BlockPos board = newsBoard();
        boolean busy = Math.abs(x - board.getX()) < 5 && Math.abs(z - board.getZ()) < 3
                || stops.stream().anyMatch(stop -> Math.abs(x - stop.pos().getX()) < 6 && Math.abs(z - stop.pos().getZ()) < 6);
        return busy ? null : at;
    }

    public boolean isPark(int x, int z) {
        return ground(x - site.minX(), z - site.minZ()) == Ground.PARK;
    }

    /** A rua bem em frente à porta. */
    public BlockPos doorstep(Lot lot) {
        for (int b = -3; b > -9; b--) {
            BlockPos front = lot.at(this, (lot.width() - 1) / 2, 1, b);
            BlockPos at = standing(front.getX(), front.getZ());
            if (at != null) {
                return at;
            }
        }
        BlockPos door = lot.at(this, lot.width() / 2, 1, -2);
        return streetAt(door.getX(), door.getZ());
    }

    /** O terreno onde fica aquele ponto do mundo, ou {@code null} na rua. */
    public Lot lotAt(int x, int z) {
        int u = x - site.minX();
        int v = z - site.minZ();
        for (Lot lot : lotsIn(x >> 4, z >> 4)) {
            if (u >= lot.u() && u < lot.u() + lot.sizeU() && v >= lot.v() && v < lot.v() + lot.sizeV()) {
                return lot;
            }
        }
        return null;
    }

    /** Relevo suave das ruas, em blocos acima do nível da cidade. O castelo da capital fica no alto de uma colina. */
    public double height(int u, int v) {
        u = Mth.clamp(u, 0, size - 1);
        v = Mth.clamp(v, 0, size - 1);
        double waves = (Hash.smooth(site.seed(), u, v, 150) - 0.5) * (site.isCapital() ? 6 : 3);
        if (!site.isCapital()) {
            return waves;
        }
        double fromCastle = Math.hypot(u - (INSIDE + 2.5 * cellSize()), v - (INSIDE + 0.5 * cellSize()));
        double hill = 14 * Hash.ease(Mth.clamp((400 - fromCastle) / 290, 0, 1));
        // Perto do castelo o chão é plano, para o pátio não ficar torto.
        double flat = Hash.ease(Mth.clamp((fromCastle - 95) / 60, 0, 1));
        return hill + waves * flat;
    }

    /** O chão de uma rua ou praça naquele ponto do mundo. */
    public BlockPos floor(int x, int z) {
        return new BlockPos(x, site.y() + streetY(x - site.minX(), z - site.minZ()), z);
    }

    /** Altura do bloco de cima da rua. */
    int streetY(int u, int v) {
        return Mth.floor(height(u, v));
    }
}
