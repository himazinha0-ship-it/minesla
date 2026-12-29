package dev.minesla.rpg.test;

import dev.minesla.rpg.client.atlas.AtlasScreen;
import static dev.minesla.rpg.test.SmokeClient.command;
import static dev.minesla.rpg.test.SmokeClient.shot;
import static dev.minesla.rpg.test.SmokeClient.step;

import dev.minesla.rpg.client.UiButton;
import dev.minesla.rpg.utility.Gadget;
import dev.minesla.rpg.client.kingdom.QuestLogScreen;
import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.city.Landmark;
import dev.minesla.rpg.kingdom.city.Lot;
import dev.minesla.rpg.kingdom.city.ShopKind;
import dev.minesla.rpg.kingdom.crime.Locks;
import dev.minesla.rpg.kingdom.crime.Theft;
import dev.minesla.rpg.kingdom.people.Citizen;
import dev.minesla.rpg.kingdom.people.CityLife;
import dev.minesla.rpg.kingdom.people.Job;
import dev.minesla.rpg.kingdom.people.Resident;
import dev.minesla.rpg.kingdom.people.Residents;
import dev.minesla.rpg.kingdom.city.Signposts;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.KingdomBiome;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.kingdom.world.Site;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Passeio pelos reinos: cidade vista de cima, prédios por fora e por dentro. */
final class KingdomSmoke {
    private static List<Site> sites = List.of();
    private static Country country = Country.NEVARIA;

    private KingdomSmoke() {}

    static void script(String name) {
        SmokeClient.prepareStudio();
        country = java.util.Arrays.stream(Country.values()).filter(each -> name.endsWith(":" + each.id())).findFirst().orElse(Country.NEVARIA);
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Post event) -> frames++);
        command(1, "gamemode spectator");
        if (!country.isLand()) {
            command(20, "execute in " + country.dimension.location() + " run tp @s 0 100 0");
        }
        command(1, "difficulty peaceful");
        if (!name.endsWith("umbralia") && !name.endsWith("cindaria")) {
            // Nesses dois ela clarearia a névoa.
            command(1, "effect give @s night_vision infinite 0 true");
        }
        step(1, () -> {
            var level = Minecraft.getInstance().getSingleplayerServer().getLevel(country.dimension);
            sites = KingdomMap.of(level).sites(country);
            for (Site site : sites) {
                CityPlan plan = CityPlan.of(site);
                System.out.printf(Locale.ROOT, "[reino] %s: %d predios, %d lojas, %d especiais%n", site, plan.lots().size(),
                        plan.lots().stream().filter(lot -> lot.shop() != null).count(), plan.lots().stream().filter(lot -> lot.landmark() != null).count());
            }
        });
        String[] parts = name.split(":");
        String part = parts.length > 1 ? parts[1] : "capital";
        switch (part) {
            case "cidades" -> {
                for (int i = 1; i <= 5; i++) {
                    int index = i;
                    look(200, () -> above(sites.get(index), 0.5, -0.3, 95));
                    settle();
                    shot(5, "cidade-" + i);
                    look(1, () -> landmark(sites.get(index), Landmark.ofTown(country, index)));
                    settle();
                    shot(5, "cidade-" + i + "-especial");
                    look(1, () -> street(sites.get(index)));
                    settle();
                    shot(5, "cidade-" + i + "-rua");
                }
            }
            case "biomas" -> {
                command(1, "time set 4000");
                for (int i = 0; i < 8; i++) {
                    int each = i;
                    look(1, () -> biome(each));
                    settle();
                    look(60, KingdomSmoke::lift);
                    look(60, KingdomSmoke::lift);
                    settle();
                    shot(60, "bioma-" + i);
                }
            }
            case "mundo" -> dimension();
            case "fotos" -> album();
            case "portao" -> gate();
            case "portal" -> gateway(name.contains(":ocupada"));
            case "servicos" -> services();
            case "vida" -> life();
            case "corte" -> court();
            case "gente" -> people();
            case "roupas" -> wardrobe();
            case "conversas" -> talks();
            case "briga" -> quarrel();
            case "estrada" -> road(false);
            case "cacadores" -> road(true);
            case "missoes" -> {
                command(1, "difficulty normal");
                command(1, "time set 4000");
                command(1, "minesla nivel @s 60");
                command(1, "gamemode creative");
                for (String id : new String[] {"camp", "treasure", "rescue", "trial_e"}) {
                    look(1, () -> quest(id));
                    settle();
                    look(60, () -> above(id));
                    shot(80, "missao-" + id);
                }
            }
            case "ruas" -> {
                command(1, "time set 4000");
                for (int i = 0; i < 6; i++) {
                    int each = i;
                    look(1, () -> {
                        CityPlan plan = CityPlan.of(sites.getFirst());
                        CityPlan.Stop stop = plan.stops().get(each % plan.stops().size());
                        BlockPos from = plan.streetAt(stop.pos().getX() + 22, stop.pos().getZ() + 16);
                        SmokeClient.view(Vec3.atBottomCenterOf(from).add(0, 5, 0), stop.pos());
                    });
                    settle();
                    shot(160, "rua-" + each);
                    step(1, () -> System.out.println("[reino] moradores ativos: " + CityLife.count()));
                }
            }
            case "moveis" -> furniture();
            case "caravanas" -> BorderSmoke.caravans();
            case "guerra" -> BorderSmoke.war();
            case "mensageiro" -> BorderSmoke.message();
            case "festival" -> {
                if (name.contains(":jogos")) {
                    FestivalSmoke.games(country);
                } else {
                    FestivalSmoke.script(parts.length < 3, country);
                }
            }
            case "postos" -> {
                command(1, "time set 4000");
                for (int i = 0; i < 4; i++) {
                    int each = i;
                    look(1, () -> post(each, -62, 46, 58, 0, 2, -2));
                    settle();
                    shot(5, "posto-" + i + "-alto");
                }
                look(1, () -> post(0, 6, 4, -44, 0, 6, -20));
                settle();
                shot(5, "posto-portao");
                look(1, () -> post(0, 18, 4, -14, -12, 4, 4));
                shot(20, "posto-patio");
                look(1, () -> post(0, -2, 9, 6, -14, 2, 20));
                shot(20, "posto-feira");
                look(1, () -> post(0, -11, 3, -13, -19, 1, -4));
                shot(20, "posto-quartel");
            }
            case "casas" -> homes();
            case "lojas" -> shops();
            case "roubo" -> robbery();
            case "rotina" -> routines();
            case "construir" -> building();
            case "corretor" -> realtor();
            case "placas" -> signs();
            case "guilda" -> guildhall();
            case "castelo" -> {
                command(1, "time set 8000");
                command(1, "gamemode spectator");
                inside("castelo-1-entrada", Landmark.CASTLE, null, 66, 9, -34, 66, 14, 10);
                inside("castelo-2-patio", Landmark.CASTLE, null, 57, 8, 12, 66, 12, 44);
                inside("castelo-3-trono", Landmark.CASTLE, null, 66, 5, 78, 66, 4, 97);
                look(1, () -> {
                    BlockPos ruler = dev.minesla.rpg.kingdom.people.Residents.of(sites.getFirst()).stream().filter(person -> person.job() == Job.RULER)
                            .findFirst().orElseThrow().work();
                    Lot lot = CityPlan.of(sites.getFirst()).lots().stream().filter(each -> each.landmark() == Landmark.GUILD_HQ).findFirst().orElseThrow();
                    BlockPos door = lot.at(CityPlan.of(sites.getFirst()), lot.width() / 2, 1, 0);
                    System.out.println("[castelo] da guilda ao trono: " + ruler.subtract(door).toShortString());
                });
            }
            case "peso" -> {
                // Em terreno do próprio jogo, longe dos reinos, e depois em três pontos da capital.
                weigh("floresta", () -> SmokeClient.view(new Vec3(4000, 90, 4000), new BlockPos(4040, 80, 4000)));
                weigh("rua", () -> street(sites.getFirst()));
                weigh("centro", () -> landmark(sites.getFirst(), Landmark.GUILD_HQ));
                weigh("alto", () -> above(sites.getFirst(), 0.5, 0.3, 60));
            }
            case "predios" -> {
                for (Landmark landmark : Landmark.values()) {
                    if (landmark.ordinal() < Landmark.MINE.ordinal() || landmark == Landmark.BANK || landmark == Landmark.GATE) {
                        look(1, () -> landmark(sites.getFirst(), landmark));
                        settle();
                        shot(5, "predio-" + landmark.name().toLowerCase(Locale.ROOT));
                    }
                }
            }
            default -> {
                look(1, () -> above(sites.getFirst(), 0.5, -0.12, 120));
                settle();
                shot(5, "capital-1-portao");
                look(1, () -> above(sites.getFirst(), 0.5, 0.3, 90));
                settle();
                shot(5, "capital-2-centro");
                look(1, () -> street(sites.getFirst()));
                settle();
                shot(5, "capital-3-rua");
                look(1, () -> landmark(sites.getFirst(), Landmark.CASTLE));
                settle();
                shot(5, "capital-4-castelo");
                look(1, () -> landmark(sites.getFirst(), Landmark.GUILD_HQ));
                settle();
                shot(5, "capital-5-guilda");
            }
        }
    }

    /** O que só Cindária e Estelária têm fora dos prédios. */
    private static void dimension() {
        Site[] site = new Site[1];
        step(1, () -> site[0] = sites.getFirst());
        java.util.function.BiConsumer<String, Runnable> picture = (name, view) -> {
            look(1, view);
            settle();
            shot(5, name);
        };
        picture.accept("mundo-1-praca", () -> eye(-30, 14, 34, 10, 6, -2));
        picture.accept("mundo-2-praca-alto", () -> eye(-70, 45, 60, 0, 2, 0));
        picture.accept("mundo-3-portao-sul", () -> eye(country == Country.CINDARIA ? 26 : 40, 14, country == Country.CINDARIA ? 548 : 610, 0, 6, 498));
        picture.accept("mundo-4-ponte", () -> eye(0, 5, 590, 0, 8, 500));
        picture.accept("mundo-5-lateral", () -> eye(country == Country.CINDARIA ? -545 : -640, country == Country.CINDARIA ? 12 : 30, 40, -480, 5, 0));
        if (country == Country.CINDARIA) {
            picture.accept("mundo-6-tunel", () -> eye(0, 4, 700, 0, 3, 600));
            picture.accept("mundo-7-taverna", () -> landmark(site[0], Landmark.INN));
            picture.accept("mundo-8-longe", () -> eye(-200, 45, 200, 20, 10, -100));
        } else {
            picture.accept("mundo-6-entrada", () -> eye(60, 40, 770, 0, 0, 680));
            picture.accept("mundo-7-chegada", () -> eye(0, 3, 706, 0, 5, 640));
            picture.accept("mundo-8-saida", () -> eye(8, 6, 696, 0, 3, 716));
            picture.accept("mundo-9-portais", () -> landmark(site[0], Landmark.PORTAL_SQUARE));
            picture.accept("mundo-a-longe", () -> eye(-560, 90, 700, 0, 20, 0));
            picture.accept("mundo-b-pouso", () -> {
                var level = Minecraft.getInstance().getSingleplayerServer().getLevel(country.dimension);
                BlockPos at = KingdomMap.of(level).landing(level, net.minecraft.core.Direction.EAST);
                System.out.println("[reino] pouso " + at);
                SmokeClient.view(Vec3.atCenterOf(at).add(-18, 12, 14), at.above(3));
            });
        }
    }

    /** Uma vista em blocos do desenho do posto de fronteira. */
    private static void post(int index, int x, int y, int z, int toX, int toY, int toZ) {
        var level = Minecraft.getInstance().getSingleplayerServer().overworld();
        var post = KingdomMap.outposts(level).get(index);
        System.out.println("[reino] " + post);
        SmokeClient.view(Vec3.atCenterOf(post.at(x, y, z)), post.at(toX, toY, toZ));
    }

    /** Uma vista em blocos contados do centro da capital e da altura das ruas. */
    private static void eye(double x, double y, double z, int toX, int toY, int toZ) {
        int base = sites.getFirst().y();
        SmokeClient.view(new Vec3(x, base + y, z), new BlockPos(toX, base + toY, toZ));
    }

    /** Espera a câmera chegar antes de esperar os pedaços carregarem. */
    private static void settle() {
        step(25, () -> { });
        SmokeClient.settle();
    }

    /** Leva a câmera a um lugar que tem aquele bioma em volta. */
    private static void biome(int index) {
        var level = Minecraft.getInstance().getSingleplayerServer().overworld();
        KingdomBiome wanted = KingdomBiome.values()[country.ordinal() * 9 + index];
        var source = level.getChunkSource().getGenerator().getBiomeSource();
        var sampler = level.getChunkSource().randomState().sampler();
        Site home = sites.getFirst();
        for (int ring = 700; ring < 6000; ring += 80) {
            for (int step = 0; step < 64; step++) {
                int x = home.x() + (int) (Math.cos(step * Math.PI / 32) * ring);
                int z = home.z() + (int) (Math.sin(step * Math.PI / 32) * ring);
                boolean all = true;
                for (int[] at : new int[][] {{0, 0}, {60, 0}, {0, 60}, {60, 60}, {-30, -30}}) {
                    all &= source.getNoiseBiome(x + at[0] >> 2, 20, z + at[1] >> 2, sampler).is(wanted.key);
                }
                if (all) {
                    System.out.println("[reino] " + wanted + " em " + x + ", " + z);
                    SmokeClient.view(new Vec3(x, 150, z), new BlockPos(x + 40, 60, z + 40));
                    return;
                }
            }
        }
        System.out.println("[reino] nao achei " + wanted);
    }

    /** Desce a câmera para perto do chão. */
    private static void lift() {
        var minecraft = Minecraft.getInstance();
        int x = minecraft.player.getBlockX();
        int z = minecraft.player.getBlockZ();
        int y = minecraft.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z);
        int far = minecraft.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x + 40, z + 40);
        if (Math.min(y, far) < 40) {
            // O chão ainda não chegou.
            return;
        }
        SmokeClient.view(new Vec3(x, Math.max(y, far) + 12, z), new BlockPos(x + 40, far - 2, z + 40));
    }

    /** Gente na rua, uma loja, a guilda, o diário, o inventário e a viagem de carruagem. */
    private static void life() {
        command(1, "gamemode survival");
        command(1, "minesla nivel @s 60");
        command(1, "minesla coroas @s 5230");
        command(1, "minesla guilda @s 120");
        command(1, "time set 4000");
        command(1, "minesla cidade 0");
        settle();
        step(60, () -> { });
        look(1, () -> SmokeClient.show(true));
        shot(100, "vida-1-estacao");
        look(1, () -> stand(sites.getFirst().center().offset(-14, 0, 10), sites.getFirst().center()));
        settle();
        shot(200, "vida-2-praca");
        step(1, () -> System.out.println("[reino] moradores ativos: " + CityLife.count()));
        look(1, () -> meet(Job.SHOPKEEPER));
        settle();
        step(60, () -> talk(Job.SHOPKEEPER));
        shot(20, "vida-3-loja");
        step(1, () -> Minecraft.getInstance().setScreen(null));
        look(1, () -> meet(Job.BANKER));
        settle();
        step(60, () -> talk(Job.BANKER));
        shot(20, "vida-3-banco");
        step(1, () -> press(4));
        shot(20, "vida-3-banco-depois");
        step(1, () -> Minecraft.getInstance().setScreen(null));
        look(1, () -> meet(Job.CLERK));
        settle();
        step(60, () -> talk(Job.CLERK));
        shot(20, "vida-4-guilda");
        step(1, () -> press(3));
        step(10, () -> press(3));
        step(10, () -> press(1));
        shot(20, "vida-5-missoes");
        step(1, () -> press(3));
        shot(10, "vida-6-rank");
        step(1, () -> Minecraft.getInstance().setScreen(new QuestLogScreen()));
        shot(10, "vida-7-diario");
        step(1, () -> Minecraft.getInstance().setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(Minecraft.getInstance().player)));
        shot(10, "vida-8-inventario");
        step(1, () -> Minecraft.getInstance().setScreen(null));
        command(1, "minesla cidade 0");
        settle();
        step(80, () -> talk(Job.COACHMAN));
        shot(20, "vida-9-destinos");
        step(1, () -> KingdomSmoke.ride());
        for (int i = 0; i < 22; i++) {
            shot(9, "viagem-" + (char) ('a' + i));
        }
        shot(200, "viagem-fim");
    }

    /** O trono, a conversa, as duas cenas, os títulos, o emissário e o que os guardas fazem com um procurado. */
    /** Aventureiros, procurados, a conversa, um duelo, o quadro de notícias, os caçadores e o Atlas. */
    private static void people() {
        command(1, "gamemode creative");
        command(1, "minesla nivel @s 60");
        command(1, "minesla coroas @s 5000");
        command(1, "time set 4000");
        look(1, () -> SmokeClient.view(Vec3.atCenterOf(board()).add(2, 2.2, 7), board().above(2)));
        settle();
        shot(60, "gente-1-quadro");
        step(1, () -> {
            var minecraft = Minecraft.getInstance();
            BlockPos board = board();
            minecraft.player.connection.sendCommand("tp @s " + (board.getX() + 0.5) + " " + (board.getY() + 1) + " " + (board.getZ() + 3.5) + " 180 -10");
        });
        step(20, () -> Minecraft.getInstance().gameMode.useItemOn(Minecraft.getInstance().player, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(board().above(2)), net.minecraft.core.Direction.SOUTH, board().above(2), false)));
        shot(20, "gente-2-noticias");
        step(1, () -> Minecraft.getInstance().setScreen(null));
        String[] ids = java.util.stream.Stream.concat(java.util.Arrays.stream(dev.minesla.rpg.kingdom.adventure.Hero.values()).map(each -> "aventureiro " + each.id()),
                java.util.Arrays.stream(dev.minesla.rpg.kingdom.adventure.Outlaw.values()).map(each -> "procurado " + each.id())).toArray(String[]::new);
        command(1, "difficulty normal");
        for (int from = 0; from < ids.length; from += 8) {
            int first = from;
            step(5, () -> parade(ids, first, board().offset(0, 1, 22)));
            shot(15, "gente-3-" + (char) ('a' + from / 8));
        }
        command(5, "minesla aventureiro pipa");
        step(20, () -> hero("", ""));
        shot(20, "gente-4-conversa");
        step(1, () -> hero("trade", ""));
        shot(15, "gente-5-achados");
        step(1, () -> hero("dungeon", ""));
        shot(15, "gente-6-dungeon");
        step(1, () -> hero("favor", ""));
        shot(15, "gente-7-favor");
        step(1, () -> hero("hire", ""));
        shot(15, "gente-8-contrato");
        step(1, () -> Minecraft.getInstance().setScreen(null));
        command(1, "difficulty normal");
        command(1, "minesla aventureiro otto");
        command(5, "gamemode survival");
        command(1, "effect give @s resistance infinite 4 true");
        command(1, "effect give @s slow_falling 60 0 true");
        command(1, "effect give @s strength infinite 9 true");
        look(1, () -> SmokeClient.show(true));
        step(10, () -> hero("duel", ""));
        for (int i = 0; i < 12; i++) {
            step(1, () -> face());
            shot(12, "duelo-" + (char) ('a' + i));
        }
        command(1, "gamemode creative");
        command(1, "minesla procurado incendio");
        command(5, "gamemode survival");
        for (int i = 0; i < 14; i++) {
            step(1, () -> face());
            shot(12, "procurado-" + (char) ('a' + i));
        }
    }

    /** Um aventureiro no meio do caminho, visto de perto; os caçadores de recompensa; e todos no Atlas. */
    private static void road(boolean onlyHunters) {
        command(1, "gamemode creative");
        command(1, "time set 1000");
        command(1, "difficulty normal");
        step(260, () -> travelers(true));
        if (!onlyHunters) {
        step(30, () -> near(0));
        settle();
        step(1, () -> near(0));
        settle();
        step(1, () -> near(0));
        step(40, () -> { });
        for (int i = 0; i < 8; i++) {
            step(1, () -> {
                face();
                travelers(false);
            });
            shot(50, "estrada-1-" + (char) ('a' + i));
        }
        }
        command(1, "minesla nivel @s 60");
        command(1, "minesla reputacao nevaria @s -250");
        command(1, "gamemode survival");
        command(1, "effect give @s resistance infinite 4 true");
        command(1, "minesla cacadores");
        look(1, () -> SmokeClient.show(true));
        for (int i = 0; i < 12; i++) {
            step(1, () -> face());
            shot(i == 0 ? 285 : 22, "estrada-2-" + (char) ('a' + i));
        }
        step(1, () -> {
            Minecraft.getInstance().options.keyUp.setDown(false);
            var server = Minecraft.getInstance().getSingleplayerServer();
            server.submit(() -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                for (var hero : dev.minesla.rpg.kingdom.adventure.Hero.values()) {
                    dev.minesla.rpg.kingdom.fame.Reputation.feat(player, "met:" + hero.id(), 1);
                }
            }).join();
        });
        step(60, () -> System.out.println("[reino] marcas: " + dev.minesla.rpg.client.atlas.AtlasMarkers.in(net.minecraft.world.level.Level.OVERWORLD).size()));
        step(1, () -> Minecraft.getInstance().setScreen(new dev.minesla.rpg.client.atlas.AtlasScreen()));
        shot(30, "estrada-3-atlas");
        step(1, () -> {
            for (int i = 0; i < 4; i++) {
                Minecraft.getInstance().screen.mouseScrolled(640, 360, 0, -1);
            }
        });
        shot(40, "estrada-4-atlas");
    }

    private static void travelers(boolean all) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.submit(() -> {
            var data = dev.minesla.rpg.kingdom.adventure.AdventureData.of(server.overworld());
            for (var hero : dev.minesla.rpg.kingdom.adventure.Hero.values()) {
                var state = data.hero(hero);
                if (all || dev.minesla.rpg.kingdom.adventure.Adventures.active(hero) != null) {
                    System.out.printf(Locale.ROOT, "[reino] %s: %s em %.0f, %.0f, a %.0f do objetivo%s%n", hero, state.task(), state.x(), state.z(), state.distance(),
                            dev.minesla.rpg.kingdom.adventure.Adventures.active(hero) != null ? " (criatura)" : "");
                }
            }
            data.news().forEach(news -> {
                if (all) {
                    System.out.println("[reino] noticia: " + news.text().getString());
                }
            });
        }).join();
    }

    /** Vai para perto de quem está andando fora das cidades. */
    private static void near(int skip) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        var state = server.submit(() -> {
            var data = dev.minesla.rpg.kingdom.adventure.AdventureData.of(server.overworld());
            return java.util.Arrays.stream(dev.minesla.rpg.kingdom.adventure.Hero.values()).map(data::hero)
                    .filter(each -> each.task() == dev.minesla.rpg.kingdom.adventure.Journeyer.Task.HEADING && each.distance() > 300
                            && KingdomMap.sites(server.overworld()).stream().allMatch(site -> site.distance((int) each.x(), (int) each.z()) > 60)).skip(skip).findFirst();
        }).join();
        if (state.isEmpty()) {
            System.out.println("[reino] ninguem na estrada");
            return;
        }
        Minecraft.getInstance().player.connection.sendCommand(String.format(Locale.ROOT, "spreadplayers %.0f %.0f 0 12 false @s", state.get().x(), state.get().z()));
    }

    private static BlockPos board() {
        return CityPlan.of(sites.getFirst()).newsBoard();
    }

    /** Oito pessoas em fila, paradas. */
    /** Os aventureiros e procurados de perto, de frente e de costas. */
    private static void wardrobe() {
        command(1, "gamemode creative");
        command(1, "time set 4000");
        command(1, "difficulty normal");
        look(1, () -> SmokeClient.view(Vec3.atBottomCenterOf(board().offset(0, 2, 16)), board().offset(0, 1, 22)));
        settle();
        String[] ids = java.util.stream.Stream.concat(java.util.Arrays.stream(dev.minesla.rpg.kingdom.adventure.Hero.values()).map(each -> "aventureiro " + each.id()),
                java.util.Arrays.stream(dev.minesla.rpg.kingdom.adventure.Outlaw.values()).map(each -> "procurado " + each.id())).toArray(String[]::new);
        for (int from = 0; from < ids.length; from += 5) {
            int first = from;
            for (float yaw : new float[] {180, 145, 20}) {
                step(4, () -> lineup(ids, first, 5, board().offset(0, 1, 22), yaw));
                shot(12, "roupa-" + (char) ('a' + from / 5) + "-" + (int) yaw);
            }
        }
        step(4, () -> lineup(ids, 0, 20, board().offset(0, 1, 22), 180));
        shot(15, "roupa-todos");
        // As capas em movimento: o passo é posto à mão no cliente, para a câmera não precisar seguir ninguém.
        step(4, () -> lineup(ids, 15, 5, board().offset(0, 1, 22), 60));
        for (int frame = 0; frame < 40; frame++) {
            step(1, () -> Minecraft.getInstance().level.getEntitiesOfClass(dev.minesla.rpg.kingdom.adventure.Fighter.class,
                    Minecraft.getInstance().player.getBoundingBox().inflate(12)).forEach(person -> person.walkAnimation.update(0.9F, 0.6F)));
            if (frame > 30 && frame % 2 == 0) {
                shot(0, "roupa-andando-" + frame);
            }
        }
    }

    private static void lineup(String[] ids, int from, int count, BlockPos stage, float yaw) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.submit(() -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            for (var old : player.serverLevel().getEntitiesOfClass(dev.minesla.rpg.kingdom.adventure.Fighter.class, player.getBoundingBox().inflate(60))) {
                old.discard();
            }
            for (int i = from; i < Math.min(ids.length, from + count); i++) {
                String id = ids[i].split(" ")[1];
                var person = ids[i].startsWith("a") ? dev.minesla.rpg.kingdom.adventure.Adventures.call(player, dev.minesla.rpg.kingdom.adventure.Hero.byId(id))
                        : dev.minesla.rpg.kingdom.adventure.Adventures.call(player, dev.minesla.rpg.kingdom.adventure.Outlaw.byId(id));
                int place = i - from;
                person.setNoAi(true);
                person.moveTo(stage.getX() + 0.5 + (Math.min(count, 10) / 2.0 - 0.5 - place % 10) * 1.4, stage.getY() + place / 10 * 1.1, stage.getZ() + place / 10 * 2, yaw, 0);
                person.setNoGravity(true);
                person.setCustomName(null);
                person.setYHeadRot(yaw);
                person.setYBodyRot(yaw);
            }
        }).join();
        double back = count > 5 ? 8.5 : 4.2;
        SmokeClient.view(new Vec3(stage.getX() + 0.5, stage.getY() + (count > 5 ? 2.4 : 1.7), stage.getZ() + 0.5 - back), stage.above(1));
    }

    private static void parade(String[] ids, int from, BlockPos stage) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.submit(() -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            for (var old : player.serverLevel().getEntitiesOfClass(dev.minesla.rpg.kingdom.adventure.Fighter.class, player.getBoundingBox().inflate(60))) {
                old.discard();
            }
            for (int i = from; i < Math.min(ids.length, from + 8); i++) {
                String id = ids[i].split(" ")[1];
                var person = ids[i].startsWith("a") ? dev.minesla.rpg.kingdom.adventure.Adventures.call(player, dev.minesla.rpg.kingdom.adventure.Hero.byId(id))
                        : dev.minesla.rpg.kingdom.adventure.Adventures.call(player, dev.minesla.rpg.kingdom.adventure.Outlaw.byId(id));
                person.setNoAi(true);
                person.moveTo(stage.getX() + (i - from) * 1.5 - 5.2, stage.getY(), stage.getZ(), 180, 0);
                person.setYHeadRot(180);
                person.setYBodyRot(180);
            }
        }).join();
        SmokeClient.view(new Vec3(stage.getX(), stage.getY() + 1.8, stage.getZ() - 6.5), stage.above());
    }

    private static dev.minesla.rpg.kingdom.adventure.Fighter nearest() {
        var minecraft = Minecraft.getInstance();
        return minecraft.level.getEntitiesOfClass(dev.minesla.rpg.kingdom.adventure.Fighter.class, minecraft.player.getBoundingBox().inflate(30)).stream()
                .filter(person -> !person.isNoAi()).min(java.util.Comparator.comparingDouble(minecraft.player::distanceToSqr)).orElse(null);
    }

    private static void face() {
        var person = nearest();
        if (person != null) {
            Minecraft.getInstance().player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, person.getEyePosition());
        }
    }

    private static void hero(String action, String detail) {
        var minecraft = Minecraft.getInstance();
        var person = nearest();
        if (person == null) {
            System.out.println("[reino] nenhum aventureiro por perto");
        } else if (action.isEmpty()) {
            face();
            minecraft.gameMode.interact(minecraft.player, person, net.minecraft.world.InteractionHand.MAIN_HAND);
        } else {
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(new dev.minesla.rpg.network.KingdomActionPayload(person.getId(), action, detail, 1));
        }
    }

    /** Negócio, troca, uma briga começada pelo jogador e a rendição. */
    private static void quarrel() {
        command(1, "gamemode survival");
        command(1, "minesla nivel @s 60");
        command(1, "minesla coroas @s 5230");
        command(1, "time set 4000");
        command(1, "difficulty normal");
        command(1, "give @s minecraft:diamond_sword");
        command(1, "give @s minesla:voidite_war_chestplate");
        command(1, "give @s minecraft:diamond 20");
        command(1, "effect give @s resistance infinite 4 true");
        command(1, "effect give @s slow_falling 60 0 true");
        command(1, "effect give @s strength infinite 9 true");
        look(1, () -> SmokeClient.show(true));
        step(1, () -> net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) ->
                System.out.println("[dano] " + event.getEntity().getName().getString() + " " + event.getNewDamage() + " " + event.getSource().getMsgId()
                        + " de " + event.getSource().getEntity() + " em " + event.getEntity().blockPosition())));
        look(1, () -> {
            BlockPos far = sites.getFirst().center().offset(0, 0, 900);
            SmokeClient.view(new Vec3(far.getX(), 200, far.getZ()), far);
        });
        settle();
        // Longe dos guardas da cidade.
        step(1, () -> {
            BlockPos far = sites.getFirst().center().offset(0, 0, 900);
            Minecraft.getInstance().player.connection.sendCommand("spreadplayers " + far.getX() + " " + far.getZ() + " 1 20 false @s");
        });
        settle();
        command(20, "minesla aventureiro magnus");
        step(1, () -> SmokeClient.show(true));
        step(5, () -> face());
        step(20, () -> hero("", ""));
        shot(40, "briga-1-conversa");
        step(1, () -> hero("trade", ""));
        shot(20, "briga-2-bolsa");
        step(1, () -> Minecraft.getInstance().setScreen(null));
        step(20, () -> { });
        boolean[] yielded = {false};
        for (int i = 0; i < 46; i++) {
            int now = i;
            step(1, () -> face());
            step(1, () -> {
                var minecraft = Minecraft.getInstance();
                var person = nearest();
                yielded[0] |= person != null && person.gesture() == dev.minesla.rpg.kingdom.people.Gesture.BOW;
                minecraft.options.keyUp.setDown(!yielded[0] && person != null && minecraft.player.distanceTo(person) > 2.6);
                if (person != null && minecraft.player.distanceTo(person) < 3.4 && !yielded[0]) {
                    minecraft.gameMode.attack(minecraft.player, person);
                    minecraft.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                }
                if (person != null) {
                    System.out.println("[briga] " + now + " vida " + person.getHealth() + "/" + person.getMaxHealth() + " dist " + minecraft.player.distanceTo(person) + " pose " + person.gesture() + " mao " + person.getOffhandItem());
                }
            });
            shot(12, "briga-3-" + (char) ('a' + now / 26) + (char) ('a' + now % 26));
        }
        step(1, () -> {
        });
        step(60, () -> { });
        step(5, () -> face());
        shot(20, "briga-4-rendido");
        step(20, () -> hero("", ""));
        shot(40, "briga-5-decisao");
        step(1, () -> hero("spare", ""));
        shot(20, "briga-6-poupado");
        step(20, () -> { });
        step(20, () -> hero("", ""));
        shot(40, "briga-7-depois");
        step(1, () -> Minecraft.getInstance().setScreen(null));
        command(1, "minesla reputacao nevaria @s 900");
        command(1, "minesla guilda @s 9000");
        command(1, "minesla nivel @s 300");
        step(5, () -> net.neoforged.neoforge.network.PacketDistributor.sendToServer(new dev.minesla.rpg.network.KingdomActionPayload(0, "title", "nevaria_lord", 1)));
        step(5, () -> net.neoforged.neoforge.network.PacketDistributor.sendToServer(new dev.minesla.rpg.network.KingdomActionPayload(0, "title", "nevaria_knight", 1)));
        step(1, () -> Minecraft.getInstance().setScreen(new dev.minesla.rpg.client.kingdom.TitleScreen(null)));
        shot(10, "briga-8-titulos");
        step(1, () -> Minecraft.getInstance().setScreen(new dev.minesla.rpg.client.StatusScreen()));
        shot(10, "briga-9-status");
    }

    /** Só as caixas de conversa: rei, balcão da guilda, morador e aventureiro. */
    private static void talks() {
        command(1, "gamemode survival");
        command(1, "minesla nivel @s 60");
        command(1, "minesla coroas @s 5230");
        command(1, "minesla guilda @s 120");
        command(1, "time set 4000");
        command(5, "minesla reputacao " + country.id() + " @s 320");
        look(1, () -> SmokeClient.show(true));
        look(1, () -> meet(Job.RULER));
        settle();
        look(1, () -> meet(Job.RULER));
        step(60, () -> talk(Job.RULER));
        shot(50, "conversa-rei-1");
        step(1, () -> act(Job.RULER, "topic", "0"));
        shot(50, "conversa-rei-2");
        step(1, () -> Minecraft.getInstance().setScreen(null));
        look(1, () -> meet(Job.CLERK));
        settle();
        step(60, () -> talk(Job.CLERK));
        shot(20, "conversa-guilda");
        step(1, () -> press(2));
        shot(10, "conversa-guilda-loja");
        step(1, () -> Minecraft.getInstance().setScreen(null));
        look(1, () -> stand(sites.getFirst().center().offset(-14, 0, 10), sites.getFirst().center()));
        settle();
        step(120, () -> { });
        for (int i = 0; i < 3; i++) {
            step(4, () -> chat(false));
            step(6, () -> chat(true));
            shot(12, "conversa-morador-" + i);
        }
        look(1, () -> SmokeClient.view(Vec3.atCenterOf(board()).add(2, 0.7, 7), board().above(1)));
        settle();
        command(5, "minesla aventureiro pipa");
        step(20, () -> hero("", ""));
        shot(50, "conversa-aventureiro-1");
        step(1, () -> hero("doing", ""));
        shot(50, "conversa-aventureiro-2");
    }

    /** Chega perto de um morador sem balcão e fala com ele. */
    private static void chat(boolean speak) {
        var minecraft = Minecraft.getInstance();
        minecraft.level.getEntitiesOfClass(Citizen.class, minecraft.player.getBoundingBox().inflate(40)).stream()
                .filter(person -> java.util.stream.Stream.of(Job.SMITH, Job.FARMER, Job.MINER, Job.MAGE, Job.HUNTER, Job.NOBLE).anyMatch(job -> person.skin().contains(job.id())))
                .min(java.util.Comparator.comparingDouble(minecraft.player::distanceToSqr)).ifPresentOrElse(person -> {
                    if (speak) {
                        minecraft.gameMode.interact(minecraft.player, person, net.minecraft.world.InteractionHand.MAIN_HAND);
                    } else {
                        SmokeClient.view(person.position().add(person.getLookAngle().multiply(1, 0, 1).normalize().scale(3)).add(0, 1.62, 0), person.blockPosition().above(1));
                    }
                }, () -> System.out.println("[reino] nenhum morador por perto"));
    }

    /** A capital em um meio-dia de tempo aberto: o portão, a praça, uma rua e o castelo. */
    private static void album() {
        long day = 0;
        while (dev.minesla.rpg.kingdom.world.Weather.clouds(country, day * 24000 + 6100) > 0 && country != Country.UMBRALIA && day < 200) {
            day++;
        }
        command(1, "time set " + (day * 24000 + 6100));
        int up = country == Country.UMBRALIA ? 14 : 34;
        look(1, () -> {
            Site site = sites.getFirst();
            int gate = site.y() + net.minecraft.util.Mth.floor(CityPlan.of(site).height(site.size() / 2, site.size() - 1));
            SmokeClient.view(new Vec3(site.x() + 38, gate + up, site.z() + site.size() / 2.0 + 62), new BlockPos(site.x(), gate + 8, site.z() + site.size() / 2 - 10));
        });
        settle();
        shot(100, "foto-1-portao");
        look(1, () -> {
            Site site = sites.getFirst();
            SmokeClient.view(new Vec3(site.x() - 48, site.y() + up, site.z() + 44), new BlockPos(site.x(), site.y() + 4, site.z()));
        });
        settle();
        shot(60, "foto-2-praca");
        look(1, () -> street(sites.getFirst()));
        settle();
        shot(60, "foto-3-rua");
        look(1, () -> landmark(sites.getFirst(), Landmark.CASTLE));
        settle();
        shot(60, "foto-4-castelo");
    }

    /** Estelária sem os títulos, com a guarda atrás, e depois com eles, com a cena da primeira entrada. */
    /** Os portais da praça de Cindária: entra pelo mundo normal, escolhe cada reino, acha a praça ocupada e volta ao portal de casa. */
    private static void gateway(boolean quick) {
        look(1, () -> SmokeClient.show(true));
        command(1, "gamemode creative");
        command(60, "execute in minecraft:overworld run tp @s 40 200 40");
        command(5, "fill 38 199 38 42 199 42 minecraft:obsidian");
        command(5, "fill 40 200 41 41 202 41 minecraft:nether_portal[axis=x]");
        command(5, "tp @s 40.5 200 41.5");
        step(100, () -> where("chegada pelo portal"));
        settle();
        List<String> order = List.of("nevaria", "trovalia", "solaria", "umbralia", "home");
        List<String> picks = quick ? List.of("nevaria", "nevaria", "home") : List.of("nevaria", "nevaria", "trovalia", "solaria", "umbralia", "home");
        for (int i = 0; i < picks.size(); i++) {
            int row = order.indexOf(picks.get(i));
            String pick = (i + 1) + "-" + picks.get(i);
            step(20, () -> {
                BlockPos at = dev.minesla.rpg.kingdom.city.Plazas.netherArrival(sites.getFirst());
                Minecraft.getInstance().player.connection.sendCommand("execute in minecraft:the_nether run tp @s " + (at.getX() - 2.5) + " " + at.getY() + " " + (at.getZ() + 0.5));
            });
            SmokeClient.until(() -> Minecraft.getInstance().screen instanceof dev.minesla.rpg.client.kingdom.GatewayScreen);
            step(60, () -> System.out.println("[portal] tela aberta depois de 3 s: " + (Minecraft.getInstance().screen instanceof dev.minesla.rpg.client.kingdom.GatewayScreen)));
            if (i == 0) {
                shot(5, "portal-0-tela");
                step(1, () -> Minecraft.getInstance().screen.onClose());
                step(60, () -> System.out.println("[portal] fechada, nao reabre: " + (Minecraft.getInstance().screen == null)));
                command(1, "tp @s ~8 ~ ~");
                command(30, "tp @s ~-8 ~ ~");
                step(30, () -> System.out.println("[portal] reabre ao entrar de novo: " + (Minecraft.getInstance().screen != null)));
            }
            step(5, () -> {
                var screen = Minecraft.getInstance().screen;
                screen.mouseClicked(screen.width / 2.0, screen.height / 2.0 - (38 + 8 + 5 * 24) / 2 + 38 + row * 24 + 10, 0);
            });
            settle();
            step(20, () -> where(pick));
            shot(10, "portal-" + pick);
            if (i == 0) {
                // Um jogador construiu bem no meio da praça.
                command(5, "fill ~-1 ~ ~-1 ~1 ~3 ~1 minecraft:stone");
            }
        }
    }

    private static void where(String what) {
        var player = Minecraft.getInstance().player;
        String capital = KingdomMap.sites(Minecraft.getInstance().getSingleplayerServer().overworld()).stream().filter(Site::isCapital)
                .filter(site -> site.distance(player.getBlockX(), player.getBlockZ()) == 0)
                .map(site -> site.key() + " a " + (int) Math.hypot(player.getX() - site.x(), player.getZ() - site.z()) + " do centro").findFirst().orElse("fora das capitais");
        System.out.println("[portal] " + what + ": " + player.level().dimension().location() + " " + player.position() + " " + capital
                + ", preso: " + !player.level().noCollision(player) + ", no chao: " + player.onGround());
    }

    private static void gate() {
        command(1, "gamemode survival");
        command(1, "minesla nivel @s 60");
        look(1, () -> SmokeClient.show(true));
        look(1, () -> eye(0, 2.7, 585, 0, 3, 500));
        settle();
        shot(60, "portao-1-aviso");
        command(1, "difficulty normal");
        look(1, () -> eye(0, 2.7, 545, 0, 3, 500));
        for (int i = 0; i < 4; i++) {
            shot(30, "portao-2-perseguido-" + (char) ('a' + i));
        }
        step(1, () -> System.out.println("[reino] vida depois de perseguido: " + Minecraft.getInstance().player.getHealth()));
        step(60, () -> {
            if (Minecraft.getInstance().player.isDeadOrDying()) {
                Minecraft.getInstance().player.respawn();
                Minecraft.getInstance().setScreen(null);
            }
        });
        // Sair do End ou morrer encerra a perseguição.
        command(20, "gamemode creative");
        command(60, "execute in minecraft:overworld run tp @s 0 200 0");
        command(1, "minesla reputacao nevaria @s 320");
        command(5, "minesla reputacao cindaria @s 320");
        command(60, "execute in minecraft:the_end run tp @s 0 100 620");
        look(1, () -> eye(0, 2.7, 585, 0, 3, 500));
        settle();
        command(20, "gamemode survival");
        look(1, () -> eye(0, 2.7, 550, 0, 3, 500));
        for (int i = 0; i < 14; i++) {
            shot(15, "portao-3-cena-" + (char) ('a' + i));
        }
        step(1, () -> System.out.println("[reino] depois da cena: " + Minecraft.getInstance().player.position()));
    }

    /** Os reis de fora, o ovo, o conserto, o encantamento, os títulos e o Atlas. */
    private static void services() {
        String id = country.id();
        for (Country other : new Country[] {Country.NEVARIA, Country.TROVALIA}) {
            command(1, "minesla reputacao " + other.id() + " @s 320");
        }
        command(1, "minesla coroas @s 5230");
        command(5, "minesla reputacao " + id + " @s 710");
        command(1, "gamemode survival");
        look(1, () -> SmokeClient.show(true));
        look(1, () -> meet(Job.RULER));
        settle();
        look(1, () -> meet(Job.RULER));
        shot(60, "alem-1-trono");
        step(1, () -> talk(Job.RULER));
        shot(20, "alem-2-conversa");
        if (country == Country.ESTELARIA) {
            step(1, () -> act(Job.RULER, "egg", ""));
            for (int i = 0; i < 9; i++) {
                shot(15, "alem-3-ovo-" + (char) ('a' + i));
            }
        }
        step(60, () -> Minecraft.getInstance().setScreen(null));
        command(1, "give @s minecraft:netherite_sword[damage=900" + (country == Country.CINDARIA ? ",enchantments={levels:{\"minecraft:sharpness\":5}}]" : "]"));
        look(1, () -> counter());
        settle();
        look(1, () -> counter());
        step(40, () -> talk(Job.SHOPKEEPER));
        shot(20, "alem-4-servicos");
        step(1, () -> act(Job.SHOPKEEPER, country == Country.CINDARIA ? "improve" : "enchant", ""));
        shot(20, "alem-5-feito");
        step(1, () -> act(Job.SHOPKEEPER, "shop", ""));
        shot(20, "alem-6-loja");
        step(1, () -> Minecraft.getInstance().setScreen(new dev.minesla.rpg.client.kingdom.TitleScreen(null)));
        shot(10, "alem-7-titulos");
        step(1, () -> Minecraft.getInstance().setScreen(new dev.minesla.rpg.client.atlas.AtlasScreen()));
        shot(40, "alem-8-atlas");
    }

    private static void counter() {
        dev.minesla.rpg.kingdom.city.ShopKind kind = country == Country.CINDARIA ? dev.minesla.rpg.kingdom.city.ShopKind.WEAPONS : dev.minesla.rpg.kingdom.city.ShopKind.MAGIC;
        Resident person = Residents.of(sites.getFirst()).stream().filter(each -> each.shop() == kind).findFirst().orElseThrow();
        Vec3 front = Vec3.atBottomCenterOf(person.work()).add(Vec3.atLowerCornerOf(person.facing().getNormal()).scale(2.6));
        SmokeClient.view(front.add(0, 1.62, 0), person.work().above());
    }

    private static void court() {
        String id = country.id();
        command(1, "gamemode survival");
        command(1, "minesla nivel @s 60");
        command(1, "time set 4000");
        command(5, "minesla reputacao " + id + " @s 710");
        look(1, () -> SmokeClient.show(true));
        look(1, () -> meet(Job.RULER));
        settle();
        look(1, () -> meet(Job.RULER));
        shot(60, "corte-1-" + id + "-trono");
        step(1, () -> talk(Job.RULER));
        shot(20, "corte-2-conversa");
        step(1, () -> act(Job.RULER, "topic", "0"));
        shot(15, "corte-3-assunto");
        step(1, () -> act(Job.RULER, "ask", ""));
        shot(15, "corte-4-pergunta");
        step(1, () -> act(Job.RULER, "knight", ""));
        for (int i = 0; i < 12; i++) {
            shot(15, "cavaleiro-" + (char) ('a' + i));
        }
        step(40, () -> scene());
        for (int i = 0; i < 9; i++) {
            shot(15, "entrega-" + (char) ('a' + i));
        }
        step(40, () -> act(Job.RULER, "house", ""));
        shot(15, "corte-5-casa");
        step(1, () -> Minecraft.getInstance().setScreen(new dev.minesla.rpg.client.kingdom.TitleScreen(null)));
        shot(10, "corte-6-titulos");
        step(1, () -> Minecraft.getInstance().setScreen(null));
        look(1, () -> meet(Job.EMISSARY));
        settle();
        look(1, () -> meet(Job.EMISSARY));
        shot(60, "corte-7-emissario");
        command(1, "minesla reputacao " + id + " @s -900");
        step(10, () -> talk(Job.EMISSARY));
        shot(20, "corte-8-multa");
        step(1, () -> Minecraft.getInstance().setScreen(null));
        look(1, () -> stand(sites.getFirst().center().offset(-14, 0, 10), sites.getFirst().center()));
        settle();
        shot(100, "corte-9-procurado");
    }

    private static void act(Job job, String action, String detail) {
        var minecraft = Minecraft.getInstance();
        minecraft.level.getEntitiesOfClass(Citizen.class, minecraft.player.getBoundingBox().inflate(9)).stream()
                .filter(person -> person.skin().contains(job.id())).findFirst().ifPresent(person ->
                        net.neoforged.neoforge.network.PacketDistributor.sendToServer(
                                new dev.minesla.rpg.network.KingdomActionPayload(person.getId(), action, detail, 1)));
    }

    /** Pula para a última entrega da história, a que termina com o presente. */
    private static void scene() {
        var server = Minecraft.getInstance().getSingleplayerServer();
        String id = dev.minesla.rpg.kingdom.court.Court.story(country, 5);
        server.submit(() -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            var def = dev.minesla.rpg.kingdom.guild.QuestDef.get(id);
            dev.minesla.rpg.kingdom.fame.Reputation.feat(player, "story:" + country.id(), 4);
            dev.minesla.rpg.kingdom.Journey.change(player, before -> before.with(new dev.minesla.rpg.kingdom.guild.Quest(id, def.type(), 4,
                    sites.getFirst().key() + ":0", false, 0, 0, "", 1, 1, 10, 10, 0)));
        }).join();
        act(Job.RULER, "deliver", "");
    }

    private static void stand(BlockPos at, BlockPos toward) {
        SmokeClient.view(Vec3.atBottomCenterOf(CityPlan.of(sites.getFirst()).streetAt(at.getX(), at.getZ())).add(0, 1.7, 0), toward.above(2));
    }

    private static void meet(Job job) {
        Resident person = Residents.of(sites.getFirst()).stream().filter(each -> each.job() == job).findFirst().orElseThrow();
        Vec3 front = Vec3.atBottomCenterOf(person.work()).add(Vec3.atLowerCornerOf(person.facing().getNormal()).scale(2.6));
        SmokeClient.view(front.add(0, 1.62, 0), person.work().above());
    }

    private static void talk(Job job) {
        var minecraft = Minecraft.getInstance();
        minecraft.level.getEntitiesOfClass(Citizen.class, minecraft.player.getBoundingBox().inflate(9)).stream()
                .filter(person -> person.skin().contains(job.id())).findFirst().ifPresentOrElse(
                        person -> minecraft.gameMode.interact(minecraft.player, person, net.minecraft.world.InteractionHand.MAIN_HAND),
                        () -> System.out.println("[reino] ninguem para conversar: " + job));
    }

    /** Coloca uma missão de cenário em campo aberto e leva a câmera até lá. */
    private static void quest(String id) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        Site home = sites.get(5);
        BlockPos at = server.submit(() -> {
            var level = server.overworld();
            BlockPos spot = KingdomMap.of(level).wild(level, home, home.size() / 2 + 220, net.minecraft.util.RandomSource.create(id.hashCode()));
            var def = dev.minesla.rpg.kingdom.guild.QuestDef.get(id);
            int needed = Math.max(1, def.foes().stream().mapToInt(foe -> foe.count()).sum());
            var quest = new dev.minesla.rpg.kingdom.guild.Quest(id, def.type(), 0, home.key() + ":0", true, spot.getX(), spot.getZ(), home.key(), 0,
                    needed, 1, 1, 0);
            dev.minesla.rpg.kingdom.Journey.change(server.getPlayerList().getPlayers().getFirst(), before -> before.with(quest));
            return spot;
        }).join();
        BlockPos ground = server.submit(() -> server.overworld().getChunk(at).getLevel() == null ? at : new BlockPos(at.getX(),
                server.overworld().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()), at.getZ())).join();
        SmokeClient.view(Vec3.atBottomCenterOf(ground).add(11, 7, 11), ground);
    }

    private static void above(String id) {
        var minecraft = Minecraft.getInstance();
        var quest = dev.minesla.rpg.kingdom.Journey.get(minecraft.player).quests().stream().filter(each -> each.id().equals(id)).findFirst().orElseThrow();
        int y = minecraft.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, quest.x(), quest.z());
        SmokeClient.view(new Vec3(quest.x() + 6, y + 8, quest.z() + 6), new BlockPos(quest.x(), y, quest.z()));
    }

    private static void press(int button) {
        var screen = Minecraft.getInstance().screen;
        if (screen != null && button < screen.children().size() && screen.children().get(button) instanceof UiButton widget) {
            widget.onPress();
        }
    }

    private static void ride() {
        var minecraft = Minecraft.getInstance();
        minecraft.setScreen(null);
        var server = minecraft.getSingleplayerServer();
        server.execute(() -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            player.setData(dev.minesla.rpg.registry.ModAttachments.DISCOVERIES, player.getData(dev.minesla.rpg.registry.ModAttachments.DISCOVERIES)
                    .with(dev.minesla.rpg.kingdom.atlas.Discoveries.City.of(sites.get(5))));
            player.serverLevel().getEntitiesOfClass(Citizen.class, player.getBoundingBox().inflate(9)).stream()
                    .filter(person -> person.resident().job() == Job.COACHMAN).findFirst()
                    .ifPresent(driver -> dev.minesla.rpg.kingdom.travel.Travel.ride(player, driver, sites.get(5).key() + ":0"));
        });
    }

    /** A sede da guilda na praça central: de onde {@code /minesla cidade 0} deixa o jogador, a fachada, o alto e o balcão. */
    private static void guildhall() {
        command(1, "time set 8000");
        command(1, "gamemode spectator");
        command(1, "minesla cidade 0");
        settle();
        step(1, () -> {
            CityPlan plan = CityPlan.of(sites.getFirst());
            Lot lot = plan.lots().stream().filter(each -> each.landmark() == Landmark.GUILD_HQ).findFirst().orElseThrow();
            BlockPos door = lot.at(plan, lot.width() / 2, 1, 0);
            var player = Minecraft.getInstance().player;
            System.out.printf("[guilda] chegada %s olhando %s; porta %s, virada para %s%n", player.blockPosition().toShortString(), player.getDirection(),
                    door.toShortString(), lot.facing());
        });
        shot(60, "guilda-0-chegada");
        look(1, () -> {
            CityPlan plan = CityPlan.of(sites.getFirst());
            Lot lot = plan.lots().stream().filter(each -> each.landmark() == Landmark.GUILD_HQ).findFirst().orElseThrow();
            SmokeClient.view(Minecraft.getInstance().player.getEyePosition(), lot.at(plan, lot.width() / 2, 10, 0));
        });
        shot(40, "guilda-1-chegada-virado");
        inside("guilda-2-fachada", Landmark.GUILD_HQ, null, 19, 5, -26, 19, 9, 4);
        inside("guilda-3-lado", Landmark.GUILD_HQ, null, -8, 9, -26, 19, 8, 4);
        inside("guilda-4-alto", Landmark.GUILD_HQ, null, 19, 48, -58, 19, 4, 4);
        inside("guilda-5-dentro", Landmark.GUILD_HQ, null, 19, 3.2, 10, 19, 2, 30);
        inside("guilda-6-mestre", Landmark.GUILD_HQ, null, 19, 2.8, 23, 19, 2, 30);
        inside("guilda-7-quadro", Landmark.GUILD_HQ, null, 21, 2.8, 9, 24, 2, 3);
    }

    /** Placas da praça, de um portão, de uma esquina e do caminho do castelo; as de uma cidade menor; e o Atlas de perto. */
    private static void signs() {
        command(1, "time set 4000");
        step(1, () -> {
            for (Site site : sites) {
                Signposts.of(CityPlan.of(site)).posts().forEach(post -> System.out.printf("[placa] %s em %d %d: %s%n", site.key(),
                        site.minX() + post.u(), site.minZ() + post.v(), post.ways().entrySet().stream().map(way -> way.getKey().key() + " " + way.getValue()).toList()));
            }
        });
        sign(0, "praca", 0);
        sign(0, "praca-longe", 2);
        sign(0, "esquina", 5);
        sign(0, "fim-1", -1);
        sign(0, "fim-2", -2);
        sign(0, "fim-3", -3);
        if (country.isLand()) {
            sign(2, "cidade", 0);
            sign(2, "cidade-portao", -1);
        }
        for (double scale : new double[] {4, 1.2}) {
            step(1, () -> {
                AtlasScreen atlas = new AtlasScreen();
                Minecraft.getInstance().setScreen(atlas);
                atlas.show(country.dimension, sites.getFirst().x() + 30, sites.getFirst().z() - (scale < 2 ? 130 : 0), scale);
            });
            shot(30, "placa-" + country.id() + "-atlas-" + (scale < 2 ? "perto" : "cidade"));
        }
        step(1, () -> Minecraft.getInstance().setScreen(null));
    }

    /** @param index a posição do poste na lista; negativa conta do fim */
    private static void sign(int city, String name, int index) {
        look(1, () -> {
            Site site = sites.get(city);
            CityPlan plan = CityPlan.of(site);
            var posts = Signposts.of(plan).posts();
            Signposts.Post post = posts.get(Math.floorMod(index, posts.size()));
            Direction side = Direction.Plane.HORIZONTAL.stream().filter(face -> {
                CityPlan.Ground kind = plan.ground(post.u() + face.getStepX() * 5, post.v() + face.getStepZ() * 5);
                return kind == CityPlan.Ground.STREET || kind == CityPlan.Ground.AVENUE || kind == CityPlan.Ground.PLAZA;
            }).findFirst().orElse(Direction.SOUTH);
            BlockPos foot = new BlockPos(site.minX() + post.u(), site.y() + (int) Math.floor(plan.height(post.u(), post.v())), site.minZ() + post.v());
            double away = name.endsWith("longe") ? 9 : 3.2;
            SmokeClient.view(Vec3.atBottomCenterOf(foot).add(side.getStepX() * away + side.getStepZ() * 0.9, 3.1, side.getStepZ() * away + side.getStepX() * 0.9),
                    foot.above(2));
        });
        settle();
        shot(20, "placa-" + country.id() + "-" + name);
    }

    /** Uma casa de cada bairro: a frente, os fundos, a sala e o andar de cima. */
    private static void homes() {
        command(1, "time set 4000");
        String[] districts = {"NOBLES", "TAVERNS", "COMMON", "POOR"};
        // Uma rua de casas, para ver as fachadas juntas.
        look(1, () -> street(sites.getFirst()));
        settle();
        shot(20, "casa-" + country.id() + "-0-rua");
        for (int i = 0; i < districts.length; i++) {
            String district = districts[i];
            boolean tall = i < 2;
            home(district, "a-frente", -3, 6, -8, 0.6, 3, 2);
            home(district, "b-sala", -2, 2.7, 4.3, 0.75, 1, 10);
            home(district, "c-porta", 1, 2.7, 9, 0.2, 1, 3);
            if (tall) {
                home(district, "d-quarto", 0, 6.7, 5.5, 0.85, 5, 2);
                home(district, "e-fundo", 0, 6.7, 4, 0.2, 5, 9);
            }
            if (i < 3) {
                home(district, "f-quintal", 7, 7, 25, 0.4, 1, 14);
            }
        }
    }

    /** As portas das lojas em que a rua fica mais alta que o piso, de perto. */
    private static void shops() {
        command(1, "time set 4000");
        for (int i = 0; i < 6; i++) {
            int index = i;
            look(1, () -> {
                CityPlan plan = CityPlan.of(sites.getFirst());
                Lot lot = plan.lots().stream().filter(each -> each.shop() != null).sorted(java.util.Comparator.comparingDouble(each -> {
                    BlockPos out = each.at(plan, (each.width() - 1) / 2, 0, -5);
                    return each.at(plan, 0, 0, 0).getY() - plan.site().y() - plan.height(out.getX() - plan.site().minX(), out.getZ() - plan.site().minZ());
                })).skip(index).findFirst().orElseThrow();
                int middle = (lot.width() - 1) / 2;
                System.out.println("[reino] loja " + lot.shop() + " em " + lot.at(plan, middle, 1, 1).toShortString());
                SmokeClient.view(Vec3.atBottomCenterOf(lot.at(plan, middle - 5, 3, -8)), lot.at(plan, middle, 1, 1));
            });
            settle();
            shot(20, "loja-" + country.id() + "-" + i);
        }
    }

    /** Os itens utilitários, um furto, uma ameaça, uma casa trancada por fora e por dentro, a loja de utilidades e a venda na guilda. */
    private static void robbery() {
        var minecraft = Minecraft.getInstance();
        command(1, "gamemode survival");
        command(1, "minesla nivel @s 300");
        command(1, "minesla coroas @s 5230");
        command(1, "time set 6000");
        for (Gadget gadget : Gadget.values()) {
            command(1, "give @s minesla:" + gadget.id());
        }
        look(1, () -> SmokeClient.show(true));
        look(1, () -> stand(sites.getFirst().center().offset(-14, 0, 10), sites.getFirst().center()));
        settle();
        shot(200, "roubo-0-praca");
        step(1, () -> minecraft.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(minecraft.player)));
        shot(10, "roubo-1-itens");
        step(1, () -> minecraft.setScreen(null));
        for (String kind : new String[] {"furto", "ameaca"}) {
            step(20, () -> SmokeClient.onServer(player -> {
                player.setItemInHand(InteractionHand.MAIN_HAND, kind.equals("furto") ? ItemStack.EMPTY : new ItemStack(Items.IRON_SWORD));
                Citizen victim = player.serverLevel().getEntitiesOfClass(Citizen.class, player.getBoundingBox().inflate(40), each ->
                        !each.resident().job().staysPut() && !each.resident().job().isArmed()).getFirst();
                victim.pauseFor(200);
                Vec3 back = Vec3.directionFromRotation(0, victim.getYHeadRot()).scale(-2.2);
                player.connection.teleport(victim.getX() + back.x, victim.getY(), victim.getZ() + back.z, victim.getYHeadRot(), 15);
            }));
            step(8, () -> SmokeClient.onServer(player -> {
                player.setShiftKeyDown(true);
                Citizen victim = player.serverLevel().getNearestEntity(Citizen.class, net.minecraft.world.entity.ai.targeting.TargetingConditions.forNonCombat(), null,
                        player.getX(), player.getY(), player.getZ(), player.getBoundingBox().inflate(4));
                System.out.println("[reino] " + kind + " " + (victim == null ? null : victim.resident().name() + " ve " + victim.sees(player) + " comecou "
                        + Theft.start(player, victim)));
            }));
            shot(15, "roubo-2-" + kind);
            step(1, () -> { if (minecraft.screen != null) { minecraft.screen.onClose(); } });
        }
        command(1, "time set 18000");
        command(1, "minesla reputacao " + country.id() + " @s 100");
        look(1, () -> doorstep(1));
        settle();
        look(1, () -> doorstep(1));
        step(40, () -> { SmokeClient.show(true); click(1); });
        shot(4, "roubo-3-trancada");
        step(1, () -> SmokeClient.onServer(player -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, Gadget.LOCKPICK.stack().copyWithCount(16));
        }));
        for (int i = 0; i < 4; i++) {
            step(10, () -> { if (!isOpen(1)) { click(1); } });
        }
        shot(4, "roubo-4-gazua");
        look(1, () -> box(false));
        step(20, () -> box(true));
        shot(10, "roubo-5-bau");
        step(1, () -> { if (minecraft.screen != null) { minecraft.screen.onClose(); } });
        command(1, "time set 4000");
        inside("utilidades-frente", null, ShopKind.UTILITY, 3, 5.5, -8, 6, 2, 2);
        inside("utilidades-dentro", null, ShopKind.UTILITY, 3, 3.2, 2.4, 8, 1, 6);
        look(1, () -> {
            Resident person = Residents.of(sites.getFirst()).stream().filter(each -> each.shop() == ShopKind.UTILITY).findFirst().orElseThrow();
            SmokeClient.view(Vec3.atBottomCenterOf(person.work()).add(Vec3.atLowerCornerOf(person.facing().getNormal()).scale(2.6)).add(0, 1.62, 0), person.work().above());
        });
        step(60, () -> talk(Job.SHOPKEEPER));
        shot(20, "roubo-6-loja");
        step(1, () -> minecraft.setScreen(null));
        command(1, "clear @s");
        for (String item : new String[] {"minecraft:iron_ingot 300", "minecraft:diamond 200", "minesla:mithril_ingot 40", "minecraft:coal 500", "minecraft:diamond_sword 13",
                "minesla:kings_ruin 1", "minesla:frostfang 1"}) {
            command(1, "give @s " + item);
        }
        look(1, () -> meet(Job.CLERK));
        settle();
        step(60, () -> talk(Job.CLERK));
        step(20, () -> press(2));
        shot(10, "roubo-7-vender");
        look(1, () -> {
            Resident person = Residents.of(sites.get(1)).stream().filter(each -> each.job() == Job.CLERK).findFirst().orElseThrow();
            minecraft.setScreen(null);
            SmokeClient.view(Vec3.atBottomCenterOf(person.work()).add(Vec3.atLowerCornerOf(person.facing().getNormal()).scale(2.6)).add(0, 1.62, 0), person.work().above());
        });
        settle();
        step(100, () -> talk(Job.CLERK));
        step(20, () -> press(2));
        shot(10, "roubo-8-vender-cidade");
    }

    private static boolean isTourReady() {
        return Minecraft.getInstance().screen instanceof dev.minesla.rpg.client.kingdom.HouseScreen screen && screen.isReady();
    }

    /** O corretor, a visita às casas à venda da capital, a compra da mansão e a vida de dono. */
    private static void realtor() {
        command(1, "gamemode survival");
        command(1, "gamerule doDaylightCycle false");
        command(1, "time set 6000");
        command(1, "minesla coroas @s 31000");
        look(1, () -> SmokeClient.show(true));
        look(1, () -> meet(Job.REALTOR));
        settle();
        shot(60, "corretor-0");
        Vec3[] origin = new Vec3[1];
        step(1, () -> {
            origin[0] = Minecraft.getInstance().player.position();
            talk(Job.REALTOR);
        });
        for (int i = 0; i < 9; i++) {
            long[] start = new long[1];
            step(5, () -> start[0] = System.nanoTime());
            SmokeClient.until(KingdomSmoke::isTourReady);
            step(1, () -> System.out.printf(Locale.ROOT, "[casa] pronta em %.1f s%n", (System.nanoTime() - start[0]) / 1e9));
            shot(50, "corretor-" + country.id() + "-" + (i + 1) + "-a");
            if (country == Country.NEVARIA) {
                shot(170, "corretor-nevaria-" + (i + 1) + "-b");
            }
            if (i < 8) {
                step(1, () -> press(1));
            }
        }
        // Desiste, volta para onde estava e, na segunda visita, compra a mansão.
        step(1, () -> press(3));
        SmokeClient.until(() -> Minecraft.getInstance().screen == null);
        step(20, () -> check(Minecraft.getInstance().player.position().distanceTo(origin[0]) < 1.5, "volta para onde estava"));
        // Ele é criado de novo quando alguém volta para perto.
        SmokeClient.until(() -> Minecraft.getInstance().level.getEntitiesOfClass(Citizen.class, Minecraft.getInstance().player.getBoundingBox().inflate(9)).stream()
                .anyMatch(person -> person.skin().contains(Job.REALTOR.id())));
        step(1, () -> talk(Job.REALTOR));
        SmokeClient.until(KingdomSmoke::isTourReady);
        step(1, () -> press(0));
        step(20, () -> { });
        SmokeClient.until(KingdomSmoke::isTourReady);
        step(1, () -> press(2));
        shot(10, "corretor-" + country.id() + "-confirmar");
        step(1, () -> press(2));
        SmokeClient.until(() -> Minecraft.getInstance().screen == null);
        step(1, () -> SmokeClient.show(true));
        shot(25, "corretor-" + country.id() + "-comprada");
        step(1, () -> SmokeClient.onServer(player -> {
            var level = player.serverLevel();
            var homes = dev.minesla.rpg.kingdom.home.Homes.of(player);
            check(homes.size() == 1 && homes.getFirst().kind() == dev.minesla.rpg.kingdom.home.HomeKind.MANSION, "a mansao e do jogador");
            check(dev.minesla.rpg.kingdom.Journey.get(player).coins() == 1000, "cobrou 30000");
            CityPlan plan = CityPlan.of(homes.getFirst().site());
            Lot lot = homes.getFirst().lot();
            var other = StatTests.stranger(level);
            // Um jogador novo sempre começa no mundo normal.
            other.teleportTo(level, player.getX(), player.getY(), player.getZ(), 0, 0);
            int doors = 0;
            int boxes = 0;
            for (BlockPos at : BlockPos.betweenClosed(lot.at(plan, 0, 1, 0), lot.at(plan, lot.width() - 1, 16, lot.depth() - 1))) {
                var state = level.getBlockState(at);
                boolean door = state.getBlock() instanceof net.minecraft.world.level.block.DoorBlock
                        && state.getValue(net.minecraft.world.level.block.DoorBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER;
                boolean box = level.getBlockEntity(at) instanceof net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
                if (door || box) {
                    doors += door ? 1 : 0;
                    boxes += box ? 1 : 0;
                    BlockPos here = at.immutable();
                    check(!dev.minesla.rpg.kingdom.crime.Locks.handle(player, here, state), "livre para o dono: " + state.getBlock());
                    check(dev.minesla.rpg.kingdom.crime.Locks.handle(other, here, state), "trancado para os outros: " + state.getBlock());
                }
            }
            check(doors > 0 && boxes > 0, doors + " portas e " + boxes + " moveis");
            BlockPos wall = lot.at(plan, lot.width() / 2 + 4, 2, 12);
            var before = level.getBlockState(wall);
            other.gameMode.destroyBlock(wall);
            check(!before.isAir() && level.getBlockState(wall) == before, "outro jogador nao quebra a parede");
            player.gameMode.destroyBlock(wall);
            check(level.getBlockState(wall).isAir(), "o dono quebra");
            level.setBlockAndUpdate(wall, before);
            level.getServer().getPlayerList().remove(other);
        }));
        command(1, "gamemode spectator");
        step(1, () -> SmokeClient.show(false));
        estate("jardim", 17, 4, -7, 17, 5, 14);
        estate("canto", -9, 17, -9, 17, 4, 16);
        estate("fundos", 40, 16, 42, 17, 5, 22);
        estate("salao", 17, 3, 14, 17, 3, 23);
        estate("salao-volta", 17, 4, 22, 17, 2, 13);
        estate("ala-esquerda", 8, 3, 23, 3, 1, 15);
        estate("ala-direita", 26, 3, 23, 31, 1, 15);
        estate("andar-2", 17, 8, 14, 17, 6, 23);
        estate("andar-2-esquerda", 8, 8, 23, 3, 6, 15);
        estate("andar-3", 17, 13, 14, 17, 11, 23);
        command(1, "time set 18000");
        command(1, "effect clear @s night_vision");
        estate("noite", -9, 15, -9, 17, 4, 16);
    }

    /** Uma vista da mansão comprada, em blocos do desenho dela. */
    private static void estate(String name, double a, double y, double b, int toA, int toY, int toB) {
        look(1, () -> {
            CityPlan plan = CityPlan.of(sites.getFirst());
            Lot lot = plan.property(dev.minesla.rpg.kingdom.city.HomeListing.offers(sites.getFirst(), each -> false).getLast().lot().id());
            Vec3 corner = Vec3.atBottomCenterOf(lot.at(plan, 0, 0, 0));
            Vec3 right = Vec3.atBottomCenterOf(lot.at(plan, 1, 0, 0)).subtract(corner);
            Vec3 deep = Vec3.atBottomCenterOf(lot.at(plan, 0, 0, 1)).subtract(corner);
            SmokeClient.view(corner.add(right.scale(a)).add(deep.scale(b)).add(0, y, 0), lot.at(plan, toA, toY, toB));
        });
        shot(50, "mansao-" + country.id() + "-" + name);
    }

    private static void check(boolean fine, String what) {
        System.out.println("[construir] " + (fine ? "ok     " : "FALHOU ") + what);
    }

    /** Um jogador constrói, quebra, tranca e dorme em uma cidade de verdade. Cada linha {@code [construir]} é uma conferência. */
    private static void building() {
        command(1, "gamemode survival");
        command(1, "gamerule doDaylightCycle true");
        command(1, "time set 14000");
        BlockPos[] spot = new BlockPos[1];
        look(1, () -> SmokeClient.show(true));
        look(1, () -> stand(sites.getFirst().center().offset(-14, 0, 10), sites.getFirst().center()));
        settle();
        step(20, () -> SmokeClient.onServer(player -> {
            var level = player.serverLevel();
            BlockPos from = player.blockPosition();
            BlockPos at = BlockPos.betweenClosedStream(from.offset(-20, -3, -20), from.offset(20, 3, 20)).map(BlockPos::immutable).filter(pos ->
                    BlockPos.betweenClosedStream(pos, pos.offset(5, 3, 4)).allMatch(each -> level.getBlockState(each).isAir())
                    && BlockPos.betweenClosedStream(pos.below(), pos.offset(5, -1, 4)).allMatch(each -> level.getBlockState(each).isCollisionShapeFullBlock(level, each)))
                    .min(java.util.Comparator.comparingDouble(pos -> pos.distSqr(from))).orElseThrow();
            spot[0] = at;
            BlockPos floor = at.below();
            var paving = level.getBlockState(floor);
            player.connection.teleport(at.getX() + 2.5, at.getY(), at.getZ() + 0.5, 0, 40);
            player.gameMode.destroyBlock(floor);
            check(level.getBlockState(floor) == paving, "o chao da cidade nao quebra");
            KeyTests.place(player, new ItemStack(Items.OAK_PLANKS), floor, net.minecraft.core.Direction.UP);
            check(level.getBlockState(at).is(net.minecraft.world.level.block.Blocks.OAK_PLANKS), "coloca tabuas");
            check(dev.minesla.rpg.kingdom.PlayerBlocks.isPlaced(level, at), "as tabuas ficam anotadas");
            var other = StatTests.stranger(level);
            other.moveTo(player.position());
            other.gameMode.destroyBlock(at);
            check(level.getBlockState(at).isAir() && !dev.minesla.rpg.kingdom.PlayerBlocks.isPlaced(level, at), "outro jogador quebra as tabuas");
            other.gameMode.destroyBlock(floor);
            check(level.getBlockState(floor) == paving, "outro jogador nao quebra o chao");
            level.getServer().getPlayerList().remove(other);
            KeyTests.place(player, new ItemStack(Items.FLINT_AND_STEEL), floor, net.minecraft.core.Direction.UP);
            KeyTests.place(player, new ItemStack(Items.DISPENSER), floor, net.minecraft.core.Direction.UP);
            check(level.getBlockState(at).isAir(), "fogo e ejetor recusados");
            player.setXRot(90);
            player.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 90);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LAVA_BUCKET));
            player.gameMode.useItem(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND);
            check(level.getBlockState(at).isAir() && player.getMainHandItem().is(Items.LAVA_BUCKET), "lava recusada");
            player.connection.teleport(at.getX() + 2.5, at.getY(), at.getZ() + 0.5, 0, 40);
            // Uma laje da cidade não vira laje dupla.
            BlockPos slab = at.offset(5, 0, 0);
            level.setBlockAndUpdate(slab, net.minecraft.world.level.block.Blocks.STONE_SLAB.defaultBlockState());
            KeyTests.place(player, new ItemStack(Items.STONE_SLAB), slab, net.minecraft.core.Direction.UP);
            check(level.getBlockState(slab).getValue(net.minecraft.world.level.block.SlabBlock.TYPE) == net.minecraft.world.level.block.state.properties.SlabType.BOTTOM, "laje da cidade intacta");
            // Um pistão não empurra a laje da cidade, mas empurra o bloco do jogador.
            level.removeBlock(slab, false);
            KeyTests.place(player, new ItemStack(Items.SAND), floor, net.minecraft.core.Direction.UP);
            KeyTests.place(player, new ItemStack(Items.OAK_PLANKS), at, net.minecraft.core.Direction.UP);
            player.gameMode.destroyBlock(at);
            check(level.getBlockState(at).isAir(), "quebra a propria areia");
            KeyTests.place(player, new ItemStack(Items.SAND), at.above(), net.minecraft.core.Direction.UP);
            player.gameMode.destroyBlock(at.above());
        }));
        step(40, () -> SmokeClient.onServer(player -> {
            var level = player.serverLevel();
            BlockPos at = spot[0];
            check(level.getBlockState(at).is(net.minecraft.world.level.block.Blocks.SAND) && dev.minesla.rpg.kingdom.PlayerBlocks.isPlaced(level, at), "a areia que caiu continua do jogador");
            player.gameMode.destroyBlock(at);
            check(level.getBlockState(at).isAir(), "quebra a areia que caiu");
            // Cama, baú e porta.
            player.setYRot(0);
            KeyTests.place(player, new ItemStack(Items.RED_BED), at.offset(1, -1, 1), net.minecraft.core.Direction.UP);
            check(level.getBlockState(at.offset(1, 0, 2)).is(net.minecraft.world.level.block.Blocks.RED_BED)
                    && dev.minesla.rpg.kingdom.PlayerBlocks.isPlaced(level, at.offset(1, 0, 2)), "coloca a cama inteira");
            KeyTests.place(player, new ItemStack(Items.CHEST), at.offset(3, -1, 1), net.minecraft.core.Direction.UP);
            KeyTests.place(player, new ItemStack(Items.OAK_DOOR), at.offset(4, -1, 2), net.minecraft.core.Direction.UP);
            var other = StatTests.stranger(level);
            for (BlockPos thing : new BlockPos[] {at.offset(3, 0, 1), at.offset(4, 0, 2)}) {
                KeyTests.place(player, thing.equals(at.offset(3, 0, 1)) ? dev.minesla.rpg.registry.ModItems.PERSONAL_KEY.toStack() : player.getMainHandItem(), thing, net.minecraft.core.Direction.NORTH);
                check(dev.minesla.rpg.kingdom.crime.Locks.isLocked(level, thing), "tranca " + level.getBlockState(thing).getBlock());
                KeyTests.place(other, ItemStack.EMPTY, thing, net.minecraft.core.Direction.NORTH);
                other.gameMode.destroyBlock(thing);
                check(other.containerMenu == other.inventoryMenu && dev.minesla.rpg.kingdom.crime.Locks.isLocked(level, thing), "outro nao abre nem quebra");
            }
            ItemStack key = player.getMainHandItem().copy();
            other.getInventory().setItem(15, key);
            KeyTests.place(other, ItemStack.EMPTY, at.offset(3, 0, 1), net.minecraft.core.Direction.NORTH);
            check(other.containerMenu != other.inventoryMenu, "outro com a chave abre o bau");
            other.closeContainer();
            var before = dev.minesla.rpg.kingdom.fame.Reputation.of(player).in(country);
            KeyTests.place(player, ItemStack.EMPTY, at.offset(3, 0, 1), net.minecraft.core.Direction.NORTH);
            check(player.containerMenu != player.inventoryMenu && player.containerMenu.slots.stream().limit(27).noneMatch(slot -> slot.hasItem()), "o bau do jogador abre vazio");
            check(dev.minesla.rpg.kingdom.fame.Reputation.of(player).in(country) == before, "abrir o proprio bau nao e roubo");
            player.closeContainer();
            player.getInventory().add(key);
            player.getInventory().add(dev.minesla.rpg.registry.ModItems.PERSONAL_KEY.toStack(2));
            level.getServer().getPlayerList().remove(other);
            SmokeClient.show(true);
        }));
        look(1, () -> SmokeClient.view(Vec3.atBottomCenterOf(spot[0]).add(2.5, 3, -4), spot[0].offset(2, 0, 2)));
        shot(30, "construir-1");
        step(1, () -> Minecraft.getInstance().setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(Minecraft.getInstance().player)));
        shot(10, "construir-2-chave");
        step(1, () -> Minecraft.getInstance().setScreen(null));
        command(1, "gamemode survival");
        step(5, () -> SmokeClient.onServer(player -> {
            player.connection.teleport(spot[0].getX() + 2.5, spot[0].getY(), spot[0].getZ() + 1.5, 0, 40);
            KeyTests.place(player, ItemStack.EMPTY, spot[0].offset(1, 0, 1), net.minecraft.core.Direction.UP);
            check(player.isSleeping(), "dorme na cama dentro da cidade");
        }));
        step(140, () -> SmokeClient.onServer(player -> {
            check(!player.isSleeping() && player.serverLevel().isDay(), "acorda de manha");
            check(spot[0].offset(1, 0, 1).closerThan(player.getRespawnPosition(), 2), "renasce na cama");
        }));
    }

    /** A praça e uma rua em quatro horas do dia, e o gancho puxando o jogador até um telhado. */
    private static void routines() {
        for (int hour : new int[] {1500, 3500, 6500, 11500}) {
            command(1, "time set " + hour);
            look(1, () -> SmokeClient.view(Vec3.atCenterOf(sites.getFirst().center()).add(-34, 26, 40), sites.getFirst().center()));
            if (hour == 1500) {
                settle();
            }
            shot(140, "rotina-praca-" + hour);
            step(1, () -> System.out.println("[reino] " + hour + ": moradores " + CityLife.count()));
            look(1, () -> street(sites.getFirst()));
            shot(140, "rotina-rua-" + hour);
        }
        command(1, "gamemode survival");
        command(1, "give @s minesla:grappling_hook");
        look(1, () -> {
            CityPlan plan = CityPlan.of(sites.getFirst());
            Lot lot = plan.lots().stream().filter(each -> each.shop() != null).findFirst().orElseThrow();
            SmokeClient.view(Vec3.atBottomCenterOf(lot.at(plan, lot.width() / 2, 3, -9)), lot.at(plan, lot.width() / 2, 9, 0));
        });
        settle();
        step(40, () -> Minecraft.getInstance().gameMode.useItem(Minecraft.getInstance().player, InteractionHand.MAIN_HAND));
        for (int i = 0; i < 8; i++) {
            step(5, () -> System.out.println("[gancho] " + Minecraft.getInstance().player.position()));
        }
        shot(5, "gancho");
    }

    /** Uma casa comum trancada, longe da praça. */
    private static Lot lockedHome() {
        Site site = sites.getFirst();
        CityPlan plan = CityPlan.of(site);
        return plan.lots().stream().filter(lot -> lot.landmark() == null && lot.shop() == null && lot.district().name().equals("COMMON")
                && Locks.kind(site, lot, 18000) == Locks.Kind.PLAIN).skip(6).findFirst().orElseThrow();
    }

    private static BlockPos door(int up) {
        Lot lot = lockedHome();
        CityPlan plan = CityPlan.of(sites.getFirst());
        var level = Minecraft.getInstance().level;
        for (int b = 0; b < 6; b++) {
            for (int a = 0; a < lot.width(); a++) {
                BlockPos at = lot.at(plan, a, up, b);
                if (level.getBlockState(at).getBlock() instanceof DoorBlock) {
                    return at;
                }
            }
        }
        return lot.at(plan, (lot.width() - 1) / 2, up, 0);
    }

    private static void doorstep(int up) {
        BlockPos at = door(up);
        Vec3 out = Vec3.atLowerCornerOf(lockedHome().facing().getNormal());
        SmokeClient.view(Vec3.atBottomCenterOf(at).add(out.scale(3)).add(0, 1.6, 0), at);
    }

    private static boolean isOpen(int up) {
        var state = Minecraft.getInstance().level.getBlockState(door(up));
        return state.getBlock() instanceof DoorBlock && state.getValue(DoorBlock.OPEN);
    }

    private static void click(int up) {
        BlockPos at = door(up);
        System.out.println("[reino] porta " + at.toShortString() + " " + Minecraft.getInstance().level.getBlockState(at));
        press(at);
    }

    private static void press(BlockPos at) {
        var minecraft = Minecraft.getInstance();
        minecraft.gameMode.useItemOn(minecraft.player, InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(at),
                net.minecraft.core.Direction.UP, at, false));
    }

    /** O baú da família: vai até ele e, na segunda vez, abre com a chave. */
    private static void box(boolean open) {
        Lot lot = lockedHome();
        CityPlan plan = CityPlan.of(sites.getFirst());
        var level = Minecraft.getInstance().level;
        for (BlockPos at : BlockPos.betweenClosed(lot.at(plan, 0, 1, 0), lot.at(plan, lot.width() - 1, 16, lot.depth() - 1))) {
            if (level.getBlockState(at).is(net.minecraft.world.level.block.Blocks.CHEST)) {
                BlockPos chest = at.immutable();
                System.out.println("[reino] bau em " + chest.toShortString());
                if (open) {
                    press(chest);
                } else {
                    var out = level.getBlockState(chest).getValue(net.minecraft.world.level.block.ChestBlock.FACING).getNormal();
                    SmokeClient.view(Vec3.atBottomCenterOf(chest).add(Vec3.atLowerCornerOf(out).scale(1.3)).add(0, 1.6, 0), chest);
                    SmokeClient.onServer(player -> {
                        ItemStack key = dev.minesla.rpg.registry.ModItems.HOUSE_KEY.toStack();
                        key.set(dev.minesla.rpg.registry.ModComponents.HOUSE_KEY, new dev.minesla.rpg.kingdom.crime.HouseKey(sites.getFirst().key(), lot.id(), "Teste", 0, 0));
                        player.getInventory().add(key);
                    });
                }
                return;
            }
        }
        System.out.println("[reino] nenhum bau na casa " + lot.id());
    }

    private static void home(String district, String name, double a, double y, double b, double toA, int toY, int toB) {
        look(1, () -> {
            CityPlan plan = CityPlan.of(sites.getFirst());
            Lot lot = plan.lots().stream().filter(each -> each.landmark() == null && each.shop() == null && each.district().name().equals(district))
                    .sorted(java.util.Comparator.comparingInt(each -> Math.abs(each.width() - 13))).skip(3).findFirst().orElseThrow();
            Vec3 corner = Vec3.atBottomCenterOf(lot.at(plan, 0, 0, 0));
            Vec3 right = Vec3.atBottomCenterOf(lot.at(plan, 1, 0, 0)).subtract(corner);
            Vec3 deep = Vec3.atBottomCenterOf(lot.at(plan, 0, 0, 1)).subtract(corner);
            SmokeClient.view(corner.add(right.scale(a + (lot.width() - 1) / 2)).add(deep.scale(b)).add(0, y, 0),
                    lot.at(plan, (int) (toA * lot.width()), toY, toB));
        });
        // Só a primeira foto de cada casa espera o mundo carregar; as outras são a poucos passos dela.
        if (name.startsWith("a-")) {
            settle();
        }
        shot(30, "casa-" + country.id() + "-" + district.toLowerCase(Locale.ROOT) + "-" + name);
    }

    /** Os móveis e enfeites dentro dos prédios da capital, na hora em que as tavernas enchem. */
    private static void furniture() {
        command(1, "time set 10500");
        command(1, "gamemode spectator");
        inside("taverna-salao", Landmark.INN, null, 23.5, 3.4, 5, 12, 1, 17);
        inside("taverna-bar", Landmark.INN, null, 18, 3.2, 21, 11, 1, 27);
        inside("taverna-mesa", Landmark.INN, null, 9.5, 2.6, 5.2, 7, 1, 9);
        inside("guilda-balcao", Landmark.GUILD_HQ, null, 19, 3.4, 16, 19, 2, 30);
        inside("guilda-quadro", Landmark.GUILD_HQ, null, 17, 3, 11, 22, 1, 3);
        inside("guilda-lareira", Landmark.GUILD_HQ, null, 16, 3.2, 9, 3, 1, 17);
        inside("guilda-menor", Landmark.GUILD, null, 9, 3.2, 4, 12, 1, 14);
        inside("trono", Landmark.CASTLE, null, 66, 6, 62, 66, 4, 92);
        inside("banco", Landmark.BANK, null, 11, 4, 5.5, 14, 1, 16);
        inside("catedral", Landmark.CATHEDRAL, null, 22, 7, 11, 22, 1, 30);
        inside("mercado", Landmark.MARKET_HALL, null, 11, 4, 12, 19, 2, 21);
        inside("fachada-taverna", Landmark.INN, null, 12, 7, -11, 21, 3, 3);
        inside("loja-frente", null, ShopKind.FOOD, 3, 5.5, -8, 6, 2, 2);
        inside("loja-dentro", null, ShopKind.ARMOR, 3, 3.2, 2.4, 8, 1, 6);
        inside("padaria", null, ShopKind.BAKERY, 9, 5.5, -7, 6, 2, 2);
    }

    /** Uma foto de um prédio, com a câmera e o alvo nas coordenadas do desenho dele. Sem câmera, olha de fora. */
    private static void inside(String name, Landmark landmark, ShopKind shop, double a, double y, double b, int toA, int toY, int toB) {
        look(1, () -> {
            CityPlan plan = CityPlan.of(sites.getFirst());
            Lot lot = plan.lots().stream().filter(each -> landmark == null ? each.shop() == shop : each.landmark() == landmark).findFirst().orElseThrow();
            if (y == 0) {
                landmark(sites.getFirst(), landmark);
                return;
            }
            Vec3 corner = Vec3.atBottomCenterOf(lot.at(plan, 0, 0, 0));
            Vec3 right = Vec3.atBottomCenterOf(lot.at(plan, 1, 0, 0)).subtract(corner);
            Vec3 deep = Vec3.atBottomCenterOf(lot.at(plan, 0, 0, 1)).subtract(corner);
            SmokeClient.view(corner.add(right.scale(a)).add(deep.scale(b)).add(0, y, 0), lot.at(plan, toA, toY, toB));
        });
        settle();
        shot(60, name.matches("(guilda|castelo)-\\d.*") ? name : "moveis-" + name);
    }

    private static void weigh(String name, Runnable go) {
        long[] start = new long[2];
        look(1, go);
        step(40, () -> { });
        settle();
        // O terreno em volta ainda estaria sendo montado, e isso entraria na conta.
        step(400, () -> { });
        step(60, () -> {
            start[0] = System.nanoTime();
            start[1] = frames;
        });
        step(200, () -> {
            var minecraft = Minecraft.getInstance();
            var server = minecraft.getSingleplayerServer();
            int blocks = 0;
            java.util.Map<String, Integer> kinds = new java.util.TreeMap<>();
            java.util.Map<String, Integer> faces = new java.util.HashMap<>();
            var here = minecraft.player.chunkPosition();
            for (int x = -8; x <= 8; x++) {
                for (int z = -8; z <= 8; z++) {
                    var found = minecraft.level.getChunk(here.x + x, here.z + z).getBlockEntities().values();
                    blocks += found.size();
                    count(minecraft.level.getChunk(here.x + x, here.z + z), faces);
                    found.forEach(each -> kinds.merge(each.getBlockState().getBlock().getDescriptionId(), 1, Integer::sum));
                }
            }
            System.out.println("[peso] " + minecraft.levelRenderer.getEntityStatistics() + ", particulas " + minecraft.particleEngine.countParticles() + ", " + kinds);
            System.out.println("[peso] faces dos blocos que nao sao cubos: " + faces.values().stream().mapToInt(Integer::intValue).sum() + " " + faces.entrySet().stream()
                    .sorted(java.util.Map.Entry.<String, Integer>comparingByValue().reversed()).limit(30).toList());
            System.out.printf(Locale.ROOT, "[peso] %s: %.1f ms por quadro, tick %.1f ms, %d blocos especiais, %d MB, %s%n", name,
                    (System.nanoTime() - start[0]) / 1e6 / (frames - start[1]), server.getAverageTickTimeNanos() / 1e6, blocks,
                    (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) >> 20, minecraft.levelRenderer.getSectionStatistics());
        });
        shot(1, "peso-" + name);
    }

    /** Soma as faces desenhadas de cada tipo de bloco que não é um cubo inteiro: são as que o jogo quase nunca esconde. */
    private static void count(net.minecraft.world.level.chunk.LevelChunk chunk, java.util.Map<String, Integer> faces) {
        var shaper = Minecraft.getInstance().getBlockRenderer().getBlockModelShaper();
        var random = net.minecraft.util.RandomSource.create(1);
        for (var section : chunk.getSections()) {
            if (section.hasOnlyAir()) {
                continue;
            }
            section.getStates().count((state, many) -> {
                if (state.isAir() || state.canOcclude() && state.isSolidRender(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO)
                        || state.getRenderShape() != net.minecraft.world.level.block.RenderShape.MODEL) {
                    return;
                }
                int quads = shaper.getBlockModel(state).getQuads(state, null, random).size();
                for (Direction side : Direction.values()) {
                    quads += shaper.getBlockModel(state).getQuads(state, side, random).size();
                }
                faces.merge(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath(), quads * many, Integer::sum);
            });
        }
    }

    private static long frames;

    private static void look(int wait, Runnable action) {
        step(wait, action);
    }

    private static void above(Site site, double u, double v, int up) {
        double x = site.minX() + u * site.size();
        double z = site.minZ() + v * site.size();
        SmokeClient.view(new Vec3(x, site.y() + up, z), BlockPos.containing(x, site.y() + 5, z + up * 1.6));
    }

    private static void landmark(Site site, Landmark landmark) {
        Lot lot = CityPlan.of(site).lots().stream().filter(each -> each.landmark() == landmark).findFirst().orElse(null);
        if (lot == null) {
            System.out.println("[reino] faltou " + landmark);
            return;
        }
        double x = site.minX() + lot.u() + lot.sizeU() / 2.0;
        double z = site.minZ() + lot.v() + lot.sizeV() / 2.0;
        int y = site.y() + lot.level();
        double far = lot.depth() * 0.5 + 12 + lot.width() * 0.45;
        SmokeClient.view(new Vec3(x + lot.facing().getStepX() * far + 9, y + 10 + far * 0.45, z + lot.facing().getStepZ() * far + 9),
                BlockPos.containing(x, y + 8, z));
    }

    private static void street(Site site) {
        BlockPos at = CityPlan.of(site).streetPoints().stream().min(java.util.Comparator.comparingDouble(
                point -> point.distSqr(new BlockPos(site.x() - site.size() / 6, point.getY(), site.z())))).orElseThrow();
        SmokeClient.view(Vec3.atBottomCenterOf(at).add(0, 3, 0), at.offset(30, 4, 3));
    }
}
