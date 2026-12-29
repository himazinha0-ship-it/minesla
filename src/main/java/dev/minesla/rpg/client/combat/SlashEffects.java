package dev.minesla.rpg.client.combat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.minesla.rpg.combat.CombatAction;
import dev.minesla.rpg.combat.skill.SwordWaveCast;
import dev.minesla.rpg.network.ArcPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/** Rastros de lâmina e ondas de choque: fitas de luz curvas que varrem o ar e somem. */
public final class SlashEffects {
    /** Golpes comuns, com a animação e o formato do rastro de cada um. */
    enum Swing {
        SLASH("slash", 28, 6), BACKHAND("backhand", -22, 6), FINISH("finish", 64, 7), CHOP("chop", 84, 7), RISE("rise", -76, 6.5F),
        THRUST("thrust", 0, 6), STAB("stab", 0, 4), SMASH("smash", 88, 10), CLEAVE("cleave", 34, 8), CLEAVE_BACK("cleave_back", -30, 8),
        LUNGE("lunge", 0, 7), SCYTHE("scythe", 10, 8), SCYTHE_BACK("scythe_back", -8, 8);

        private final String animation;
        private final float tilt;
        /** Em quantos ticks a lâmina chega ao fim do golpe. Um ataque mais curto que isso acelera a animação. */
        private final float beat;

        Swing(String animation, float tilt, float beat) {
            this.animation = animation;
            this.tilt = tilt;
            this.beat = beat;
        }

        float beat() {
            return beat;
        }

        String animation() {
            return animation;
        }
    }

    private static final int STEEL = 0xDCEBFF;
    private static final int GOLD = 0xFFD27A;
    private static final int EMBER = 0xFF9448;
    private static final int STORM = 0x6FD8FF;
    private static final int SOUL = 0x8DF5C8;
    private static final int SHADOW = 0xB08CFF;
    private static final int EARTH = 0xD9A066;
    private static final int SEGMENTS = 28;

    private static final List<Trail> TRAILS = new ArrayList<>();

    /**
     * Um arco preso ao jogador ou parado no mundo.
     *
     * @param follow  quem o rastro acompanha, ou {@code null} se ele fica em {@code origin}
     * @param delay   ticks antes de aparecer
     * @param tilt    inclinação do plano do golpe, em graus
     * @param from    ângulo inicial da varredura; 0 é à frente, positivo é à direita
     * @param sweep   quanto a varredura gira, em graus
     * @param velocity deslocamento por tick de um rastro solto no mundo
     * @param growth  quanto o raio cresce até o fim, em blocos
     */
    private record Trail(LivingEntity follow, Vec3 origin, float yaw, float pitch, float start, float delay,
            float life, float tilt, float from, float sweep, float inner, float outer, float growth, int color, Vec3 velocity) {
        Trail faster(float speed) {
            return new Trail(follow, origin, yaw, pitch, start, delay / speed, Math.max(3, life / speed), tilt, from, sweep, inner, outer,
                    growth, color, velocity);
        }
    }

    private SlashEffects() {}

    static void swing(AbstractClientPlayer player, Swing swing, boolean leftArm, float speed) {
        float side = leftArm ? -1 : 1;
        boolean back = swing == Swing.BACKHAND || swing == Swing.RISE || swing == Swing.CLEAVE_BACK || swing == Swing.SCYTHE_BACK;
        float direction = back ? -side : side;
        float tilt = swing.tilt * side;
        int first = TRAILS.size();
        switch (swing) {
            case STAB -> add(player, 1, 5, 60, -7, 14, 0.5F, 2.0F, 0.3F, SHADOW);
            case LUNGE -> {
                add(player, 2, 7, 90, -4, 8, 0.6F, 3.8F, 0.5F, STEEL);
                add(player, 2, 7, 0, -4, 8, 0.6F, 3.8F, 0.5F, STEEL);
            }
            case THRUST -> {
                add(player, 1, 6, 90, -4, 8, 0.6F, 2.9F, 0.4F, STORM);
                add(player, 1, 6, 0, -4, 8, 0.6F, 2.9F, 0.4F, STORM);
            }
            case SMASH -> add(player, 3, 8, tilt, 95 * direction, -160 * direction, 1.6F, 2.9F, 0.2F, EARTH);
            case CLEAVE, CLEAVE_BACK -> add(player, 2, 9, tilt, 95 * direction, -190 * direction, 1.7F, 3.5F, 0.2F, STEEL);
            case SCYTHE, SCYTHE_BACK -> add(player, 2, 9, tilt, 110 * direction, -220 * direction, 2.0F, 3.3F, 0.1F, SOUL);
            case FINISH -> add(player, 1, 8, tilt, 95 * direction, -180 * direction, 1.5F, 2.7F, 0.2F, STEEL);
            case CHOP, RISE -> add(player, 1, 7, tilt, 75 * direction, -150 * direction, 1.6F, 2.4F, 0.1F, GOLD);
            case SLASH, BACKHAND -> add(player, 1, 7, tilt, 75 * direction, -150 * direction, 1.6F, 2.4F, 0.1F, STEEL);
        }
        for (int i = first; speed > 1 && i < TRAILS.size(); i++) {
            TRAILS.set(i, TRAILS.get(i).faster(speed));
        }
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
            case BACKSTAB -> {
                add(player, 3, 7, 50, -60, 120, 0.5F, 1.9F, 0.6F, SHADOW);
                add(player, 4, 7, -50, -60, 120, 0.5F, 1.9F, 0.6F, SHADOW);
            }
            case BLADE_RUSH -> {
                add(player, 3, 9, 12, 80, -160, 1.2F, 3.0F, 0.3F, STEEL);
                add(player, 9, 7, 55, 80, -200, 1.4F, 2.8F, 0.5F, 0xFFB3C8);
                add(player, 9, 7, -55, -80, 200, 1.4F, 2.8F, 0.5F, 0xFFB3C8);
            }
            case FISSURE -> add(player, 5, 8, 88, 100, -170, 1.3F, 2.8F, 0.2F, EARTH);
            case FISSURE_IMPACT -> shockwave(player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(1.5)),
                    9, 0.2F, 0.8F, 2.2F, EARTH);
            case QUAKE -> add(player, 9, 9, 88, 110, -190, 1.6F, 3.4F, 0.2F, GOLD);
            case QUAKE_IMPACT -> {
                Vec3 center = player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(2));
                shockwave(center, 16, 0.6F, 2.0F, 5.5F, EMBER);
                shockwave(center, 12, 0.2F, 1.0F, 4.0F, GOLD);
                shockwave(center, 9, 0.1F, 0.5F, 2.5F, STEEL);
            }
            case SWORD_WAVE_RELEASE -> {
                add(player, 0, 9, 70, 95, -190, 1.7F, 3.7F, 0.3F, STEEL);
                Vec3 velocity = SwordWaveCast.aim(player).scale(SwordWaveCast.SPEED);
                Vec3 origin = player.position().add(0, 1, 0).subtract(velocity);
                for (int tilt : new int[] {0, 70}) {
                    TRAILS.add(new Trail(null, origin, player.getYRot(), player.getXRot(), now(0), 0, SwordWaveCast.FLIGHT + 3,
                            tilt, 70, -140, 1.2F, 2.6F, 0.6F, tilt == 0 ? STORM : STEEL, velocity));
                }
            }
            case IMPALE -> {
                for (int tilt = 0; tilt < 180; tilt += 45) {
                    add(player, 3, 11, tilt, -6, 12, 0.5F, 4.0F, 0.3F, STEEL);
                }
            }
            case REAP -> {
                add(player, 2, 7, 0, 180, 360, 3.5F, 5.5F, -3.5F, SOUL);
                add(player, 7, 10, 6, 150, -330, 2.0F, 4.1F, 0.3F, SOUL);
            }
            case KINGS_RUIN -> add(player, 10, 9, 88, 115, -195, 1.8F, 4.6F, 0.2F, SOUL);
            case UNDERTOW -> add(player, 10, 9, 88, 115, -195, 1.6F, 4.2F, 0.2F, 0x3CD8C0);
            case FORGE_HEART -> add(player, 10, 9, 88, 115, -195, 1.6F, 4.0F, 0.2F, EMBER);
            case ASH_HARVEST -> {
                add(player, 4, 10, 8, 130, -260, 2.2F, 4.6F, 0.3F, EMBER);
                add(player, 6, 10, -6, 130, -260, 1.4F, 3.6F, 0.5F, 0xFFD0A0);
            }
            case VOID_RIFT -> add(player, 4, 9, 55, 100, -200, 1.6F, 3.8F, 0.3F, SHADOW);
            case RITUAL -> add(player, 4, 9, 0, 180, 360, 0.6F, 1.8F, 0.8F, 0xFF4A5C);
            case ASTRAL_FANGS -> {
                for (int i = 0; i < 6; i++) {
                    float side = i % 2 == 0 ? 1 : -1;
                    add(player, 1 + i * 2, 6, side * (25 + i * 9), 70 * side, -140 * side, 0.9F, 2.8F, 0.3F, i % 2 == 0 ? STORM : STEEL);
                }
            }
            case ROLL, PARRY, SWORD_WAVE, ARCANE_GAZE, ARCANE_BLADE, HORIZON, DRAGON_BREATH, VOID_STEP -> { }
        }
    }

    private static void add(AbstractClientPlayer player, int delay, int life, float tilt, float from, float sweep,
            float inner, float outer, float growth, int color) {
        TRAILS.add(new Trail(player, null, player.getYRot(), player.getXRot(), now(0), delay, life, tilt, from, sweep,
                inner, outer, growth, color, Vec3.ZERO));
    }

    /** Rastro de um boss: maior, na altura do peito dele e sempre deitado. */
    static void arc(LivingEntity entity, ArcPayload arc) {
        TRAILS.add(new Trail(entity, null, entity.getYRot(), 0, now(0), 0, 11, arc.tilt(), arc.from(), arc.sweep(),
                arc.inner(), arc.outer(), 0.3F, arc.color(), Vec3.ZERO));
    }

    static void shockwave(Vec3 center, int life, float inner, float outer, float growth, int color) {
        TRAILS.add(new Trail(null, center.add(0, 0.12, 0), 0, 0, now(0), 0, life, 0, 0, 360, inner, outer, growth, color, Vec3.ZERO));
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
        Vec3 origin = trail.follow == null ? trail.origin.add(trail.velocity.scale(progress * trail.life))
                : trail.follow.getPosition(partialTick).add(0, (trail.follow instanceof AbstractClientPlayer ? trail.follow.getEyeHeight() * 0.78 : trail.follow.getBbHeight() * 0.42), 0);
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
        boolean closed = trail.follow == null && trail.sweep == 360;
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
