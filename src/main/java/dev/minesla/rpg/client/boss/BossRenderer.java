package dev.minesla.rpg.client.boss;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.boss.AstralSerpent;
import dev.minesla.rpg.boss.BossEntity;
import dev.minesla.rpg.boss.BossKind;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;

/** Desenha um boss com as armas de verdade nas mãos. */
public final class BossRenderer extends GeoEntityRenderer<BossEntity> {
    private static final class Model extends GeoModel<BossEntity> {
        private final ResourceLocation geometry;
        private final ResourceLocation texture;
        private final ResourceLocation animation;

        private Model(BossKind kind) {
            geometry = Minesla.id("geo/entity/" + kind.id() + ".geo.json");
            texture = Minesla.id("textures/entity/" + kind.id() + ".png");
            animation = Minesla.id("animations/" + (kind == BossKind.ASTRAL_SERPENT ? "serpent" : "boss") + ".animation.json");
        }

        @Override
        public ResourceLocation getModelResource(BossEntity boss) {
            return geometry;
        }

        @Override
        public ResourceLocation getTextureResource(BossEntity boss) {
            return texture;
        }

        @Override
        public ResourceLocation getAnimationResource(BossEntity boss) {
            return animation;
        }

        @Override
        public void setCustomAnimations(BossEntity boss, long instance, AnimationState<BossEntity> state) {
            if (boss instanceof AstralSerpent serpent) {
                stretch(serpent, state.getPartialTick());
                return;
            }
            EntityModelData look = state.getData(DataTickets.ENTITY_MODEL_DATA);
            getBone("head").ifPresent(head -> {
                head.setRotX(head.getRotX() + look.headPitch() * Mth.DEG_TO_RAD);
                head.setRotY(head.getRotY() + look.netHeadYaw() * Mth.DEG_TO_RAD);
            });
        }

        /** Põe cada segmento no caminho por onde a cabeça passou, virado para o segmento da frente. */
        private void stretch(AstralSerpent serpent, float partialTick) {
            Vec3 ahead = null;
            for (int i = 0; i <= AstralSerpent.SEGMENTS; i++) {
                Vec3 at = serpent.offset(i, partialTick);
                Vec3 way = ahead == null ? serpent.getViewVector(partialTick) : ahead.subtract(at).normalize();
                ahead = at;
                GeoBone bone = getBone(i == 0 ? "head" : "seg" + i).orElse(null);
                if (bone == null) {
                    continue;
                }
                double scale = 16 / AstralSerpent.SCALE;
                bone.setPosX((float) (-at.x * scale));
                bone.setPosY((float) (at.y * scale + serpent.getBbHeight() / 2 * scale));
                bone.setPosZ((float) (at.z * scale));
                bone.setRotY((float) Mth.atan2(-way.x, -way.z));
                bone.setRotX((float) Math.asin(Mth.clamp(way.y, -1, 1)));
            }
        }
    }

    private static final class HeldWeapons extends BlockAndItemGeoLayer<BossEntity> {
        private final ItemStack main;
        private final ItemStack off;

        private HeldWeapons(BossRenderer renderer, BossKind kind) {
            super(renderer);
            main = kind.weapon(true);
            off = kind.weapon(false);
        }

        @Override
        protected @Nullable ItemStack getStackForBone(GeoBone bone, BossEntity boss) {
            return switch (bone.getName()) {
                case "rightHand" -> main.isEmpty() ? null : main;
                case "leftHand" -> off.isEmpty() ? null : off;
                default -> null;
            };
        }

        @Override
        protected ItemDisplayContext getTransformTypeForStack(GeoBone bone, ItemStack stack, BossEntity boss) {
            return ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        }

        @Override
        protected void renderStackForBone(PoseStack pose, GeoBone bone, ItemStack stack, BossEntity boss, MultiBufferSource buffers,
                float partialTick, int light, int overlay) {
            // A mesma pose de um item na mão do jogador, só que no tamanho do boss.
            float size = boss.kind().height() / 2.1F;
            pose.translate(0, -0.1F * size, 0);
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            pose.scale(size, size, size);
            super.renderStackForBone(pose, bone, stack, boss, buffers, partialTick, light, overlay);
        }
    }

    private final boolean serpent;

    public BossRenderer(EntityRendererProvider.Context context, BossKind kind) {
        super(context, new Model(kind));
        serpent = kind == BossKind.ASTRAL_SERPENT;
        shadowRadius = serpent ? 0 : kind.width() * 0.6F;
        if (serpent) {
            withScale(AstralSerpent.SCALE);
        }
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        if (!serpent) {
            addRenderLayer(new HeldWeapons(this, kind));
        }
    }

    @Override
    protected void applyRotations(BossEntity boss, PoseStack pose, float age, float yaw, float partialTick, float nativeScale) {
        // As peças da Serpente já vêm em coordenadas do mundo.
        if (!serpent) {
            super.applyRotations(boss, pose, age, yaw, partialTick, nativeScale);
        }
    }

    @Override
    protected float getDeathMaxRotation(BossEntity boss) {
        return 0;
    }

    @Override
    public boolean shouldRender(BossEntity boss, Frustum frustum, double x, double y, double z) {
        return true;
    }
}
