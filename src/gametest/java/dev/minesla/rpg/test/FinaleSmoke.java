package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.SmokeClient.command;
import static dev.minesla.rpg.test.SmokeClient.shot;
import static dev.minesla.rpg.test.SmokeClient.step;

import dev.minesla.rpg.finale.DragonMove;
import dev.minesla.rpg.finale.LastBattle;
import dev.minesla.rpg.finale.VoidDragon;
import dev.minesla.rpg.kingdom.people.Job;
import dev.minesla.rpg.network.KingdomActionPayload;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/** A batalha final: {@code batalha:golpes} mostra o dragão, {@code batalha:cenas}, as quatro cenas, e {@code batalha:luta}, a luta com os reis. */
final class FinaleSmoke {
    /** De onde a câmera olha o dragão, em volta dele: ângulo, distância e altura. */
    private static float[] orbit;

    private FinaleSmoke() {}

    static void script(String script) {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, FinaleSmoke::look);
        command(1, "difficulty normal");
        command(1, "gamerule doMobSpawning false");
        command(1, "gamerule sendCommandFeedback false");
        command(1, "minesla nivel @s 200");
        command(1, "effect give @s resistance infinite 255 true");
        if (script.endsWith(":cenas")) {
            scenes();
            return;
        }
        command(5, "minesla batalha arena");
        SmokeClient.until(() -> LastBattle.current() != null && LastBattle.current().dragon() != null);
        shot(30, "arena-0");
        step(5, () -> onServer(LastBattle::skipAll));
        SmokeClient.until(() -> LastBattle.current().isFighting());
        if (script.endsWith(":luta")) {
            fight();
        } else {
            moves();
        }
    }

    private static void moves() {
        command(1, "tp @s 0.5 65 -24.5 0 0");
        step(1, () -> camera(40, 40, 12));
        for (DragonMove move : new DragonMove[] {DragonMove.ROAR, DragonMove.BITE, DragonMove.CLAW, DragonMove.TAIL, DragonMove.BREATH, DragonMove.GUST,
                DragonMove.RIFTS, DragonMove.SHADOWS, DragonMove.TAKEOFF}) {
            film(move);
        }
        command(1, "tp @s 0.5 65 -24.5 0 0");
        for (DragonMove move : new DragonMove[] {DragonMove.METEORS, DragonMove.DIVE, DragonMove.FALL}) {
            film(move);
        }
        shot(40, "golpe-caido");
        step(200, () -> { });
        command(1, "tp @s 0.5 65 -24.5 0 0");
        step(1, () -> camera(60, 60, 26));
        film(DragonMove.COLLAPSE);
    }

    private static void film(DragonMove move) {
        String name = "golpe-" + move.name().toLowerCase(java.util.Locale.ROOT) + "-";
        step(10, () -> onServer(battle -> battle.dragon().begin(move)));
        for (int i = 1; i <= 6; i++) {
            shot(Math.max(1, move.length / 7), name + i);
        }
        step(move.length / 6, () -> { });
    }

    private static void fight() {
        command(1, "tp @s 0.5 65 -24.5 0 0");
        for (int stage = 1; stage <= 4; stage++) {
            command(1, "minesla batalha etapa " + stage);
            int number = stage;
            for (int i = 1; i <= 8; i++) {
                int turn = i;
                step(1, () -> camera(turn * 45, 46, 20));
                shot(45, "luta-" + number + "-" + i);
            }
            step(1, () -> camera(0, 0, 0));
            step(1, () -> SmokeClient.show(true));
            shot(5, "luta-" + number + "-eu");
            step(1, () -> System.out.println("[reino] soldados " + LastBattle.current().soldiersLeft()));
        }
        command(1, "minesla batalha vencer");
        for (int i = 1; i <= 16; i++) {
            shot(24, "queda-" + (i < 10 ? "0" : "") + i);
        }
        step(80, () -> SmokeClient.show(true));
        shot(10, "volta");
    }

    private static void scenes() {
        command(1, "minesla batalha unir");
        command(1, "minesla batalha trono");
        SmokeClient.settle();
        step(1, () -> SmokeClient.show(true));
        shot(40, "trono");
        step(1, () -> act(""));
        step(10, () -> act("unite"));
        shot(20, "trono-conversa");
        step(1, () -> act("unite_go"));
        for (int i = 1; i <= 24; i++) {
            shot(23, "cena-" + (i < 10 ? "0" : "") + i);
        }
        SmokeClient.until(() -> LastBattle.current() == null || LastBattle.current().dragon() != null);
        for (int i = 1; i <= 14; i++) {
            shot(19, "surge-" + (i < 10 ? "0" : "") + i);
        }
    }

    private static void act(String action) {
        var minecraft = Minecraft.getInstance();
        minecraft.level.getEntitiesOfClass(dev.minesla.rpg.kingdom.people.Citizen.class, minecraft.player.getBoundingBox().inflate(9)).stream()
                .filter(person -> person.skin().contains(Job.RULER.id())).findFirst()
                .ifPresentOrElse(person -> PacketDistributor.sendToServer(new KingdomActionPayload(person.getId(), action, "", 1)),
                        () -> System.out.println("[reino] sem rei"));
    }

    private static void onServer(Consumer<LastBattle> action) {
        Minecraft.getInstance().getSingleplayerServer().execute(() -> {
            if (LastBattle.current() != null) {
                action.accept(LastBattle.current());
            }
        });
    }

    private static void camera(float degrees, float away, float up) {
        orbit = away == 0 ? null : new float[] {degrees, away, up};
        Minecraft.getInstance().options.hideGui = true;
        Minecraft.getInstance().options.setCameraType(away == 0 ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK);
    }

    private static void look(ViewportEvent.ComputeCameraAngles event) {
        var level = Minecraft.getInstance().level;
        List<VoidDragon> found = orbit == null || level == null ? List.of()
                : level.getEntitiesOfClass(VoidDragon.class, new net.minecraft.world.phys.AABB(-200, -100, -200, 200, 200, 200));
        if (found.isEmpty() || dev.minesla.rpg.client.kingdom.Cinema.isActive()) {
            return;
        }
        VoidDragon dragon = found.getFirst();
        float partialTick = (float) event.getPartialTick();
        Vec3 middle = dragon.getPosition(partialTick).add(0, 7, 0);
        Vec3 eye = middle.add(Vec3.directionFromRotation(0, dragon.getViewYRot(partialTick) + orbit[0]).scale(orbit[1])).add(0, orbit[2] - 7, 0);
        ((dev.minesla.rpg.mixin.CameraAccess) event.getCamera()).minesla$setPosition(eye);
        Vec3 way = middle.subtract(eye);
        event.setYaw((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90);
        event.setPitch((float) -(Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG));
    }
}
