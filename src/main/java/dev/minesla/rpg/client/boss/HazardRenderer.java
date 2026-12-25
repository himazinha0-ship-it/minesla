package dev.minesla.rpg.client.boss;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.minesla.rpg.client.magic.Glow;
import dev.minesla.rpg.entity.Hazard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.joml.Vector3f;

/** O aviso no chão, que se enche até o golpe, e depois o que acontece. */
public final class HazardRenderer extends EntityRenderer<Hazard> {
    public HazardRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(Hazard hazard, Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(hazard.getBoundingBox().inflate(6));
    }

    @Override
    public void render(Hazard hazard, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        Hazard.Kind kind = hazard.kind();
        float age = hazard.tickCount + partialTick - hazard.delay();
        pose.pushPose();
        pose.translate(0, 0.06, 0);
        pose.mulPose(Axis.YP.rotationDegrees(hazard.getYRot()));
        if (age < 0) {
            warn(glow(pose, buffers), kind, 1 + age / Math.max(1, hazard.delay()));
            if (kind == Hazard.Kind.STAR) {
                star(pose, buffers, kind, -age);
            }
        } else {
            float progress = Mth.clamp(age / kind.life(), 0, 1);
            strike(hazard, pose, buffers, age, progress);
        }
        pose.popPose();
    }

    private static Glow glow(PoseStack pose, MultiBufferSource buffers) {
        return new Glow(buffers.getBuffer(RenderType.lightning()), pose);
    }

    private static void warn(Glow glow, Hazard.Kind kind, float progress) {
        float radius = kind == Hazard.Kind.VOID_RIFT ? 2 : kind.radius();
        glow.ring(0, 0, radius * progress, kind.color(), 0.15F, 0.45F);
        glow.ring(0.01F, radius - 0.12F, radius, kind.light(), 0.3F, 0.9F);
    }

    private static void star(PoseStack pose, MultiBufferSource buffers, Hazard.Kind kind, float left) {
        pose.pushPose();
        pose.translate(0, left * 0.9 + 0.5, 0);
        Glow glow = glow(pose, buffers);
        glow.tube(0, 0.45F, 5, 0, 8, 0, kind.color(), 0.6F, kind.color(), 0);
        glow.crystal(-0.8F, 0, 0.8F, 0.55F, kind.color(), kind.light(), 1);
        pose.popPose();
    }

    private static void strike(Hazard hazard, PoseStack pose, MultiBufferSource buffers, float age, float progress) {
        Hazard.Kind kind = hazard.kind();
        float fade = Math.min(1, (1 - progress) * 3);
        switch (kind) {
            case TOMBSTONE -> {
                // Sobe em 3 ticks e afunda no fim.
                float up = Math.min(Math.min(1, age / 3), Math.max(0, (kind.life() - age) / 8));
                pose.pushPose();
                pose.translate(0, -2.4F * (1 - up), 0);
                pose.mulPose(Axis.ZP.rotationDegrees((hazard.getId() % 5 - 2) * 4));
                slab(pose, buffers, Blocks.MOSSY_STONE_BRICKS, 1.3F, 1.7F, 0.4F, 0);
                slab(pose, buffers, Blocks.CHISELED_STONE_BRICKS, 0.95F, 0.45F, 0.4F, 1.7F);
                slab(pose, buffers, Blocks.COARSE_DIRT, 1.7F, 0.3F, 0.9F, -0.1F);
                pose.popPose();
                glow(pose, buffers).tube(0, 1.1F, 2.4F, 0.6F, 12, 0, kind.color(), 0.5F * (1 - Math.min(1, age / 10)), kind.light(), 0);
            }
            case ARCANE_RUNE, STAR -> {
                Glow glow = glow(pose, buffers);
                glow.tube(0, kind.radius(), 3.5F * (0.3F + progress), kind.radius() * 0.5F, 6, age * 0.2F, kind.color(), (1 - progress) * 0.9F, kind.light(), 0);
                glow.ring(0.05F, kind.radius() * progress, kind.radius() * (0.4F + progress), kind.light(), 0, 1 - progress);
                glow.crystal(0, 0.9F, 3 * (1 - progress), 0.5F * (1 - progress), kind.color(), kind.light(), 1 - progress);
            }
            case FIRE_PILLAR -> {
                Glow glow = glow(pose, buffers);
                float tall = 6.5F * Math.min(1, age / 3);
                glow.tube(0, kind.radius() * 0.95F, tall, kind.radius() * 0.45F, 14, age * 0.3F, kind.color(), 0.85F * fade, 0xFF2A00, 0);
                glow.tube(0, kind.radius() * 0.55F, tall * 0.85F, kind.radius() * 0.2F, 10, -age * 0.4F, kind.light(), 0.95F * fade, kind.color(), 0);
            }
            case FISSURE, ASH -> {
                Glow glow = glow(pose, buffers);
                boolean lava = kind == Hazard.Kind.FISSURE;
                glow.ring(0, 0, kind.radius(), lava ? kind.light() : kind.color(), 0.7F * fade, 0.05F * fade);
                int tongues = lava ? 7 : 11;
                for (int i = 0; i < tongues; i++) {
                    float angle = i * 2.4F;
                    float reach = kind.radius() * (0.15F + 0.75F * i / tongues);
                    float tall = (lava ? 0.55F : 0.75F) * (0.7F + 0.5F * Mth.sin(age * 0.45F + i * 1.7F)) * fade;
                    float x = Mth.cos(angle) * reach;
                    float z = Mth.sin(angle) * reach;
                    float side = Mth.cos(angle + 1) * 0.18F;
                    float depth = Mth.sin(angle + 1) * 0.18F;
                    glow.quad(new Vector3f(x - side, 0, z - depth), new Vector3f(x + side, 0, z + depth), new Vector3f(x + 0.02F, tall, z),
                            new Vector3f(x - 0.02F, tall, z), kind.light(), 0.85F * fade, 0xFF2A00, 0.1F);
                }
            }
            case VOID_RIFT -> rift(pose, buffers, kind, age, fade * Math.min(1, age / 5));
        }
    }

    /** Rasgo vertical no ar com um disco de poeira girando. */
    private static void rift(PoseStack pose, MultiBufferSource buffers, Hazard.Kind kind, float age, float open) {
        pose.pushPose();
        pose.translate(0, 1.5, 0);
        new Glow(buffers.getBuffer(RenderType.debugQuads()), pose).crystal(-1.4F * open, 0, 1.4F * open, 0.32F * open, 0x05000A, 0x05000A, 1);
        Glow glow = glow(pose, buffers);
        glow.crystal(-1.8F * open, 0, 1.8F * open, 0.5F * open, kind.color(), kind.light(), 0.6F);
        pose.mulPose(Axis.XP.rotationDegrees(12));
        for (int i = 0; i < 3; i++) {
            float shrink = 1 - Mth.frac(age / 24 + i / 3F);
            glow(pose, buffers).ring(0, kind.radius() * shrink * 0.8F, kind.radius() * shrink, kind.color(), 0, 0.5F * (1 - shrink) * open);
        }
        pose.popPose();
        glow(pose, buffers).ring(0, 0, kind.radius(), kind.color(), 0.25F * open, 0.02F);
    }

    private static void slab(PoseStack pose, MultiBufferSource buffers, Block block, float width, float height, float depth, float y) {
        pose.pushPose();
        pose.translate(-width / 2, y, -depth / 2);
        pose.scale(width, height, depth);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(block.defaultBlockState(), pose, buffers, LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(Hazard hazard) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
