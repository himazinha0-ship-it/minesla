package dev.minesla.rpg.client.combat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.minesla.rpg.combat.CombatAction;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/** Rastros de lâmina e ondas de choque: fitas de luz curvas que varrem o ar e somem. */
public final class SlashEffects {
    /** Golpes comuns, com a animação e o formato do rastro de cada um. */
    enum Swing {
        SLASH("slash", 28), BACKHAND("backhand", -22), CHOP("chop", 84), THRUST("thrust", 0);

        private final String animation;
        private final float tilt;

        Swing(String animation, float tilt) {
            this.animation = animation;
            this.tilt = tilt;
        }

        String animation() {
            return animation;
        }
    }

    private static final int STEEL = 0xDCEBFF;
    private static final int GOLD = 0xFFD27A;
    private static final int EMBER = 0xFF9448;
    private static final int STORM = 0x6FD8FF;
    private static final int SEGMENTS = 28;

    private static final List<Trail> TRAILS = new ArrayList<>();

    /**
     * Um arco preso ao jogador ou parado no mundo.
     *
     * @param follow  jogador que o rastro acompanha, ou {@code null} se ele fica em {@code origin}
     * @param delay   ticks antes de aparecer
     * @param tilt    inclinação do plano do golpe, em graus
     * @param from    ângulo inicial da varredura; 0 é à frente, positivo é à direita
     * @param sweep   quanto a varredura gira, em graus
     * @param growth  quanto o raio cresce até o fim, em blocos
     */
    private record Trail(AbstractClientPlayer follow, Vec3 origin, float yaw, float pitch, float start, int delay,
            int life, float tilt, float from, float sweep, float inner, float outer, float growth, int color) {}

    private SlashEffects() {}

    static void swing(AbstractClientPlayer player, Swing swing, boolean leftArm) {
        float side = leftArm ? -1 : 1;
        if (swing == Swing.THRUST) {
            add(player, 1, 6, 90, -4, 8, 0.6F, 2.9F, 0.4F, STORM);
            add(player, 1, 6, 0, -4, 8, 0.6F, 2.9F, 0.4F, STORM);
            return;
        }
        float direction = swing == Swing.BACKHAND ? -side : side;
        int color = swing == Swing.CHOP ? GOLD : STEEL;
        add(player, 1, 7, swing.tilt * side, 75 * direction, -150 * direction, 1.6F, 2.4F, 0.1F, color);
    }

    static void play(AbstractClientPlayer player, CombatAction action) {
        switch (action) {
            case PARRY_SUCCESS -> {
                add(player, 0, 7, 45, -40, 80, 0.7F, 1.2F, 0.8F, GOLD);
                add(player, 0, 7, -45, -40, 80, 0.7F, 1.2F, 0.8F, GOLD);
            }
            case WHIRLWIND -> {
                for (int spin = 0; spin < 3; spin++) {
                    add(player, 1 + spin * 4, 8, 8 - spin * 8, 90, -360, 1.7F, 3.2F, 0.3F, spin == 2 ? GOLD : STEEL);
                }
            }
            case GROUND_SLAM -> add(player, 8, 8, 88, 100, -170, 1.3F, 2.9F, 0.2F, EMBER);
            case GROUND_SLAM_IMPACT -> {
                Vec3 center = player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(2.2));
                shockwave(center, 12, 0.4F, 1.3F, 3.6F, EMBER);
                shockwave(center, 9, 0.1F, 0.5F, 2.4F, GOLD);
            }
            case STORM_DASH -> {
                for (int tilt = 0; tilt < 180; tilt += 60) {
                    add(player, 4, 10, tilt, -7, 14, 0.4F, 3.2F, 0.3F, STORM);
                }
            }
            case STORM_DASH_IMPACT -> shockwave(player.position(), 10, 0.3F, 1.0F, 3.0F, STORM);
            case ROLL, PARRY -> { }
        }
    }

    private static void add(AbstractClientPlayer player, int delay, int life, float tilt, float from, float sweep,
            float inner, float outer, float growth, int color) {
        TRAILS.add(new Trail(player, null, player.getYRot(), player.getXRot(), now(0), delay, life, tilt, from, sweep,
                inner, outer, growth, color));
    }

    private static void shockwave(Vec3 center, int life, float inner, float outer, float growth, int color) {
        TRAILS.add(new Trail(null, center.add(0, 0.12, 0), 0, 0, now(0), 0, life, 0, 0, 360, inner, outer, growth, color));
    }

    private static float now(float partialTick) {
        return Minecraft.getInstance().levelRenderer.getTicks() + partialTick;
    }

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || TRAILS.isEmpty()) {
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float now = now(partialTick);
        TRAILS.removeIf(trail -> now - trail.start > trail.delay + trail.life || now < trail.start - 1
                || trail.follow != null && trail.follow.isRemoved());
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer buffer = buffers.getBuffer(RenderType.lightning());
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        for (Trail trail : TRAILS) {
            float age = now - trail.start - trail.delay;
            if (age > 0) {
                render(trail, age / trail.life, partialTick, pose, buffer, camera);
            }
        }
        buffers.endBatch(RenderType.lightning());
    }

    private static void render(Trail trail, float progress, float partialTick, PoseStack pose, VertexConsumer buffer,
            Vec3 camera) {
        Vec3 origin = trail.follow == null ? trail.origin
                : trail.follow.getPosition(partialTick).add(0, trail.follow.getEyeHeight() * 0.78, 0);
        pose.pushPose();
        pose.translate(origin.x - camera.x, origin.y - camera.y, origin.z - camera.z);
        pose.mulPose(Axis.YP.rotationDegrees(-trail.yaw));
        pose.mulPose(Axis.XP.rotationDegrees(trail.pitch));
        pose.mulPose(Axis.ZP.rotationDegrees(trail.tilt));
        // A varredura termina na metade da vida; o resto é o rastro se apagando.
        float reached = Mth.clamp(progress / 0.5F, 0, 1);
        reached = 1 - (1 - reached) * (1 - reached);
        float fade = 1 - Mth.clamp((progress - 0.35F) / 0.65F, 0, 1);
        float grow = trail.growth * (1 - (1 - progress) * (1 - progress));
        boolean closed = trail.follow == null;
        Matrix4f matrix = pose.last().pose();
        for (int i = 0; i < SEGMENTS; i++) {
            float a = (float) i / SEGMENTS;
            float b = (float) (i + 1) / SEGMENTS;
            ribbon(buffer, matrix, trail, grow, closed ? a : a * reached, closed ? b : b * reached,
                    fade * (closed ? 0.8F : a * a), fade * (closed ? 0.8F : b * b), closed ? 1 : a, closed ? 1 : b);
        }
        pose.popPose();
    }

    /** Um trecho do arco: transparente por dentro, colorido no meio e quase branco no fio. */
    private static void ribbon(VertexConsumer buffer, Matrix4f matrix, Trail trail, float grow, float a, float b,
            float alphaA, float alphaB, float widthA, float widthB) {
        float angleA = (trail.from + trail.sweep * a) * Mth.DEG_TO_RAD;
        float angleB = (trail.from + trail.sweep * b) * Mth.DEG_TO_RAD;
        float outer = trail.outer + grow;
        float width = trail.outer - trail.inner;
        float edge = outer - 0.12F;
        float innerA = edge - (width - 0.12F) * widthA;
        float innerB = edge - (width - 0.12F) * widthB;
        quad(buffer, matrix, angleA, angleB, innerA, innerB, edge, edge, trail.color, trail.color, 0, 0,
                alphaA * 0.55F, alphaB * 0.55F);
        quad(buffer, matrix, angleA, angleB, edge, edge, outer, outer, 0xFFFFFF, trail.color, alphaA, alphaB,
                alphaA * 0.3F, alphaB * 0.3F);
    }

    private static void quad(VertexConsumer buffer, Matrix4f matrix, float angleA, float angleB, float nearA,
            float nearB, float farA, float farB, int nearColor, int farColor, float nearAlphaA, float nearAlphaB,
            float farAlphaA, float farAlphaB) {
        // Os dois lados, porque o jogo descarta as faces de costas para a câmera.
        vertex(buffer, matrix, angleA, nearA, nearColor, nearAlphaA);
        vertex(buffer, matrix, angleA, farA, farColor, farAlphaA);
        vertex(buffer, matrix, angleB, farB, farColor, farAlphaB);
        vertex(buffer, matrix, angleB, nearB, nearColor, nearAlphaB);
        vertex(buffer, matrix, angleB, nearB, nearColor, nearAlphaB);
        vertex(buffer, matrix, angleB, farB, farColor, farAlphaB);
        vertex(buffer, matrix, angleA, farA, farColor, farAlphaA);
        vertex(buffer, matrix, angleA, nearA, nearColor, nearAlphaA);
    }

    private static void vertex(VertexConsumer buffer, Matrix4f matrix, float angle, float radius, int color, float alpha) {
        // Olhando para +Z, a direita do jogador é -X.
        buffer.addVertex(matrix, -Mth.sin(angle) * radius, 0, Mth.cos(angle) * radius)
                .setColor(color >> 16 & 255, color >> 8 & 255, color & 255, Math.round(Mth.clamp(alpha, 0, 1) * 255));
    }
}
