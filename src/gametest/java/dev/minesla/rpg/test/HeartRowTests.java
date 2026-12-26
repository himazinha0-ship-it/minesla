package dev.minesla.rpg.test;

import dev.minesla.rpg.client.HeartRow;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class HeartRowTests {
    private HeartRowTests() {}

    /** Em qualquer vida, a camada do topo tem algo e, com as de baixo cheias, soma exatamente a vida. */
    @GameTest(template = "platform")
    public static void layersAddUpToTheHealth(GameTestHelper helper) {
        for (int health = 1; health <= 200; health++) {
            int layer = HeartRow.topLayer(health);
            int top = 0;
            for (int slot = 0; slot < 10; slot++) {
                top += HeartRow.filled(health, layer, slot);
            }
            helper.assertTrue(top > 0 && layer * HeartRow.LAYER + top == health, "vida " + health + " mostrou " + (layer * HeartRow.LAYER + top));
        }
        helper.assertValueEqual(HeartRow.topLayer(0), 0, "camada sem vida");
        helper.assertValueEqual(HeartRow.topLayer(20), 0, "camada com 10 coracoes");
        helper.assertValueEqual(HeartRow.topLayer(21), 1, "camada com 10 coracoes e meio");
        helper.succeed();
    }

    /** A absorção fica depois dos corações vazios quando cabe; senão, continua de onde a vida parou e dá a volta. */
    @GameTest(template = "platform")
    public static void absorptionFollowsTheHealth(GameTestHelper helper) {
        helper.assertValueEqual(HeartRow.absorptionStart(4, 10, 8), 5, "com 5 coracoes");
        helper.assertValueEqual(HeartRow.absorptionStart(4, 20, 8), 2, "com 10 coracoes");
        helper.assertValueEqual(HeartRow.absorbed(18, 7, 8), 2, "primeiro dourado");
        helper.assertValueEqual(HeartRow.absorbed(18, 7, 1), 1, "meio dourado, depois da volta");
        helper.assertValueEqual(HeartRow.absorbed(18, 7, 2), 0, "sem dourado");
        helper.succeed();
    }
}
