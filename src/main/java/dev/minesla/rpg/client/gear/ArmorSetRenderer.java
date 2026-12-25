package dev.minesla.rpg.client.gear;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.gear.ArmorPieceItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Desenha qualquer conjunto: o modelo e a textura saem do minério e do foco da peça. */
public final class ArmorSetRenderer extends GeoArmorRenderer<ArmorPieceItem> {
    public ArmorSetRenderer() {
        super(new Model());
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    private static final class Model extends GeoModel<ArmorPieceItem> {
        private static String name(ArmorPieceItem piece) {
            return "armor/" + piece.ore().id() + "_" + piece.focus().id();
        }

        @Override
        public ResourceLocation getModelResource(ArmorPieceItem piece) {
            return Minesla.id("geo/" + name(piece) + ".geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(ArmorPieceItem piece) {
            return Minesla.id("textures/" + name(piece) + ".png");
        }

        @Override
        public ResourceLocation getAnimationResource(ArmorPieceItem piece) {
            return Minesla.id("animations/armor.animation.json");
        }
    }
}
