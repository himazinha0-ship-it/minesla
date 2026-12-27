package dev.minesla.rpg.client.kingdom;

import dev.minesla.rpg.client.combat.CombatAnimations;
import dev.minesla.rpg.finale.GroupScene;
import dev.minesla.rpg.finale.GroupScene.Kind;
import dev.minesla.rpg.finale.VoidDragon;
import dev.minesla.rpg.network.FinalePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** As quatro cenas da batalha final. O servidor move os reis e o dragão; aqui só andam o jogador e a câmera. */
public final class FinaleScene implements Cinema.Shot {
    /** Ticks entre a entrada de um rei e a do próximo, como em Council. */
    private static final int EACH = 54;
    private static final int KINGS = 5;

    private final FinalePayload scene;
    private int age;
    /** Para onde o dragão olhava quando caiu. */
    private float facing = Float.NaN;

    private FinaleScene(FinalePayload scene) {
        this.scene = scene;
    }

    public static void onScene(FinalePayload payload) {
        if (payload.kind() == Kind.END) {
            Cinema.stop();
        } else {
            Cinema.play(new FinaleScene(payload));
        }
    }

    private Vec3 at(double ahead, double side, double up) {
        return GroupScene.local(scene.origin(), scene.yaw(), ahead, side, up);
    }

    private Vec3 actor(int index, float partialTick, Vec3 otherwise) {
        var level = Minecraft.getInstance().level;
        Entity entity = level == null || index >= scene.actors().size() ? null : level.getEntity(scene.actors().get(index));
        return entity == null ? otherwise : entity.getPosition(partialTick);
    }

    @Override
    public boolean isDark() {
        return switch (scene.kind()) {
            case ARRIVAL -> age < 4;
            case PORTAL -> age > Kind.PORTAL.ticks - Cinema.FADE;
            case RISE -> age < 16;
            case FALL -> age < 3 || age > Kind.FALL.ticks - Cinema.FADE;
            case END -> false;
        };
    }

    @Override
    public void tick(LocalPlayer player) {
        age++;
        Vec3 spot = GroupScene.spot(scene.kind(), scene.origin(), scene.yaw(), scene.place(), age);
        Vec3 step = spot.subtract(player.position());
        float yaw = GroupScene.yaw(scene.kind(), scene.yaw());
        if (scene.kind() == Kind.PORTAL && step.horizontalDistance() > 0.02) {
            yaw = (float) (Mth.atan2(step.z, step.x) * Mth.RAD_TO_DEG) - 90;
        }
        Cinema.hold(player, spot, yaw);
        if (scene.kind() == Kind.FALL && age == VoidDragon.DEATH_TICKS + 70) {
            CombatAnimations.trigger(player, "cheer", false);
        }
    }

    private static float ease(float from, float to, float age) {
        float part = Mth.clamp((age - from) / (to - from), 0, 1);
        return part * part * (3 - 2 * part);
    }

    @Override
    public Cinema.View view(float partialTick) {
        float now = age + partialTick;
        return switch (scene.kind()) {
            case ARRIVAL -> arrival(now, partialTick);
            case PORTAL -> portal(now);
            case RISE -> rise(now, partialTick);
            case FALL, END -> fall(now, partialTick);
        };
    }

    /** Um plano para cada rei, andando de costas à frente dele, e a sala inteira no fim. */
    private Cinema.View arrival(float now, float partialTick) {
        int index = (int) (now / EACH);
        if (index < KINGS) {
            float own = now - index * EACH;
            Vec3 king = actor(index, partialTick, at(28, 0, -1));
            Vec3 way = Vec3.directionFromRotation(0, scene.yaw());
            Vec3 side = way.yRot((float) -Math.PI / 2).scale(index % 2 == 0 ? 1.7 : -1.7);
            Vec3 eye = king.subtract(way.scale(5.4 - own * 0.028)).add(side).add(0, 1.05 + own * 0.012, 0);
            return new Cinema.View(eye, king.add(0, 1.35, 0));
        }
        float part = ease(KINGS * EACH, Kind.ARRIVAL.ticks, now);
        return new Cinema.View(at(23 - part * 4, -4.5 + part * 3, 3.2), at(4, 0.6, 0.6));
    }

    private Cinema.View portal(float now) {
        if (now < 74) {
            float part = ease(0, 74, now);
            return new Cinema.View(at(11 - part * 2, -7.5, 1.6 + part), at(Mth.lerp(part, 1, 16), 0, 1.8 + part));
        }
        float part = ease(74, Kind.PORTAL.ticks, now);
        return new Cinema.View(at(Mth.lerp(part, 5, 14), Mth.lerp(part, -3.6, -1.2), 2.4 - part * 0.6), at(22, 0, 1.8));
    }

    private Cinema.View rise(float now, float partialTick) {
        Vec3 dragon = actor(scene.actors().size() - 1, partialTick, at(78, 0, -46));
        if (now < 60) {
            // Por trás do grupo, olhando a escuridão.
            float part = ease(0, 60, now);
            return new Cinema.View(at(-54 + part * 4, 3 - part, 3.4 - part * 0.6), at(20, 0, 5));
        }
        if (now < 126) {
            float part = ease(60, 126, now);
            return new Cinema.View(at(8 + part * 6, -15, 3), at(60, 0, 0).lerp(dragon.add(0, 8, 0), 0.85));
        }
        if (now < 196) {
            float part = ease(126, 196, now);
            return new Cinema.View(at(-33 - part * 3, 9 - part * 4, 2.4), dragon.add(0, 9, 0));
        }
        float part = ease(196, Kind.RISE.ticks, now);
        return new Cinema.View(at(Mth.lerp(part, -26, -38), Mth.lerp(part, -11, -5), Mth.lerp(part, 4, 7)), dragon.add(0, 14, 0));
    }

    private Cinema.View fall(float now, float partialTick) {
        Vec3 dragon = actor(scene.actors().size() - 1, partialTick, scene.origin());
        if (now < VoidDragon.DEATH_TICKS + 14) {
            // De frente para ele, girando devagar até o outro lado.
            if (now < 3 || Float.isNaN(facing)) {
                Entity fallen = Minecraft.getInstance().level.getEntity(scene.actors().getLast());
                facing = fallen == null ? scene.yaw() + 180 : fallen.getYRot();
            }
            float part = ease(0, VoidDragon.DEATH_TICKS + 14, now);
            Vec3 eye = GroupScene.local(dragon, facing + 48 - part * 70, 42 - part * 10, 0, 10 - part * 5);
            return new Cinema.View(eye, dragon.add(0, 7 - part * 3, 0));
        }
        float part = ease(VoidDragon.DEATH_TICKS + 14, Kind.FALL.ticks, now);
        return new Cinema.View(at(Mth.lerp(part, -15, -18.5), Mth.lerp(part, 5, -3), Mth.lerp(part, 3.4, 2)), at(-26, 0, 1.4));
    }
}
