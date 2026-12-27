package dev.minesla.rpg.client.gear;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.gear.SetArmorItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Desenha qualquer conjunto: o modelo e a textura saem do nome do conjunto. */
public final class ArmorSetRenderer extends GeoArmorRenderer<SetArmorItem> {
    public ArmorSetRenderer() {
        super(new Model());
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    private static final class Model extends GeoModel<SetArmorItem> {
        private static String name(SetArmorItem piece) {
            return "armor/" + piece.model();
        }

        @Override
        public ResourceLocation getModelResource(SetArmorItem piece) {
            return Minesla.id("geo/" + name(piece) + ".geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(SetArmorItem piece) {
            return Minesla.id("textures/" + name(piece) + ".png");
        }

        @Override
        public ResourceLocation getAnimationResource(SetArmorItem piece) {
            return Minesla.id("animations/armor.animation.json");
        }
    }
}
