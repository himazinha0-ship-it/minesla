package dev.minesla.rpg.kingdom.people;

import dev.minesla.rpg.MineslaConfig;
import dev.minesla.rpg.decor.Seat;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.kingdom.KingdomData;
import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.Isles;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.kingdom.world.Site;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Transforma moradores em criaturas perto dos jogadores e de volta em números quando eles se afastam. Fora do alcance, ninguém
 * anda nem pensa: só existe {@link Resident#where}, consultado uma vez por segundo e apenas nas cidades com alguém dentro.
 */
public final class CityLife {
    /** A esta distância os moradores são sorteados, fora da thread do servidor, para estarem prontos na chegada. */
    private static final int SOON = 900;
    private static final int NEAR = 56;
    private static final int FAR = 76;
    /** Quem tem lugar fixo aparece de mais longe, porque é procurado. */
    private static final int FIXED_NEAR = 60;
    private static final int PER_PASS = 6;

    private static final Map<String, Citizen> ACTIVE = new HashMap<>();
    private static final Map<Integer, Carriage> CARRIAGES = new HashMap<>();

    private record Candidate(Resident resident, BlockPos at, double score) {}

    private CityLife() {}

    public static void clear() {
        ACTIVE.clear();
        CARRIAGES.clear();
    }

    /** Uma morte não é para sempre: a pessoa volta no dia seguinte. */
    static void fallen(ServerLevel level, Resident resident) {
        KingdomData.of(level).fallen().put(resident.key(), level.getDayTime() / 24000 + 1);
        KingdomData.of(level).setDirty();
        ACTIVE.remove(resident.key());
    }

    public static Citizen active(String key) {
        return ACTIVE.get(key);
    }

    public static int count() {
        return ACTIVE.size();
    }

    public static void tick(ServerLevel level) {
        if (level.getGameTime() % 20 != 0) {
            return;
        }
        List<Site> sites = KingdomMap.sites(level);
        if (sites.isEmpty()) {
            return;
        }
        List<ServerPlayer> players = level.players().stream().filter(ServerPlayer::isAlive).toList();
        retire(level, players);
        Set<String> wanted = new HashSet<>();
        for (ServerPlayer player : players) {
            for (Site site : sites) {
                if (site.distance(player.getBlockX(), player.getBlockZ()) < SOON) {
                    Residents.prepare(site);
                }
                if (site.distance(player.getBlockX(), player.getBlockZ()) < NEAR
                        || site.country() == Country.ESTELARIA && Isles.isEntrance(player.getBlockX(), player.getBlockZ())) {
                    populate(level, player, site, wanted);
                    carriages(level, player, site);
                }
            }
        }
    }

    private static void retire(ServerLevel level, List<ServerPlayer> players) {
        for (Iterator<Citizen> each = ACTIVE.values().iterator(); each.hasNext(); ) {
            Citizen citizen = each.next();
            if (citizen.level() != level) {
                continue;
            }
            if (!citizen.isRemoved() && nearest(players, citizen.position()) > FAR * FAR) {
                citizen.discard();
            }
            if (citizen.isRemoved()) {
                each.remove();
            }
        }
        for (Iterator<Carriage> each = CARRIAGES.values().iterator(); each.hasNext(); ) {
            Carriage carriage = each.next();
            if (carriage.level() != level) {
                continue;
            }
            if (!carriage.isRemoved() && nearest(players, carriage.position()) > 100 * 100) {
                carriage.discard();
            }
            if (carriage.isRemoved()) {
                each.remove();
            }
        }
    }

    private static double nearest(List<ServerPlayer> players, Vec3 at) {
        return players.stream().mapToDouble(player -> player.distanceToSqr(at.x, at.y, at.z)).min().orElse(Double.MAX_VALUE);
    }

    private static void populate(ServerLevel level, ServerPlayer player, Site site, Set<String> wanted) {
        int limit = MineslaConfig.NEARBY_PEOPLE.get();
        long time = level.getDayTime();
        Map<String, Long> fallen = KingdomData.of(level).fallen();
        List<Candidate> candidates = new ArrayList<>();
        for (Resident resident : Residents.of(site)) {
            Citizen active = ACTIVE.get(resident.key());
            BlockPos at = active != null ? active.blockPosition() : resident.where(time);
            if (at == null) {
                continue;
            }
            double distance = Math.sqrt(player.distanceToSqr(at.getX() + 0.5, player.getY(), at.getZ() + 0.5));
            boolean fixed = resident.job().isFixed();
            if (active == null && (distance > (fixed ? FIXED_NEAR : NEAR) || fallen.getOrDefault(resident.key(), 0L) > time / 24000)) {
                continue;
            }
            candidates.add(new Candidate(resident, at, distance - (fixed ? 60 : 0) - (active != null ? 25 : 0)));
        }
        candidates.sort(Comparator.comparingDouble(Candidate::score));
        int added = 0;
        for (int i = 0; i < candidates.size(); i++) {
            Candidate candidate = candidates.get(i);
            String key = candidate.resident().key();
            if (i >= limit) {
                Citizen extra = ACTIVE.get(key);
                if (extra != null && !wanted.contains(key)) {
                    extra.discard();
                    ACTIVE.remove(key);
                }
                continue;
            }
            wanted.add(key);
            if (!ACTIVE.containsKey(key) && added < PER_PASS && (player.tickCount < 200
                    || candidate.resident().job().isFixed() || !inPlainSight(player, candidate.at())) && spawn(level, candidate)) {
                added++;
            }
        }
    }

    /** O posto do emissário: um estandarte e uma luz, só onde houver espaço. */
    private static void camp(ServerLevel level, BlockPos at) {
        place(level, at.offset(-2, 0, 0), Blocks.WHITE_BANNER.defaultBlockState());
        if (place(level, at.offset(2, 0, 0), Blocks.SPRUCE_FENCE.defaultBlockState())) {
            place(level, at.offset(2, 1, 0), Blocks.LANTERN.defaultBlockState());
        }
    }

    /** A placa do corretor, com uma luz do outro lado. */
    private static void office(ServerLevel level, BlockPos at) {
        BlockPos sign = at.offset(2, 0, 0);
        if (place(level, sign, Blocks.SPRUCE_SIGN.defaultBlockState()) && level.getBlockEntity(sign) instanceof SignBlockEntity board) {
            SignText text = new SignText().setHasGlowingText(true).setColor(DyeColor.YELLOW);
            board.setText(text.setMessage(1, Component.translatable("sign.minesla.homes.0")).setMessage(2, Component.translatable("sign.minesla.homes.1")), true);
            board.setWaxed(true);
        }
        if (place(level, at.offset(-2, 0, 0), Blocks.SPRUCE_FENCE.defaultBlockState())) {
            place(level, at.offset(-2, 1, 0), Blocks.LANTERN.defaultBlockState());
        }
    }

    private static boolean place(ServerLevel level, BlockPos pos, BlockState state) {
        boolean free = level.getBlockState(pos).canBeReplaced() && level.getFluidState(pos).isEmpty() && state.canSurvive(level, pos);
        return free && level.setBlock(pos, state, Block.UPDATE_ALL);
    }

    /** Completa a tropa atrás de um invasor com guardas que estavam longe, que chegam a pé ali por perto. */
    public static void pursue(ServerLevel level, Site site, ServerPlayer player, int wanted) {
        List<Citizen> near = level.getEntitiesOfClass(Citizen.class, player.getBoundingBox().inflate(40), citizen -> citizen.isAlive()
                && citizen.resident() != null && citizen.resident().job().isArmed());
        near.forEach(guard -> guard.defend(player));
        int missing = wanted - near.size();
        Map<String, Long> fallen = KingdomData.of(level).fallen();
        for (Resident resident : missing <= 0 ? List.<Resident>of() : Residents.of(site)) {
            if (resident.job() != Job.GUARD || ACTIVE.containsKey(resident.key())
                    || fallen.getOrDefault(resident.key(), 0L) > level.getDayTime() / 24000) {
                continue;
            }
            double angle = player.getRandom().nextDouble() * Math.PI * 2;
            BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(player.getX() + Math.cos(angle) * 11,
                    0, player.getZ() + Math.sin(angle) * 11));
            if (Math.abs(at.getY() - player.getY()) < 12 && spawn(level, new Candidate(resident, at, 0))) {
                ACTIVE.get(resident.key()).defend(player);
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 40, 0.3, 0.8, 0.3, 0.05);
            }
            if (--missing <= 0) {
                break;
            }
        }
    }

    /** Ninguém brota do nada bem na frente do jogador. */
    private static boolean inPlainSight(ServerPlayer player, BlockPos at) {
        Vec3 way = at.getCenter().subtract(player.getEyePosition());
        return way.length() < 20 && way.normalize().dot(player.getLookAngle()) > 0.4;
    }

    private static boolean spawn(ServerLevel level, Candidate candidate) {
        BlockPos at = candidate.at();
        boolean patron = candidate.resident().job() == Job.PATRON;
        // Cidades construídas antes dos móveis não têm onde sentar.
        if (!level.isPositionEntityTicking(at) || patron && !Seat.isFree(level, at)) {
            return false;
        }
        if (candidate.resident().job() == Job.EMISSARY) {
            at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at);
        }
        Citizen citizen = ModEntities.CITIZEN.get().create(level);
        citizen.become(candidate.resident());
        Vec3 spot = at.getBottomCenter();
        citizen.standAt(spot);
        citizen.moveTo(spot.x, spot.y, spot.z, candidate.resident().facing().toYRot(), 0);
        citizen.setYHeadRot(citizen.getYRot());
        if (!candidate.resident().job().staysPut() && !level.noCollision(citizen)) {
            citizen.setPos(spot.x, spot.y + 0.5, spot.z);
            if (!level.noCollision(citizen)) {
                return false;
            }
        }
        level.addFreshEntity(citizen);
        if (patron) {
            Seat.sit(level, at, citizen);
        }
        if (candidate.resident().job() == Job.EMISSARY) {
            camp(level, at);
        }
        if (candidate.resident().job() == Job.REALTOR) {
            office(level, at);
        }
        ACTIVE.put(candidate.resident().key(), citizen);
        return true;
    }

    private static void carriages(ServerLevel level, ServerPlayer player, Site site) {
        for (CityPlan.Stop stop : CityPlan.of(site).stops()) {
            int key = site.country().ordinal() * 1000 + site.index() * 10 + stop.id();
            BlockPos pos = stop.pos();
            if (!CARRIAGES.containsKey(key) && player.distanceToSqr(pos.getCenter()) < 80 * 80 && level.isPositionEntityTicking(pos)) {
                Carriage carriage = ModEntities.CARRIAGE.get().create(level);
                Vec3 spot = pos.getBottomCenter();
                carriage.moveTo(spot.x, spot.y, spot.z, stop.facing().toYRot(), 0);
                level.addFreshEntity(carriage);
                CARRIAGES.put(key, carriage);
            }
        }
    }

    public static Carriage carriage(Site site, int stop) {
        return CARRIAGES.get(site.country().ordinal() * 1000 + site.index() * 10 + stop);
    }
}
