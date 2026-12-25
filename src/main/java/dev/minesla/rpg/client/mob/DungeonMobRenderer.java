package dev.minesla.rpg.client.mob;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.mob.DungeonMob;
import dev.minesla.rpg.mob.MobKind;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public final class DungeonMobRenderer extends GeoEntityRenderer<DungeonMob> {
    private static final class Model extends GeoModel<DungeonMob> {
        private final ResourceLocation geometry;
        private final ResourceLocation texture;
        private final ResourceLocation animation;

        private Model(MobKind kind) {
            geometry = Minesla.id("geo/entity/" + kind.id() + ".geo.json");
            texture = Minesla.id("textures/entity/" + kind.id() + ".png");
            animation = Minesla.id("animations/mob_" + kind.body().id() + ".animation.json");
        }

        @Override
        public ResourceLocation getModelResource(DungeonMob mob) {
            return geometry;
        }

        @Override
        public ResourceLocation getTextureResource(DungeonMob mob) {
            return texture;
        }

        @Override
        public ResourceLocation getAnimationResource(DungeonMob mob) {
            return animation;
        }

        @Override
        public void setCustomAnimations(DungeonMob mob, long instance, AnimationState<DungeonMob> state) {
            EntityModelData look = state.getData(DataTickets.ENTITY_MODEL_DATA);
            getBone("head").ifPresent(head -> {
                head.setRotX(head.getRotX() + look.headPitch() * Mth.DEG_TO_RAD);
                head.setRotY(head.getRotY() + look.netHeadYaw() * Mth.DEG_TO_RAD);
            });
        }
    }

    public DungeonMobRenderer(EntityRendererProvider.Context context, MobKind kind) {
        super(context, new Model(kind));
        shadowRadius = kind.width() * 0.55F;
        // Todo modelo tem partes acesas, então o mob aparece mesmo em uma sala escura.
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    protected float getDeathMaxRotation(DungeonMob mob) {
        return 0;
    }
}
