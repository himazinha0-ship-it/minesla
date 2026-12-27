package dev.minesla.rpg.client.combat;

import com.mojang.blaze3d.platform.InputConstants;
import dev.minesla.rpg.client.ClientConfig;
import dev.minesla.rpg.combat.CombatAction;
import dev.minesla.rpg.combat.CombatService;
import dev.minesla.rpg.combat.OffhandCombat;
import dev.minesla.rpg.combat.WeaponSkill;
import dev.minesla.rpg.network.ArcPayload;
import dev.minesla.rpg.network.CombatActionPayload;
import dev.minesla.rpg.network.CombatInputPayload;
import dev.minesla.rpg.network.ImpactPayload;
import dev.minesla.rpg.network.OffhandAttackPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Teclas de combate, movimento do roll e reações da câmera do jogador local. */
public final class ClientCombat {
    public static final KeyMapping ROLL_KEY = key("roll", GLFW.GLFW_KEY_LEFT_ALT);
    public static final KeyMapping PARRY_KEY = key("parry", GLFW.GLFW_KEY_V);
    public static final KeyMapping SKILL_KEY = key("skill", GLFW.GLFW_KEY_R);

    /** Blocos por tick durante o impulso do roll: cerca de 4 blocos no total. */
    private static final double ROLL_SPEED = 0.56;
    private static final int ROLL_PUSH_TICKS = 6;
    private static final double SHAKE_RANGE = 20;

    private static int rollAge = CombatService.ROLL_TICKS;
    private static float rollYaw;
    private static int lockedTicks;
    private static int offhandAge = 1000;
    private static float shake;

    private ClientCombat() {}

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.minesla." + name, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, code,
                "key.categories.minesla");
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.isPaused()) {
            return;
        }
        if (lockedTicks > 0) {
            lockedTicks--;
        }
        offhandAge++;
        shake *= 0.8F;
        while (ROLL_KEY.consumeClick()) {
            if (CombatService.canRoll(player) && payable(player, CombatService.rollCost(player))) {
                send(CombatInputPayload.Key.ROLL, inputYaw(player));
            }
        }
        while (PARRY_KEY.consumeClick()) {
            if (CombatService.canParry(player) && payable(player, CombatService.PARRY_COST)) {
                send(CombatInputPayload.Key.PARRY, 0);
            }
        }
        while (SKILL_KEY.consumeClick()) {
            WeaponSkill skill = CombatService.usableSkill(player);
            if (skill != null && payable(player, skill.cost())) {
                send(CombatInputPayload.Key.SKILL, 0);
            }
        }
    }

    private static boolean payable(LocalPlayer player, float cost) {
        boolean enough = CombatService.hasEnergy(player, cost);
        if (!enough) {
            CombatHud.flashEnergy();
        }
        return enough;
    }

    private static void send(CombatInputPayload.Key key, float yaw) {
        PacketDistributor.sendToServer(new CombatInputPayload(key, yaw));
    }

    /** Direção das teclas de movimento; parado, o roll vai para a frente. */
    private static float inputYaw(LocalPlayer player) {
        float forward = player.input.forwardImpulse;
        float left = player.input.leftImpulse;
        if (forward == 0 && left == 0) {
            return player.getYRot();
        }
        return player.getYRot() - (float) Math.toDegrees(Mth.atan2(left, forward));
    }

    /** O servidor confirmou uma ação de algum jogador por perto. */
    public static void onAction(CombatActionPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null
                || !(minecraft.level.getEntity(payload.player()) instanceof AbstractClientPlayer actor)) {
            return;
        }
        CombatAction action = payload.action();
        CombatAnimations.play(actor, action, payload.yaw());
        SlashEffects.play(actor, action);
        switch (action) {
            case GROUND_SLAM_IMPACT -> shakeFrom(actor, 1.0F);
            case STORM_DASH_IMPACT, FISSURE_IMPACT -> shakeFrom(actor, 0.6F);
            case QUAKE_IMPACT -> shakeFrom(actor, 1.6F);
            case SWORD_WAVE_RELEASE -> shakeFrom(actor, 0.4F);
            case PARRY_SUCCESS -> {
                if (actor == minecraft.player) {
                    shake = 0.35F;
                }
            }
            default -> { }
        }
        if (actor == minecraft.player) {
            if (action == CombatAction.ROLL) {
                rollAge = 0;
                rollYaw = payload.yaw();
                lock(CombatService.ROLL_TICKS);
            } else if (action == CombatAction.VOID_STEP) {
                lock(CombatService.ROLL_TICKS);
            } else if (action.skill() != null) {
                lock(action.skill().duration());
            }
        }
    }

    public static void onImpact(ImpactPayload impact) {
        shakeAt(impact.at(), impact.shake());
        SlashEffects.shockwave(impact.at(), 14, 0.4F, 1.6F, impact.radius(), impact.color());
        SlashEffects.shockwave(impact.at(), 10, 0.1F, 0.7F, impact.radius() * 0.65F, 0xFFFFFF);
    }

    public static void onArc(ArcPayload arc) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.level.getEntity(arc.entity()) instanceof LivingEntity entity) {
            SlashEffects.arc(entity, arc);
        }
    }

    /** Ignora os botões do mouse por alguns ticks. */
    public static void lock(int ticks) {
        lockedTicks = ticks;
    }

    private static void shakeFrom(AbstractClientPlayer actor, float strength) {
        shakeAt(actor.position(), strength);
    }

    public static void shakeAt(Vec3 source, float strength) {
        double distance = Minecraft.getInstance().player.position().distanceTo(source);
        shake = Math.max(shake, strength * (float) Math.max(0, 1 - distance / SHAKE_RANGE));
    }

    /** O movimento do jogador é calculado no cliente dele, então o impulso do roll também é. */
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        if (event.getEntity() != Minecraft.getInstance().player || rollAge >= CombatService.ROLL_TICKS) {
            return;
        }
        if (rollAge < ROLL_PUSH_TICKS) {
            Vec3 push = Vec3.directionFromRotation(0, rollYaw).scale(ROLL_SPEED);
            event.getEntity().setDeltaMovement(push.x, event.getEntity().getDeltaMovement().y, push.z);
        }
        rollAge++;
    }

    /** Durante um roll ou habilidade, os botões do mouse não fazem nada. */
    public static void onMouseAction(InputEvent.InteractionKeyMappingTriggered event) {
        if (lockedTicks > 0 && !event.isPickBlock()) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    /**
     * Chega aqui só depois que o bloco ou a entidade na mira recusou a interação, então baús, portas e
     * aldeões continuam funcionando com duas armas na mão.
     */
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (event.getEntity() != player || event.getHand() != InteractionHand.OFF_HAND
                || !OffhandCombat.isDualWielding(player) || offhandCharge(player) < 1) {
            return;
        }
        offhandAge = 0;
        player.swing(InteractionHand.OFF_HAND, false);
        int target = minecraft.hitResult instanceof EntityHitResult hit
                ? hit.getEntity().getId() : OffhandAttackPayload.MISS;
        PacketDistributor.sendToServer(new OffhandAttackPayload(target));
    }

    /** De 0 a 1: quanto a mão secundária já recarregou. */
    static float offhandCharge(LocalPlayer player) {
        return Math.min(1, offhandAge / OffhandCombat.delay(player));
    }

    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft minecraft = Minecraft.getInstance();
        float strength = ClientConfig.CAMERA_SHAKE.get().floatValue();
        LocalPlayer player = minecraft.player;
        if (strength == 0 || player == null) {
            return;
        }
        float time = player.tickCount + (float) event.getPartialTick();
        if (shake > 0.01F) {
            event.setPitch(event.getPitch() + Mth.sin(time * 2.9F) * shake * 2.2F * strength);
            event.setRoll(event.getRoll() + Mth.sin(time * 3.7F + 1) * shake * 2.8F * strength);
        }
        if (rollAge < CombatService.ROLL_TICKS && minecraft.options.getCameraType().isFirstPerson()) {
            // Só um mergulho curto: girar a câmera inteira enjoa.
            float progress = (rollAge + (float) event.getPartialTick()) / CombatService.ROLL_TICKS;
            float dip = Mth.sin(Mth.clamp(progress, 0, 1) * Mth.PI) * strength;
            float side = Mth.sin((rollYaw - player.getYRot()) * Mth.DEG_TO_RAD);
            event.setPitch(event.getPitch() + dip * 9 * Mth.cos((rollYaw - player.getYRot()) * Mth.DEG_TO_RAD));
            event.setRoll(event.getRoll() + dip * 9 * side);
        }
    }
}
