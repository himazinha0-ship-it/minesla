package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.SmokeClient.command;
import static dev.minesla.rpg.test.SmokeClient.shot;
import static dev.minesla.rpg.test.SmokeClient.step;

import dev.minesla.rpg.client.atlas.AtlasScreen;
import dev.minesla.rpg.kingdom.border.Soldier;
import dev.minesla.rpg.kingdom.border.Soldier.Duty;
import dev.minesla.rpg.kingdom.festival.Fair;
import dev.minesla.rpg.kingdom.festival.Festival;
import dev.minesla.rpg.kingdom.festival.Token;
import dev.minesla.rpg.kingdom.world.Country;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

/** Os seis festivais, com o jogo de cada um: {@code reino:festival} ou {@code reino:festival:solaria}. */
final class FestivalSmoke {
    private FestivalSmoke() {}

    static void script(boolean all, Country only) {
        command(1, "gamemode creative");
        command(1, "time set 11500");
        command(1, "minesla coroas @s 900");
        for (Country country : Country.values()) {
            if (all || country == only) {
                visit(country);
            }
        }
        step(1, () -> Minecraft.getInstance().setScreen(new AtlasScreen()));
        shot(30, "festival-atlas");
        step(1, () -> Minecraft.getInstance().setScreen(null));
        for (Country country : Country.values()) {
            command(1, "give @s minesla:" + Fair.food(country));
            command(1, "give @s minesla:" + Fair.prize(country));
        }
        step(5, () -> Minecraft.getInstance().setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(Minecraft.getInstance().player)));
        shot(20, "festival-itens");
        step(1, () -> Minecraft.getInstance().setScreen(null));
    }

    private static void visit(Country country) {
        String name = "festival-" + country.id() + "-";
        command(1, "minesla festival " + country.id());
        step(40, () -> Minecraft.getInstance().player.getAbilities().flying = true);
        SmokeClient.settle();
        step(60, () -> look(country, -8, 9, 20, 4, 3, 2));
        shot(60, name + "1-praca");
        step(1, () -> look(country, -15, 3, 4, -23, 2, -4));
        shot(20, name + "2-barracas");
        step(1, () -> look(country, -15, 3.4, 1, -20, 2, 9));
        shot(20, name + "3-banda");
        step(1, () -> talk(country, Duty.CHEF));
        step(1, () -> SmokeClient.show(true));
        shot(15, name + "4-barraca");
        step(1, () -> Minecraft.getInstance().setScreen(null));
        step(1, () -> talk(country, Duty.HOST));
        shot(30, name + "5-mestre");
        step(1, () -> Minecraft.getInstance().setScreen(null));
        step(1, () -> {
            var server = Minecraft.getInstance().getSingleplayerServer();
            server.execute(() -> {
                Fair fair = Festival.at(country);
                System.out.println("[reino] " + country + ": jogo " + (fair != null && fair.start(server.getPlayerList().getPlayers().getFirst())));
            });
        });
        step(75, () -> look(country, 14, 6, 17, 24, 2, 8));
        step(1, () -> SmokeClient.show(true));
        shot(45, name + "6-jogo");
        step(1, () -> System.out.println("[reino] pecas " + Minecraft.getInstance().level.getEntitiesOfClass(Token.class,
                Minecraft.getInstance().player.getBoundingBox().inflate(60)).size()));
        shot(60, name + "7-jogo");
    }

    private static void talk(Country country, Duty duty) {
        var minecraft = Minecraft.getInstance();
        var server = minecraft.getSingleplayerServer();
        Soldier person = server.getLevel(country.dimension).getEntitiesOfClass(Soldier.class,
                net.minecraft.world.phys.AABB.ofSize(Festival.at(country).center(), 120, 60, 120), each -> each.duty() == duty).getFirst();
        SmokeClient.view(person.position().add(0, 1.7, 2.6), BlockPos.containing(person.getEyePosition()));

        server.execute(() -> person.interact(server.getPlayerList().getPlayers().getFirst(), InteractionHand.MAIN_HAND));
    }

    private static void look(Country country, double x, double y, double z, double toX, double toY, double toZ) {
        Fair fair = Festival.at(country);
        if (fair == null) {
            System.out.println("[reino] sem festa em " + country);
            return;
        }
        Vec3 center = fair.center();
        SmokeClient.view(center.add(x, y, z), BlockPos.containing(center.add(toX, toY, toZ)));
    }

    // Um jogador automático ganha cada jogo, para provar que dá.

    private static int lit;
    private static final java.util.List<Integer> ORDER = new java.util.ArrayList<>();
    private static final java.util.Map<Integer, Float> SHINE = new java.util.HashMap<>();
    private static int answered;

    static void games(Country only) {
        command(1, "gamemode survival");
        command(1, "effect give @s resistance infinite 4 true");
        command(1, "minesla pontos @s 1");
        for (Country country : Country.values()) {
            if (only != null && country != only) {
                continue;
            }
            command(1, "minesla festival " + country.id());
            SmokeClient.settle();
            SmokeClient.until(() -> Festival.at(country) != null);
            step(80, () -> onServer(player -> {
                ORDER.clear();
                SHINE.clear();
                lit = 0;
                answered = 0;
                System.out.println("[reino] " + country + ": jogo " + Festival.at(country).start(player));
            }));
            step(1, () -> playing = country);
            for (int i = 0; i < 40; i++) {
                step(40, () -> { });
            }
            step(1, () -> {
                playing = null;
                onServer(player -> System.out.println("[reino] " + country + ": premio " + player.getInventory().countItem(
                        net.minecraft.core.registries.BuiltInRegistries.ITEM.get(dev.minesla.rpg.Minesla.id(Fair.prize(country)))) + ", Coroas "
                        + dev.minesla.rpg.kingdom.Journey.get(player).coins()));
            });
        }
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) -> {
            if (playing != null && !event.getServer().getPlayerList().getPlayers().isEmpty()) {
                Fair fair = Festival.at(playing);
                if (fair != null && fair.game() != null) {
                    move(fair, fair.game(), event.getServer().getPlayerList().getPlayers().getFirst());
                }
            }
        });
    }

    private static Country playing;

    private static void onServer(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void go(net.minecraft.server.level.ServerPlayer player, Vec3 at) {
        player.teleportTo(at.x, at.y, at.z);
    }

    private static void move(Fair fair, dev.minesla.rpg.kingdom.festival.Game game, net.minecraft.server.level.ServerPlayer player) {
        var tokens = game.tokens();
        if (tokens.isEmpty()) {
            return;
        }
        var level = player.serverLevel();
        switch (playing) {
            case NEVARIA -> {
                if (player.tickCount % 15 == 0) {
                    var ball = new net.minecraft.world.entity.projectile.Snowball(level, player);
                    Vec3 at = tokens.getFirst().position().add(0, 0.6, 0);
                    ball.setPos(at.add(0, 0, -2));
                    ball.setDeltaMovement(0, 0, 1);
                    level.addFreshEntity(ball);
                }
            }
            case TROVALIA -> tokens.stream().filter(token -> token.kind() == Token.Kind.SPARK && token.power() > 0.5F).findFirst().ifPresent(spark ->
                    tokens.stream().filter(token -> token.kind() == Token.Kind.GONG).forEach(player::attack));
            case SOLARIA -> {
                if (player.tickCount % 20 == 0) {
                    tokens.stream().filter(token -> token.power() > 0.5F).findFirst().ifPresent(ring -> go(player, ring.position()));
                }
            }
            case UMBRALIA -> {
                if (player.tickCount % 20 == 0) {
                    go(player, tokens.getFirst().position().subtract(0, 1, 0));
                }
            }
            case CINDARIA -> {
                if (player.tickCount % 4 == 0) {
                    for (int i = 0; i < 40; i++) {
                        double angle = i * 2.4;
                        Vec3 spot = fair.arena().add(Math.cos(angle) * i * 0.18, 0, Math.sin(angle) * i * 0.18);
                        if (tokens.stream().noneMatch(ember -> ember.position().distanceTo(spot) < 2)) {
                            go(player, spot);
                            break;
                        }
                    }
                }
            }
            case ESTELARIA -> {
                for (Token star : tokens) {
                    float before = SHINE.getOrDefault(star.getId(), 0F);
                    if (star.power() > before + 0.2F && answered == 0) {
                        ORDER.add(star.getId());
                        lit = player.tickCount;
                    }
                    SHINE.put(star.getId(), star.power());
                }
                if (!ORDER.isEmpty() && player.tickCount - lit > 24 && player.tickCount % 12 == 0) {
                    player.attack(level.getEntity(ORDER.get(answered++)));
                    if (answered == ORDER.size()) {
                        ORDER.clear();
                        answered = 0;
                        // A própria luz da resposta não conta como parte da próxima ordem.
                        tokens.forEach(star -> SHINE.put(star.getId(), 2F));
                    }
                }
            }
        }
    }
}
