package dev.minesla.rpg.kingdom.travel;

import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.atlas.Discoveries;
import dev.minesla.rpg.registry.ModAttachments;
import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.people.Carriage;
import dev.minesla.rpg.kingdom.people.Citizen;
import dev.minesla.rpg.kingdom.people.CityLife;
import dev.minesla.rpg.kingdom.people.Job;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.network.DestinationsPayload;
import dev.minesla.rpg.network.RidePayload;
import dev.minesla.rpg.network.SpeechPayload;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Viagem de carruagem. O servidor conduz a cena passo a passo; o cliente só anda com o próprio jogador e filma. */
public final class Travel {
    /** Os passos da cena, com a duração em ticks. */
    public enum Step {
        APPROACH(16), OPEN(14), ENTER(14), CLOSE(14), DARK(34), ARRIVE(14), LEAVE(14), SHUT(12), PAY(20), END(0);

        public final int ticks;

        Step(int ticks) {
            this.ticks = ticks;
        }
    }

    private static final int COMBAT_TICKS = 160;
    /** Se o destino demorar demais para carregar, a cena segue mesmo assim. */
    private static final int LONGEST_DARK = 400;

    private static final class Ride {
        private final ServerPlayer player;
        private final Site to;
        private final CityPlan.Stop stop;
        private final int price;
        private final Vec3 origin;
        private Carriage carriage;
        private Step step = Step.APPROACH;
        private int age;

        private Ride(ServerPlayer player, Site to, CityPlan.Stop stop, int price, Carriage carriage) {
            this.player = player;
            this.to = to;
            this.stop = stop;
            this.price = price;
            this.carriage = carriage;
            origin = player.position();
        }
    }

    private static final Map<UUID, Ride> RIDES = new HashMap<>();

    private Travel() {}

    public static void clear() {
        RIDES.clear();
    }

    public static boolean isRiding(ServerPlayer player) {
        return RIDES.containsKey(player.getUUID());
    }

    private static boolean inCombat(ServerPlayer player) {
        return player.getLastHurtByMob() != null && player.tickCount - player.getLastHurtByMobTimestamp() < COMBAT_TICKS;
    }

    /** Clicar na carruagem vale como falar com o cocheiro dela. */
    public static void askDriver(ServerPlayer player, Carriage carriage) {
        player.level().getEntitiesOfClass(Citizen.class, carriage.getBoundingBox().inflate(6),
                citizen -> citizen.resident() != null && citizen.resident().job() == Job.COACHMAN).stream().findFirst()
                .ifPresent(driver -> open(player, driver));
    }

    public static void open(ServerPlayer player, Citizen driver) {
        if (inCombat(player)) {
            SpeechPayload.say(driver, Component.translatable("talk.minesla.driver.combat"));
            return;
        }
        List<DestinationsPayload.Destination> list = new ArrayList<>();
        Site here = driver.resident().site();
        Set<Discoveries.City> visited = player.getData(ModAttachments.DISCOVERIES).cities();
        for (Site site : KingdomMap.sites(player.serverLevel())) {
            if (site.equals(here)) {
                for (CityPlan.Stop stop : CityPlan.of(site).stops()) {
                    if (stop.id() != driver.resident().stop()) {
                        list.add(new DestinationsPayload.Destination(site.key() + ":" + stop.id(), site, stop.id(), price(here, driver, site, stop)));
                    }
                }
            } else if (visited.contains(Discoveries.City.of(site))) {
                CityPlan.Stop stop = CityPlan.of(site).stops().getFirst();
                list.add(new DestinationsPayload.Destination(site.key() + ":" + stop.id(), site, stop.id(), price(here, driver, site, stop)));
            }
        }
        if (list.isEmpty()) {
            SpeechPayload.say(driver, Component.translatable("talk.minesla.driver.nowhere"));
            return;
        }
        PacketDistributor.sendToPlayer(player, new DestinationsPayload(driver.getId(), driver.resident().name(), list));
    }

    /** 5 Coroas dentro da cidade; fora, 10 mais uma a cada 40 blocos. */
    private static int price(Site here, Citizen driver, Site to, CityPlan.Stop stop) {
        return here.equals(to) ? 5 : 10 + (int) (Math.hypot(here.x() - to.x(), here.z() - to.z()) / 40);
    }

    public static void ride(ServerPlayer player, Citizen driver, String place) {
        if (isRiding(player) || inCombat(player) || player.isPassenger()) {
            return;
        }
        Site here = driver.resident().site();
        for (Site site : KingdomMap.sites(player.serverLevel())) {
            for (CityPlan.Stop stop : CityPlan.of(site).stops()) {
                boolean known = site.equals(here) || stop.id() == 0 && player.getData(ModAttachments.DISCOVERIES).cities().contains(Discoveries.City.of(site));
                if (known && place.equals(site.key() + ":" + stop.id())) {
                    int price = price(here, driver, site, stop);
                    Carriage carriage = CityLife.carriage(here, driver.resident().stop());
                    if (Journey.get(player).coins() < price) {
                        SpeechPayload.say(driver, Component.translatable("talk.minesla.driver.poor"));
                    } else if (carriage != null) {
                        Ride ride = new Ride(player, site, stop, price, carriage);
                        RIDES.put(player.getUUID(), ride);
                        carriage.setBusy(true);
                        send(ride, player.position(), carriage.outside());
                    }
                    return;
                }
            }
        }
    }

    private static void send(Ride ride, Vec3 from, Vec3 to) {
        Vec3 stage = ride.carriage == null ? ride.stop.pos().getBottomCenter() : ride.carriage.position();
        float yaw = ride.carriage == null ? ride.stop.facing().toYRot() : ride.carriage.getYRot();
        PacketDistributor.sendToPlayer(ride.player, new RidePayload(ride.step, from, to, stage, yaw));
    }

    public static void tick() {
        for (Iterator<Ride> each = RIDES.values().iterator(); each.hasNext(); ) {
            Ride ride = each.next();
            if (ride.player.isRemoved() || !ride.player.isAlive()) {
                release(ride);
                each.remove();
                continue;
            }
            ride.age++;
            boolean waiting = ride.step == Step.DARK && ride.age < LONGEST_DARK && !ready(ride.player.serverLevel(), ride);
            if (ride.age >= ride.step.ticks && !waiting) {
                advance(ride);
                if (ride.step == Step.END) {
                    release(ride);
                    each.remove();
                }
            }
        }
    }

    private static boolean ready(ServerLevel level, Ride ride) {
        ride.carriage = CityLife.carriage(ride.to, ride.stop.id());
        ChunkPos center = new ChunkPos(ride.stop.pos());
        return ride.carriage != null && ride.age > 20 && ChunkPos.rangeClosed(center, 2)
                .allMatch(at -> level.getChunkSource().getChunkNow(at.x, at.z) != null);
    }

    private static void advance(Ride ride) {
        ride.step = Step.values()[ride.step.ordinal() + 1];
        ride.age = 0;
        Carriage carriage = ride.carriage;
        Vec3 base = ride.stop.pos().getBottomCenter();
        Vec3 inside = carriage == null ? base : carriage.inside();
        Vec3 outside = carriage == null ? base.add(0, 0, 3) : carriage.outside();
        ServerPlayer player = ride.player;
        switch (ride.step) {
            case OPEN -> {
                door(ride, true);
                send(ride, outside, outside);
            }
            case ENTER -> send(ride, outside, inside);
            case CLOSE -> {
                door(ride, false);
                send(ride, inside, inside);
            }
            case DARK -> {
                release(ride);
                ride.carriage = null;
                player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.HORSE_GALLOP, SoundSource.NEUTRAL, 1, 1);
                player.teleportTo(player.serverLevel(), base.x, base.y + 0.9, base.z, ride.stop.facing().toYRot(), 0);
                send(ride, base.add(0, 0.9, 0), base.add(0, 0.9, 0));
            }
            case ARRIVE -> {
                if (carriage != null) {
                    carriage.setBusy(true);
                    door(ride, true);
                }
                send(ride, inside, inside);
            }
            case LEAVE -> send(ride, inside, outside);
            case SHUT -> {
                door(ride, false);
                send(ride, outside, outside);
            }
            case PAY -> {
                pay(ride);
                send(ride, outside, outside);
            }
            case END -> send(ride, outside, outside);
            default -> { }
        }
    }

    private static void door(Ride ride, boolean open) {
        if (ride.carriage != null) {
            ride.carriage.setOpen(open);
            SoundEvent sound = open ? SoundEvents.WOODEN_DOOR_OPEN : SoundEvents.WOODEN_DOOR_CLOSE;
            ride.player.serverLevel().playSound(null, ride.carriage.blockPosition(), sound, SoundSource.NEUTRAL, 1, 0.9F);
        }
    }

    private static void pay(Ride ride) {
        Journey.change(ride.player, before -> before.withCoins(-ride.price));
        ride.player.swing(InteractionHand.MAIN_HAND, true);
        ride.player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 1.4F);
        ride.player.displayClientMessage(Component.translatable("message.minesla.ride_paid", ride.price), true);
    }

    private static void release(Ride ride) {
        if (ride.carriage != null && !ride.carriage.isRemoved()) {
            ride.carriage.setOpen(false);
            ride.carriage.setBusy(false);
        }
    }

    /** Segurar a tecla pula direto para o fim: paga e já aparece ao lado da carruagem. */
    public static void skip(ServerPlayer player) {
        Ride ride = RIDES.get(player.getUUID());
        if (ride == null || ride.step.ordinal() >= Step.PAY.ordinal()) {
            return;
        }
        if (ride.step.ordinal() < Step.DARK.ordinal()) {
            ride.step = Step.CLOSE;
            advance(ride);
        } else if (ride.step != Step.DARK) {
            ride.step = Step.SHUT;
            door(ride, false);
            Vec3 outside = ride.carriage == null ? player.position() : ride.carriage.outside();
            player.teleportTo(outside.x, outside.y, outside.z);
            advance(ride);
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isRiding(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Ride ride = RIDES.remove(event.getEntity().getUUID());
        if (ride != null) {
            release(ride);
            // Quem sai antes de partir fica onde estava; quem sai depois fica no destino, sem pagar.
            BlockPos stop = ride.stop.pos();
            Vec3 at = ride.step.ordinal() < Step.DARK.ordinal() ? ride.origin : stop.getBottomCenter().add(0, 0, 3);
            ride.player.setPos(at);
        }
    }
}
