package dev.minesla.rpg.kingdom.home;

import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.KingdomData;
import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.city.HomeListing;
import dev.minesla.rpg.kingdom.city.Lot;
import dev.minesla.rpg.kingdom.crime.HouseKey;
import dev.minesla.rpg.kingdom.crime.HouseKeyItem;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.kingdom.world.Site;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/** Compra de casas. A casa comprada é a que já está na cidade, com tudo o que há dentro. */
public final class Homes {
    /** Uma para o dono e outra para emprestar. */
    private static final int KEYS = 2;

    /** Uma casa que o jogador comprou. */
    public record Owned(Site site, Lot lot, HomeKind kind, BlockPos door) {}

    private Homes() {}

    /** O que está à venda naquela cidade agora. */
    public static List<HomeListing> offers(ServerPlayer player, Site site) {
        KingdomData data = KingdomData.of(player.serverLevel());
        return HomeListing.offers(site, lot -> data.owner(site, lot.id()) != null || HouseTour.isOccupied(site, lot));
    }

    /** Cobra, passa a casa para o nome do jogador e entrega as chaves. Devolve se deu certo. */
    public static boolean buy(ServerPlayer player, Site site, int lotId) {
        HomeListing home = offers(player, site).stream().filter(each -> each.lot().id() == lotId).findFirst().orElse(null);
        if (home == null || Journey.get(player).coins() < home.kind().price) {
            return false;
        }
        Journey.change(player, before -> before.withCoins(-home.kind().price));
        KingdomData.of(player.serverLevel()).buy(player.getUUID(), site, lotId);
        BlockPos door = HomeListing.front(CityPlan.of(site), home.lot());
        for (int i = 0; i < KEYS; i++) {
            player.getInventory().placeItemBackInInventory(HouseKeyItem.of(new HouseKey(site.key(), lotId, player.getGameProfile().getName(), door.getX(), door.getZ())));
        }
        return true;
    }

    public static List<Owned> of(ServerPlayer player) {
        List<String> places = KingdomData.of(player.serverLevel()).boughtBy(player.getUUID());
        List<Owned> homes = new ArrayList<>();
        for (Site site : places.isEmpty() ? List.<Site>of() : KingdomMap.everywhere(player.server)) {
            CityPlan plan = null;
            for (String place : places) {
                int slash = place.lastIndexOf('/');
                if (place.substring(0, slash).equals(site.key())) {
                    plan = plan == null ? CityPlan.of(site) : plan;
                    Lot lot = plan.property(Integer.parseInt(place.substring(slash + 1)));
                    if (lot != null) {
                        homes.add(new Owned(site, lot, HomeListing.kind(site, lot), HomeListing.front(plan, lot)));
                    }
                }
            }
        }
        return homes;
    }
}
