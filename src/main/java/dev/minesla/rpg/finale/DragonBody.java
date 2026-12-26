package dev.minesla.rpg.finale;

import java.util.Arrays;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * O corpo do dragão, dobrado por conta e não por animações gravadas. O servidor usa a mesma pose para saber onde estão a cabeça, as
 * patas e a cauda. Cada canal anda um pouco por tick na direção da pose desejada, e é isso que liga um movimento ao outro.
 */
public final class DragonBody {
    /** Quantas vezes o modelo é maior que o normal. */
    public static final float SIZE = 4;
    private static final float UNIT = SIZE / 16;

    /** Os ossos, com o mesmo pai e o mesmo pivô de tools/dragao_vazio.py. */
    public enum Bone {
        BODY("body", null, 0, 36, 0),
        NECK1("neck1", BODY, 0, 44, -24), NECK2("neck2", NECK1, 0, 44, -35), NECK3("neck3", NECK2, 0, 44, -46),
        NECK4("neck4", NECK3, 0, 44, -57), NECK5("neck5", NECK4, 0, 44, -68),
        HEAD("head", NECK5, 0, 44, -79), JAW("jaw", HEAD, 0, 40, -83),
        TAIL1("tail1", BODY, 0, 42, 26), TAIL2("tail2", TAIL1, 0, 42, 38), TAIL3("tail3", TAIL2, 0, 42, 50), TAIL4("tail4", TAIL3, 0, 42, 62),
        TAIL5("tail5", TAIL4, 0, 42, 74), TAIL6("tail6", TAIL5, 0, 42, 86), TAIL7("tail7", TAIL6, 0, 42, 98), TAIL8("tail8", TAIL7, 0, 42, 110),
        RIGHT_WING("rightWing", BODY, -10, 50, -12), RIGHT_TIP("rightTip", RIGHT_WING, -50, 50, -12),
        LEFT_WING("leftWing", BODY, 10, 50, -12), LEFT_TIP("leftTip", LEFT_WING, 50, 50, -12),
        RIGHT_ARM("rightArm", BODY, -13, 36, -17), RIGHT_FORE("rightFore", RIGHT_ARM, -16, 19, -13),
        LEFT_ARM("leftArm", BODY, 13, 36, -17), LEFT_FORE("leftFore", LEFT_ARM, 16, 19, -13),
        RIGHT_LEG("rightLeg", BODY, -12, 36, 18), RIGHT_SHIN("rightShin", RIGHT_LEG, -15, 18, 13),
        LEFT_LEG("leftLeg", BODY, 12, 36, 18), LEFT_SHIN("leftShin", LEFT_LEG, 15, 18, 13);

        public final String id;
        final @Nullable Bone parent;
        final Vector3f pivot;

        Bone(String id, @Nullable Bone parent, float x, float y, float z) {
            this.id = id;
            this.parent = parent;
            // O desenho espelha x.
            pivot = new Vector3f(-x, y, z);
        }
    }

    private static final int NECK = 0;
    private static final int NECK_YAW = 5;
    private static final int HEAD = 6;
    private static final int JAW = 7;
    private static final int PITCH = 8;
    private static final int ROLL = 9;
    private static final int LIFT = 10;
    private static final int TWIST = 11;
    private static final int WING = 12;
    private static final int SWEEP = 13;
    private static final int TIP = 14;
    private static final int TIP_SWEEP = 15;
    private static final int TAIL = 16;
    private static final int TAIL_YAW = 17;
    private static final int WAVE = 18;
    private static final int RIGHT_ARM = 19;
    private static final int LEFT_ARM = 20;
    private static final int RIGHT_FORE = 21;
    private static final int LEFT_FORE = 22;
    private static final int RIGHT_LEG = 23;
    private static final int LEFT_LEG = 24;
    private static final int SHINS = 25;
    private static final int SPLAY = 26;
    private static final int CHANNELS = 27;

    /** Quanto cada peça da cauda dobra: desce perto do corpo e volta a ficar reta na ponta. */
    private static final float[] DROOP = {0.5F, 0.3F, 0.1F, 0, -0.2F, -0.25F, -0.25F, -0.2F};
    private static final float[] REST_NECK = {26, 20, 4, -14, -18};
    /** Comprimento do pescoço com a cabeça, em blocos. */
    private static final double REACH = 21;

    private final float[] now = new float[CHANNELS];
    private final float[] old = new float[CHANNELS];
    private final float[] goal = new float[CHANNELS];
    private float stride;
    private boolean started;

    public float get(int channel, float partialTick) {
        return Mth.lerp(partialTick, old[channel], now[channel]);
    }

    public float lift(float partialTick) {
        return get(LIFT, partialTick);
    }

    /** O giro do osso em torno de x, y e z, em radianos, na conta do GeckoLib. */
    public Vector3f turn(Bone bone, float partialTick, Vector3f out) {
        float wave = get(WAVE, partialTick);
        switch (bone) {
            case BODY -> out.set(get(PITCH, partialTick), get(TWIST, partialTick), get(ROLL, partialTick));
            case NECK1, NECK2, NECK3, NECK4, NECK5 -> {
                int i = bone.ordinal() - Bone.NECK1.ordinal();
                out.set(get(NECK + i, partialTick), get(NECK_YAW, partialTick) / 6, 0);
            }
            case HEAD -> out.set(get(HEAD, partialTick), get(NECK_YAW, partialTick) / 6, 0);
            case JAW -> out.set(-get(JAW, partialTick), 0, 0);
            case TAIL1, TAIL2, TAIL3, TAIL4, TAIL5, TAIL6, TAIL7, TAIL8 -> {
                int i = bone.ordinal() - Bone.TAIL1.ordinal();
                out.set(get(TAIL, partialTick) * DROOP[i], get(TAIL_YAW, partialTick) / 8 + Mth.sin(wave * 0.06F - i * 0.7F) * 5, 0);
            }
            case RIGHT_WING -> out.set(0, -get(SWEEP, partialTick), get(WING, partialTick));
            case LEFT_WING -> out.set(0, get(SWEEP, partialTick), -get(WING, partialTick));
            case RIGHT_TIP -> out.set(0, -get(TIP_SWEEP, partialTick), get(TIP, partialTick));
            case LEFT_TIP -> out.set(0, get(TIP_SWEEP, partialTick), -get(TIP, partialTick));
            case RIGHT_ARM -> out.set(get(RIGHT_ARM, partialTick), 0, get(SPLAY, partialTick));
            case LEFT_ARM -> out.set(get(LEFT_ARM, partialTick), 0, -get(SPLAY, partialTick));
            case RIGHT_FORE -> out.set(get(RIGHT_FORE, partialTick), 0, -get(SPLAY, partialTick) * 0.6F);
            case LEFT_FORE -> out.set(get(LEFT_FORE, partialTick), 0, get(SPLAY, partialTick) * 0.6F);
            case RIGHT_LEG -> out.set(get(RIGHT_LEG, partialTick), 0, get(SPLAY, partialTick));
            case LEFT_LEG -> out.set(get(LEFT_LEG, partialTick), 0, -get(SPLAY, partialTick));
            case RIGHT_SHIN, LEFT_SHIN -> out.set(get(SHINS, partialTick), 0, 0);
        }
        return out.mul(Mth.DEG_TO_RAD);
    }

    /** Onde fica, no mundo, um ponto do modelo preso a um osso. */
    public Vec3 point(VoidDragon dragon, Bone bone, float x, float y, float z, float partialTick) {
        Vec3 at = dragon.getPosition(partialTick);
        Matrix4f matrix = new Matrix4f().rotateY((180 - Mth.rotLerp(partialTick, dragon.yRotO, dragon.getYRot())) * Mth.DEG_TO_RAD).scale(UNIT)
                .translate(0, lift(partialTick), 0);
        bend(matrix, bone, partialTick);
        Vector3f result = matrix.transformPosition(new Vector3f(-x, y, z));
        return at.add(result.x, result.y, result.z);
    }

    private void bend(Matrix4f matrix, Bone bone, float partialTick) {
        if (bone.parent != null) {
            bend(matrix, bone.parent, partialTick);
        }
        Vector3f turn = turn(bone, partialTick, new Vector3f());
        matrix.translate(bone.pivot).rotateZ(turn.z).rotateY(turn.y).rotateX(turn.x).translate(-bone.pivot.x, -bone.pivot.y, -bone.pivot.z);
    }

    // Poses

    void tick(VoidDragon dragon) {
        System.arraycopy(now, 0, old, 0, CHANNELS);
        float rate = pose(dragon);
        if (!started) {
            started = true;
            System.arraycopy(goal, 0, now, 0, CHANNELS);
            System.arraycopy(goal, 0, old, 0, CHANNELS);
            return;
        }
        for (int i = 0; i < CHANNELS; i++) {
            now[i] += (goal[i] - now[i]) * (i == WAVE ? 1 : rate);
        }
    }

    /** Escolhe a pose desejada e diz com que pressa o corpo vai até ela. */
    private float pose(VoidDragon dragon) {
        Arrays.fill(goal, 0);
        int time = dragon.tickCount;
        goal[WAVE] = time;
        DragonMove move = dragon.move();
        float age = dragon.moveAge();
        VoidDragon.Mode mode = dragon.mode();
        double walked = dragon.position().subtract(dragon.xo, dragon.yo, dragon.zo).horizontalDistance();
        switch (mode) {
            case ASLEEP -> {
                asleep();
                return 1;
            }
            case DEAD -> {
                fallen(time);
                goal[WING] = -20;
                goal[TIP] = -5;
                goal[JAW] = 20;
                return 0.09F;
            }
            case DOWN -> {
                fallen(time);
                return 0.16F;
            }
            case FLY -> fly(dragon, time);
            case GROUND -> stand(time, (float) walked);
        }
        look(dragon);
        return switch (move) {
            case NONE -> mode == VoidDragon.Mode.FLY ? 0.45F : 0.16F;
            case BITE -> bite(dragon, age);
            case CLAW -> claw(dragon, age);
            case TAIL -> tail(age);
            case BREATH -> breath(age);
            case GUST -> gust(age);
            case DIVE -> dive(age);
            case METEORS -> meteors(age);
            case RIFTS, SHADOWS -> summon(age, move.length);
            case COLLAPSE -> collapse(age);
            case ROAR -> roar(age);
            case TAKEOFF -> takeoff(age);
            case FALL -> {
                fallen(time);
                goal[WING] = 60;
                goal[TIP] = 40;
                goal[ROLL] = 24;
                goal[LIFT] = 0;
                yield 0.25F;
            }
        };
    }

    private void neck(float... pitches) {
        System.arraycopy(pitches, 0, goal, NECK, pitches.length);
    }

    private float neckSum() {
        return goal[NECK] + goal[NECK + 1] + goal[NECK + 2] + goal[NECK + 3] + goal[NECK + 4];
    }

    private void stand(int time, float walked) {
        stride += Math.min(walked, 1) * 0.55F;
        float step = Math.min(1, walked * 7);
        float breath = Mth.sin(time * 0.07F);
        neck(REST_NECK);
        goal[NECK] += breath * 2;
        goal[JAW] = 5 + breath * 3;
        goal[PITCH] = 4;
        goal[LIFT] = breath * 0.5F - 1;
        goal[WING] = 42 + breath * 3;
        goal[SWEEP] = 30;
        goal[TIP] = -66 - breath * 4;
        goal[TIP_SWEEP] = 26;
        goal[TAIL] = 38;
        goal[RIGHT_ARM] = Mth.sin(stride) * 26 * step;
        goal[LEFT_ARM] = -goal[RIGHT_ARM];
        goal[RIGHT_FORE] = Math.max(0, Mth.cos(stride)) * 30 * step;
        goal[LEFT_FORE] = Math.max(0, -Mth.cos(stride)) * 30 * step;
        goal[RIGHT_LEG] = -goal[RIGHT_ARM] * 0.9F;
        goal[LEFT_LEG] = goal[RIGHT_ARM] * 0.9F;
        goal[ROLL] = Mth.sin(stride) * 3 * step;
    }

    private void fly(VoidDragon dragon, int time) {
        double speed = dragon.getDeltaMovement().horizontalDistance();
        float beat = time * 0.24F;
        // Planando depressa bate menos as asas.
        float force = speed > 1 ? 0.35F : 1;
        neck(10, 8, 0, -6, -8);
        goal[JAW] = 6;
        goal[PITCH] = (float) Mth.clamp(dragon.getDeltaMovement().y * 40, -40, 30) + (speed < 0.3 ? 22 : 6);
        goal[WING] = 10 + 36 * Mth.sin(beat) * force;
        goal[TIP] = 6 + 34 * Mth.sin(beat - 1) * force;
        goal[SWEEP] = speed > 1 ? 24 : 4;
        goal[TIP_SWEEP] = speed > 1 ? 26 : 8;
        goal[LIFT] = -Mth.sin(beat) * 5 * force;
        goal[TAIL] = speed < 0.3 ? 40 : 12;
        goal[RIGHT_ARM] = goal[LEFT_ARM] = -46;
        goal[RIGHT_FORE] = goal[LEFT_FORE] = 58;
        goal[RIGHT_LEG] = goal[LEFT_LEG] = -66;
        goal[SHINS] = 24;
        goal[ROLL] = dragon.bank();
    }

    private void asleep() {
        neck(10, -20, -40, -40, -30);
        goal[HEAD] = -30;
        goal[PITCH] = -10;
        goal[LIFT] = -12;
        goal[WING] = -28;
        goal[SWEEP] = 40;
        goal[TIP] = -100;
        goal[TIP_SWEEP] = 40;
        goal[TAIL] = 30;
        goal[TAIL_YAW] = 150;
        goal[RIGHT_ARM] = goal[LEFT_ARM] = 40;
        goal[RIGHT_FORE] = goal[LEFT_FORE] = -80;
        goal[RIGHT_LEG] = goal[LEFT_LEG] = 50;
        goal[SHINS] = -90;
    }

    /** No chão, sem forças: o ventre encosta, as asas se espalham e a cabeça fica ao alcance de quem luta de perto. */
    private void fallen(int time) {
        float breath = Mth.sin(time * 0.12F);
        neck(-34, -6, 14, 16, 8);
        goal[HEAD] = 2;
        goal[JAW] = 14 + breath * 6;
        goal[NECK_YAW] = 16;
        goal[LIFT] = -21 + breath * 0.8F;
        goal[WING] = 4 + breath * 2;
        goal[SWEEP] = 18;
        goal[TIP] = -14;
        goal[TIP_SWEEP] = 20;
        goal[TAIL] = 18;
        goal[TAIL_YAW] = -50;
        goal[SPLAY] = 62;
        goal[RIGHT_ARM] = goal[LEFT_ARM] = 16;
        goal[RIGHT_LEG] = goal[LEFT_LEG] = -20;
    }

    /** O pescoço vira para o alvo, e a cabeça olha para ele. */
    private void look(VoidDragon dragon) {
        Vec3 from = dragon.position().add(0, (44 + goal[LIFT]) * UNIT, 0);
        Vec3 way = dragon.aim().subtract(from);
        float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
        goal[NECK_YAW] = -Mth.clamp(Mth.wrapDegrees(yaw - dragon.getYRot()), -85, 85);
        // A cabeça fica uns 18 blocos à frente e 8 acima do pivô do pescoço.
        double away = Math.max(4, way.horizontalDistance() - 18);
        float pitch = (float) (Mth.atan2(way.y - 7, away) * Mth.RAD_TO_DEG);
        goal[HEAD] = Mth.clamp(pitch - neckSum() - goal[PITCH], -75, 40);
    }

    /** Estica o pescoço até a boca chegar ao alvo, dobrando-o quando o alvo está perto demais. */
    private void reachFor(VoidDragon dragon, float stretch) {
        Vec3 from = dragon.position().add(Vec3.directionFromRotation(0, dragon.getYRot()).scale(24 * UNIT)).add(0, (44 + goal[LIFT]) * UNIT, 0);
        Vec3 way = dragon.aim().subtract(from);
        double far = Mth.clamp(way.length() * stretch, 5, REACH);
        float fold = (float) (Math.acos(far / REACH) * Mth.RAD_TO_DEG);
        float down = (float) (Math.asin(Math.min(1, Math.sin(fold * Mth.DEG_TO_RAD) * 0.75)) * Mth.RAD_TO_DEG);
        float pitch = (float) (Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG) - goal[PITCH];
        neck((pitch + fold) * 0.55F, (pitch + fold) * 0.45F, -(fold + down) * 0.3F, -(fold + down) * 0.4F, -(fold + down) * 0.3F);
        float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
        goal[NECK_YAW] = -Mth.clamp(Mth.wrapDegrees(yaw - dragon.getYRot()), -85, 85);
        goal[HEAD] = 0;
    }

    private float bite(VoidDragon dragon, float age) {
        if (age < 16) {
            neck(62, 30, -22, -48, -36);
            goal[HEAD] = -10;
            goal[JAW] = 44;
            goal[PITCH] = 8;
            goal[WING] = 58;
            return 0.2F;
        }
        if (age < 34) {
            goal[PITCH] = -7;
            goal[LIFT] = -5;
            reachFor(dragon, 1);
            goal[JAW] = age < 20 ? 52 : 0;
            goal[WING] = 26;
            goal[SWEEP] = 46;
            return 0.45F;
        }
        return 0.14F;
    }

    private float claw(VoidDragon dragon, float age) {
        boolean right = dragon.isRightClaw();
        int arm = right ? RIGHT_ARM : LEFT_ARM;
        if (age < 18) {
            goal[arm] = 96;
            goal[right ? RIGHT_FORE : LEFT_FORE] = 34;
            goal[PITCH] = 14;
            goal[ROLL] = right ? -9 : 9;
            goal[JAW] = 24;
            goal[WING] = 62;
            goal[TIP] = -30;
            return 0.2F;
        }
        if (age < 30) {
            goal[arm] = 24;
            goal[right ? RIGHT_FORE : LEFT_FORE] = -14;
            goal[PITCH] = -8;
            goal[LIFT] = -5;
            goal[WING] = 24;
            return 0.55F;
        }
        return 0.13F;
    }

    private float tail(float age) {
        goal[NECK_YAW] = 0;
        neck(4, 4, 0, -4, -4);
        goal[LIFT] = -6;
        goal[TAIL] = 58;
        if (age < 16) {
            goal[TAIL_YAW] = -110;
            goal[ROLL] = 5;
            return 0.2F;
        }
        // O giro em si é do corpo todo e vem do servidor.
        goal[TAIL_YAW] = age < 36 ? 60 : 0;
        goal[WING] = 20;
        goal[TIP] = -20;
        goal[ROLL] = -6;
        return 0.3F;
    }

    private float breath(float age) {
        if (age < 22) {
            neck(52, 30, -14, -30, -24);
            goal[HEAD] = 14;
            goal[JAW] = 6;
            goal[PITCH] += 6;
            goal[WING] += 16;
            return 0.14F;
        }
        if (age < 92) {
            goal[NECK] -= 10;
            goal[HEAD] = Mth.clamp(goal[HEAD] + 10, -75, 40);
            goal[JAW] = 40 + Mth.sin(age * 1.7F) * 3;
            return 0.3F;
        }
        return 0.14F;
    }

    private float gust(float age) {
        // Batidas nos ticks 16, 30 e 44.
        float beat = age < 8 ? 0 : (age - 8) % 14;
        boolean up = age < 8 || age < 50 && beat < 7;
        goal[PITCH] = 20;
        goal[JAW] = 20;
        goal[SWEEP] = up ? 0 : 30;
        goal[WING] = age > 50 ? 42 : up ? 74 : -26;
        goal[TIP] = age > 50 ? -66 : up ? 20 : -20;
        goal[RIGHT_ARM] = goal[LEFT_ARM] = Math.max(goal[RIGHT_ARM], 24);
        goal[RIGHT_FORE] = goal[LEFT_FORE] = -30;
        return 0.42F;
    }

    private float dive(float age) {
        if (age > 40 && age < 88) {
            goal[NECK_YAW] = 0;
            neck(2, 2, 0, -2, -4);
            goal[HEAD] = 0;
            goal[JAW] = 36;
            goal[WING] = 6;
            goal[TIP] = -4;
            goal[SWEEP] = 34;
            goal[TIP_SWEEP] = 34;
            goal[RIGHT_ARM] = goal[LEFT_ARM] = 10;
            goal[RIGHT_FORE] = goal[LEFT_FORE] = 0;
        }
        return 0.4F;
    }

    private float meteors(float age) {
        neck(34, 26, 10, 0, 0);
        goal[HEAD] = 20;
        goal[JAW] = age > 14 ? 46 : 10;
        goal[PITCH] = 30;
        return 0.35F;
    }

    private float summon(float age, int length) {
        if (age < length - 14) {
            neck(8, -10, -24, -24, -16);
            goal[HEAD] = -20;
            goal[JAW] = 30;
            goal[WING] = 66;
            goal[TIP] = 6;
            goal[PITCH] += 6;
        }
        return 0.18F;
    }

    private float collapse(float age) {
        if (age < 112) {
            neck(30, -10, -50, -50, -30);
            goal[HEAD] = -40;
            goal[PITCH] = -6;
            goal[LIFT] = -8 + Mth.sin(age * 1.4F);
            // As asas se fecham em volta do peito.
            goal[WING] = 10;
            goal[SWEEP] = -58;
            goal[TIP] = -10;
            goal[TIP_SWEEP] = -58;
            goal[NECK_YAW] = 0;
            return 0.09F;
        }
        neck(60, 26, 0, -10, -10);
        goal[HEAD] = 24;
        goal[JAW] = 56;
        goal[PITCH] = 18;
        goal[WING] = 66;
        goal[SWEEP] = 0;
        goal[TIP] = 24;
        goal[TIP_SWEEP] = 0;
        return age < 150 ? 0.5F : 0.14F;
    }

    private float roar(float age) {
        if (age < 12) {
            neck(20, -20, -40, -30, -20);
            goal[HEAD] = -30;
            goal[LIFT] = -6;
            goal[WING] = 14;
            return 0.2F;
        }
        if (age < 46) {
            neck(56, 30, 4, -20, -20);
            goal[HEAD] = 4 + Mth.sin(age * 2) * 3;
            goal[JAW] = 58;
            goal[NECK_YAW] += Mth.sin(age * 0.25F) * 24;
            goal[PITCH] = 13;
            goal[WING] = 62;
            goal[TIP] = 20;
            goal[SWEEP] = 6;
            goal[TIP_SWEEP] = 4;
            return 0.32F;
        }
        return 0.14F;
    }

    private float takeoff(float age) {
        if (age < 14) {
            goal[LIFT] = -14;
            goal[RIGHT_ARM] = goal[LEFT_ARM] = 34;
            goal[RIGHT_FORE] = goal[LEFT_FORE] = -66;
            goal[RIGHT_LEG] = goal[LEFT_LEG] = 40;
            goal[SHINS] = -80;
            goal[WING] = 76;
            goal[TIP] = 20;
            return 0.22F;
        }
        boolean up = (int) age / 8 % 2 == 0;
        goal[PITCH] = 32;
        goal[WING] = up ? 60 : -34;
        goal[TIP] = up ? 10 : -14;
        goal[SWEEP] = 4;
        return 0.42F;
    }
}
