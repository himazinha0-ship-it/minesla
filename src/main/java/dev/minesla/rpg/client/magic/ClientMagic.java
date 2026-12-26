package dev.minesla.rpg.client.magic;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.minesla.rpg.client.combat.ClientCombat;
import dev.minesla.rpg.client.combat.CombatAnimations;
import dev.minesla.rpg.magic.MagicService;
import dev.minesla.rpg.magic.ManaStatus;
import dev.minesla.rpg.magic.School;
import dev.minesla.rpg.magic.Spell;
import dev.minesla.rpg.magic.StaffItem;
import dev.minesla.rpg.network.BeamPayload;
import dev.minesla.rpg.network.SelectSpellPayload;
import dev.minesla.rpg.network.SpellCastPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Escolha de magia, animação de conjurar e feixes de luz. */
public final class ClientMagic {
    public static final KeyMapping WHEEL_KEY = new KeyMapping("key.minesla.spell_wheel", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.minesla");

    private static final List<Beam> BEAMS = new ArrayList<>();

    /** @param seed mantém a forma do zigue-zague entre um quadro e outro */
    private record Beam(BeamPayload shape, float start, int life, long seed) {}

    private ClientMagic() {}

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        while (WHEEL_KEY.consumeClick()) {
            if (minecraft.player != null && minecraft.screen == null
                    && minecraft.player.getMainHandItem().getItem() instanceof StaffItem) {
                minecraft.setScreen(new SpellWheelScreen());
            }
        }
    }

    /** Agachado, a roda do mouse troca de magia sem abrir nada. */
    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !player.isShiftKeyDown() || event.getScrollDeltaY() == 0) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        if (stack.getItem() instanceof StaffItem staff) {
            int count = staff.spells().size();
            int index = staff.spells().indexOf(staff.selected(stack));
            select(Math.floorMod(index - (int) Math.signum(event.getScrollDeltaY()), count));
            event.setCanceled(true);
        }
    }

    static void select(int index) {
        PacketDistributor.sendToServer(new SelectSpellPayload(index));
    }

    /** Só um aviso na barra; quem decide se a magia sai é o servidor. */
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getEntity() == Minecraft.getInstance().player && event.getHand() == InteractionHand.MAIN_HAND
                && event.getItemStack().getItem() instanceof StaffItem staff) {
            Spell spell = staff.selected(event.getItemStack());
            if (!MagicService.canCast(event.getEntity(), spell) && ManaStatus.current(event.getEntity()) < ManaStatus.cost(event.getEntity(), spell)) {
                MagicHud.flashMana();
            }
        }
    }

    public static void onCast(SpellCastPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.level.getEntity(payload.player()) instanceof AbstractClientPlayer caster) {
            CombatAnimations.trigger(caster, payload.spell().gesture().animation(), true);
            if (caster == minecraft.player) {
                ClientCombat.lock(payload.spell().duration());
            }
        }
    }

    public static void onBeam(BeamPayload payload) {
        int life = payload.style() == BeamPayload.RAY ? 6 : payload.style() == BeamPayload.BREATH ? 5 : payload.style() == BeamPayload.BOLT ? 7 : 10;
        BEAMS.add(new Beam(payload, now(0), life, RandomSource.create().nextLong()));
        if (payload.style() == BeamPayload.STRIKE) {
            ClientCombat.shakeAt(payload.to(), 0.6F);
        }
    }

    private static float now(float partialTick) {
        return Minecraft.getInstance().levelRenderer.getTicks() + partialTick;
    }

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || BEAMS.isEmpty()) {
            return;
        }
        float now = now(event.getPartialTick().getGameTimeDeltaPartialTick(false));
        BEAMS.removeIf(beam -> now - beam.start > beam.life || now < beam.start - 1);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        PoseStack pose = event.getPoseStack();
        Glow glow = new Glow(buffers.getBuffer(RenderType.lightning()), pose);
        Vec3 camera = event.getCamera().getPosition();
        for (Beam beam : BEAMS) {
            float fade = 1 - Mth.clamp((now - beam.start) / beam.life, 0, 1);
            Vec3 from = beam.shape.from().subtract(camera);
            Vec3 to = beam.shape.to().subtract(camera);
            School school = beam.shape.school();
            switch (beam.shape.style()) {
                case BeamPayload.RAY -> glow.ribbon(from, to, Vec3.ZERO, 0.16F + 0.1F * fade, school.color(), school.light(), fade);
                case BeamPayload.BREATH -> {
                    glow.ribbon(from, to, Vec3.ZERO, 0.9F, 0x6A18C8, school.color(), 0.5F * fade);
                    glow.ribbon(from, to, Vec3.ZERO, 0.4F, school.color(), 0xFFFFFF, fade);
                }
                case BeamPayload.BOLT -> zigzag(glow, from, to, 0.09F, 0.35, fade, school, RandomSource.create(beam.seed), 1);
                default -> zigzag(glow, from, to, 0.34F, 1.1, fade, school, RandomSource.create(beam.seed), 3);
            }
        }
        buffers.endBatch(RenderType.lightning());
    }

    private static void zigzag(Glow glow, Vec3 from, Vec3 to, float width, double jitter, float alpha, School school,
            RandomSource random, int branches) {
        int steps = Math.max(3, (int) (from.distanceTo(to) / (width * 10)));
        Vec3 last = from;
        for (int i = 1; i <= steps; i++) {
            Vec3 next = from.lerp(to, (double) i / steps);
            if (i < steps) {
                next = next.add(random.nextGaussian() * jitter * 0.6, random.nextGaussian() * jitter * 0.4, random.nextGaussian() * jitter * 0.6);
            }
            glow.ribbon(last, next, Vec3.ZERO, width, school.color(), 0xFFFFFF, alpha);
            if (branches > 0 && random.nextInt(steps) < 2) {
                branches--;
                Vec3 end = next.add(random.nextGaussian() * jitter * 4, -random.nextDouble() * jitter * 4, random.nextGaussian() * jitter * 4);
                zigzag(glow, next, end, width * 0.5F, jitter * 0.5, alpha * 0.8F, school, random, 0);
            }
            last = next;
        }
    }
}
