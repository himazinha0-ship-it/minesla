package dev.minesla.rpg.client.magic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.minesla.rpg.entity.SpellZone;
import dev.minesla.rpg.magic.School;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.joml.Vector3f;

/** Desenha as magias que ficam no mundo. */
public final class SpellZoneRenderer extends EntityRenderer<SpellZone> {
    public SpellZoneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    /** As áreas são bem maiores que a caixa da entidade. */
    @Override
    public boolean shouldRender(SpellZone entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(SpellZone zone, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = zone.tickCount + partialTick;
        School school = zone.spell().school();
        float fade = Mth.clamp(Math.min(age / 6, (zone.life() - age) / 8), 0, 1);
        float radius = (float) zone.radius();
        pose.pushPose();
        pose.translate(0, 0.08, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-zone.getYRot()));
        switch (zone.spell()) {
            case FLAME_WALL -> flameWall(pose, buffers, (float) zone.wallHalf(), age, fade);
            case ERUPTION -> {
                seal(pose, buffers, school, radius, age, fade);
                float burst = 1 - Mth.frac((age - 8) / 11);
                if (age > 8) {
                    glow(pose, buffers).tube(0, 1.6F, 5.5F * (1.2F - burst), 0.5F, 14, age * 0.2F, 0xFF4A00, burst * 0.8F, school.light(), 0);
                }
            }
            case METEOR -> meteor(pose, buffers, school, radius, age, fade);
            case FROZEN_GROUND -> {
                Glow glow = glow(pose, buffers);
                float reach = radius * Math.min(1, age / 8);
                glow.ring(0, 0, reach, school.color(), 0.1F * fade, 0.3F * fade);
                glow.ring(0.02F, reach - 0.25F, reach, school.light(), 0, 0.8F * fade);
                crystals(pose, buffers, school, zone.getId(), 14, reach, 0.9F, fade);
            }
            case ICE_PRISON -> {
                float grow = Math.min(1, age / 4);
                crystals(pose, buffers, school, zone.getId(), 10, 0.9F, 2.6F * grow, 0.9F);
                glow(pose, buffers).crystal(-0.2F, 1.2F * grow, 3.2F * grow, 1.0F, school.color(), school.light(), 0.4F);
            }
            case BLIZZARD -> {
                seal(pose, buffers, school, radius, age, fade * 0.7F);
                Glow glow = glow(pose, buffers);
                for (int i = 0; i < 3; i++) {
                    glow.tube(0.3F + i * 1.3F, radius * (0.9F - i * 0.12F), 1.5F + i * 1.3F, radius * (0.75F - i * 0.1F), 20,
                            age * (0.16F + i * 0.05F), school.light(), 0.02F, school.color(), 0.16F * fade);
                }
            }
            case AVALANCHE -> avalanche(zone, pose, buffers, school, age, fade);
            case STATIC_FIELD -> {
                seal(pose, buffers, school, radius, age * 2, fade);
                Glow glow = glow(pose, buffers);
                float pulse = Mth.frac(age / 12);
                glow.ring(0.05F, radius * pulse * 0.85F, radius * pulse, school.light(), 0, (1 - pulse) * fade);
                pose.pushPose();
                pose.translate(0, 0.9 + Mth.sin(age * 0.2F) * 0.1, 0);
                pose.mulPose(Axis.YP.rotationDegrees(age * 12));
                glow(pose, buffers).crystal(-0.5F, 0, 0.5F, 0.25F, school.color(), 0xFFFFFF, fade);
                pose.popPose();
            }
            case STORM -> {
                seal(pose, buffers, school, radius, age, fade * 0.8F);
                Glow glow = glow(pose, buffers);
                for (int i = 0; i < 3; i++) {
                    glow.ring(13.5F + i * 0.4F, 1 + i, radius * (1 - i * 0.18F), 0x39406A, 0.75F * fade, 0);
                }
            }
            case JUDGMENT -> judgment(pose, buffers, school, radius, age);
            case RIFT -> rift(pose, buffers, school, (float) zone.riftLength(), age, fade);
            case BLACK_HOLE -> blackHole(pose, buffers, school, age, zone.life());
            default -> { }
        }
        pose.popPose();
    }

    private static Glow glow(PoseStack pose, MultiBufferSource buffers) {
        return new Glow(buffers.getBuffer(RenderType.lightning()), pose);
    }

    /** Selo mágico no chão: dois anéis e uma estrela girando. */
    private static void seal(PoseStack pose, MultiBufferSource buffers, School school, float radius, float age, float alpha) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(age * 1.5F));
        Glow glow = glow(pose, buffers);
        glow.ring(0, 0, radius, school.color(), 0, 0.22F * alpha);
        glow.ring(0.01F, radius * 0.95F, radius, school.light(), 0.2F * alpha, 0.9F * alpha);
        glow.ring(0.01F, radius * 0.62F, radius * 0.66F, school.light(), 0.7F * alpha, 0.2F * alpha);
        for (int star = 0; star < 2; star++) {
            for (int i = 0; i < 3; i++) {
                float a = Mth.TWO_PI * (i / 3F + star / 6F);
                float b = a + Mth.TWO_PI / 3;
                line(glow, Mth.cos(a) * radius * 0.95F, Mth.sin(a) * radius * 0.95F, Mth.cos(b) * radius * 0.95F,
                        Mth.sin(b) * radius * 0.95F, 0.07F, school.light(), 0.7F * alpha);
            }
        }
        pose.popPose();
    }

    private static void line(Glow glow, float x1, float z1, float x2, float z2, float width, int color, float alpha) {
        float length = Mth.sqrt((x2 - x1) * (x2 - x1) + (z2 - z1) * (z2 - z1));
        float sideX = -(z2 - z1) / length * width;
        float sideZ = (x2 - x1) / length * width;
        glow.quad(new Vector3f(x1 - sideX, 0.015F, z1 - sideZ), new Vector3f(x2 - sideX, 0.015F, z2 - sideZ),
                new Vector3f(x2 + sideX, 0.015F, z2 + sideZ), new Vector3f(x1 + sideX, 0.015F, z1 + sideZ),
                color, alpha, color, alpha);
    }

    private static void flameWall(PoseStack pose, MultiBufferSource buffers, float half, float age, float fade) {
        Glow glow = glow(pose, buffers);
        int tongues = 22;
        for (int i = 0; i < tongues; i++) {
            float x = -half + 2 * half * i / tongues;
            float next = x + 2 * half / tongues;
            float height = (2.2F + 0.8F * Mth.sin(age * 0.5F + i * 1.9F) + 0.5F * Mth.sin(age * 0.9F + i * 4.1F)) * fade;
            for (int layer = -1; layer <= 1; layer++) {
                float z = layer * 0.22F;
                float tall = height * (layer == 0 ? 1 : 0.72F);
                glow.quad(new Vector3f(x - 0.12F, 0, z), new Vector3f(next + 0.12F, 0, z),
                        new Vector3f((x + next) / 2 + 0.05F, tall, z), new Vector3f((x + next) / 2 - 0.05F, tall, z),
                        layer == 0 ? 0xFFD27A : 0xFF6A10, 0.75F * fade, 0xFF2A00, 0);
            }
        }
    }

    private static void meteor(PoseStack pose, MultiBufferSource buffers, School school, float radius, float age, float fade) {
        seal(pose, buffers, school, radius, age * 2, Math.min(1, age / 8) * fade);
        float left = SpellZone.METEOR_FALL - age;
        if (left < 0) {
            float wave = -left / 14;
            glow(pose, buffers).ring(0.3F, radius * wave * 0.7F, radius * (0.4F + wave), school.light(), 0, (1 - wave) * 0.9F);
            glow(pose, buffers).tube(0, radius * 0.5F, 6 * wave + 1, radius * 0.2F, 18, 0, 0xFF5A10, 1 - wave, school.light(), 0);
            return;
        }
        pose.pushPose();
        pose.translate(left * 0.35, left * 1.05 + 1, left * 0.35);
        // Cauda apontando para trás, na linha da queda.
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(45));
        pose.mulPose(Axis.XP.rotationDegrees(25));
        Glow glow = glow(pose, buffers);
        glow.tube(-0.5F, 1.9F, 9, 0.2F, 12, age * 0.3F, 0xFF6A10, 0.7F, 0xFF2A00, 0);
        glow.tube(-0.2F, 1.4F, 6, 0.1F, 12, -age * 0.3F, school.light(), 0.7F, 0xFF6A10, 0);
        glow.sphere(2.0F, 0xFF5A10, 0.4F);
        pose.popPose();
        pose.mulPose(Axis.YP.rotationDegrees(age * 9));
        pose.mulPose(Axis.XP.rotationDegrees(age * 13));
        block(pose, buffers, Blocks.MAGMA_BLOCK, 2.0F, LightTexture.FULL_BRIGHT);
        pose.mulPose(Axis.ZP.rotationDegrees(45));
        block(pose, buffers, Blocks.BLACKSTONE, 1.9F, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    private static void block(PoseStack pose, MultiBufferSource buffers, Block block, float size, int light) {
        pose.pushPose();
        pose.scale(size, size, size);
        pose.translate(-0.5, -0.5, -0.5);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(block.defaultBlockState(), pose, buffers, light,
                OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    private static void crystals(PoseStack pose, MultiBufferSource buffers, School school, int seed, int count, float radius,
            float height, float alpha) {
        RandomSource random = RandomSource.create(seed);
        for (int i = 0; i < count; i++) {
            float angle = random.nextFloat() * 360;
            float distance = radius * (0.35F + 0.6F * random.nextFloat());
            float tall = height * (0.5F + random.nextFloat() * 0.6F);
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(angle));
            pose.translate(distance, 0, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(-22 * random.nextFloat()));
            glow(pose, buffers).crystal(-0.1F, tall * 0.35F, tall, 0.1F + tall * 0.12F, school.color(), school.light(), alpha * 0.85F);
            pose.popPose();
        }
    }

    private static void avalanche(SpellZone zone, PoseStack pose, MultiBufferSource buffers, School school, float age, float fade) {
        RandomSource random = RandomSource.create(zone.getId());
        int light = getLight(zone);
        pose.scale(zone.area(), 1, 1);
        for (int i = 0; i < 26; i++) {
            float x = random.nextFloat() * 8 - 4;
            float back = random.nextFloat() * 2.4F;
            float size = (0.6F + random.nextFloat() * 1.1F) * fade;
            float bounce = Math.abs(Mth.sin(age * 0.45F + i)) * 0.9F;
            pose.pushPose();
            pose.translate(x, size / 2 + bounce, -back + 0.6);
            pose.mulPose(Axis.XP.rotationDegrees(age * 22 + i * 40));
            pose.mulPose(Axis.ZP.rotationDegrees(i * 70));
            block(pose, buffers, i % 3 == 0 ? Blocks.PACKED_ICE : Blocks.SNOW_BLOCK, size, light);
            pose.popPose();
        }
        glow(pose, buffers).quad(new Vector3f(-4.5F, 0, 1.2F), new Vector3f(4.5F, 0, 1.2F), new Vector3f(3.8F, 2.6F, 0),
                new Vector3f(-3.8F, 2.6F, 0), school.light(), 0.4F * fade, school.color(), 0);
    }

    private static int getLight(SpellZone zone) {
        return LevelRenderer.getLightColor(zone.level(), zone.blockPosition().above());
    }

    private static void judgment(PoseStack pose, MultiBufferSource buffers, School school, float radius, float age) {
        float charge = Math.min(1, age / SpellZone.JUDGMENT_CHARGE);
        float after = Math.max(0, age - SpellZone.JUDGMENT_CHARGE) / 14;
        seal(pose, buffers, school, radius, age * 3, charge * (1 - after));
        for (int i = 1; i <= 3; i++) {
            pose.pushPose();
            pose.translate(0, i * 4, 0);
            seal(pose, buffers, school, radius * (1 - i * 0.2F) * charge, age * (i % 2 == 0 ? 5 : -5), charge * (1 - after) * 0.8F);
            pose.popPose();
        }
        Glow glow = glow(pose, buffers);
        glow.tube(0, 0.15F + charge * 0.2F, 30, 0.15F, 8, 0, school.light(), charge * 0.5F * (1 - after), school.color(), 0);
        if (after > 0) {
            float width = 2.2F * (1 - after);
            glow.tube(0, width, 40, width, 16, 0, 0xFFFFFF, 0.9F * (1 - after), school.light(), 0.6F * (1 - after));
            glow.tube(0, width * 1.7F, 40, width * 1.5F, 16, 0, school.color(), 0.5F * (1 - after), school.color(), 0.2F * (1 - after));
            glow.ring(0.2F, radius * after, radius * (0.4F + after), school.light(), 0, 1 - after);
        }
    }

    /** Um rasgo comprido no ar: escuro no meio, com a borda acesa. */
    private static void rift(PoseStack pose, MultiBufferSource buffers, School school, float length, float age, float fade) {
        float open = Math.min(length, age);
        int steps = 24;
        for (int pass = 0; pass < 2; pass++) {
            Glow glow = new Glow(buffers.getBuffer(pass == 0 ? RenderType.debugQuads() : RenderType.lightning()), pose);
            for (int i = 0; i < steps; i++) {
                float a = (float) i / steps;
                float b = (float) (i + 1) / steps;
                float middleA = 1.3F + 0.25F * Mth.sin(a * 17 + age * 0.2F);
                float middleB = 1.3F + 0.25F * Mth.sin(b * 17 + age * 0.2F);
                float halfA = Mth.sin(a * Mth.PI) * (0.9F + 0.12F * Mth.sin(a * 31 + age * 0.5F)) * fade;
                float halfB = Mth.sin(b * Mth.PI) * (0.9F + 0.12F * Mth.sin(b * 31 + age * 0.5F)) * fade;
                if (pass == 0) {
                    glow.quad(new Vector3f(0, middleA - halfA, a * open), new Vector3f(0, middleB - halfB, b * open),
                            new Vector3f(0, middleB + halfB, b * open), new Vector3f(0, middleA + halfA, a * open),
                            0x0A0014, 0.95F, 0x1A0030, 0.95F);
                } else {
                    for (int side = -1; side <= 1; side += 2) {
                        glow.quad(new Vector3f(0, middleA + side * halfA, a * open), new Vector3f(0, middleB + side * halfB, b * open),
                                new Vector3f(0, middleB + side * (halfB + 0.45F * fade), b * open),
                                new Vector3f(0, middleA + side * (halfA + 0.45F * fade), a * open),
                                school.light(), fade, school.color(), 0);
                    }
                }
            }
        }
        glow(pose, buffers).quad(new Vector3f(-1.6F, 0, 0), new Vector3f(-1.6F, 0, open), new Vector3f(0, 0, open),
                new Vector3f(0, 0, 0), school.color(), 0, school.color(), 0.5F * fade);
        glow(pose, buffers).quad(new Vector3f(1.6F, 0, 0), new Vector3f(1.6F, 0, open), new Vector3f(0, 0, open),
                new Vector3f(0, 0, 0), school.color(), 0, school.color(), 0.5F * fade);
    }

    private static void blackHole(PoseStack pose, MultiBufferSource buffers, School school, float age, int life) {
        float size = Math.min(1, age / 15);
        float left = life - age;
        if (left < 8) {
            // Encolhe antes de explodir.
            size = Math.max(0.05F, left / 8);
        }
        pose.pushPose();
        pose.translate(0, SpellZone.BLACK_HOLE_HEIGHT, 0);
        new Glow(buffers.getBuffer(RenderType.debugQuads()), pose).sphere(1.35F * size, 0x000000, 1);
        glow(pose, buffers).sphere(1.6F * size, school.color(), 0.3F);
        pose.mulPose(Axis.XP.rotationDegrees(18));
        pose.mulPose(Axis.ZP.rotationDegrees(12));
        pose.mulPose(Axis.YP.rotationDegrees(age * 14));
        Glow disk = glow(pose, buffers);
        disk.ring(0, 1.45F * size, 2.0F * size, school.light(), 1, 0.7F);
        disk.ring(0.01F, 2.0F * size, 3.6F * size, school.color(), 0.7F, 0);
        for (int arm = 0; arm < 3; arm++) {
            for (int i = 0; i < 14; i++) {
                float a = arm * Mth.TWO_PI / 3 + i * 0.16F;
                float b = a + 0.16F;
                float near = (1.6F + i * 0.2F) * size;
                float far = (1.8F + i * 0.2F) * size;
                disk.quad(new Vector3f(Mth.cos(a) * near, 0.03F, Mth.sin(a) * near), new Vector3f(Mth.cos(b) * far, 0.03F, Mth.sin(b) * far),
                        new Vector3f(Mth.cos(b) * (far + 0.35F), 0.03F, Mth.sin(b) * (far + 0.35F)),
                        new Vector3f(Mth.cos(a) * (near + 0.35F), 0.03F, Mth.sin(a) * (near + 0.35F)),
                        0xFFFFFF, 0.8F * (1 - i / 14F), school.light(), 0);
            }
        }
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(SpellZone entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
