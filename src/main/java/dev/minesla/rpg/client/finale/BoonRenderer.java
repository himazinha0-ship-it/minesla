package dev.minesla.rpg.client.finale;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.minesla.rpg.client.magic.Glow;
import dev.minesla.rpg.finale.Boon;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;

/** A ajuda dos reis, desenhada só com luz. */
public final class BoonRenderer extends EntityRenderer<Boon> {
    private static final int ICE = 0x6FD0FF;
    private static final int HEALTH = 0x7CF09A;
    private static final int VOID = 0xA340F0;
    private static final int WAR = 0xFF5A2A;

    public BoonRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(Boon boon, Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(boon.getBoundingBox().inflate(8));
    }

    @Override
    public void render(Boon boon, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = boon.tickCount + partialTick;
        float strength = boon.strength(partialTick);
        float radius = boon.radius();
        pose.pushPose();
        switch (boon.kind()) {
            case DOME -> dome(pose, buffers, age, strength, radius);
            case HEALING -> healing(pose, buffers, age, strength, radius);
            case GATE, GREAT_GATE -> gate(boon, pose, buffers, age, strength, radius);
            case RALLY -> {
                Glow glow = glow(pose, buffers);
                glow.ring(0.08F, radius * 0.7F, radius, WAR, 0, 0.8F * strength);
                glow.tube(0.08F, radius, 0.9F, radius * 0.9F, 24, age * 0.06F, WAR, 0.55F * strength, 0xFFD27A, 0);
            }
        }
        pose.popPose();
        super.render(boon, yaw, partialTick, pose, buffers, light);
    }

    private static Glow glow(PoseStack pose, MultiBufferSource buffers) {
        return new Glow(buffers.getBuffer(RenderType.lightning()), pose);
    }

    /** Meia esfera de gelo, com faixas mais claras e pontas de cristal na base. */
    private static void dome(PoseStack pose, MultiBufferSource buffers, float age, float strength, float radius) {
        Glow glow = glow(pose, buffers);
        int rows = 7;
        for (int i = 0; i < rows; i++) {
            float a = Mth.HALF_PI * i / rows;
            float b = Mth.HALF_PI * (i + 1) / rows;
            float shine = 0.2F + 0.1F * Mth.sin(age * 0.12F + i);
            glow.tube(Mth.sin(a) * radius * strength, Mth.cos(a) * radius, Mth.sin(b) * radius * strength, Mth.cos(b) * radius, 10, i % 2 * 0.314F,
                    ICE, shine + 0.12F, 0xE6FAFF, shine);
        }
        glow.ring(0.07F, radius - 0.35F, radius, 0xE6FAFF, 0.1F, 0.9F * strength);
        glow.ring(0.06F, 0, radius, ICE, 0.05F, 0.3F * strength);
        for (int i = 0; i < 12; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(i * 30));
            pose.translate(radius, 0, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(-16));
            glow(pose, buffers).crystal(-0.3F, 0.4F, (1.1F + i % 3 * 0.35F) * strength, 0.24F, ICE, 0xFFFFFF, 0.8F * strength);
            pose.popPose();
        }
    }

    private static void healing(PoseStack pose, MultiBufferSource buffers, float age, float strength, float radius) {
        Glow glow = glow(pose, buffers);
        glow.ring(0.06F, 0, radius, HEALTH, 0.1F, 0.35F * strength);
        glow.ring(0.08F, radius - 0.25F, radius, 0xF0FFE8, 0.2F, 0.9F * strength);
        for (int i = 0; i < 3; i++) {
            float up = (age / 40 + i / 3F) % 1;
            glow.tube(up * 2.6F, radius * 0.95F, up * 2.6F + 0.25F, radius * 0.95F, 32, 0, HEALTH, 0.5F * (1 - up) * strength, HEALTH, 0);
        }
        for (int i = 0; i < 6; i++) {
            float up = (age / 50 + i * 0.37F) % 1;
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(i * 60 + age));
            pose.translate(radius * (0.35F + i % 3 * 0.22F), up * 2.4F, 0);
            glow(pose, buffers).crystal(-0.12F, 0, 0.18F, 0.09F, HEALTH, 0xFFFFFF, (1 - up) * strength);
            pose.popPose();
        }
    }

    /** Um arco em pé, com o vazio girando por dentro. */
    private static void gate(Boon boon, PoseStack pose, MultiBufferSource buffers, float age, float strength, float radius) {
        float open = Mth.sin(strength * Mth.HALF_PI);
        pose.translate(0, radius * 1.12F, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-boon.getYRot()));
        pose.mulPose(Axis.XP.rotationDegrees(90));
        pose.scale(open * 0.85F, 1, open * 1.1F);
        Glow glow = glow(pose, buffers);
        glow.ring(0, 0, radius, 0x240848, 0.95F, 0.85F);
        for (int i = 0; i < 4; i++) {
            float shrink = 1 - (age / 60 + i / 4F) % 1;
            glow.tube(0.02F * i, radius * shrink, 0.02F * i, radius * Math.max(0, shrink - 0.14F), 24, age * 0.05F, VOID, 0.75F * shrink, 0xF0B8FF, 0);
        }
        glow.tube(-0.2F, radius, 0.2F, radius, 28, -age * 0.02F, VOID, 0.95F, 0xF0B8FF, 0.95F);
        glow.ring(0, radius, radius * 1.3F, VOID, 0.8F, 0);
        for (int i = 0; i < 8; i++) {
            float turn = age * 0.03F + i * Mth.TWO_PI / 8;
            pose.pushPose();
            pose.translate(Mth.cos(turn) * radius * 1.08F, 0, Mth.sin(turn) * radius * 1.08F);
            glow(pose, buffers).crystal(-0.12F * radius, 0, 0.12F * radius, 0.05F * radius, VOID, 0xFFFFFF, 0.95F);
            pose.popPose();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(Boon boon) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
