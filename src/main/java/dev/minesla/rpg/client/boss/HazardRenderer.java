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
            } else if (kind == Hazard.Kind.DEBRIS && age > -10) {
                // A pedra acelera até o chão.
                rock(pose, buffers, age * age * 0.12F, age * 14, 1);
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
            case ICE_SPIKE -> {
                float up = Math.min(Math.min(1, age / 2), Math.max(0, (kind.life() - age) / 6));
                Glow glow = glow(pose, buffers);
                for (int i = 0; i < 5; i++) {
                    float angle = i * 2.5F;
                    float reach = i == 0 ? 0 : kind.radius() * 0.55F;
                    float tall = (i == 0 ? 2.6F : 1.5F + (i % 3) * 0.3F) * up;
                    pose.pushPose();
                    pose.translate(Mth.cos(angle) * reach, 0, Mth.sin(angle) * reach);
                    pose.mulPose(Axis.ZP.rotation(-Mth.cos(angle) * reach * 0.35F));
                    pose.mulPose(Axis.XP.rotation(Mth.sin(angle) * reach * 0.35F));
                    slab(pose, buffers, i % 2 == 0 ? Blocks.PACKED_ICE : Blocks.BLUE_ICE, 0.42F, tall * 0.7F, 0.42F, 0);
                    slab(pose, buffers, Blocks.PACKED_ICE, 0.24F, tall * 0.35F, 0.24F, tall * 0.7F);
                    pose.popPose();
                }
                glow.ring(0.02F, 0, kind.radius(), kind.light(), 0.5F * up, 0.05F);
            }
            case SPORES -> cloud(glow(pose, buffers), kind, age, fade);
            case WEB -> {
                Glow glow = glow(pose, buffers);
                for (int i = 1; i <= 4; i++) {
                    float reach = kind.radius() * i / 4;
                    glow.ring(0.02F, reach - 0.05F, reach, kind.light(), 0.7F * fade, 0.7F * fade);
                }
                for (int i = 0; i < 8; i++) {
                    float x = Mth.cos(i * Mth.PI / 4) * kind.radius();
                    float z = Mth.sin(i * Mth.PI / 4) * kind.radius();
                    float side = 0.03F;
                    glow.quad(new Vector3f(-z * side, 0.03F, x * side), new Vector3f(z * side, 0.03F, -x * side),
                            new Vector3f(x + z * side, 0.03F, z - x * side), new Vector3f(x - z * side, 0.03F, z + x * side),
                            kind.light(), 0.8F * fade, kind.color(), 0.6F * fade);
                }
                glow.ring(0.01F, 0, kind.radius(), kind.color(), 0.3F * fade, 0.15F * fade);
            }
            case LIGHTNING -> {
                Glow glow = glow(pose, buffers);
                // O raio muda de forma a cada dois ticks.
                int shape = hazard.getId() * 7 + (int) age / 2;
                float x = 0;
                float z = 0;
                for (int i = 0; i < 7; i++) {
                    float nextX = Mth.sin(shape * 1.9F + i * 2.3F) * 0.55F;
                    float nextZ = Mth.cos(shape * 1.3F + i * 1.7F) * 0.55F;
                    bolt(glow, x, i * 1.6F, z, nextX, (i + 1) * 1.6F, nextZ, 0.16F, kind.color(), 0.6F * fade);
                    bolt(glow, x, i * 1.6F, z, nextX, (i + 1) * 1.6F, nextZ, 0.06F, kind.light(), fade);
                    x = nextX;
                    z = nextZ;
                }
                glow.ring(0.05F, 0, kind.radius() * (0.4F + progress), kind.light(), 0.8F * fade, 0);
            }
            case BLOOD, VOID_POOL -> {
                Glow glow = glow(pose, buffers);
                glow.ring(0.01F, 0, kind.radius(), kind.color(), 0.85F * fade, 0.5F * fade);
                for (int i = 0; i < 3; i++) {
                    float grow = Mth.frac(age / 22 + i / 3F);
                    glow.ring(0.03F, kind.radius() * grow * 0.85F, kind.radius() * grow, kind.light(), 0, 0.6F * (1 - grow) * fade);
                }
            }
            case GEYSER -> {
                Glow glow = glow(pose, buffers);
                float tall = 5.5F * Math.min(1, age / 3) * (1 - progress * 0.4F);
                glow.tube(0, kind.radius() * 0.8F, tall, kind.radius() * 0.5F, 12, age * 0.5F, kind.color(), 0.8F * fade, kind.light(), 0.25F * fade);
                glow.tube(0, kind.radius() * 0.45F, tall * 1.15F, kind.radius() * 0.65F, 10, -age * 0.4F, kind.light(), 0.7F * fade, kind.light(), 0);
                glow.ring(0.04F, kind.radius() * 0.5F, kind.radius() * (1 + progress), kind.light(), 0.7F * fade, 0);
            }
            case CLOCK -> {
                Glow glow = glow(pose, buffers);
                glow.ring(0.04F, kind.radius() * 0.86F, kind.radius(), kind.light(), fade, fade);
                glow.ring(0.02F, 0, kind.radius(), kind.color(), 0.6F * fade, 0.25F * fade);
                glow.tube(0, kind.radius(), 2.6F * progress + 0.4F, kind.radius(), 12, 0, kind.color(), 0.6F * fade, kind.light(), 0);
                for (int i = 0; i < 2; i++) {
                    float angle = age * (i == 0 ? 0.9F : 0.12F);
                    float reach = kind.radius() * (i == 0 ? 0.85F : 0.55F);
                    bolt(glow, 0, 0.1F, 0, Mth.cos(angle) * reach, 0.1F, Mth.sin(angle) * reach, 0.12F, kind.light(), fade);
                }
            }
            case ECLIPSE -> {
                float open = Math.min(1, age / 3) * fade;
                new Glow(buffers.getBuffer(RenderType.debugQuads()), pose).tube(0, kind.radius() * 0.6F * open, 4.5F, 0.1F, 10, age * 0.2F,
                        0x07020E, 1, 0x07020E, 1);
                Glow glow = glow(pose, buffers);
                glow.tube(0, kind.radius() * 0.8F * open, 5, 0.3F, 12, -age * 0.3F, kind.light(), 0.7F * open, kind.color(), 0);
                glow.ring(0.05F, kind.radius() * 0.6F, kind.radius(), kind.light(), 0.9F * open, 0);
            }
            case DEBRIS -> {
                float shrink = Math.max(0, 1 - Math.max(0, age - 12) / 10);
                rock(pose, buffers, 0.1F, hazard.getId() * 40, shrink);
                glow(pose, buffers).ring(0.05F, kind.radius() * Math.min(1, age / 6), kind.radius() * (0.6F + Math.min(1, age / 6)), kind.light(),
                        0, 0.5F * Math.max(0, 1 - age / 8));
            }
            case VOID_RIFT -> rift(pose, buffers, kind, age, fade * Math.min(1, age / 5));
        }
    }

    /** Nuvem baixa: bolas de luz que sobem e descem. */
    private static void cloud(Glow glow, Hazard.Kind kind, float age, float fade) {
        glow.ring(0.01F, 0, kind.radius(), kind.color(), 0.5F * fade, 0.12F * fade);
        for (int i = 0; i < 9; i++) {
            float angle = i * 2.4F + age * 0.01F;
            float reach = kind.radius() * (0.15F + 0.75F * i / 9);
            float y = 0.35F + 0.25F * Mth.sin(age * 0.12F + i);
            float x = Mth.cos(angle) * reach;
            float z = Mth.sin(angle) * reach;
            float size = 0.16F + 0.08F * Mth.sin(age * 0.2F + i * 2);
            bolt(glow, x, y - size, z, x, y + size, z, size, kind.light(), 0.55F * fade);
        }
    }

    /** Faixa em cruz entre dois pontos, visível de qualquer lado. */
    private static void bolt(Glow glow, float x, float y, float z, float toX, float toY, float toZ, float width, int color, float alpha) {
        Vector3f way = new Vector3f(toX - x, toY - y, toZ - z).normalize();
        Vector3f side = (Math.abs(way.y) > 0.9F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0)).cross(way).normalize(width);
        Vector3f other = new Vector3f(way).cross(side).normalize(width);
        for (Vector3f edge : new Vector3f[] {side, other}) {
            glow.quad(new Vector3f(x, y, z).sub(edge), new Vector3f(x, y, z).add(edge), new Vector3f(toX, toY, toZ).add(edge),
                    new Vector3f(toX, toY, toZ).sub(edge), color, alpha, color, alpha);
        }
    }

    private static void rock(PoseStack pose, MultiBufferSource buffers, float y, float turn, float size) {
        pose.pushPose();
        pose.translate(0, y, 0);
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        pose.mulPose(Axis.ZP.rotationDegrees(turn * 0.4F % 40));
        slab(pose, buffers, Blocks.COBBLED_DEEPSLATE, 1.1F * size, 0.9F * size, 1.1F * size, 0);
        slab(pose, buffers, Blocks.COBBLESTONE, 0.6F * size, 0.5F * size, 1.4F * size, 0.1F);
        pose.popPose();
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
