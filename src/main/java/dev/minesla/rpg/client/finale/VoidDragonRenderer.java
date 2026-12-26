package dev.minesla.rpg.client.finale;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.client.magic.Glow;
import dev.minesla.rpg.finale.DragonBody;
import dev.minesla.rpg.finale.DragonBody.Bone;
import dev.minesla.rpg.finale.DragonMove;
import dev.minesla.rpg.finale.VoidDragon;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;
import software.bernie.geckolib.util.Color;

/** Desenha o dragão com a pose calculada em {@link DragonBody}, o sopro e a esfera do golpe final. */
public final class VoidDragonRenderer extends GeoEntityRenderer<VoidDragon> {
    private static final int BREATH_START = 22;
    private static final int BREATH_END = 92;

    private static final class Model extends GeoModel<VoidDragon> {
        private static final ResourceLocation GEOMETRY = Minesla.id("geo/entity/void_dragon.geo.json");
        private static final ResourceLocation TEXTURE = Minesla.id("textures/entity/void_dragon.png");
        /** Não é usado: o corpo se move por conta. */
        private static final ResourceLocation ANIMATION = Minesla.id("animations/boss.animation.json");
        private final Vector3f turn = new Vector3f();

        @Override
        public ResourceLocation getModelResource(VoidDragon dragon) {
            return GEOMETRY;
        }

        @Override
        public ResourceLocation getTextureResource(VoidDragon dragon) {
            return TEXTURE;
        }

        @Override
        public ResourceLocation getAnimationResource(VoidDragon dragon) {
            return ANIMATION;
        }

        @Override
        public void setCustomAnimations(VoidDragon dragon, long instance, AnimationState<VoidDragon> state) {
            float partialTick = state.getPartialTick();
            for (Bone each : Bone.values()) {
                dragon.body().turn(each, partialTick, turn);
                getBone(each.id).ifPresent(bone -> {
                    bone.setRotX(turn.x);
                    bone.setRotY(turn.y);
                    bone.setRotZ(turn.z);
                    if (each == Bone.BODY) {
                        bone.setPosY(dragon.body().lift(partialTick));
                    }
                });
            }
        }
    }

    public VoidDragonRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        withScale(DragonBody.SIZE);
        shadowRadius = 0;
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    /** De 1 a 0 enquanto ele se desfaz. */
    private static float solid(VoidDragon dragon, float partialTick) {
        return dragon.deathTime == 0 ? 1 : 1 - Mth.clamp((dragon.deathTime + partialTick - 50) / (VoidDragon.DEATH_TICKS - 60), 0, 1);
    }

    @Override
    public Color getRenderColor(VoidDragon dragon, float partialTick, int light) {
        float solid = solid(dragon, partialTick);
        float heat = dragon.isScorched() ? 0.55F + 0.12F * Mth.sin((dragon.tickCount + partialTick) * 0.3F) : 0;
        return Color.ofRGBA(1, 1 - heat * 0.55F, 1 - heat, solid);
    }

    @Override
    public @Nullable RenderType getRenderType(VoidDragon dragon, ResourceLocation texture, @Nullable MultiBufferSource buffers, float partialTick) {
        return dragon.deathTime > 0 ? RenderType.entityTranslucent(texture) : RenderType.entityCutoutNoCull(texture);
    }

    /** O jogo pinta de vermelho quem está morrendo; ele se desfaz em luz, na própria cor. */
    @Override
    public int getPackedOverlay(VoidDragon dragon, float whiteness, float partialTick) {
        return dragon.deathTime > 0 ? OverlayTexture.NO_OVERLAY : super.getPackedOverlay(dragon, whiteness, partialTick);
    }

    @Override
    protected float getDeathMaxRotation(VoidDragon dragon) {
        return 0;
    }

    @Override
    public boolean shouldRender(VoidDragon dragon, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(VoidDragon dragon, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(dragon, yaw, partialTick, pose, buffers, light);
        float age = dragon.moveAge() + partialTick;
        Vec3 here = dragon.getPosition(partialTick);
        Vec3 camera = entityRenderDispatcher.camera.getPosition().subtract(here);
        if (dragon.move() == DragonMove.BREATH && age > BREATH_START - 14 && age < BREATH_END + 6) {
            Vec3 mouth = dragon.mouth(partialTick).subtract(here);
            Glow glow = new Glow(buffers.getBuffer(RenderType.lightning()), pose);
            float charge = Mth.clamp((age - BREATH_START + 14) / 14, 0, 1);
            float power = Mth.clamp(Math.min((age - BREATH_START) / 4, (BREATH_END + 6 - age) / 6), 0, 1);
            pose.pushPose();
            pose.translate(mouth.x, mouth.y, mouth.z);
            ball(pose, buffers, 0.8F + charge * 0.7F + power * 0.5F + Mth.sin(age * 1.7F) * 0.12F, power > 0 ? 1 : charge);
            pose.popPose();
            if (power > 0) {
                Vec3 end = dragon.aim().subtract(here);
                float beat = 1 + Mth.sin(age * 2.1F) * 0.08F;
                glow.ribbon(mouth, end, camera, 2.6F * power * beat, 0x6A18C8, 0xB44CFF, 0.5F);
                glow.ribbon(mouth, end, camera, 1.3F * power * beat, VoidDragon.COLOR, 0xFFF0FF, 0.95F);
                pose.pushPose();
                pose.translate(end.x, end.y, end.z);
                Glow floor = new Glow(buffers.getBuffer(RenderType.lightning()), pose);
                floor.ring(0.1F, 0.4F, 3.4F * beat, VoidDragon.COLOR, 0.8F, 0);
                ball(pose, buffers, 1.3F * power * beat, 0.8F);
                pose.popPose();
            }
        }
        if (dragon.move() == DragonMove.COLLAPSE && age > 14) {
            float grown = Mth.clamp((age - 14) / 126, 0, 1);
            pose.pushPose();
            pose.translate(0, 8 + grown * 5, 0);
            float size = 1.5F + grown * 9 + Mth.sin(age * 0.8F) * 0.25F;
            ball(pose, buffers, size, 0.35F + grown * 0.4F);
            pose.popPose();
        }
    }

    private static void ball(PoseStack pose, MultiBufferSource buffers, float size, float alpha) {
        Glow glow = new Glow(buffers.getBuffer(RenderType.lightning()), pose);
        glow.sphere(size * 0.45F, 0xFFE8FF, alpha * 0.9F);
        glow.sphere(size * 0.75F, 0xD08AFF, alpha * 0.45F);
        glow.sphere(size, 0x7A22D8, alpha * 0.3F);
    }
}
