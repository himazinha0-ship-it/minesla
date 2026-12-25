package dev.minesla.rpg.client.magic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Formas de luz usadas pelas magias. Cada face é desenhada dos dois lados. */
public final class Glow {
    private final VertexConsumer buffer;
    private final Matrix4f matrix;

    public Glow(VertexConsumer buffer, PoseStack pose) {
        this.buffer = buffer;
        this.matrix = new Matrix4f(pose.last().pose());
    }

    private void vertex(Vector3f at, int color, float alpha) {
        buffer.addVertex(matrix, at.x, at.y, at.z)
                .setColor(color >> 16 & 255, color >> 8 & 255, color & 255, Math.round(Mth.clamp(alpha, 0, 1) * 255));
    }

    /** Faixa entre as bordas AB e DC, cada uma com sua cor e transparência. */
    public void quad(Vector3f a, Vector3f b, Vector3f c, Vector3f d, int near, float nearAlpha, int far, float farAlpha) {
        vertex(a, near, nearAlpha);
        vertex(b, near, nearAlpha);
        vertex(c, far, farAlpha);
        vertex(d, far, farAlpha);
        vertex(d, far, farAlpha);
        vertex(c, far, farAlpha);
        vertex(b, near, nearAlpha);
        vertex(a, near, nearAlpha);
    }

    /** Anel deitado; com raio interno 0, um disco. */
    public void ring(float y, float inner, float outer, int color, float innerAlpha, float outerAlpha) {
        tube(y, inner, y, outer, 32, 0, color, innerAlpha, color, outerAlpha);
    }

    /** Superfície em volta do eixo Y entre dois círculos. Serve para anéis, cones e colunas. */
    public void tube(float lowY, float lowRadius, float highY, float highRadius, int sides, float turn,
            int lowColor, float lowAlpha, int highColor, float highAlpha) {
        for (int i = 0; i < sides; i++) {
            float a = turn + Mth.TWO_PI * i / sides;
            float b = turn + Mth.TWO_PI * (i + 1) / sides;
            quad(point(a, lowRadius, lowY), point(b, lowRadius, lowY), point(b, highRadius, highY), point(a, highRadius, highY),
                    lowColor, lowAlpha, highColor, highAlpha);
        }
    }

    private static Vector3f point(float angle, float radius, float y) {
        return new Vector3f(Mth.cos(angle) * radius, y, Mth.sin(angle) * radius);
    }

    public void sphere(float radius, int color, float alpha) {
        int rows = 8;
        for (int i = 0; i < rows; i++) {
            float a = Mth.PI * i / rows - Mth.HALF_PI;
            float b = Mth.PI * (i + 1) / rows - Mth.HALF_PI;
            tube(Mth.sin(a) * radius, Mth.cos(a) * radius, Mth.sin(b) * radius, Mth.cos(b) * radius, 12, 0,
                    color, alpha, color, alpha);
        }
    }

    /** Cristal em pé: ponta embaixo, cintura e ponta em cima. */
    public void crystal(float bottom, float waist, float top, float radius, int color, int light, float alpha) {
        tube(bottom, 0, waist, radius, 5, 0.3F, color, alpha * 0.6F, color, alpha);
        tube(waist, radius, top, 0, 5, 0.3F, color, alpha, light, alpha);
    }

    /** Fita entre dois pontos, sempre virada para a câmera, mais clara no meio. */
    public void ribbon(Vec3 from, Vec3 to, Vec3 camera, float width, int color, int light, float alpha) {
        Vec3 side = to.subtract(from).cross(camera.subtract(from)).normalize();
        Vector3f a = from.toVector3f();
        Vector3f b = to.toVector3f();
        for (int sign = -1; sign <= 1; sign += 2) {
            Vector3f edge = side.scale(width * sign).toVector3f();
            Vector3f core = side.scale(width * 0.3 * sign).toVector3f();
            quad(new Vector3f(a).add(core), new Vector3f(b).add(core), new Vector3f(b).add(edge), new Vector3f(a).add(edge),
                    color, alpha * 0.6F, color, 0);
            quad(new Vector3f(a), new Vector3f(b), new Vector3f(b).add(core), new Vector3f(a).add(core),
                    light, alpha, color, alpha * 0.6F);
        }
    }
}
