package dev.minesla.rpg.kingdom.border;

import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.adventure.AdventureData;
import dev.minesla.rpg.kingdom.border.Caravan.Goods;
import dev.minesla.rpg.kingdom.trade.Market;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.kingdom.world.Outpost;
import dev.minesla.rpg.kingdom.world.OutpostBuilder;
import dev.minesla.rpg.network.MarkersPayload.Icon;
import dev.minesla.rpg.network.MarkersPayload.Mark;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec2;
import org.jetbrains.annotations.Nullable;

/** As fronteiras: o relógio que faz caravanas andarem e guerras acontecerem, com ou sem alguém por perto. */
public final class Borders {
    private static final int STEP = 200;
    static final int DAY = 24000;
    private static final int WHITE = 0xF0E8D8;
    private static final int RED = 0xFF5A4A;
    /** Quanto uma carga que chega ou se perde muda o preço de cada item dela. */
    private static final float ARRIVAL = -0.06F;
    private static final float LOSS = 0.1F;
    /** De quão longe uma caravana aparece no Atlas de quem não a acompanha. */
    private static final int SEEN = 1500;

    private static @Nullable CaravanLife life;

    private Borders() {}

    public static void clear() {
        life = null;
        Convoys.clear();
        Garrisons.clear();
        Wars.clear();
    }

    static CaravanLife life(ServerLevel level) {
        if (life == null) {
            ServerLevel overworld = level.getServer().overworld();
            life = new CaravanLife(new Roads(overworld), overworld.getRandom());
        }
        return life;
    }

    private record Roads(ServerLevel level) implements CaravanLife.World {
        @Override
        public double length(int post) {
            KingdomMap map = KingdomMap.of(level);
            return map.route(map.outposts().get(post)).length();
        }

        @Override
        public boolean isAtWar(int post) {
            return Wars.isAt(level, post);
        }

        @Override
        public List<Goods> load(Caravan caravan) {
            return Stalls.pick(caravan.from(), level.random);
        }

        @Override
        public void arrived(Caravan caravan) {
            shift(caravan, ARRIVAL);
        }

        @Override
        public void robbed(Caravan caravan) {
            shift(caravan, LOSS);
            tell(level, "caravan_robbed", name(caravan.home()), "#outpost.minesla." + caravan.post());
        }

        @Override
        public void held(Caravan caravan) {
            tell(level, "caravan_held", name(caravan.home()), "#outpost.minesla." + caravan.post());
        }

        private void shift(Caravan caravan, float change) {
            Market market = Market.of(level);
            caravan.cargo.stream().filter(goods -> !Market.isStable(goods.item())).forEach(goods -> market.shift(caravan.bound(), goods.item(), change));
        }
    }

    static String name(Country country) {
        return "#country.minesla." + country.id();
    }

    /** Uma linha no mural das praças. */
    static void tell(ServerLevel level, String key, String... args) {
        AdventureData.of(level).tell(level.getServer().overworld().getDayTime() / DAY, key, args);
    }

    public static void tick(ServerLevel level) {
        if (KingdomMap.outposts(level).isEmpty()) {
            return;
        }
        BorderData data = BorderData.of(level);
        CaravanLife life = life(level);
        if (data.time < 0) {
            data.time = Math.max(0, level.getDayTime());
            data.clock = level.getDayTime();
            data.week = data.time / DAY / 7;
            life.settle(data.caravans());
        }
        if (level.getGameTime() % STEP == 13) {
            // Uma noite dormida também conta.
            int ticks = (int) Math.clamp(level.getDayTime() - data.clock, STEP, DAY);
            data.clock = level.getDayTime();
            data.time += ticks;
            data.caravans().stream().filter(caravan -> !Convoys.isActive(caravan)).forEach(caravan -> life.pass(caravan, ticks));
            data.setDirty();
        }
        Convoys.tick(level, data, life);
        Wars.tick(level, data);
        if (level.getGameTime() % 20 == 17) {
            Garrisons.tick(level, data);
            flags(level, data);
        }
    }

    /** A bandeira de um posto conquistado só pode ser trocada quando alguém chega perto. */
    private static void flags(ServerLevel level, BorderData data) {
        for (Outpost post : KingdomMap.outposts(level)) {
            Country holder = data.holder(post.index());
            if (holder != null && level.hasChunksAt(post.x() - Outpost.HALF - 4, post.z() - Outpost.HALF - 4, post.x() + Outpost.HALF + 4, post.z() + Outpost.HALF + 4)
                    && !OutpostBuilder.flies(level, post, holder)) {
                OutpostBuilder.raise(level, post, holder);
            }
        }
    }

    /** O que o Atlas de cada jogador mostra: os quatro postos, a caravana que ele escolta e as que estão perto. */
    public static List<Mark> marks(ServerLevel level, ServerPlayer player) {
        List<Mark> marks = new ArrayList<>();
        List<Outpost> posts = KingdomMap.outposts(level);
        if (posts.isEmpty()) {
            return marks;
        }
        BorderData data = BorderData.of(level);
        for (Outpost post : posts) {
            boolean war = data.war != null && data.war.post() == post.index();
            Country holder = data.holder(post.index());
            Component name = war ? Component.translatable("marker.minesla.war", post.displayName(), data.war.battle())
                    : holder == null ? post.displayName() : Component.translatable("marker.minesla.post", post.displayName(), holder.displayName());
            marks.add(new Mark(war ? Icon.WAR : Icon.POST, name, post.x(), post.z(), war ? RED : holder == null ? WHITE : holder.color, Level.OVERWORLD));
        }
        Integer escorted = data.escorts.get(player.getUUID());
        for (Caravan caravan : data.caravans()) {
            if (caravan.state != Caravan.State.TRAVELING) {
                continue;
            }
            Vec2 at = Convoys.where(level, caravan);
            boolean mine = Integer.valueOf(caravan.index()).equals(escorted);
            if (mine || player.level() == level && Convoys.flat(player, at.x, at.y) < SEEN) {
                marks.add(new Mark(Icon.CARAVAN, Component.translatable(mine ? "marker.minesla.caravan.mine" : "marker.minesla.caravan", caravan.home().displayName(),
                        caravan.bound().displayName()), (int) at.x >> 3 << 3, (int) at.y >> 3 << 3, caravan.home().color, Level.OVERWORLD));
            }
        }
        return marks;
    }

    // Comandos

    /** Leva o jogador até uma caravana e a põe na estrada, se for preciso. */
    public static void visit(ServerPlayer player, int index) {
        ServerLevel level = player.server.overworld();
        BorderData data = BorderData.of(level);
        Caravan caravan = data.caravans().get(index);
        if (caravan.state != Caravan.State.TRAVELING) {
            caravan.left = 0;
            life(level).pass(caravan, 100);
        }
        Vec2 at = Convoys.route(level, caravan).at(caravan.along + (caravan.outward ? 22 : -22));
        level.getChunk((int) at.x >> 4, (int) at.y >> 4);
        double y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) at.x, (int) at.y);
        Vec2 back = Convoys.where(level, caravan);
        // De costas para ela, porque ninguém aparece na frente dos olhos do jogador.
        float yaw = (float) Math.toDegrees(Math.atan2(at.y - back.y, at.x - back.x)) - 90;
        player.teleportTo(level, at.x, y, at.y, yaw, 0);
    }

    /** Faz os bandidos atacarem a caravana mais próxima. */
    public static boolean ambush(ServerPlayer player) {
        for (Caravan caravan : BorderData.of(player.serverLevel()).caravans()) {
            Convoy convoy = Convoys.of(caravan.index());
            if (convoy != null && !convoy.isFighting()) {
                convoy.ambush();
                return true;
            }
        }
        return false;
    }
}
