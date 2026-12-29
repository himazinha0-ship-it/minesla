package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.SmokeClient.command;
import static dev.minesla.rpg.test.SmokeClient.shot;
import static dev.minesla.rpg.test.SmokeClient.step;
import static dev.minesla.rpg.test.SmokeClient.until;

import dev.minesla.rpg.boss.BossEntity;
import dev.minesla.rpg.client.UiButton;
import dev.minesla.rpg.client.kingdom.QuestLogScreen;
import dev.minesla.rpg.client.party.PartyClient;
import dev.minesla.rpg.client.party.PartyScreen;
import dev.minesla.rpg.dungeon.quest.QuestDungeon;
import dev.minesla.rpg.dungeon.quest.QuestDungeons;
import dev.minesla.rpg.dungeon.quest.Spoils;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.guild.Guild;
import dev.minesla.rpg.kingdom.guild.Quest;
import dev.minesla.rpg.kingdom.guild.QuestDef;
import dev.minesla.rpg.kingdom.guild.QuestType;
import dev.minesla.rpg.kingdom.people.Job;
import dev.minesla.rpg.kingdom.people.Residents;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.party.Parties;
import dev.minesla.rpg.party.SharedQuests;
import dev.minesla.rpg.stats.StatService;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Dois jogos de verdade, ligados pela rede. O primeiro ({@code grupo:anfitriao}) cria o mundo e o abre para a rede; o segundo ({@code grupo:amigo})
 * entra nele, em outra pasta. Eles formam um grupo pelos botões e vencem uma dungeon juntos. {@code tools/testar_grupo.sh} abre os dois.
 */
final class PartySmoke {
    private static final int PORT = 25599;
    private static final int LONG = 600;
    private static boolean comeBack;
    private static int patience;
    private static Quest absent;

    private PartySmoke() {}

    static boolean isGuest() {
        return "grupo:amigo".equals(System.getProperty("minesla.smoke"));
    }

    /** Entra no mundo do anfitrião assim que ele existir. */
    static boolean connect() {
        Minecraft minecraft = Minecraft.getInstance();
        if (!(minecraft.screen instanceof TitleScreen) || minecraft.getOverlay() != null || patience++ % 40 != 0) {
            return false;
        }
        try (Socket probe = new Socket()) {
            probe.connect(new InetSocketAddress("127.0.0.1", PORT), 200);
        } catch (IOException closed) {
            return false;
        }
        String address = "127.0.0.1:" + PORT;
        ConnectScreen.startConnecting(minecraft.screen, minecraft, ServerAddress.parseString(address), new ServerData("grupo", address, ServerData.Type.OTHER), false, null);
        return true;
    }

    private static void say(String text) {
        System.out.println("[grupo] " + text);
    }

    private static void check(boolean good, String what) {
        say((good ? "OK " : "FALHOU ") + what);
    }

    private static void wait(BooleanSupplier ready, String what) {
        step(5, () -> until(ready, LONG));
        step(1, () -> check(ready.getAsBoolean(), what));
    }

    private static void press(String key) {
        Minecraft.getInstance().screen.children().stream().filter(child -> child instanceof UiButton button && button.active
                && button.getMessage().getString().equals(net.minecraft.client.resources.language.I18n.get(key))).findFirst()
                .ifPresentOrElse(button -> ((UiButton) button).onPress(), () -> say("FALHOU sem o botao " + key));
    }

    private static void open(net.minecraft.client.gui.screens.Screen screen) {
        Minecraft.getInstance().setScreen(screen);
    }

    static void script(String script) {
        Minecraft.getInstance().options.pauseOnLostFocus = false;
        if (script.endsWith("amigo")) {
            guest();
        } else {
            host();
        }
    }

    // O amigo

    private static void guest() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            if (comeBack && Minecraft.getInstance().player == null && connect()) {
                comeBack = false;
            }
        });
        wait(() -> !PartyClient.party().invites().isEmpty(), "amigo: chegou o convite");
        shot(10, "1-convite-no-chat");
        step(5, () -> open(new PartyScreen()));
        shot(10, "2-convite-na-tela");
        step(5, () -> press("✔"));
        wait(PartyClient::inParty, "amigo: entrou no grupo");
        step(5, () -> open(null));
        shot(60, "3-hud-do-amigo");
        wait(() -> !PartyClient.party().quests().isEmpty(), "amigo: foi chamado para a missao");
        step(5, () -> open(new PartyScreen()));
        shot(10, "4-missao-na-tela");
        step(5, () -> press("✔"));
        wait(() -> !Journey.get(Minecraft.getInstance().player).quests().isEmpty(), "amigo: entrou na missao");
        step(5, () -> open(new QuestLogScreen()));
        shot(20, "5-diario-do-amigo");
        step(5, () -> open(null));
        wait(() -> Minecraft.getInstance().level.getEntitiesOfClass(BossEntity.class, Minecraft.getInstance().player.getBoundingBox().inflate(40)).stream()
                .findAny().isPresent(), "amigo: viu o boss");
        shot(70, "6-luta-do-amigo");
        wait(() -> Journey.get(Minecraft.getInstance().player).quests().stream().anyMatch(Quest::isDone), "amigo: missao pronta");
        shot(130, "7-fuga-do-amigo");
        wait(() -> Minecraft.getInstance().screen instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen, "amigo: abriu o saque");
        shot(10, "8-saque-do-amigo");
        step(5, () -> Minecraft.getInstance().player.closeContainer());
        // Sai do jogo e volta: o grupo continua.
        step(5, () -> {
            comeBack = true;
            Minecraft.getInstance().level.disconnect();
            Minecraft.getInstance().disconnect(new TitleScreen());
            check(!PartyClient.inParty(), "amigo: esqueceu o grupo ao sair");
        });
        wait(PartyClient::inParty, "amigo: voltou e continua no grupo");
        wait(() -> !PartyClient.inParty(), "amigo: o grupo acabou quando o outro saiu");
        step(60, () -> say("FIM amigo"));
    }

    // O anfitrião

    private static IntegratedServer server() {
        return Minecraft.getInstance().getSingleplayerServer();
    }

    private static List<ServerPlayer> players() {
        return server().getPlayerList().getPlayers();
    }

    /** Roda no servidor, com quem abriu o mundo e o amigo. */
    private static void both(int wait, java.util.function.BiConsumer<ServerPlayer, ServerPlayer> action) {
        step(wait, () -> server().executeBlocking(() -> action.accept(players().getFirst(), players().getLast())));
    }

    private static QuestDungeon dungeon() {
        return QuestDungeons.of(server().overworld()).all().getLast();
    }

    private static void enter(ServerPlayer player, int side) {
        var arena = dungeon().arena();
        player.teleportTo(arena.x - 6, arena.y, arena.z + side);
        player.setHealth(player.getMaxHealth());
    }

    private static void onBoss(ServerPlayer player, Consumer<BossEntity> action) {
        player.level().getEntitiesOfClass(BossEntity.class, player.getBoundingBox().inflate(50)).stream().findFirst().ifPresentOrElse(action, () -> say("FALHOU sem boss"));
    }

    private static boolean bossIsHere() {
        return Minecraft.getInstance().level.getEntitiesOfClass(BossEntity.class, Minecraft.getInstance().player.getBoundingBox().inflate(40)).stream().findAny().isPresent();
    }

    private static void host() {
        step(20, () -> {
            server().setUsesAuthentication(false);
            check(server().publishServer(GameType.SURVIVAL, true, PORT), "mundo aberto para a rede");
        });
        command(5, "difficulty normal");
        command(5, "time set noon");
        command(1, "gamerule doDaylightCycle false");
        command(1, "gamerule doMobSpawning false");
        wait(() -> players().size() == 2, "o amigo entrou");
        command(40, "minesla nivel @a 60");
        both(20, (ana, bia) -> bia.teleportTo(ana.getX() + 2, ana.getY(), ana.getZ()));
        step(20, () -> open(new PartyScreen()));
        shot(10, "1-sozinho");
        step(5, () -> press("+"));
        wait(PartyClient::inParty, "o amigo aceitou");
        shot(10, "2-grupo");
        step(5, () -> open(null));
        command(1, "damage " + "Bia" + " 6");
        both(10, (ana, bia) -> {
            // O roteiro fica parado no meio dos inimigos e cai de lugares altos: ninguém pode morrer.
            List.of(ana, bia).forEach(player -> player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, MobEffectInstance.INFINITE_DURATION, 4)));
            bia.teleportTo(ana.getX() + 40, ana.getY(), ana.getZ() + 30);
        });
        shot(40, "3-hud");
        both(5, (ana, bia) -> {
            bia.teleportTo(ana.getX() + 2, ana.getY(), ana.getZ());
            StatService.set(ana, dev.minesla.rpg.stats.PlayerStats.NEW.withLevel(60));
            StatService.set(bia, dev.minesla.rpg.stats.PlayerStats.NEW.withLevel(60));
            LivingEntity zombie = EntityType.ZOMBIE.spawn(ana.serverLevel(), ana.blockPosition().east(3), MobSpawnType.COMMAND);
            zombie.hurt(ana.damageSources().playerAttack(ana), 10_000);
            check(StatService.get(ana).xp() > 0 && StatService.get(ana).xp() == StatService.get(bia).xp(), "o XP foi dividido: " + StatService.get(ana).xp());
        });
        command(20, "minesla dungeon rusted_mine");
        wait(() -> !Journey.get(Minecraft.getInstance().player).quests().isEmpty(), "tem a missao");
        step(5, () -> open(new QuestLogScreen()));
        shot(10, "4-diario-chamar");
        step(5, () -> press("gui.minesla.party.share"));
        wait(() -> !PartyClient.partners("dungeon_rusted_mine").isEmpty(), "o amigo entrou na missao");
        shot(10, "5-diario-juntos");
        step(5, () -> open(null));
        wait(() -> dungeon().state() == QuestDungeon.State.OPEN, "a dungeon surgiu");
        both(40, (ana, bia) -> {
            check(QuestDungeons.of(ana.serverLevel()).all().size() == 1, "uma dungeon so para os dois");
            enter(ana, 0);
            enter(bia, 3);
        });
        wait(PartySmoke::bossIsHere, "o boss apareceu");
        shot(70, "6-luta");
        both(5, (ana, bia) -> onBoss(ana, BossEntity::kill));
        both(5, (ana, bia) -> check(Guild.find(ana, "dungeon_rusted_mine").orElseThrow().isDone() && Guild.find(bia, "dungeon_rusted_mine").orElseThrow().isDone(),
                "a vitoria valeu para os dois"));
        shot(130, "7-fuga");
        wait(() -> Minecraft.getInstance().screen instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen, "abriu o saque");
        both(5, (ana, bia) -> check(!Spoils.of(ana).isEmpty() && !Spoils.of(bia).isEmpty(), "saque para os dois"));
        step(5, () -> Minecraft.getInstance().player.closeContainer());
        // O amigo sai e volta.
        wait(() -> players().size() == 1, "o amigo saiu do jogo");
        shot(30, "8-amigo-fora");
        wait(() -> players().size() == 2, "o amigo voltou");
        // A caçada lendária em terreno de verdade: o rastro leva os dois ao mesmo lugar novo.
        both(60, (ana, bia) -> {
            String id = QuestDef.all().entrySet().stream().filter(entry -> entry.getValue().type() == QuestType.LEGEND).findFirst().orElseThrow().getKey();
            var site = KingdomMap.sites(ana.serverLevel()).getFirst();
            var clerk = Residents.of(site).stream().filter(person -> person.job() == Job.CLERK).findFirst().orElseThrow();
            absent = Guild.prepare(ana, clerk, id, ana.getRandom()).at(ana.getBlockX(), ana.getBlockZ());
            Journey.change(ana, before -> before.withQuests(List.of(absent)));
            Journey.change(bia, before -> before.withQuests(List.of()));
            bia.teleportTo(ana.getX() + 2, ana.getY(), ana.getZ());
            SharedQuests.share(ana, id);
            SharedQuests.join(bia, id);
            check(Guild.find(bia, id).isPresent(), "a lendaria foi dividida");
        });
        both(60, (ana, bia) -> ana.serverLevel().getEntitiesOfClass(LivingEntity.class, ana.getBoundingBox().inflate(50),
                entity -> entity.getTags().contains("minesla_quest")).forEach(foe -> foe.hurt(bia.damageSources().playerAttack(bia), 1_000_000)));
        both(20, (ana, bia) -> {
            Quest one = Guild.find(ana, absent.id()).orElseThrow();
            check(one.progress() == 1 && one.x() != absent.x() && one.equals(Guild.find(bia, absent.id()).orElseThrow()), "o rastro e o mesmo: " + one);
            Journey.change(ana, before -> before.withQuests(List.of()));
            Journey.change(bia, before -> before.withQuests(List.of()));
        });
        // Uma dungeon que o anfitrião vence sem o amigo: a dele muda de lugar.
        both(5, (ana, bia) -> {
            // Livre de cidades e da ruína anterior.
            absent = Guild.dungeon(ana, "rusted_mine", ana.getBlockX() + 34, ana.getBlockZ() + 300);
            Journey.change(ana, before -> before.withQuests(List.of(absent)));
            Journey.change(bia, before -> before.withQuests(List.of(absent)));
            ana.teleportTo(absent.x() - 30, 160, absent.z());
            ana.setGameMode(GameType.CREATIVE);
            ana.getAbilities().flying = true;
            ana.onUpdateAbilities();
            bia.teleportTo(absent.x() - 800, 160, absent.z());
        });
        wait(() -> QuestDungeons.of(server().overworld()).all().size() == 2 && dungeon().state() == QuestDungeon.State.OPEN, "a segunda dungeon surgiu");
        both(5, (ana, bia) -> {
            ana.setGameMode(GameType.SURVIVAL);
            enter(ana, 0);
        });
        wait(PartySmoke::bossIsHere, "o segundo boss apareceu");
        both(70, (ana, bia) -> onBoss(ana, BossEntity::kill));
        wait(() -> dungeon().state() == QuestDungeon.State.RUINS || dungeon().state() == QuestDungeon.State.COLLAPSING, "a segunda dungeon caiu");
        both(60, (ana, bia) -> {
            Quest left = Guild.find(bia, absent.id()).orElseThrow();
            check(Guild.find(ana, absent.id()).orElseThrow().isDone() && !left.isDone() && left.x() != absent.x(), "a de quem faltou mudou de lugar: " + left);
            Parties.leave(ana);
        });
        wait(() -> !PartyClient.inParty(), "o grupo acabou");
        // Espera o amigo fechar o jogo dele primeiro.
        wait(() -> players().size() == 1, "o amigo fechou o jogo");
        step(20, () -> say("FIM anfitriao"));
    }
}
