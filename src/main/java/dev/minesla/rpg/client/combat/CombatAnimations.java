package dev.minesla.rpg.client.combat;

import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractFadeModifier;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonConfiguration;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode;
import com.zigythebird.playeranimcore.easing.EasingType;
import com.zigythebird.playeranimcore.enums.PlayState;
import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.combat.CombatAction;
import dev.minesla.rpg.combat.WeaponSkill;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

/** Anima o corpo dos jogadores. As animações ficam em {@code assets/minesla/player_animations}. */
public final class CombatAnimations {
    private static final ResourceLocation LAYER = Minesla.id("combat");
    private static final int PRIORITY = 1500;
    private static final int FADE_TICKS = 2;

    private static final Map<AbstractClientPlayer, SwingTracker> SWINGS = new WeakHashMap<>();

    /** Guarda o último golpe visto, para notar quando um novo começa e alternar o lado. */
    private static final class SwingTracker {
        private int lastSwingTime;
        private boolean wasSwinging;
        private boolean backhand;
    }

    private CombatAnimations() {}

    public static void register() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, PRIORITY,
                player -> new PlayerAnimationController(player, (controller, state, setter) -> PlayState.STOP));
    }

    /** O primeiro corpo animado em primeira pessoa demora a carregar; aqui isso acontece ainda na tela de entrada. */
    public static void warmUp(ClientPlayerNetworkEvent.LoggingIn event) {
        trigger(event.getPlayer(), "parry", true);
    }

    static void play(AbstractClientPlayer player, CombatAction action, float yaw) {
        switch (action) {
            case ROLL -> trigger(player, rollFor(Mth.wrapDegrees(yaw - player.yBodyRot)), false);
            case PARRY -> trigger(player, "parry", true);
            case PARRY_SUCCESS -> trigger(player, "parry_success", true);
            default -> {
                if (action.skill() != null) {
                    trigger(player, action.skill().id(), true);
                }
            }
        }
    }

    private static String rollFor(float angle) {
        if (Math.abs(angle) <= 50) {
            return "roll_forward";
        }
        if (Math.abs(angle) >= 130) {
            return "roll_back";
        }
        return angle > 0 ? "roll_right" : "roll_left";
    }

    /** O jogo já avisa os golpes de todos os jogadores; aqui eles só ganham animação e rastro próprios. */
    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.isPaused()) {
            return;
        }
        for (AbstractClientPlayer player : minecraft.level.players()) {
            SwingTracker tracker = SWINGS.computeIfAbsent(player, key -> new SwingTracker());
            boolean started = player.swinging && (!tracker.wasSwinging || player.swingTime < tracker.lastSwingTime);
            tracker.wasSwinging = player.swinging;
            tracker.lastSwingTime = player.swingTime;
            if (started) {
                swing(player, tracker);
            }
        }
    }

    private static void swing(AbstractClientPlayer player, SwingTracker tracker) {
        boolean offhand = player.swingingArm == InteractionHand.OFF_HAND;
        ItemStack weapon = player.getItemInHand(offhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        WeaponSkill type = WeaponSkill.of(weapon);
        // Machado em bloco é trabalho, não golpe: mantém o balanço normal de cortar madeira.
        boolean chopping = type == WeaponSkill.GROUND_SLAM && !offhand
                && player.pick(player.blockInteractionRange(), 1, false).getType() == HitResult.Type.BLOCK;
        if (type == null || chopping) {
            return;
        }
        boolean leftArm = (player.getMainArm() == HumanoidArm.LEFT) != offhand;
        SlashEffects.Swing slash = switch (type) {
            case GROUND_SLAM -> SlashEffects.Swing.CHOP;
            case STORM_DASH -> SlashEffects.Swing.THRUST;
            case FISSURE -> SlashEffects.Swing.CHOP;
            case BACKSTAB -> SlashEffects.Swing.STAB;
            case QUAKE -> SlashEffects.Swing.SMASH;
            case SWORD_WAVE -> tracker.backhand ? SlashEffects.Swing.CLEAVE_BACK : SlashEffects.Swing.CLEAVE;
            case IMPALE -> SlashEffects.Swing.LUNGE;
            case REAP -> tracker.backhand ? SlashEffects.Swing.SCYTHE_BACK : SlashEffects.Swing.SCYTHE;
            case KINGS_RUIN -> tracker.backhand ? SlashEffects.Swing.CLEAVE_BACK : SlashEffects.Swing.CLEAVE;
            case FORGE_HEART -> SlashEffects.Swing.SMASH;
            case ASH_HARVEST -> tracker.backhand ? SlashEffects.Swing.SCYTHE_BACK : SlashEffects.Swing.SCYTHE;
            case RITUAL, ASTRAL_FANGS -> SlashEffects.Swing.STAB;
            case HORIZON -> SlashEffects.Swing.LUNGE;
            case WHIRLWIND, BLADE_RUSH, ARCANE_GAZE, ARCANE_BLADE, VOID_RIFT -> tracker.backhand ? SlashEffects.Swing.BACKHAND : SlashEffects.Swing.SLASH;
        };
        if (!offhand) {
            tracker.backhand = !tracker.backhand;
        } else if (slash == SlashEffects.Swing.BACKHAND) {
            slash = SlashEffects.Swing.SLASH;
        }
        trigger(player, slash.animation() + (leftArm ? "_left" : "_right"), false);
        SlashEffects.swing(player, slash, leftArm);
    }

    /** @param firstPerson mostra os braços animados também em primeira pessoa */
    public static void trigger(AbstractClientPlayer player, String animation, boolean firstPerson) {
        if (!(PlayerAnimationAccess.getPlayerAnimationLayer(player, LAYER) instanceof PlayerAnimationController controller)) {
            return;
        }
        controller.setFirstPersonMode(firstPerson ? FirstPersonMode.THIRD_PERSON_MODEL : FirstPersonMode.NONE);
        controller.setFirstPersonConfiguration(new FirstPersonConfiguration(true, true, true, true));
        controller.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(FADE_TICKS, EasingType.EASE_OUT_SINE),
                Minesla.id(animation));
    }
}
