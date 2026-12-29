package dev.minesla.rpg.kingdom.home;

import dev.minesla.rpg.kingdom.KingdomData;
import dev.minesla.rpg.kingdom.PlayerBlocks;
import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.city.HomeListing;
import dev.minesla.rpg.kingdom.city.Lot;
import dev.minesla.rpg.kingdom.city.Mansion;
import dev.minesla.rpg.kingdom.people.Citizen;
import dev.minesla.rpg.kingdom.travel.Travel;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.network.HouseTourPayload;
import dev.minesla.rpg.network.HouseTourPayload.Step;
import dev.minesla.rpg.network.SpeechPayload;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * A visita às casas à venda. O jogador fica, sem aparecer, na rua em frente a cada casa, para ela estar carregada, enquanto a câmera dele
 * gira por cima. Ao desistir, volta para onde estava; ao comprar, já fica na porta de casa.
 */
public final class HouseTour {
    /** Ticks para a tela escurecer antes de sair do lugar. */
    private static final int FADE = 10;
    /** Se o lugar demorar demais para carregar, a visita segue mesmo assim. */
    private static final int LONGEST = 600;
    private static final int LIFESPAN = 40;
    private static final int LIGHT_TICKS = 600;
    private static final TicketType<ChunkPos> TICKET = TicketType.create("minesla_house_tour", (one, two) -> Long.compare(one.toLong(), two.toLong()), LIFESPAN);
    private static final Map<UUID, Visit> VISITS = new HashMap<>();
    /** Parques em que um jogador já construiu: nenhuma mansão é erguida por cima. Conferido de novo a cada vez que o mundo abre. */
    private static final Set<String> OCCUPIED = new HashSet<>();

    private static final class Visit {
        private final ServerPlayer player;
        private final ServerLevel level;
        private final Site site;
        private final Vec3 origin;
        private final float yaw;
        private final boolean lit;
        private List<HomeListing> offers;
        private int index;
        private Step step = Step.WAIT;
        private int age;
        private boolean moved;
        /** O que falta erguer da mansão que está sendo visitada. */
        private List<ChunkPos> work = List.of();
        private final List<BlockPos> joins = new ArrayList<>();

        private Visit(ServerPlayer player, Site site, List<HomeListing> offers) {
            this.player = player;
            this.site = site;
            this.offers = offers;
            level = player.serverLevel();
            origin = player.position();
            yaw = player.getYRot();
            lit = player.hasEffect(MobEffects.NIGHT_VISION);
        }

        private Lot lot() {
            return offers.get(index).lot();
        }

        private Vec3 place() {
            return step == Step.RETURN ? origin : HomeListing.front(CityPlan.of(site), lot()).getBottomCenter();
        }
    }

    private HouseTour() {}

    public static void clear() {
        VISITS.clear();
        OCCUPIED.clear();
    }

    static boolean isOccupied(Site site, Lot lot) {
        return OCCUPIED.contains(KingdomData.place(site.key(), lot.id()));
    }

    public static boolean isVisiting(ServerPlayer player) {
        return VISITS.containsKey(player.getUUID());
    }

    public static void open(ServerPlayer player, Citizen realtor) {
        if (isVisiting(player) || Travel.isRiding(player)) {
            return;
        }
        if (Travel.inCombat(player) || player.isPassenger()) {
            SpeechPayload.say(realtor, Component.translatable("talk.minesla.realtor.busy"));
            return;
        }
        Site site = realtor.resident().site();
        List<HomeListing> offers = Homes.offers(player, site);
        if (offers.isEmpty()) {
            SpeechPayload.say(realtor, Component.translatable("talk.minesla.realtor.none"));
            return;
        }
        Visit visit = new Visit(player, site, offers);
        VISITS.put(player.getUUID(), visit);
        go(visit, 0);
    }

    private static void go(Visit visit, int index) {
        visit.index = index;
        visit.step = Step.WAIT;
        visit.age = 0;
        visit.moved = false;
        Lot lot = visit.lot();
        visit.joins.clear();
        visit.work = lot.id() >= CityPlan.ESTATE && !KingdomData.of(visit.level).isRaised(visit.site, lot.id())
                ? new ArrayList<>(Mansion.chunks(CityPlan.of(visit.site), lot)) : List.of();
        send(visit);
    }

    private static void send(Visit visit) {
        CityPlan plan = CityPlan.of(visit.site);
        List<HouseTourPayload.Offer> offers = visit.offers.stream().map(home -> {
            Lot lot = home.lot();
            return new HouseTourPayload.Offer(home.kind(), lot.id(), lot.district().displayName(visit.site.country()), home.floors(), home.area(),
                    new HouseTourPayload.View(lot.at(plan, lot.width() / 2, 0, lot.depth() / 2), Math.max(lot.width(), lot.depth()) / 2,
                            home.floors() * 4 + 5, lot.facing()));
        }).toList();
        PacketDistributor.sendToPlayer(visit.player, new HouseTourPayload(visit.step, visit.index, visit.site.displayName(), offers));
    }

    public static void tick() {
        for (Iterator<Visit> each = VISITS.values().iterator(); each.hasNext(); ) {
            Visit visit = each.next();
            if (visit.player.isRemoved() || !visit.player.isAlive() || visit.player.level() != visit.level) {
                each.remove();
                end(visit);
                continue;
            }
            if (visit.age++ % (LIGHT_TICKS / 3) == 0 && !visit.lit) {
                // À noite, ninguém compraria uma casa que não dá para ver.
                visit.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, LIGHT_TICKS, 0, true, false, false));
            }
            if (visit.step != Step.SHOW && prepare(visit)) {
                if (visit.step == Step.RETURN) {
                    each.remove();
                    end(visit);
                } else {
                    visit.step = Step.SHOW;
                    send(visit);
                }
            }
        }
    }

    /** Carrega o lugar, leva o jogador e ergue a mansão, um pedaço por vez. Devolve se está tudo pronto. */
    private static boolean prepare(Visit visit) {
        Vec3 to = visit.place();
        ChunkPos center = new ChunkPos(BlockPos.containing(to));
        if (visit.age % (LIFESPAN / 2) == 1) {
            visit.level.getChunkSource().addRegionTicket(TICKET, center, 5, center);
        }
        boolean late = visit.age > LONGEST;
        if (!visit.moved && visit.age > FADE && (late || isLoaded(visit.level, center, 1))) {
            visit.player.teleportTo(visit.level, to.x, to.y, to.z, visit.step == Step.RETURN ? visit.yaw : visit.lot().facing().getOpposite().toYRot(), 0);
            visit.moved = true;
        }
        if (visit.step == Step.RETURN) {
            return visit.moved;
        }
        if (!visit.work.isEmpty()) {
            Lot lot = visit.lot();
            if (visit.work.size() == Mansion.chunks(CityPlan.of(visit.site), lot).size() && !isWorkLoaded(visit)) {
                return false;
            }
            if (visit.joins.isEmpty() && isBuiltOver(visit, lot)) {
                OCCUPIED.add(KingdomData.place(visit.site.key(), lot.id()));
                refresh(visit);
                return false;
            }
            raise(visit);
            return false;
        }
        return visit.moved && (late || isLoaded(visit.level, center, 3));
    }

    private static boolean isWorkLoaded(Visit visit) {
        return visit.work.stream().allMatch(at -> visit.level.getChunkSource().getChunkNow(at.x, at.z) != null);
    }

    private static boolean isBuiltOver(Visit visit, Lot lot) {
        Site site = visit.site;
        BlockPos from = new BlockPos(site.minX() + lot.u(), 0, site.minZ() + lot.v());
        return PlayerBlocks.anyBetween(visit.level, from, from.offset(lot.sizeU() - 1, 0, lot.sizeV() - 1));
    }

    /** Refaz a lista e continua na mesma altura dela. Sem mais nenhuma casa, a visita volta para onde começou. */
    private static void refresh(Visit visit) {
        List<HomeListing> left = Homes.offers(visit.player, visit.site);
        if (left.isEmpty()) {
            goBack(visit);
        } else {
            visit.offers = left;
            go(visit, Math.min(visit.index, left.size() - 1));
        }
    }

    private static void goBack(Visit visit) {
        visit.step = Step.RETURN;
        visit.age = 0;
        visit.moved = false;
        visit.work = List.of();
        send(visit);
    }

    private static void raise(Visit visit) {
        CityPlan plan = CityPlan.of(visit.site);
        Lot lot = visit.lot();
        ChunkPos next = visit.work.getLast();
        if (KingdomData.of(visit.level).isRaised(visit.site, lot.id())) {
            // Outro jogador terminou a mesma visita antes.
            visit.work = List.of();
        } else if (visit.level.getChunkSource().getChunkNow(next.x, next.z) != null) {
            Mansion.build(visit.level, plan, lot, next, visit.joins);
            visit.work.removeLast();
            if (visit.work.isEmpty()) {
                Mansion.finish(visit.level, plan, lot, visit.joins);
                KingdomData.of(visit.level).raise(visit.site, lot.id());
            }
        }
    }

    private static boolean isLoaded(ServerLevel level, ChunkPos center, int radius) {
        return ChunkPos.rangeClosed(center, radius).allMatch(at -> level.getChunkSource().getChunkNow(at.x, at.z) != null);
    }

    /** Um botão da visita. Devolve se era um deles. */
    public static boolean act(ServerPlayer player, String action, String detail) {
        if (!action.startsWith("tour_")) {
            return false;
        }
        Visit visit = VISITS.get(player.getUUID());
        if (visit == null || !detail.matches("\\d{0,6}") || visit.step == Step.RETURN) {
            return true;
        }
        int number = detail.isEmpty() ? -1 : Integer.parseInt(detail);
        switch (action) {
            case "tour_go" -> {
                // Enquanto uma mansão está pela metade, a visita espera.
                if (number >= 0 && number < visit.offers.size() && visit.step == Step.SHOW) {
                    go(visit, number);
                }
            }
            case "tour_buy" -> {
                if (visit.step == Step.SHOW && number == visit.lot().id()) {
                    buy(visit);
                }
            }
            case "tour_close" -> {
                // Uma mansão pela metade é terminada antes; uma que nem começou pode esperar a próxima visita.
                if (visit.work.isEmpty() || visit.joins.isEmpty()) {
                    goBack(visit);
                }
            }
            default -> { }
        }
        return true;
    }

    private static void buy(Visit visit) {
        ServerPlayer player = visit.player;
        HomeListing home = visit.offers.get(visit.index);
        if (!Homes.buy(player, visit.site, home.lot().id())) {
            player.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.6F, 1);
            // Outro jogador pode ter comprado antes: a lista é refeita.
            refresh(visit);
            return;
        }
        VISITS.remove(player.getUUID());
        end(visit);
        BlockPos door = player.blockPosition();
        player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 20));
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("title.minesla.home.where", home.kind().displayName(), visit.site.displayName())));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("title.minesla.home")));
        player.sendSystemMessage(Component.translatable("message.minesla.home.bought", door.getX(), door.getZ()));
        player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 1);
    }

    private static void end(Visit visit) {
        if (!visit.lit) {
            visit.player.removeEffect(MobEffects.NIGHT_VISION);
        }
        visit.step = Step.END;
        if (!visit.player.hasDisconnected()) {
            PacketDistributor.sendToPlayer(visit.player, new HouseTourPayload(Step.END, 0, Component.empty(), List.of()));
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isVisiting(player)) {
            event.setCanceled(true);
        }
    }

    /** Quem sai no meio da visita volta para onde estava. */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Visit visit = VISITS.remove(event.getEntity().getUUID());
        if (visit != null) {
            visit.player.setPos(visit.origin);
            if (!visit.lit) {
                visit.player.removeEffect(MobEffects.NIGHT_VISION);
            }
        }
    }
}
