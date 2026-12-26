package dev.minesla.rpg.kingdom.court;

import dev.minesla.rpg.kingdom.KingdomData;
import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.city.District;
import dev.minesla.rpg.kingdom.city.Lot;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.kingdom.world.Site;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/** A casa que um Lorde ganha na capital. Dentro do lote dela, só o dono pode construir e quebrar. */
public final class LordHouses {
    /** Até onde o dono constrói para cima e para baixo do chão. */
    private static final int ABOVE = 24;
    private static final int BELOW = 6;

    private LordHouses() {}

    /** Escolhe uma casa livre do bairro nobre. Devolve o ponto em frente à porta, ou {@code null} se não houver nenhuma. */
    static BlockPos give(ServerPlayer player, Site capital) {
        KingdomData data = KingdomData.of(player.serverLevel());
        Integer owned = data.house(player.getUUID(), capital.country());
        CityPlan plan = CityPlan.of(capital);
        List<Lot> homes = plan.lots().stream().filter(lot -> lot.landmark() == null && lot.shop() == null)
                .filter(lot -> owned != null ? lot.id() == owned : lot.district() == District.NOBLES && !data.isTaken(capital.country(), lot.id()))
                .sorted(Comparator.comparingInt(lot -> -lot.width() * lot.depth())).toList();
        if (homes.isEmpty()) {
            return null;
        }
        data.settle(player.getUUID(), capital.country(), homes.getFirst().id());
        return door(plan, homes.getFirst());
    }

    private static BlockPos door(CityPlan plan, Lot lot) {
        return lot.at(plan, lot.width() / 2, 1, -2);
    }

    /** Em frente à casa daquele jogador na capital, ou {@code null}. */
    public static BlockPos of(ServerPlayer player, Site capital) {
        Integer owned = KingdomData.of(player.serverLevel()).house(player.getUUID(), capital.country());
        if (owned == null) {
            return null;
        }
        CityPlan plan = CityPlan.of(capital);
        return plan.lots().stream().filter(lot -> lot.id() == owned).findFirst().map(lot -> door(plan, lot)).orElse(null);
    }

    /** Se aquele bloco fica na casa do jogador. */
    public static boolean isOwner(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        if (level.dimension() != Level.OVERWORLD || !KingdomData.of(level).hasHouse(player.getUUID())) {
            return false;
        }
        for (Site site : KingdomMap.sites(level)) {
            Integer owned = site.isCapital() ? KingdomData.of(level).house(player.getUUID(), site.country()) : null;
            if (owned != null && site.distance(pos.getX(), pos.getZ()) == 0) {
                CityPlan plan = CityPlan.of(site);
                int u = pos.getX() - site.minX();
                int v = pos.getZ() - site.minZ();
                for (Lot lot : plan.lots()) {
                    if (lot.id() == owned) {
                        int ground = lot.at(plan, 0, 0, 0).getY();
                        return u >= lot.u() && u < lot.u() + lot.sizeU() && v >= lot.v() && v < lot.v() + lot.sizeV()
                                && pos.getY() > ground - BELOW && pos.getY() < ground + ABOVE;
                    }
                }
            }
        }
        return false;
    }
}
