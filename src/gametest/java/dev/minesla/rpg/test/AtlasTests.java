package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.StatTests.finish;
import static dev.minesla.rpg.test.StatTests.near;
import static dev.minesla.rpg.test.StatTests.player;

import com.mojang.serialization.JsonOps;
import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.client.atlas.AtlasIcon;
import dev.minesla.rpg.client.atlas.AtlasMarkers;
import dev.minesla.rpg.client.atlas.AtlasTiles;
import dev.minesla.rpg.client.atlas.MapView;
import dev.minesla.rpg.dungeon.DungeonStructure;
import dev.minesla.rpg.dungeon.DungeonTheme;
import dev.minesla.rpg.kingdom.atlas.AtlasService;
import dev.minesla.rpg.kingdom.atlas.Discoveries;
import dev.minesla.rpg.kingdom.city.District;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.network.AtlasWorldPayload;
import dev.minesla.rpg.registry.ModAttachments;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class AtlasTests {
    private static final String PLATFORM = "platform";
    private static final String WORLD = "minecraft:overworld";
    private static final Site CAPITAL = new Site(Country.NEVARIA, 0, 0, 70, -5000, 1);
    private static final Site TOWN = new Site(Country.NEVARIA, 3, 2000, 70, -6000, 2);

    private static int[] chunk(int color, int y) {
        int[] colors = new int[16];
        Arrays.fill(colors, AtlasTiles.pack(color, y));
        return colors;
    }

    private static int pixel(int[] picture, int x, int z) {
        return picture == null ? 0 : picture[z * AtlasTiles.SIZE + x];
    }

    /** Um chunk pintado aparece no lugar certo nos quatro tamanhos, também em coordenadas negativas. */
    @GameTest(template = PLATFORM)
    public static void tilesKeepEverySize(GameTestHelper helper) throws IOException {
        Path folder = Files.createTempDirectory("atlas");
        List<AtlasTiles.Key> changed = new ArrayList<>();
        AtlasTiles tiles = new AtlasTiles(folder, changed::add);
        int[][] places = {{0, 0}, {-1, -1}, {63, -64}, {-15625, 15624}};
        for (int[] at : places) {
            tiles.write(WORLD, at[0], at[1], chunk(0x406080, 70));
        }
        near(helper, changed.size(), places.length * AtlasTiles.LEVELS, "blocos de mapa que mudaram");
        for (int[] at : places) {
            for (int level = 0; level < AtlasTiles.LEVELS; level++) {
                int size = AtlasTiles.blocksPerPixel(level);
                int x = Math.floorDiv(at[0] * 16 + 8, size);
                int z = Math.floorDiv(at[1] * 16 + 8, size);
                int[] picture = tiles.picture(new AtlasTiles.Key(WORLD, level, x >> 8, z >> 8));
                helper.assertValueEqual(pixel(picture, x & 255, z & 255), 0xFF406080, "cor no tamanho " + level + " do chunk " + Arrays.toString(at));
            }
        }
        changed.clear();
        tiles.write(WORLD, 0, 0, chunk(0x406080, 70));
        near(helper, changed.size(), 0, "gravar a mesma cor nao muda nada");
        helper.assertTrue(tiles.picture(new AtlasTiles.Key(WORLD, 0, 9, 9)) == null, "lugar nunca visto tem desenho");
        helper.assertTrue(tiles.picture(new AtlasTiles.Key("minecraft:the_nether", 0, 0, 0)) == null, "as dimensoes se misturam");
        helper.succeed();
    }

    /** Muitos blocos de mapa não cabem na memória: os que saem vão para o disco, e um arquivo estragado não derruba nada. */
    @GameTest(template = PLATFORM)
    public static void tilesSurviveTheDisk(GameTestHelper helper) throws IOException {
        Path folder = Files.createTempDirectory("atlas");
        AtlasTiles tiles = new AtlasTiles(folder, key -> { });
        for (int i = 0; i < 60; i++) {
            tiles.write(WORLD, i * 64, 0, chunk(0x010101 * (i + 1), 70));
        }
        tiles.write(WORLD, 1, 0, chunk(0xFFFFFF, 70));
        tiles.flush();
        AtlasTiles again = new AtlasTiles(folder, key -> { });
        for (int i = 0; i < 60; i++) {
            helper.assertValueEqual(pixel(again.picture(new AtlasTiles.Key(WORLD, 0, i, 0)), 1, 1), 0xFF000000 | 0x010101 * (i + 1), "bloco " + i);
        }
        helper.assertValueEqual(pixel(again.picture(new AtlasTiles.Key(WORLD, 0, 0, 0)), 5, 1), 0xFFFFFFFF, "chunk gravado depois");
        AtlasTiles.Key broken = new AtlasTiles.Key(WORLD, 0, 7, 0);
        byte[] bytes = Files.readAllBytes(again.file(broken));
        Files.write(again.file(broken), Arrays.copyOf(bytes, bytes.length / 2));
        AtlasTiles last = new AtlasTiles(folder, key -> { });
        helper.assertTrue(last.picture(broken) == null, "arquivo pela metade foi aceito");
        last.write(WORLD, 7 * 64, 0, chunk(0x123456, 70));
        last.flush();
        helper.assertValueEqual(pixel(last.picture(broken), 1, 1), 0xFF123456, "bloco refeito");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void placesAreDiscoveredOnce(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        List<Site> sites = List.of(CAPITAL, TOWN);
        player.setPos(3000, 100, -6000);
        AtlasService.check(player, sites);
        helper.assertValueEqual(player.getData(ModAttachments.DISCOVERIES), Discoveries.NONE, "nada fora das cidades");
        player.setPos(TOWN.x() + 100, 100, TOWN.z() - 100);
        AtlasService.check(player, sites);
        Discoveries first = player.getData(ModAttachments.DISCOVERIES);
        helper.assertTrue(first.cities().contains(new Discoveries.City(Country.NEVARIA, 3)) && first.quarters().isEmpty(), "cidade: " + first);
        AtlasService.check(player, sites);
        helper.assertTrue(player.getData(ModAttachments.DISCOVERIES) == first, "descobriu de novo");
        // O meio de cada bairro, segundo o Atlas, precisa ser aquele bairro segundo a cidade.
        int quarters = 0;
        for (District district : District.values()) {
            Vec2 center = district.center(CAPITAL);
            if (center != null) {
                player.setPos(center.x, 100, center.y);
                AtlasService.check(player, sites);
                near(helper, player.getData(ModAttachments.DISCOVERIES).quarters().size(), ++quarters, "bairros depois de " + district);
                helper.assertTrue(player.getData(ModAttachments.DISCOVERIES).quarters().contains(new Discoveries.Quarter(Country.NEVARIA, district)),
                        "bairro trocado: " + district);
            }
        }
        near(helper, quarters, 16, "bairros da capital");
        Discoveries all = player.getData(ModAttachments.DISCOVERIES);
        player.setPos(helper.absoluteVec(new Vec3(2.5, 1, 2.5)));
        player.setHealth(0);
        ServerPlayer reborn = helper.getLevel().getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
        helper.assertValueEqual(reborn.getData(ModAttachments.DISCOVERIES), all, "descobertas depois da morte");
        finish(helper, reborn);
    }

    @GameTest(template = PLATFORM)
    public static void dungeonsAreDiscoveredInside(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(4, 2, 4));
        var structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (String name : new String[] {"arcane_tower", "ruined_shrine"}) {
            var structure = (DungeonStructure) structures.get(Minesla.id(name));
            ChunkPos chunk = new ChunkPos(at);
            StructureStart start = new StructureStart(structure, chunk, 0,
                    DungeonStructure.planAt(structure.theme(), new WorldgenRandom(new LegacyRandomSource(5)), at, at.getY()));
            level.getChunk(chunk.x, chunk.z).setStartForStructure(structure, start);
            level.getChunk(chunk.x, chunk.z).addReferenceForStructure(structure, chunk.toLong());
        }
        player.setPos(at.getX(), at.getY() + 200, at.getZ());
        AtlasService.check(player, List.of());
        helper.assertTrue(player.getData(ModAttachments.DISCOVERIES).dungeons().isEmpty(), "descobriu passando por cima");
        player.setPos(at.getX(), at.getY() + 1, at.getZ());
        AtlasService.check(player, List.of());
        var found = player.getData(ModAttachments.DISCOVERIES).dungeons();
        near(helper, found.size(), 1, "dungeons (ruinas nao contam)");
        Discoveries.Dungeon dungeon = found.iterator().next();
        helper.assertTrue(dungeon.theme() == DungeonTheme.ARCANE_TOWER && dungeon.dimension() == Level.OVERWORLD
                && Math.abs(dungeon.x() - at.getX()) < 16 && Math.abs(dungeon.z() - at.getZ()) < 16, "dungeon errada: " + dungeon);
        for (String name : new String[] {"arcane_tower", "ruined_shrine"}) {
            level.getChunk(at).setStartForStructure(structures.get(Minesla.id(name)), StructureStart.INVALID_START);
        }
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void discoveriesAreSavedAndSent(GameTestHelper helper) {
        Discoveries some = Discoveries.NONE.with(new Discoveries.City(Country.SOLARIA, 4)).with(new Discoveries.Quarter(Country.NEVARIA, District.MARKET))
                .with(new Discoveries.Dungeon(DungeonTheme.INFERNAL_FORGE, Level.NETHER, -120, 77));
        var json = Discoveries.CODEC.encodeStart(JsonOps.INSTANCE, some).getOrThrow();
        helper.assertValueEqual(Discoveries.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow(), some, "salvo");
        var buffer = Unpooled.buffer();
        Discoveries.STREAM_CODEC.encode(buffer, some);
        helper.assertValueEqual(Discoveries.STREAM_CODEC.decode(buffer), some, "enviado");
        helper.succeed();
    }

    /** O pacote leva o mesmo nome do mundo toda vez, e nenhuma semente. */
    @GameTest(template = PLATFORM)
    public static void worldKeepsItsIdAndHidesTheSeed(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        UUID id = AtlasService.payload(server).world();
        helper.assertValueEqual(AtlasService.payload(server).world(), id, "nome do mundo");
        List<Site> sites = AtlasService.withoutSeeds(List.of(CAPITAL, TOWN));
        helper.assertTrue(sites.stream().allMatch(site -> site.seed() == 0), "semente exposta");
        var buffer = Unpooled.buffer();
        AtlasWorldPayload.STREAM_CODEC.encode(buffer, new AtlasWorldPayload(id, sites));
        helper.assertValueEqual(AtlasWorldPayload.STREAM_CODEC.decode(buffer), new AtlasWorldPayload(id, sites), "pacote");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void markersAreReplacedByOwner(GameTestHelper helper) {
        AtlasMarkers.Marker wolf = new AtlasMarkers.Marker(Component.literal("Lobo"), 10, -20, 0xFF0000, AtlasIcon.TARGET);
        AtlasMarkers.Marker quest = new AtlasMarkers.Marker(Component.literal("Entrega"), 5, 5, 0x00FF00, AtlasIcon.QUEST, Level.NETHER);
        AtlasMarkers.set("cacada", List.of(wolf, wolf));
        AtlasMarkers.set("missao", List.of(quest));
        near(helper, AtlasMarkers.in(Level.OVERWORLD).size(), 2, "alvos no mundo normal");
        near(helper, AtlasMarkers.in(Level.NETHER).size(), 1, "alvos no Nether");
        AtlasMarkers.set("cacada", List.of(wolf));
        near(helper, AtlasMarkers.in(Level.OVERWORLD).size(), 1, "lista trocada");
        AtlasMarkers.set("cacada", List.of());
        near(helper, AtlasMarkers.in(Level.OVERWORLD).size(), 0, "lista apagada");
        near(helper, AtlasMarkers.in(Level.NETHER).size(), 1, "a lista de outro sistema fica");
        AtlasMarkers.clear();
        helper.succeed();
    }

    /** Zoom e arrasto: o ponto embaixo do mouse não foge, o mundo cabe inteiro e o mapa não sai dele. */
    @GameTest(template = PLATFORM)
    public static void mapFollowsTheMouse(GameTestHelper helper) {
        MapView view = new MapView(10, 26, 400, 180, 500_000, 1200, -5000, 4);
        double x = view.worldX(300);
        double z = view.worldZ(60);
        for (int i = 0; i < 6; i++) {
            view.zoom(300, 60, 1.25);
        }
        for (int i = 0; i < 10; i++) {
            view.zoom(300, 60, 0.8);
        }
        near(helper, view.worldX(300), x, "x embaixo do mouse");
        near(helper, view.worldZ(60), z, "z embaixo do mouse");
        near(helper, view.screenX(x), 300, "ida e volta");
        double grabbed = view.worldX(100);
        view.drag(50, 0);
        near(helper, view.worldX(150), grabbed, "o mapa acompanha o arrasto");
        view.show(0, 0, 1e9);
        helper.assertTrue(view.worldZ(26) < -250_000 && view.worldZ(206) > 250_000 && view.worldX(10) < -250_000, "o mundo nao cabe inteiro");
        view.show(9e9, -9e9, 10);
        near(helper, view.worldX(410), 250_000, "borda leste");
        near(helper, view.worldZ(26), -250_000, "borda norte");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void atlasHasARecipe(GameTestHelper helper) {
        var recipe = helper.getLevel().getRecipeManager().byKey(Minesla.id("traveler_atlas"));
        helper.assertTrue(recipe.isPresent() && recipe.get().value().getIngredients().size() == 3, "receita do Atlas");
        helper.assertTrue(recipe.get().value().getResultItem(helper.getLevel().registryAccess()).is(
                BuiltInRegistries.ITEM.get(Minesla.id("traveler_atlas"))), "resultado");
        helper.succeed();
    }
}
