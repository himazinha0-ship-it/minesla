package dev.minesla.rpg.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.kingdom.wild.Wild;
import dev.minesla.rpg.kingdom.wild.WildKind;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Saddleable;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Desenha qualquer bicho dos reinos. Filhotes são menores e têm a cabeça grande. */
public final class WildRenderer<T extends Mob & Wild> extends GeoEntityRenderer<T> {
    private static final float BABY_SCALE = 0.5F;
    private static final float BABY_HEAD = 1.5F;

    private static final class Model<T extends Mob & Wild> extends GeoModel<T> {
        private final ResourceLocation geometry;
        private final ResourceLocation texture;
        private final ResourceLocation animation;

        private Model(WildKind kind) {
            geometry = Minesla.id("geo/entity/" + kind.id() + ".geo.json");
            texture = Minesla.id("textures/entity/" + kind.id() + ".png");
            animation = Minesla.id("animations/" + kind.body().animations() + ".animation.json");
        }

        @Override
        public ResourceLocation getModelResource(T mob) {
            return geometry;
        }

        @Override
        public ResourceLocation getTextureResource(T mob) {
            return texture;
        }

        @Override
        public ResourceLocation getAnimationResource(T mob) {
            return animation;
        }

        @Override
        public void setCustomAnimations(T mob, long instance, AnimationState<T> state) {
            getBone("saddle").ifPresent(saddle -> saddle.setHidden(!(mob instanceof Saddleable mount && mount.isSaddled())));
            EntityModelData look = state.getData(DataTickets.ENTITY_MODEL_DATA);
            getBone("head").ifPresent(head -> {
                // Dormindo ou na casca, a cabeça não segue ninguém.
                if (!mob.isHidden()) {
                    head.setRotX(head.getRotX() + look.headPitch() * Mth.DEG_TO_RAD);
                    head.setRotY(head.getRotY() + look.netHeadYaw() * Mth.DEG_TO_RAD);
                }
                // O modelo é o mesmo para todos, então o tamanho precisa voltar ao normal nos adultos.
                float size = mob.isBaby() ? BABY_HEAD : 1;
                head.setScaleX(size);
                head.setScaleY(size);
                head.setScaleZ(size);
            });
            // O tatu enrolado é outra forma, no lugar do corpo.
            getBone("ball").ifPresent(ball -> {
                ball.setHidden(!mob.isHidden());
                getBone("body").ifPresent(body -> body.setHidden(mob.isHidden()));
            });
            // A carga do camelo é só dos adultos.
            getBone("pack").ifPresent(pack -> pack.setHidden(mob.isBaby()));
        }
    }

    public WildRenderer(EntityRendererProvider.Context context, WildKind kind) {
        super(context, new Model<>(kind));
        shadowRadius = kind.width() * 0.55F;
        if (context.getResourceManager().getResource(Minesla.id("textures/entity/" + kind.id() + "_glowmask.png")).isPresent()) {
            addRenderLayer(new AutoGlowingGeoLayer<>(this));
        }
    }

    @Override
    public void scaleModelForRender(float width, float height, PoseStack pose, T mob, BakedGeoModel model, boolean isReRender,
            float partialTick, int light, int overlay) {
        float size = mob.isBaby() ? BABY_SCALE : 1;
        super.scaleModelForRender(width * size, height * size, pose, mob, model, isReRender, partialTick, light, overlay);
    }

    /** A aranha some de verdade, com a sombra e os olhos; só a fumaça a denuncia. */
    private static boolean isGone(Wild mob) {
        return mob.isHidden() && mob.kind().body() == WildKind.Body.SHADOW;
    }

    @Override
    public void render(T mob, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (!isGone(mob)) {
            super.render(mob, yaw, partialTick, pose, buffers, light);
        }
    }

    @Override
    protected float getShadowRadius(T mob) {
        return isGone(mob) ? 0 : super.getShadowRadius(mob);
    }

    @Override
    protected float getDeathMaxRotation(T mob) {
        return 0;
    }
}
