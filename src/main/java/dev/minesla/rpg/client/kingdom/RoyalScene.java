package dev.minesla.rpg.client.kingdom;

import dev.minesla.rpg.client.combat.CombatAnimations;
import dev.minesla.rpg.kingdom.court.RoyalScenes.Kind;
import dev.minesla.rpg.network.ScenePayload;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Diante do trono: o jogador entrega algo ou se ajoelha, e a câmera passeia em volta dos dois. */
public final class RoyalScene implements Cinema.Shot {
    private final ScenePayload scene;
    private int age;

    private RoyalScene(ScenePayload scene) {
        this.scene = scene;
    }

    public static void onScene(ScenePayload payload) {
        if (payload.kind() == Kind.END) {
            Cinema.stop();
        } else {
            Cinema.play(new RoyalScene(payload));
        }
    }

    @Override
    public void tick(LocalPlayer player) {
        Vec3 way = scene.host().subtract(scene.spot());
        Cinema.hold(player, scene.spot(), (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90);
        if (++age == 3) {
            CombatAnimations.trigger(player, scene.kind() == Kind.KNIGHT ? "kneel" : "give", false);
        } else if (scene.kind() == Kind.REWARD && age == 98) {
            CombatAnimations.trigger(player, "give", false);
        }
    }

    @Override
    public Cinema.View view(float partialTick) {
        float progress = Math.min(1, (age + partialTick) / scene.kind().ticks);
        Vec3 middle = scene.spot().lerp(scene.host(), 0.5);
        Vec3 way = scene.host().subtract(scene.spot());
        float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
        // Começa de lado e termina quase por trás do ombro do jogador, olhando para o rosto do rei.
        boolean knight = scene.kind() == Kind.KNIGHT;
        float turn = knight ? Mth.lerp(progress, 115, 35) : Mth.lerp(progress, 88, 140);
        double away = knight ? Mth.lerp(progress, 5.2, 3.9) : Mth.lerp(progress, 4.8, 3.6);
        Vec3 eye = middle.add(Vec3.directionFromRotation(0, yaw + turn).scale(away)).add(0, knight ? 1.5 + progress * 0.7 : 1.9, 0);
        return new Cinema.View(eye, middle.add(0, knight ? 1.35 : 1.45, 0));
    }
}
