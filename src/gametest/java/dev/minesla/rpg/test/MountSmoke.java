package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.SmokeClient.camera;
import static dev.minesla.rpg.test.SmokeClient.command;
import static dev.minesla.rpg.test.SmokeClient.scene;
import static dev.minesla.rpg.test.SmokeClient.shot;
import static dev.minesla.rpg.test.SmokeClient.step;

import dev.minesla.rpg.client.mount.ClientMounts;
import dev.minesla.rpg.client.mount.StableScreen;
import dev.minesla.rpg.mount.Mount;
import dev.minesla.rpg.mount.MountKind;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** As montarias: {@code montarias:modelos}, {@code montarias:luta} e {@code montarias:mundo}, que mede a velocidade em terreno de verdade. */
final class MountSmoke {
    private MountSmoke() {}

    static void script(String name) {
        SmokeClient.prepareStudio();
        command(1, "difficulty normal");
        switch (name.substring(name.indexOf(':') + 1)) {
            case "modelos" -> models();
            case "mundo" -> world();
            default -> fights();
        }
    }

    /** Selvagem e as três formas de cada uma, de frente e de lado. */
    private static void models() {
        command(1, "gamemode spectator");
        for (MountKind kind : MountKind.values()) {
            for (int turn : new int[] {215, 270}) {
                command(1, "kill @e[type=!player]");
                for (int i = 0; i < 4; i++) {
                    double x = turn == 215 ? i * 3.4 - 4.6 : i % 2 * 6 - 2.5;
                    double z = turn == 215 ? 4 : i / 2 * 4 + 3;
                    command(1, "summon minesla:" + kind.id() + " " + x + " -60 " + z + " {NoAI:1b,OnGround:1b,Rotation:[" + turn + "f,0f]}");
                }
                step(6, () -> Minecraft.getInstance().level.getEntitiesOfClass(Mount.class, Minecraft.getInstance().player.getBoundingBox().inflate(40)).stream()
                        .sorted(java.util.Comparator.comparingInt(Mount::getId)).skip(1).reduce(1, (level, mount) -> {
                            mount.showAs(level);
                            return Math.min(20, level + (level == 1 ? 9 : 10));
                        }, (a, b) -> a));
                step(1, () -> SmokeClient.view(new Vec3(0.5, -56.6, -4.2), new BlockPos(0, -59, 4)));
                shot(12, "m-" + kind.id() + "-" + (turn == 215 ? "frente" : "lado"));
            }
        }
    }

    private static Minecraft game() {
        return Minecraft.getInstance();
    }

    private static void own(MountKind kind, int level) {
        command(1, "minesla montaria " + kind.id() + " " + level);
        step(3, () -> SmokeClient.click(ClientMounts.KEY));
    }

    /** Montado: parado, correndo, no ar, golpeando com a arma e com a montaria; depois os olhos do jogador e o estábulo. */
    private static void fights() {
        command(1, "gamemode survival");
        command(1, "effect give @s resistance infinite 4 true");
        KeyMapping attack = game().options.keyAttack;
        int[] levels = {1, 12, 25, 30, 14, 22};
        for (MountKind kind : MountKind.values()) {
            scene(0.5, "diamond_sword", "air", "~ ~ ~5", "~1.6 ~ ~5.6", "~-1.4 ~ ~6");
            own(kind, levels[kind.ordinal()]);
            camera(6.8, -57, 1.5, 78);
            shot(16, "l-" + kind.id() + "-parado");
            step(1, () -> SmokeClient.click(ClientMounts.ATTACK_KEY));
            for (int i = 0; i < 8; i++) {
                shot(2, "l-" + kind.id() + "-golpe-" + (char) ('a' + i));
            }
            step(10, () -> SmokeClient.click(attack));
            shot(4, "l-" + kind.id() + "-espada");
            command(1, "kill @e[type=husk]");
            command(1, "tp @s 0.5 -60 -30 0 5");
            step(2, () -> SmokeClient.click(ClientMounts.KEY));
            camera(9, -57, 14, 90);
            step(6, () -> {
                game().options.keyUp.setDown(true);
                game().options.keySprint.setDown(true);
            });
            step(22, () -> { });
            for (int i = 0; i < 9; i++) {
                shot(1, "l-" + kind.id() + "-corrida-" + (char) ('a' + i));
            }
            step(1, () -> game().options.keyJump.setDown(true));
            step(6, () -> {
                SmokeClient.firstPersonNow();
                System.out.println("[montaria] " + kind.id() + " y " + game().player.getY());
            });
            shot(1, "l-" + kind.id() + "-olhos-pulo");
            step(14, () -> {
                System.out.println("[montaria] " + kind.id() + " no ar y " + game().player.getY() + " montado " + (game().player.getVehicle() instanceof Mount));
                game().options.keyJump.setDown(false);
                game().options.keyUp.setDown(false);
                game().options.keySprint.setDown(false);
            });
            shot(20, "l-" + kind.id() + "-olhos");
            step(1, () -> SmokeClient.click(ClientMounts.KEY));
            step(12, () -> System.out.println("[montaria] " + kind.id() + " guardada " + !game().player.isPassenger()));
        }
        for (MountKind kind : MountKind.values()) {
            step(2, () -> game().setScreen(new StableScreen()));
            step(2, () -> game().screen.mouseClicked(game().screen.width / 2.0 - 120, game().screen.height / 2.0 - 111 + 26 + 15 * kind.ordinal() + 5, 0));
            shot(8, "e-estabulo-" + kind.id());
        }
    }

    /** Blocos por segundo de cada uma em linha reta, em cima do mar ou pelo reino dela, em terreno novo. */
    private static void world() {
        command(1, "gamemode survival");
        command(1, "effect give @s resistance infinite 4 true");
        for (String place : new String[] {"nevaria", "solaria", "umbralia"}) {
            int side = place.equals("nevaria") ? -1 : 1;
            boolean west = place.equals("umbralia");
            step(1, () -> SmokeClient.arrive(west ? -2600 : 300, west ? 300 : side * 2600));
            step(260, () -> { });
            command(1, "minesla montaria selvagem");
            shot(20, "w-" + place + "-selvagem");
            MountKind kind = place.equals("nevaria") ? MountKind.SNOW_WOLF : west ? MountKind.MOON_STAG : MountKind.DUNE_RAPTOR;
            own(kind, 1);
            ride(place, kind.id() + " nivel 1");
            step(2, () -> SmokeClient.click(ClientMounts.KEY));
            step(12, () -> { });
            own(kind, 30);
            ride(place, kind.id() + " nivel 30");
            step(2, () -> SmokeClient.click(ClientMounts.KEY));
            step(12, () -> { });
        }
        own(MountKind.VOID_RAY, 30);
        step(1, () -> game().options.keyJump.setDown(true));
        step(60, () -> game().options.keyJump.setDown(false));
        ride("voo", "void_ray nivel 30");
    }

    private static void ride(String place, String name) {
        double[] last = new double[4];
        step(8, () -> {
            game().options.hideGui = false;
            game().player.setYRot(place.equals("umbralia") ? 90 : place.equals("nevaria") ? 180 : 0);
            game().player.setXRot(8);
            game().options.keyUp.setDown(true);
            game().options.keySprint.setDown(true);
            last[0] = game().player.getX();
            last[1] = game().player.getZ();
        });
        for (int i = 1; i <= 8; i++) {
            step(20, () -> {
                double speed = Math.hypot(game().player.getX() - last[0], game().player.getZ() - last[1]);
                last[0] = game().player.getX();
                last[1] = game().player.getZ();
                last[2] = Math.max(last[2], speed);
                last[3] += speed;
                System.out.printf(java.util.Locale.ROOT, "[montaria] %s %s: %.1f b/s, y %.1f%n", place, name, speed, game().player.getY());
            });
            if (i == 4) {
                shot(0, "w-" + place + "-" + name.replace(' ', '-'));
            }
        }
        step(1, () -> {
            System.out.printf(java.util.Locale.ROOT, "[montaria] %s %s: media %.1f, maxima %.1f%n", place, name, last[3] / 8, last[2]);
            game().options.keyUp.setDown(false);
            game().options.keySprint.setDown(false);
        });
    }
}
