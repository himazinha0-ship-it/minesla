package dev.minesla.rpg.client.combat;

import com.zigythebird.playeranimcore.animation.AnimationData;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractModifier;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;

/**
 * Liga as animações umas às outras e ao que o jogador está fazendo. Cada uma começa da pose em que o corpo estava, as
 * pernas continuam andando durante um golpe, o golpe acompanha a mira e o fim volta aos poucos para a pose do jogo.
 */
final class BodyFlow extends AbstractModifier {
    /** O quanto uma animação se mistura com o resto do corpo. */
    enum Blend {
        /** O corpo inteiro é da animação: rolamentos, habilidades e cenas. */
        WHOLE,
        /** Golpes e magias: as pernas seguem o passo e o tronco segue a mira. */
        AIMED
    }

    private static final float FADE_IN = 2.5F;
    /** O ângulo em torno do qual os braços trabalham em primeira pessoa. */
    private static final float EYES_ARM = -90 * Mth.DEG_TO_RAD;
    private static final float TURN = Mth.TWO_PI;

    private final AbstractClientPlayer player;
    /** A última pose desenhada e a pose em que a animação atual começou. */
    private final Map<String, PlayerAnimBone> shown = new HashMap<>();
    private final Map<String, PlayerAnimBone> from = new HashMap<>();
    private Blend blend = Blend.WHOLE;
    private float length;
    private float eyesEnd;
    private float speed = 1;
    private int age;
    private float partial;

    BodyFlow(AbstractClientPlayer player) {
        this.player = player;
    }

    void begin(Blend blend, float length, float eyesEnd, float speed, boolean wasActive) {
        from.clear();
        if (wasActive) {
            from.putAll(shown);
        }
        shown.clear();
        this.blend = blend;
        this.length = length;
        this.eyesEnd = eyesEnd;
        this.speed = speed;
        age = 0;
        partial = 0;
    }

    @Override
    public void tick(AnimationData data) {
        age++;
        super.tick(data);
    }

    @Override
    public void setupAnim(AnimationData data) {
        partial = data.getPartialTick();
        super.setupAnim(data);
    }

    @Override
    public PlayerAnimBone get3DTransform(PlayerAnimBone bone) {
        String name = bone.getName();
        PlayerAnimBone vanilla = copy(bone);
        PlayerAnimBone posed = super.get3DTransform(bone);
        if (blend == Blend.AIMED && FirstPersonMode.isFirstPersonPass()) {
            return ownEyes(name, posed);
        }
        float now = age + partial;
        float tail = Math.min(6, length * 0.45F);
        float weight = 1 - smooth((now * speed - length + tail) / tail);
        if (blend == Blend.AIMED) {
            aim(name, posed, vanilla);
            if (name.endsWith("_leg")) {
                weight *= 1 - smooth(player.walkAnimation.speed(partial) / 0.35F);
            }
        }
        mix(posed, vanilla, weight);
        if (now * speed < FADE_IN) {
            mix(posed, from.getOrDefault(name, vanilla), smooth(now * speed / FADE_IN));
        }
        shown.put(name, copy(posed));
        return posed;
    }

    /** Em primeira pessoa o corpo fica quase parado e os braços trabalham à frente dos olhos, sem tapar a vista. */
    private PlayerAnimBone ownEyes(String name, PlayerAnimBone posed) {
        float now = age + partial;
        float weight = Math.min(smooth(now * speed / FADE_IN), 1 - smooth((now * speed - eyesEnd + 3) / 3));
        PlayerAnimBone rest = new PlayerAnimBone(name);
        switch (name) {
            case "body" -> {
                posed.updateRotation(posed.rotX * 0.15F, posed.rotY * 0.35F, 0);
                posed.updatePosition(0, 0, 0);
            }
            case "right_arm", "left_arm" -> {
                posed.updateRotation(EYES_ARM + (posed.rotX - EYES_ARM) * 0.45F, posed.rotY * 0.7F, posed.rotZ * 0.5F);
                posed.updatePosition(0, -1, -3);
                rest.updateRotation(EYES_ARM * 0.75F, 0, 0);
                rest.updatePosition(0, -4, -2);
            }
            default -> { }
        }
        mix(posed, rest, weight);
        return posed;
    }

    /** Se o golpe ainda ocupa a vista. Depois disso a mão do jogo volta. */
    boolean fillsEyes() {
        return blend == Blend.WHOLE || (age + partial) * speed < eyesEnd;
    }

    /** Braços e tronco acompanham a mira; a cabeça continua olhando para o alvo mesmo com o corpo girado. */
    private void aim(String name, PlayerAnimBone posed, PlayerAnimBone vanilla) {
        float pitch = player.getViewXRot(partial) * Mth.DEG_TO_RAD;
        switch (name) {
            case "right_arm", "left_arm" -> posed.rotX += pitch * 0.6F;
            case "body" -> posed.rotX += pitch * 0.25F;
            case "head" -> {
                PlayerAnimBone body = super.get3DTransform(new PlayerAnimBone("body"));
                posed.rotX = vanilla.rotX - body.rotX - pitch * 0.25F;
                posed.rotY = vanilla.rotY - body.rotY;
            }
            default -> { }
        }
    }

    private static PlayerAnimBone copy(PlayerAnimBone bone) {
        return new PlayerAnimBone(bone.getName()).copyOtherBone(bone);
    }

    private static float smooth(float value) {
        float t = Mth.clamp(value, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** Leva {@code bone} até {@code other} quando o peso cai para 0. Os giros vão pelo lado mais curto. */
    private static void mix(PlayerAnimBone bone, PlayerAnimBone other, float weight) {
        if (weight >= 1) {
            return;
        }
        bone.rotX = turn(other.rotX, bone.rotX, weight);
        bone.rotY = turn(other.rotY, bone.rotY, weight);
        bone.rotZ = turn(other.rotZ, bone.rotZ, weight);
        bone.positionX = Mth.lerp(weight, other.positionX, bone.positionX);
        bone.positionY = Mth.lerp(weight, other.positionY, bone.positionY);
        bone.positionZ = Mth.lerp(weight, other.positionZ, bone.positionZ);
        bone.bend = Mth.lerp(weight, other.bend, bone.bend);
    }

    private static float turn(float from, float to, float weight) {
        float way = (to - from) % TURN;
        if (way > Mth.PI) {
            way -= TURN;
        } else if (way < -Mth.PI) {
            way += TURN;
        }
        return from + way * weight;
    }
}
