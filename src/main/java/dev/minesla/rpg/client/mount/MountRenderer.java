package dev.minesla.rpg.client.mount;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.mount.Mount;
import dev.minesla.rpg.mount.MountKind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Desenha uma montaria, com a sela de quem já foi domado e as peças da forma em que ela está. */
final class MountRenderer extends GeoEntityRenderer<Mount> {
    private static final class Model extends GeoModel<Mount> {
        private final ResourceLocation geometry;
        private final ResourceLocation texture;
        private final ResourceLocation animation;

        private Model(MountKind kind) {
            geometry = Minesla.id("geo/entity/" + kind.id() + ".geo.json");
            texture = Minesla.id("textures/entity/" + kind.id() + ".png");
            animation = Minesla.id("animations/mount_" + kind.id() + ".animation.json");
        }

        @Override
        public ResourceLocation getModelResource(Mount mount) {
            return geometry;
        }

        @Override
        public ResourceLocation getTextureResource(Mount mount) {
            return texture;
        }

        @Override
        public ResourceLocation getAnimationResource(Mount mount) {
            return animation;
        }

        @Override
        public void setCustomAnimations(Mount mount, long instance, AnimationState<Mount> state) {
            show("saddle", mount.isOwned());
            for (int form = 2; form <= 3; form++) {
                show("form" + form, mount.form() >= form);
                show("form" + form + "Head", mount.form() >= form);
            }
            show("head", !blocksView(mount));
            EntityModelData look = state.getData(DataTickets.ENTITY_MODEL_DATA);
            getBone("head").ifPresent(head -> {
                head.setRotX(head.getRotX() + look.headPitch() * Mth.DEG_TO_RAD * 0.6F);
                head.setRotY(head.getRotY() + look.netHeadYaw() * Mth.DEG_TO_RAD);
            });
        }

        /** Em primeira pessoa, a galhada do cervo e a crista do raptor ficariam bem na frente dos olhos de quem monta. */
        private static boolean blocksView(Mount mount) {
            Minecraft minecraft = Minecraft.getInstance();
            return (mount.kind() == MountKind.MOON_STAG || mount.kind() == MountKind.DUNE_RAPTOR)
                    && minecraft.options.getCameraType().isFirstPerson() && minecraft.player != null && minecraft.player.getVehicle() == mount;
        }

        /** O modelo é o mesmo para todas, então cada osso precisa ser mostrado de novo. */
        private void show(String bone, boolean visible) {
            getBone(bone).ifPresent(found -> found.setHidden(!visible));
        }
    }

    MountRenderer(EntityRendererProvider.Context context, MountKind kind) {
        super(context, new Model(kind));
        shadowRadius = kind.width * 0.6F;
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    protected float getDeathMaxRotation(Mount mount) {
        return 0;
    }
}
