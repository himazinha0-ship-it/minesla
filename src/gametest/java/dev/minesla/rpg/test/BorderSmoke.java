package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.SmokeClient.command;
import static dev.minesla.rpg.test.SmokeClient.shot;
import static dev.minesla.rpg.test.SmokeClient.step;

import dev.minesla.rpg.kingdom.border.Soldier;
import dev.minesla.rpg.kingdom.border.Wagon;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import java.util.Comparator;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** As caravanas e as guerras, vistas de perto: {@code reino:caravanas} e {@code reino:guerra}. */
final class BorderSmoke {
    private BorderSmoke() {}

    private static void begin() {
        command(1, "gamemode creative");
        command(1, "difficulty normal");
        command(1, "time set 4000");
        command(1, "minesla nivel @s 60");
        command(1, "minesla coroas @s 5230");
        step(5, () -> Minecraft.getInstance().player.getAbilities().flying = true);
    }

    static void caravans() {
        begin();
        step(1, BorderSmoke::measure);
        for (int i = 0; i < 4; i++) {
            int index = i;
            command(1, "minesla caravana " + index);
            settle();
            command(1, "minesla caravana " + index);
            settle();
            step(60, () -> aside(9, 3.5));
            shot(3, "caravana-" + index + "-a");
            step(1, () -> aside(-7, 2.5));
            shot(3, "caravana-" + index + "-b");
        }
        step(1, () -> aside(4, 1));
        step(10, () -> SmokeClient.show(true));
        step(1, () -> use(nearest(Wagon.class)));
        shot(20, "caravana-conversa");
        step(1, () -> Minecraft.getInstance().setScreen(null));
        command(200, "minesla caravana emboscada");
        for (int i = 0; i < 6; i++) {
            step(1, () -> aside(9, 5));
            shot(40, "caravana-emboscada-" + i);
        }
        step(1, () -> coins("antes da vitoria"));
        command(60, "kill @e[type=minesla:bandit]");
        step(1, () -> coins("depois da vitoria"));
        step(1, () -> Minecraft.getInstance().setScreen(new dev.minesla.rpg.client.atlas.AtlasScreen()));
        shot(30, "caravana-atlas");
        step(1, () -> Minecraft.getInstance().setScreen(null));
    }

    static void war() {
        begin();
        command(1, "minesla posto 0");
        settle();
        step(100, () -> post(6, 16, 24, 0, 1, -4));
        settle();
        shot(60, "guerra-1-posto");
        step(1, () -> post(-6, 2, -8, -10, 2, -8));
        shot(20, "guerra-2-comandante");
        step(1, () -> post(-18, 2, 16, -18, 2, 21));
        step(20, () -> use(nearest(Soldier.class)));
        shot(20, "guerra-3-feira");
        step(1, () -> Minecraft.getInstance().setScreen(null));
        messenger();
        command(1, "gamemode creative");
        step(1, () -> Minecraft.getInstance().player.getAbilities().flying = true);
        step(1, () -> post(7, 9, 12, 1, 1, -4));
        command(40, "minesla guerra batalha");
        for (int i = 0; i < 24; i++) {
            step(1, () -> {
                int soldiers = Minecraft.getInstance().level.getEntitiesOfClass(Soldier.class, around()).size();
                System.out.println("[reino] soldados " + soldiers);
            });
            if (i % 4 == 0) {
                shot(1, "guerra-6-batalha-" + (char) ('a' + i / 4));
            }
            step(98, () -> { });
        }
        for (int i = 0; i < 4; i++) {
            step(600, () -> System.out.println("[reino] soldados " + Minecraft.getInstance().level.getEntitiesOfClass(Soldier.class, around()).size()));
        }
        shot(20, "guerra-7-fim");
    }

    /** O caminho das caravanas não pode ter saltos, nem as estradas, degraus. */
    private static void measure() {
        var map = KingdomMap.of(Minecraft.getInstance().getSingleplayerServer().overworld());
        for (var post : map.outposts()) {
            var route = map.route(post);
            double worst = 0;
            for (double along = 1; along < route.length(); along++) {
                var before = route.at(along - 1);
                var at = route.at(along);
                worst = Math.max(worst, Math.hypot(at.x - before.x, at.y - before.y));
            }
            System.out.println("[reino] caminho " + post.index() + ": " + (int) route.length() + " blocos, maior passo " + worst);
        }
    }

    private static void coins(String when) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        var player = server.getPlayerList().getPlayers().getFirst();
        System.out.println("[reino] " + when + ": " + dev.minesla.rpg.kingdom.Journey.get(player).coins() + " Coroas, "
                + dev.minesla.rpg.kingdom.fame.Reputation.of(player).feat("caravans") + " salvas");
    }

    /** Só a chegada dele e a conversa: {@code reino:mensageiro}. */
    static void message() {
        begin();
        command(1, "minesla posto 0");
        settle();
        step(100, () -> post(-8, 3, 6, -8, 3, 0));
        settle();
        messenger();
    }

    private static void messenger() {
        step(20, () -> post(-8, 3, 6, -8, 3, 0));
        command(1, "gamemode survival");
        command(20, "effect give @s resistance infinite 4 true");
        step(1, () -> SmokeClient.show(true));
        command(5, "minesla guerra comecar 0");
        step(200, BorderSmoke::face);
        shot(20, "guerra-4-mensageiro");
        step(1, () -> use(nearest(Soldier.class)));
        shot(60, "guerra-5-conversa");
        step(1, () -> Minecraft.getInstance().setScreen(null));
    }

    private static void settle() {
        step(25, () -> { });
        SmokeClient.settle();
    }

    private static AABB around() {
        return Minecraft.getInstance().player.getBoundingBox().inflate(70);
    }

    private static <T extends Entity> T nearest(Class<T> type) {
        var minecraft = Minecraft.getInstance();
        return minecraft.level.getEntitiesOfClass(type, around()).stream().min(Comparator.comparingDouble(minecraft.player::distanceToSqr)).orElse(null);
    }

    private static void use(Entity entity) {
        var minecraft = Minecraft.getInstance();
        System.out.println("[reino] fala com " + entity);
        if (entity != null) {
            minecraft.gameMode.interact(minecraft.player, entity, InteractionHand.MAIN_HAND);
        }
    }

    private static void face() {
        Soldier soldier = nearest(Soldier.class);
        if (soldier != null) {
            Minecraft.getInstance().player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, soldier.getEyePosition());
        }
    }

    /** De lado para a carroça mais próxima. */
    private static void aside(double side, double up) {
        Wagon wagon = nearest(Wagon.class);
        System.out.println("[reino] carroca " + wagon + (wagon == null ? "" : " " + wagon.country() + " passageiros " + wagon.getPassengers()));
        if (wagon != null) {
            Vec3 ahead = Vec3.directionFromRotation(0, wagon.getYRot());
            Vec3 at = wagon.position().add(ahead.yRot((float) Math.PI / 2).scale(side)).add(ahead.scale(5)).add(0, up, 0);
            SmokeClient.view(at, net.minecraft.core.BlockPos.containing(wagon.position().add(ahead.scale(1.5)).add(0, 1, 0)));
        }
    }

    private static void post(int x, int y, int z, int toX, int toY, int toZ) {
        var post = KingdomMap.outposts(Minecraft.getInstance().getSingleplayerServer().overworld()).getFirst();
        SmokeClient.view(Vec3.atCenterOf(post.at(x, y, z)), post.at(toX, toY, toZ));
    }
}
