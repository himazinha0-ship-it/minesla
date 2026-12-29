package dev.minesla.rpg.client.combat;

import com.zigythebird.playeranim.animation.PlayerAnimResources;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.animation.layered.modifier.SpeedModifier;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonConfiguration;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode;
import com.zigythebird.playeranimcore.enums.PlayState;
import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.client.ClientConfig;
import dev.minesla.rpg.client.combat.BodyFlow.Blend;
import dev.minesla.rpg.client.combat.SlashEffects.Swing;
import dev.minesla.rpg.combat.CombatAction;
import dev.minesla.rpg.combat.WeaponSkill;
import java.util.List;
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
    /** Depois deste tempo sem atacar, a sequência recomeça do primeiro golpe. */
    private static final int COMBO_TICKS = 30;
    /** Com a Destreza alta os golpes vêm mais rápido que a animação, que então acelera junto. */
    private static final float MAX_SPEED = 3;

    private static final Map<AbstractClientPlayer, SwingTracker> SWINGS = new WeakHashMap<>();

    /** Guarda o último golpe visto, para notar quando um novo começa e qual é o próximo da sequência. */
    private static final class SwingTracker {
        private int lastSwingTime;
        private boolean wasSwinging;
        private WeaponSkill weapon;
        private int combo;
        private int lastTick;
    }

    private CombatAnimations() {}

    public static void register() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, PRIORITY,
                player -> {
                    PlayerAnimationController controller = new PlayerAnimationController(player, (self, state, setter) -> PlayState.STOP);
                    controller.addModifierLast(new BodyFlow(player));
                    controller.addModifierLast(new SpeedModifier(1));
                    controller.setFirstPersonFollowsCamera(true);
                    return controller;
                });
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
        List<Swing> combo = combo(type);
        Swing slash = combo.getFirst();
        if (!offhand) {
            if (tracker.weapon != type || player.tickCount - tracker.lastTick > COMBO_TICKS) {
                tracker.combo = 0;
            }
            tracker.weapon = type;
            tracker.lastTick = player.tickCount;
            slash = combo.get(tracker.combo++ % combo.size());
        }
        String animation = slash.animation() + (leftArm ? "_left" : "_right");
        float speed = Mth.clamp(slash.beat() / player.getCurrentItemAttackStrengthDelay(), 1, MAX_SPEED);
        start(player, animation, Blend.AIMED, slash.beat() + 4, speed, ClientConfig.FIRST_PERSON_SWINGS.get());
        SlashEffects.swing(player, slash, leftArm, speed);
    }

    /** Os golpes de cada arma, na ordem em que saem. É só aparência: o dano é igual em todos. */
    private static List<Swing> combo(WeaponSkill type) {
        return switch (type) {
            case GROUND_SLAM, FISSURE -> List.of(Swing.CHOP, Swing.RISE);
            case STORM_DASH -> List.of(Swing.THRUST, Swing.THRUST, Swing.SLASH);
            case BACKSTAB, RITUAL, ASTRAL_FANGS -> List.of(Swing.STAB, Swing.BACKHAND, Swing.STAB, Swing.SLASH);
            case QUAKE, FORGE_HEART, UNDERTOW -> List.of(Swing.SMASH, Swing.CLEAVE_BACK, Swing.CLEAVE);
            case SWORD_WAVE, KINGS_RUIN -> List.of(Swing.CLEAVE, Swing.CLEAVE_BACK, Swing.SMASH);
            case IMPALE, HORIZON -> List.of(Swing.LUNGE, Swing.LUNGE, Swing.CLEAVE);
            case REAP, ASH_HARVEST -> List.of(Swing.SCYTHE, Swing.SCYTHE_BACK);
            case WHIRLWIND, BLADE_RUSH, ARCANE_GAZE, ARCANE_BLADE, VOID_RIFT, DRAGON_BREATH -> List.of(Swing.SLASH, Swing.BACKHAND, Swing.FINISH);
        };
    }

    /** @param firstPerson mostra os braços animados também em primeira pessoa */
    public static void trigger(AbstractClientPlayer player, String animation, boolean firstPerson) {
        boolean aimed = animation.startsWith("cast_") || animation.startsWith("parry");
        start(player, animation, aimed ? Blend.AIMED : Blend.WHOLE, Float.MAX_VALUE, 1, firstPerson);
    }

    private static void start(AbstractClientPlayer player, String name, Blend blend, float eyesEnd, float speed, boolean firstPerson) {
        Animation animation = PlayerAnimResources.getAnimation(Minesla.id(name));
        if (animation == null || !(PlayerAnimationAccess.getPlayerAnimationLayer(player, LAYER) instanceof PlayerAnimationController controller)) {
            return;
        }
        BodyFlow flow = (BodyFlow) controller.getModifier(0);
        controller.setFirstPersonModeHandler(self -> firstPerson && flow.fillsEyes() ? FirstPersonMode.THIRD_PERSON_MODEL : FirstPersonMode.NONE);
        controller.setFirstPersonConfiguration(new FirstPersonConfiguration(true, true, true, true));
        flow.begin(blend, animation.length(), Math.min(eyesEnd, animation.length()), speed, controller.isActive());
        ((SpeedModifier) controller.getModifier(1)).speed = speed;
        controller.triggerAnimation(animation);
    }
}
