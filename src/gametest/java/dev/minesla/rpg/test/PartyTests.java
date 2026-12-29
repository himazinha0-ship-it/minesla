package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.BossTests.later;
import static dev.minesla.rpg.test.BossTests.whenTicking;
import static dev.minesla.rpg.test.KingdomTests.beat;
import static dev.minesla.rpg.test.KingdomTests.here;
import static dev.minesla.rpg.test.QuestDungeonTests.waitFor;
import static dev.minesla.rpg.test.StatTests.near;
import static dev.minesla.rpg.test.StatTests.player;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.boss.BossEntity;
import dev.minesla.rpg.combat.skill.SkillCast;
import dev.minesla.rpg.dungeon.AltarBlockEntity;
import dev.minesla.rpg.dungeon.DungeonTheme;
import dev.minesla.rpg.dungeon.quest.QuestDungeon;
import dev.minesla.rpg.dungeon.quest.QuestDungeon.State;
import dev.minesla.rpg.dungeon.quest.QuestDungeons;
import dev.minesla.rpg.dungeon.quest.Spoils;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.guild.Guild;
import dev.minesla.rpg.kingdom.guild.Quest;
import dev.minesla.rpg.kingdom.guild.QuestDef;
import dev.minesla.rpg.kingdom.guild.QuestScenes;
import dev.minesla.rpg.kingdom.guild.QuestType;
import dev.minesla.rpg.kingdom.people.Lost;
import dev.minesla.rpg.network.PartyPayload;
import dev.minesla.rpg.party.Parties;
import dev.minesla.rpg.party.Party;
import dev.minesla.rpg.party.SharedQuests;
import dev.minesla.rpg.stats.PlayerStats;
import dev.minesla.rpg.stats.StatService;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** O grupo de amigos: convites, dano, XP e missões feitas juntas. */
@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class PartyTests {
    private static final String PLATFORM = "platform";

    private PartyTests() {}

    /** O primeiro chama os outros, então é ele quem lidera. */
    private static ServerPlayer[] team(GameTestHelper helper, int size) {
        ServerPlayer[] team = new ServerPlayer[size];
        for (int i = 0; i < size; i++) {
            team[i] = player(helper);
            team[i].setInvulnerable(true);
            if (i > 0) {
                Parties.invite(team[0], team[i]);
                Parties.accept(team[i], team[0].getUUID());
            }
        }
        return team;
    }

    private static void finish(GameTestHelper helper, ServerPlayer... players) {
        for (ServerPlayer each : players) {
            helper.getLevel().getServer().getPlayerList().remove(each);
        }
        helper.succeed();
    }

    private static int progress(ServerPlayer player, String quest) {
        return Guild.find(player, quest).orElseThrow().progress();
    }

    private static void give(ServerPlayer player, Quest quest) {
        Journey.change(player, before -> before.with(quest));
    }

    private static List<LivingEntity> foes(GameTestHelper helper, ServerPlayer player) {
        return helper.getLevel().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(40),
                entity -> entity.getTags().contains("minesla_quest") && !(entity instanceof Lost) && entity.isAlive());
    }

    @GameTest(template = PLATFORM)
    public static void invitesAndLeadership(GameTestHelper helper) {
        ServerPlayer one = player(helper);
        ServerPlayer two = player(helper);
        ServerPlayer three = player(helper);
        Parties.accept(two, one.getUUID());
        helper.assertTrue(Parties.get(two) == null, "entrou sem convite");
        Parties.invite(one, one);
        Parties.invite(one, two);
        helper.assertTrue(Parties.get(one) == null, "o grupo so existe depois do sim");
        Parties.refuse(two, one.getUUID());
        Parties.accept(two, one.getUUID());
        helper.assertTrue(Parties.get(two) == null, "aceitou depois de recusar");
        Parties.invite(one, two);
        Parties.accept(two, one.getUUID());
        Party party = Parties.get(one);
        helper.assertTrue(party != null && party == Parties.get(two) && party.leader().equals(one.getUUID()), "quem chama lidera");
        // Qualquer um chama, mas só quem lidera tira gente.
        Parties.invite(two, three);
        Parties.accept(three, two.getUUID());
        helper.assertTrue(party.members().size() == 3, "o terceiro nao entrou");
        Parties.kick(two, three.getUUID());
        Parties.promote(two, two.getUUID());
        Parties.toggleFriendlyFire(two);
        helper.assertTrue(party.members().size() == 3 && party.leader().equals(one.getUUID()) && !party.friendlyFire(), "mandou sem liderar");
        Parties.promote(one, two.getUUID());
        Parties.kick(two, three.getUUID());
        helper.assertTrue(Parties.get(three) == null && party.leader().equals(two.getUUID()), "o lider novo nao manda");
        Parties.invite(one, three);
        Parties.accept(three, one.getUUID());
        Parties.leave(two);
        helper.assertTrue(party.leader().equals(one.getUUID()) && party.members().size() == 2, "sem lider depois que ele saiu");
        Parties.leave(one);
        helper.assertTrue(Parties.get(one) == null && Parties.get(three) == null, "sobrou um grupo de uma pessoa");
        finish(helper, one, two, three);
    }

    @GameTest(template = PLATFORM)
    public static void partyHasALimit(GameTestHelper helper) {
        ServerPlayer[] team = team(helper, Party.MAX_MEMBERS);
        ServerPlayer extra = player(helper);
        Parties.invite(team[0], extra);
        Parties.accept(extra, team[0].getUUID());
        helper.assertTrue(Parties.get(team[0]).members().size() == Party.MAX_MEMBERS && Parties.get(extra) == null, "passou do limite");
        helper.getLevel().getServer().getPlayerList().remove(extra);
        finish(helper, team);
    }

    /** O pacote que mostra o grupo volta igual do outro lado. */
    @GameTest(template = PLATFORM)
    public static void partyTravelsInOnePacket(GameTestHelper helper) {
        PartyPayload.Member here = new PartyPayload.Member(UUID.randomUUID(), "Ana", true, 120, 3,
                new PartyPayload.Place(80, 250, -400, 1232, ResourceLocation.withDefaultNamespace("the_nether")), List.of("camp"));
        PartyPayload sent = new PartyPayload(here.id(), true, List.of(here, PartyPayload.Member.away(UUID.randomUUID(), "Bia")),
                List.of(new PartyPayload.Invite(UUID.randomUUID(), "Caio")), List.of(new PartyPayload.QuestOffer("Ana", here(helper, "camp"))));
        ByteBuf buffer = Unpooled.buffer();
        PartyPayload.STREAM_CODEC.encode(buffer, sent);
        helper.assertTrue(sent.equals(PartyPayload.STREAM_CODEC.decode(buffer)) && buffer.readableBytes() == 0, "o pacote voltou diferente");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void friendsAreSpared(GameTestHelper helper) {
        ServerPlayer[] team = team(helper, 2);
        ServerPlayer stranger = player(helper);
        helper.getLevel().getServer().setPvpAllowed(true);
        for (ServerPlayer each : new ServerPlayer[] {team[0], team[1], stranger}) {
            each.setInvulnerable(false);
            // A proteção de quem acabou de entrar.
            for (int i = 0; i < 61; i++) {
                each.tick();
            }
        }
        Wolf wolf = helper.spawnWithNoFreeWill(EntityType.WOLF, 3, 1, 3);
        wolf.tame(team[1]);
        helper.assertTrue(!SkillCast.isEnemy(team[0], team[1]) && !SkillCast.isEnemy(team[0], wolf), "mira nos amigos");
        helper.assertTrue(SkillCast.isEnemy(team[0], stranger), "um estranho continua sendo alvo");
        helper.assertTrue(!team[1].hurt(team[1].damageSources().playerAttack(team[0]), 2), "feriu um amigo");
        helper.assertTrue(!wolf.hurt(wolf.damageSources().playerAttack(team[0]), 1), "feriu o lobo do amigo");
        Parties.toggleFriendlyFire(team[0]);
        helper.assertTrue(SkillCast.isEnemy(team[0], team[1]) && team[1].hurt(team[1].damageSources().playerAttack(team[0]), 2), "ligado, o dano vale");
        helper.getLevel().getServer().getPlayerList().remove(stranger);
        finish(helper, team);
    }

    private static int gained(ServerPlayer player) {
        PlayerStats stats = StatService.get(player);
        int total = stats.xp();
        for (int level = 1; level < stats.level(); level++) {
            total += PlayerStats.xpToNext(level);
        }
        return total;
    }

    /** Um zumbi vale 13: metade dos 20 de vida e 3 de ataque. */
    @GameTest(template = PLATFORM)
    public static void xpIsShared(GameTestHelper helper) {
        ServerPlayer[] team = team(helper, 3);
        kill(helper, team[0]);
        for (ServerPlayer each : team) {
            near(helper, gained(each), Math.round(13 * 2 / 3.0), "a parte de cada um dos tres");
            StatService.set(each, PlayerStats.NEW);
        }
        // Longe não recebe, e quem já está no máximo não tira a parte de ninguém.
        team[1].moveTo(team[1].position().add(Parties.REACH + 20, 0, 0));
        kill(helper, team[0]);
        near(helper, gained(team[0]), Math.round(13 * 0.75), "a parte de cada um dos dois");
        near(helper, gained(team[1]), 0, "longe demais");
        near(helper, gained(team[2]), Math.round(13 * 0.75), "o amigo perto");
        StatService.set(team[0], PlayerStats.NEW.withLevel(300));
        StatService.set(team[2], PlayerStats.NEW);
        kill(helper, team[0]);
        near(helper, gained(team[2]), 13, "com um no maximo, o outro leva tudo");
        finish(helper, team);
    }

    private static void kill(GameTestHelper helper, ServerPlayer player) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, 3, 1, 3);
        zombie.hurt(player.damageSources().playerAttack(player), 10_000);
        helper.assertTrue(!zombie.isAlive(), "o zumbi resistiu");
    }

    /** Chamar, entrar, e tudo o que não pode: teste de rank, missão começada, repetir no mesmo dia. */
    @GameTest(template = PLATFORM)
    public static void questsAreOfferedToTheParty(GameTestHelper helper) {
        ServerPlayer[] team = team(helper, 2);
        Quest camp = here(helper, "camp");
        give(team[0], camp);
        SharedQuests.join(team[1], "camp");
        helper.assertTrue(Guild.find(team[1], "camp").isEmpty(), "entrou sem ser chamado");
        SharedQuests.share(team[0], "camp");
        SharedQuests.join(team[1], "camp");
        helper.assertTrue(Guild.find(team[1], "camp").filter(camp::equals).isPresent(), "a copia veio diferente");
        Guild.abandon(team[1], "camp");
        SharedQuests.share(team[0], "camp");
        SharedQuests.join(team[1], "camp");
        helper.assertTrue(Guild.find(team[1], "camp").isEmpty(), "pegou a mesma missao duas vezes no dia");
        for (String id : List.of("trial_e", "rescue")) {
            Quest quest = here(helper, id);
            give(team[0], id.equals("rescue") ? quest.withProgress(1) : quest);
            SharedQuests.share(team[0], id);
            SharedQuests.join(team[1], id);
            helper.assertTrue(Guild.find(team[1], id).isEmpty(), "nao podia dividir " + id);
        }
        Guild.abandon(team[0], "rescue");
        give(team[0], here(helper, "rescue"));
        SharedQuests.share(team[0], "rescue");
        Parties.leave(team[1]);
        SharedQuests.join(team[1], "rescue");
        helper.assertTrue(Guild.find(team[1], "rescue").isEmpty(), "entrou depois de sair do grupo");
        finish(helper, team);
    }

    /** Um acampamento só para os dois, e cada vitória vale para ambos. */
    @GameTest(template = PLATFORM, timeoutTicks = 500, batch = "grupo_acampamento")
    public static void campIsWonTogether(GameTestHelper helper) {
        whenTicking(helper, () -> {
            ServerPlayer[] team = team(helper, 2);
            for (ServerPlayer each : team) {
                give(each, here(helper, "camp"));
            }
            later(helper, 65, () -> {
                int needed = here(helper, "camp").needed();
                helper.assertTrue(foes(helper, team[0]).size() == needed, "cada um abriu o seu: " + foes(helper, team[0]).size());
                beat(helper, team[1], 40, () -> {
                    helper.assertTrue(progress(team[0], "camp") == needed && progress(team[1], "camp") == needed,
                            "progresso " + progress(team[0], "camp") + " e " + progress(team[1], "camp"));
                    finish(helper, team);
                });
            });
        });
    }

    /** Quem abriu o acampamento sai do jogo no meio: os inimigos ficam para o amigo. */
    @GameTest(template = PLATFORM, timeoutTicks = 500, batch = "grupo_heranca")
    public static void sceneOutlivesItsOwner(GameTestHelper helper) {
        whenTicking(helper, () -> {
            ServerPlayer[] team = team(helper, 2);
            for (ServerPlayer each : team) {
                give(each, here(helper, "camp"));
            }
            later(helper, 65, () -> {
                List<LivingEntity> before = foes(helper, team[0]);
                // Em ordem de entrada, o primeiro abre a cena.
                QuestScenes.onLogout(new PlayerEvent.PlayerLoggedOutEvent(team[0]));
                helper.getLevel().getServer().getPlayerList().remove(team[0]);
                later(helper, 45, () -> {
                    helper.assertTrue(!before.isEmpty() && foes(helper, team[1]).containsAll(before) && foes(helper, team[1]).size() == before.size(),
                            "a cena recomecou ou sumiu");
                    beat(helper, team[1], 40, () -> {
                        helper.assertTrue(Guild.find(team[1], "camp").orElseThrow().isDone(), "nao terminou sozinho");
                        finish(helper, team[1]);
                    });
                });
            });
        });
    }

    /** Qualquer um dos dois fala com a pessoa perdida; um estranho com a mesma missão, não. */
    @GameTest(template = PLATFORM, timeoutTicks = 500, batch = "grupo_resgate")
    public static void rescueIsShared(GameTestHelper helper) {
        whenTicking(helper, () -> {
            ServerPlayer[] team = team(helper, 2);
            for (ServerPlayer each : team) {
                give(each, here(helper, "rescue"));
            }
            later(helper, 65, () -> {
                List<Lost> lost = helper.getLevel().getEntitiesOfClass(Lost.class, team[0].getBoundingBox().inflate(30));
                helper.assertTrue(lost.size() == 1, "perdidos: " + lost.size());
                beat(helper, team[1], 40, () -> {
                    ServerPlayer stranger = player(helper);
                    QuestScenes.askLost(stranger, lost.getFirst());
                    helper.assertTrue(progress(team[0], "rescue") == 0, "um estranho resgatou");
                    helper.getLevel().getServer().getPlayerList().remove(stranger);
                    QuestScenes.askLost(team[1], lost.getFirst());
                    helper.assertTrue(progress(team[0], "rescue") == 1 && progress(team[1], "rescue") == 1, "o resgate nao valeu para os dois");
                    finish(helper, team);
                });
            });
        });
    }

    /** A vitória de um conta para o amigo perto, e a condição é de cada um. */
    @GameTest(template = PLATFORM)
    public static void huntsCountForFriendsNearby(GameTestHelper helper) {
        ServerPlayer[] team = team(helper, 3);
        for (ServerPlayer each : team) {
            give(each, here(helper, "sober_boss"));
        }
        team[2].moveTo(team[2].position().add(Parties.REACH + 20, 0, 0));
        var king = (LivingEntity) BuiltInRegistries.ENTITY_TYPE.get(Minesla.id("tomb_king")).create(helper.getLevel());
        QuestScenes.onDeath(new LivingDeathEvent(king, team[0].damageSources().playerAttack(team[0])));
        helper.assertTrue(progress(team[0], "sober_boss") == 1 && progress(team[1], "sober_boss") == 1 && progress(team[2], "sober_boss") == 0,
                "caçada em grupo contou errado");
        finish(helper, team);
    }

    /** Na caçada lendária, os dois passam de etapa juntos. */
    @GameTest(template = PLATFORM, timeoutTicks = 500, batch = "grupo_lendaria")
    public static void legendIsFollowedTogether(GameTestHelper helper) {
        String id = QuestDef.all().entrySet().stream().filter(entry -> entry.getValue().type() == QuestType.LEGEND).findFirst().orElseThrow().getKey();
        whenTicking(helper, () -> {
            ServerPlayer[] team = team(helper, 2);
            Quest base = here(helper, "camp");
            for (ServerPlayer each : team) {
                give(each, new Quest(id, QuestType.LEGEND, 6, base.giver(), true, base.x(), base.z(), base.place(), 0, 3, 10, 10, 0));
            }
            later(helper, 65, () -> beat(helper, team[1], 40, () -> {
                Quest one = Guild.find(team[0], id).orElseThrow();
                helper.assertTrue(one.progress() == 1 && one.equals(Guild.find(team[1], id).orElseThrow()), "cada um foi para um lado");
                finish(helper, team);
            }));
        });
    }

    /** Uma dungeon só para o grupo, e só ganha quem estava dentro. */
    @GameTest(template = PLATFORM, batch = "grupo_dungeon", timeoutTicks = 1000000)
    public static void dungeonIsShared(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer[] team = team(helper, 3);
        QuestDungeon dungeon = QuestDungeonTests.place(level, team[0], DungeonTheme.RUSTED_MINE, QuestDungeonTests.FRESH + 14_400, 4000, 11);
        Quest quest = Guild.find(team[0], dungeon.quest()).orElseThrow();
        give(team[1], quest);
        give(team[2], quest);
        waitFor(helper, dungeon, State.OPEN, () -> {
            Vec3 arena = dungeon.arena();
            // O dono desiste antes de entrar: a dungeon passa para o amigo.
            Guild.abandon(team[0], dungeon.quest());
            later(helper, 45, () -> {
                helper.assertTrue(dungeon.state() == State.OPEN && dungeon.owner().equals(team[1].getUUID()), "a dungeon caiu com gente precisando dela");
                give(team[0], quest);
                // Um boss ignora quem é invulnerável.
                team[0].setInvulnerable(false);
                team[1].setInvulnerable(false);
                team[0].moveTo(arena.add(-6, 0, 0));
                team[1].moveTo(arena.add(-6, 0, 2));
                AltarBlockEntity altar = (AltarBlockEntity) level.getBlockEntity(dungeon.altar());
                level.setChunkForced(altar.getBlockPos().getX() >> 4, altar.getBlockPos().getZ() >> 4, true);
                waitFor(helper, altar::isFighting, "a luta nao comecou", System.currentTimeMillis() + 60_000, () -> later(helper, 25, () -> {
                    helper.assertTrue(QuestDungeons.of(level).all().stream().filter(each -> each.quest().equals(quest.id())
                            && each.start().equals(dungeon.start())).count() == 1, "surgiu uma dungeon por cima da outra");
                    level.getEntitiesOfClass(BossEntity.class, altar.arena()).getFirst().kill();
                    helper.assertTrue(progress(team[0], quest.id()) == 1 && progress(team[1], quest.id()) == 1, "a vitoria nao valeu para os dois");
                    helper.assertTrue(progress(team[2], quest.id()) == 0, "valeu para quem nao foi");
                    helper.assertTrue(!Spoils.of(team[0]).isEmpty() && !Spoils.of(team[1]).isEmpty() && Spoils.of(team[2]).isEmpty(), "saque errado");
                    waitFor(helper, dungeon, State.RUINS, () -> {
                        // O mundo dos testes não tem cidades, então a missão não muda de lugar aqui: isso é conferido com -Proteiro=grupo.
                        helper.assertTrue(QuestDungeons.of(level).find(team[2].getUUID(), quest.id()) == null, "surgiu outra por cima das ruinas");
                        helper.assertTrue(team[0].position().distanceTo(dungeon.exit()) < 2 && team[1].position().distanceTo(dungeon.exit()) < 2,
                                "alguem ficou la dentro");
                        finish(helper, team);
                    });
                }));
            });
        });
    }
}
