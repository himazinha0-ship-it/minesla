package dev.minesla.rpg.kingdom.court;

import dev.minesla.rpg.kingdom.KingdomData;
import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.city.District;
import dev.minesla.rpg.kingdom.city.Lot;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.kingdom.world.Site;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** As casas dos jogadores: a que um Lorde ganha na capital e as compradas. Dentro do lote, só o dono pode construir e quebrar. */
public final class LordHouses {
    /** Até onde o dono constrói para cima e para baixo do chão. */
    private static final int ABOVE = 40;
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

    /** Se aquele bloco fica em uma casa do jogador, ganha do rei ou comprada. */
    public static boolean isOwner(ServerPlayer player, BlockPos pos) {
        return player.getUUID().equals(ownerAt(player.serverLevel(), pos));
    }

    /** O dono da casa que ocupa aquele ponto, ou {@code null} fora das casas de jogadores. */
    public static UUID ownerAt(ServerLevel level, BlockPos pos) {
        KingdomData data = KingdomData.of(level);
        if (!data.hasOwners()) {
            return null;
        }
        for (Site site : KingdomMap.sites(level)) {
            if (site.distance(pos.getX(), pos.getZ()) == 0) {
                CityPlan plan = CityPlan.of(site);
                Lot lot = plan.propertyAt(pos.getX(), pos.getZ());
                int up = lot == null ? 0 : pos.getY() - lot.at(plan, 0, 0, 0).getY();
                return lot == null || lot.landmark() != null || up <= -BELOW || up >= ABOVE ? null : data.owner(site, lot.id());
            }
        }
        return null;
    }
}
