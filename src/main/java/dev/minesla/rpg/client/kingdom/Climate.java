package dev.minesla.rpg.client.kingdom;

import com.mojang.blaze3d.shaders.FogShape;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.KingdomBiome;
import dev.minesla.rpg.kingdom.world.Weather;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** O tempo de cada país, só para os olhos: neve em Nevária, chuva em Trovália, sol em Solária e névoa em Umbrália. */
final class Climate {
    /** Até onde se enxerga em Umbrália, em blocos. */
    private static final float MIST = 112;
    private static final float CEILING = 105;
    private static float clouds;
    private static float mist;
    private static float mistBefore;

    private Climate() {}

    static void tick(Minecraft minecraft) {
        var level = minecraft.level;
        mistBefore = mist;
        if (level.dimension() != Level.OVERWORLD || minecraft.player == null) {
            clouds = 0;
            mist = 0;
            return;
        }
        Country country = Country.at(minecraft.player.getX(), minecraft.player.getZ());
        float wanted = country == null ? 0 : Weather.clouds(country, level.getDayTime());
        float before = clouds;
        clouds += Math.clamp(wanted - clouds, -0.01F, 0.01F);
        mist = Math.clamp(mist + (country == Country.UMBRALIA ? 0.01F : -0.01F), 0, 1);
        if (clouds > 0 || before > 0 || country == Country.SOLARIA) {
            // O servidor só manda o valor quando ele muda, então o dele é o que sobra quando o nosso é menor.
            float real = level.getLevelData().isRaining() && country != Country.SOLARIA ? 1 : 0;
            level.setRainLevel(Math.max(real, clouds));
        }
    }

    /** A névoa de Umbrália encurta a vista aos poucos, sem nunca passar do que o jogador escolheu nas opções. */
    static void fog(ViewportEvent.RenderFog event) {
        float amount = mistBefore + (mist - mistBefore) * (float) event.getPartialTick();
        Level level = Minecraft.getInstance().level;
        if (level != null && level.dimension() == Level.NETHER && event.getType() == FogType.NONE
                && KingdomBiome.of(level.getBiome(event.getCamera().getBlockPosition())) == KingdomBiome.CINDARIA_CITY) {
            // O Nether esconde tudo a menos de 100 blocos; dentro da caverna de Cindária dá para ver a cidade.
            float far = Minecraft.getInstance().gameRenderer.getRenderDistance();
            event.setFarPlaneDistance(Math.max(event.getFarPlaneDistance(), far));
            event.setNearPlaneDistance(Math.max(event.getNearPlaneDistance(), far * 0.2F));
            event.setCanceled(true);
            return;
        }
        if (amount <= 0 || event.getType() != FogType.NONE) {
            return;
        }
        boolean sky = event.getMode() == FogRenderer.FogMode.FOG_SKY;
        // A névoa é baixa: quem sobe acima das casas vê mais longe.
        float reach = MIST + 2 * Math.max(0, (float) event.getCamera().getPosition().y - CEILING);
        float far = event.getFarPlaneDistance();
        float near = event.getNearPlaneDistance();
        event.setFarPlaneDistance(Math.min(far, far + (reach - far) * amount));
        event.setNearPlaneDistance(Math.min(near, near + ((sky ? 0 : 16) - near) * amount));
        event.setFogShape(FogShape.SPHERE);
        event.setCanceled(true);
    }
}
