package dev.minesla.rpg.kingdom.border;

import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.adventure.Adventures;
import dev.minesla.rpg.kingdom.border.Caravan.Goods;
import dev.minesla.rpg.kingdom.border.Caravan.State;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.fame.Title;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.kingdom.world.Route;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec2;
import org.jetbrains.annotations.Nullable;

/** As caravanas perto dos jogadores, e o que ganha quem as protege ou assalta. */
public final class Convoys {
    private static final int NEAR = 72;
    private static final int FAR = 112;
    /** A que distância da carroça conta como ajudar. */
    private static final int HELP = 40;
    static final int PAY = 180;
    /** Quem só estava passando ganha menos. */
    private static final int THANKS = 100;
    private static final int PAID_PER_DAY = 4;
    private static final int RESPECT = 8;
    private static final int ROBBERY = -40;
    private static final int ROBBERY_ABROAD = -20;
    /** Feito que conta para {@link Title#CARAVAN_GUARDIAN}. */
    public static final String SAVED = "caravans";
    private static final String PAID = "caravans";

    private static final Map<Integer, Convoy> ACTIVE = new HashMap<>();

    private Convoys() {}

    static void clear() {
        ACTIVE.clear();
    }

    static boolean isActive(Caravan caravan) {
        return ACTIVE.containsKey(caravan.index());
    }

    static @Nullable Convoy of(int caravan) {
        return ACTIVE.get(caravan);
    }

    static void tick(ServerLevel level, BorderData data, CaravanLife life) {
        ACTIVE.values().removeIf(convoy -> {
            boolean stays = convoy.tick(life);
            if (!stays) {
                convoy.dismiss(life);
                data.setDirty();
            }
            return !stays;
        });
        if (level.getGameTime() % 20 != 11) {
            return;
        }
        Collection<ServerPlayer> players = level.players().stream().filter(player -> player.isAlive() && !player.isSpectator()).toList();
        ACTIVE.values().removeIf(convoy -> {
            boolean alone = players.stream().noneMatch(player -> flat(player, convoy.position().x, convoy.position().z) < FAR);
            if (alone) {
                convoy.dismiss(life);
                data.setDirty();
            }
            return alone;
        });
        for (Caravan caravan : data.caravans()) {
            if (caravan.state != State.TRAVELING || isActive(caravan)) {
                continue;
            }
            Vec2 at = where(level, caravan);
            ServerPlayer near = players.stream().filter(player -> flat(player, at.x, at.y) < NEAR).findFirst().orElse(null);
            var ground = near == null ? null : Adventures.ground(level, at.x, at.y);
            if (near != null && level.isPositionEntityTicking(ground) && !Adventures.inPlainSight(players, ground)) {
                bring(level, data, caravan, near);
            }
        }
    }

    static Convoy bring(ServerLevel level, BorderData data, Caravan caravan, ServerPlayer near) {
        Convoy convoy = new Convoy(level, caravan, route(level, caravan), Soldier.levelFor(near));
        ACTIVE.put(caravan.index(), convoy);
        if (data.escorts.containsValue(caravan.index())) {
            convoy.expectTrouble();
        }
        return convoy;
    }

    static double flat(ServerPlayer player, double x, double z) {
        return Math.hypot(player.getX() - x, player.getZ() - z);
    }

    static Route route(ServerLevel level, Caravan caravan) {
        KingdomMap map = KingdomMap.of(level);
        return map.route(map.outposts().get(caravan.post()));
    }

    static Vec2 where(ServerLevel level, Caravan caravan) {
        return route(level, caravan).at(caravan.along);
    }

    // Proteger

    /** O jogador promete acompanhar a caravana até a próxima emboscada. */
    static void escort(ServerPlayer player, Convoy convoy) {
        BorderData data = BorderData.of(player.serverLevel());
        data.escorts.put(player.getUUID(), convoy.caravan.index());
        data.setDirty();
        convoy.expectTrouble();
    }

    static int reward(ServerLevel level, Caravan caravan, boolean hired) {
        return (hired ? PAY : THANKS) * (Wars.isAt(level, caravan.post()) ? 2 : 1);
    }

    /** Os bandidos caíram: quem estava lá recebe. */
    static void saved(ServerLevel level, Convoy convoy) {
        BorderData data = BorderData.of(level);
        Caravan caravan = convoy.caravan;
        for (ServerPlayer player : level.players()) {
            boolean hired = Integer.valueOf(caravan.index()).equals(data.escorts.get(player.getUUID()));
            if (hired) {
                data.escorts.remove(player.getUUID());
                data.setDirty();
            }
            if (!player.isAlive() || player.isSpectator() || player.distanceToSqr(convoy.position()) > HELP * HELP) {
                continue;
            }
            int saved = Reputation.of(player).feat(SAVED) + 1;
            Reputation.feat(player, SAVED, saved);
            long day = Journey.today(player);
            if (Journey.get(player).count(PAID, day) < PAID_PER_DAY) {
                int coins = reward(level, caravan, hired);
                Journey.change(player, before -> before.withCoins(coins).counted(PAID, 1, day));
                Reputation.add(player, caravan.home(), RESPECT);
                Reputation.add(player, caravan.home() == caravan.from() ? caravan.bound() : caravan.from(), RESPECT / 2);
                player.sendSystemMessage(Component.translatable("message.minesla.caravan_saved", coins, saved, Title.CARAVANS).withStyle(ChatFormatting.GOLD));
            } else {
                player.sendSystemMessage(Component.translatable("message.minesla.caravan_saved.unpaid", saved, Title.CARAVANS).withStyle(ChatFormatting.YELLOW));
            }
            player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.3F);
            if (saved >= Title.CARAVANS) {
                Reputation.earn(player, Title.CARAVAN_GUARDIAN);
            }
        }
    }

    // Assaltar

    static void attacked(ServerPlayer player, int caravan) {
        Convoy convoy = of(caravan);
        if (convoy != null && !convoy.isRobbedBy(player)) {
            convoy.rob(player);
        }
    }

    /** Sem guardas, a carga é de quem os venceu. */
    static void loot(ServerPlayer player, Convoy convoy) {
        ServerLevel level = player.serverLevel();
        Caravan caravan = convoy.caravan;
        for (Goods goods : caravan.cargo) {
            ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(goods.item()), goods.count());
            for (int i = 0; i < 2; i++) {
                player.getInventory().placeItemBackInInventory(stack.copy());
            }
        }
        int coins = 60 + level.random.nextInt(60);
        Journey.change(player, before -> before.withCoins(coins));
        Reputation.add(player, caravan.home(), ROBBERY);
        Reputation.add(player, caravan.home() == caravan.from() ? caravan.bound() : caravan.from(), ROBBERY_ABROAD);
        player.sendSystemMessage(Component.translatable("message.minesla.caravan_robbed", coins).withStyle(ChatFormatting.RED));
        BorderData data = BorderData.of(level);
        data.escorts.remove(player.getUUID());
        ACTIVE.remove(caravan.index());
        Borders.life(level).lose(caravan);
        Borders.tell(level, "caravan_player", Borders.name(caravan.home()), player.getGameProfile().getName());
        convoy.dismiss(Borders.life(level));
        data.setDirty();
    }
}
