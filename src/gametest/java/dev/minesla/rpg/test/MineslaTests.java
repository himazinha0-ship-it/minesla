package dev.minesla.rpg.test;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.gametest.framework.TestFunction;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

@Mod("minesla_tests")
public final class MineslaTests {
    public MineslaTests() {
        if (FMLEnvironment.dist == Dist.CLIENT && System.getProperty("minesla.smoke") != null) {
            SmokeClient.start(System.getProperty("minesla.smoke"));
        }
        if (System.getProperty("minesla.tests") != null) {
            NeoForge.EVENT_BUS.addListener(MineslaTests::onlySome);
        }
    }

    /** {@code -Ptestes=kingsjoin|lastbattle} roda só os testes cujo nome combina com a expressão. */
    @SuppressWarnings("unchecked")
    private static void onlySome(ServerAboutToStartEvent event) {
        if (event.getServer() instanceof GameTestServer server) {
            Pattern wanted = Pattern.compile(System.getProperty("minesla.tests").toLowerCase(Locale.ROOT));
            try {
                Field all = GameTestServer.class.getDeclaredField("testFunctions");
                all.setAccessible(true);
                ((List<TestFunction>) all.get(server)).removeIf(test -> !wanted.matcher(test.testName().toLowerCase(Locale.ROOT)).find());
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
    }
}
