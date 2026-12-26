package dev.minesla.rpg.finale;

import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.kingdom.border.Soldier;
import dev.minesla.rpg.kingdom.people.Citizen;
import dev.minesla.rpg.kingdom.people.Gesture;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.network.SpeechPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** A reunião na sala do trono de Estelária: os cinco reis chegam, Orin abre o portal e todos atravessam. */
final class Council {
    /** A cada quantos ticks um rei começa a andar. */
    static final int EACH = 54;
    /** Onde eles esperam a vez, perto da porta, e onde param. */
    private static final double DOOR = 36;
    private static final double[][] PLACES = {{10, -3.4}, {13, -5.6}, {16.5, -6.8}, {13, 5.6}, {16.5, 6.8}};
    private static final double GATE = 22;

    private final ServerLevel level;
    private final Citizen host;
    private final Vec3 origin;
    private final float yaw;
    private final List<Monarch> kings = new ArrayList<>();
    private final List<Soldier> guards = new ArrayList<>();
    private final List<Integer> actors = new ArrayList<>();
    private Boon gate;
    private GroupScene scene;

    Council(Citizen host, List<ServerPlayer> party, int strength) {
        this.host = host;
        level = (ServerLevel) host.level();
        origin = host.position();
        yaw = host.getYRot();
        for (int i = 0; i < 5; i++) {
            Country country = Country.values()[i];
            Monarch king = ModEntities.MONARCH.get().create(level);
            Vec3 at = place(DOOR + i * 2.6, 0);
            king.moveTo(at.x, at.y, at.z, yaw + 180, 0);
            king.become(country, strength);
            level.addFreshEntity(king);
            kings.add(king);
            actors.add(king.getId());
            for (int side = -1; side <= 1; side += 2) {
                Soldier guard = ModEntities.SOLDIER.get().create(level);
                Vec3 beside = place(DOOR + i * 2.6 + 1.2, side * 1.7);
                guard.moveTo(beside.x, beside.y, beside.z, yaw + 180, 0);
                guard.become(country, Soldier.Duty.ALLY, 0, strength, i * 2 + 1 + side);
                level.addFreshEntity(guard);
                guards.add(guard);
            }
        }
        actors.add(host.getId());
        scene = GroupScene.start(GroupScene.Kind.ARRIVAL, level, party, origin, yaw, actors);
    }

    /** Medido a partir do rei; o tapete da sala fica um degrau abaixo dele. */
    private Vec3 place(double ahead, double side) {
        return GroupScene.local(origin, yaw, ahead, side, -1);
    }

    GroupScene scene() {
        return scene;
    }

    /** @return se todos já atravessaram */
    boolean tick(List<ServerPlayer> party) {
        if (scene.tick(party)) {
            if (scene.kind() == GroupScene.Kind.ARRIVAL) {
                settle();
                scene = GroupScene.start(GroupScene.Kind.PORTAL, level, party, origin, yaw, actors);
                return false;
            }
            return true;
        }
        if (scene.kind() == GroupScene.Kind.ARRIVAL) {
            arrive(scene.age());
        } else {
            leave(scene.age());
        }
        return false;
    }

    private void arrive(int age) {
        for (int i = 0; i < kings.size(); i++) {
            Monarch king = kings.get(i);
            int own = age - i * EACH;
            if (own == 2) {
                level.playSound(null, king.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.NEUTRAL, 12, 0.85F + i * 0.07F);
                king.walkTo(place(PLACES[i][0], PLACES[i][1]), 0.62);
            } else if (own == 20) {
                // Os guardas andam mais depressa: saem depois para não passar na frente do rei.
                follow(i);
            } else if (own == 24) {
                king.say("arrive");
            } else if (own == 96) {
                king.pose(Gesture.BOW, 30);
            }
        }
        if (age == 5 * EACH + 6) {
            say("council");
        }
    }

    private void follow(int i) {
        for (int side = 0; side < 2; side++) {
            double out = PLACES[i][1] + (PLACES[i][1] < 0 ? -1 : 1) * (1.4 + side * 1.2);
            guards.get(i * 2 + side).stationAt(place(PLACES[i][0] + 1.2 - side * 0.6, Math.clamp(out, -9, 9)));
        }
    }

    /** Quem pulou a chegada encontra todos nos lugares. */
    private void settle() {
        for (int i = 0; i < kings.size(); i++) {
            Vec3 at = place(PLACES[i][0], PLACES[i][1]);
            kings.get(i).teleportTo(at.x, at.y, at.z);
            kings.get(i).walkTo(at, 0.6);
            follow(i);
        }
    }

    private void leave(int age) {
        host.getLookControl().setLookAt(place(GATE, 0).add(0, 2, 0));
        if (age == 6) {
            say("open");
            host.setGesture(Gesture.RAISE);
            level.playSound(null, host.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.NEUTRAL, 3, 0.6F);
        }
        if (age == 26) {
            host.setGesture(Gesture.CHEER);
            Vec3 at = place(GATE, 0);
            gate = Boon.place(level, Boon.Kind.GREAT_GATE, at, 3.4F, 400, yaw);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.NEUTRAL, 1, 0.8F);
        }
        if (age > 14 && age < 60 && age % 2 == 0) {
            Vec3 from = host.position().add(0, 2.2, 0);
            Vec3 way = place(GATE, 0).add(0, 3, 0).subtract(from);
            for (int i = 0; i < 6; i++) {
                Vec3 at = from.add(way.scale(level.random.nextDouble() * Math.min(1, (age - 14) / 14.0)));
                level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 1, 0.1, 0.1, 0.1, 0.01);
            }
        }
        for (int i = 0; i < kings.size(); i++) {
            Monarch king = kings.get(i);
            // Por fora primeiro, para ninguém se atropelar na passagem.
            if (age == 78 + i * 12) {
                Vec3 in = place(GATE, 0);
                king.walkTo(in, 0.62);
                guards.get(i * 2).stationAt(in);
                guards.get(i * 2 + 1).stationAt(in);
            }
        }
        if (age > 80) {
            Vec3 in = place(GATE, 0);
            for (Entity each : everyone()) {
                if (!each.isRemoved() && each.position().subtract(in).horizontalDistance() < 1.6) {
                    level.sendParticles(ParticleTypes.REVERSE_PORTAL, each.getX(), each.getY() + 1, each.getZ(), 30, 0.3, 0.6, 0.3, 0.05);
                    level.playSound(null, each.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 0.6F, 0.8F);
                    each.discard();
                }
            }
        }
    }

    private void say(String line) {
        SpeechPayload.say(host, Component.translatable("finale.minesla.estelaria." + line));
    }

    private List<Entity> everyone() {
        List<Entity> all = new ArrayList<>(kings);
        all.addAll(guards);
        return all;
    }

    void close() {
        everyone().forEach(Entity::discard);
        if (gate != null) {
            gate.fade();
        }
        host.setGesture(Gesture.NONE);
    }
}
