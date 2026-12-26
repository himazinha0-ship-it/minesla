package dev.minesla.rpg.combat.skill;

import dev.minesla.rpg.combat.CombatService;
import dev.minesla.rpg.magic.School;
import dev.minesla.rpg.network.BeamPayload;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Crepúsculo do Dragão: a lâmina solta um sopro do vazio que acompanha a mira e atravessa todos no caminho. */
public final class DragonBreathCast extends SkillCast {
    private static final int START = 8;
    private static final int END = 32;
    private static final double REACH = 20;
    private static final double WIDTH = 1.2;
    private static final float DAMAGE = 0.62F;

    @Override
    protected boolean tick(ServerPlayer player, int age) {
        if (age == 1) {
            CombatService.sound(player, SoundEvents.RESPAWN_ANCHOR_CHARGE, 0.9F, 0.6F);
        }
        if (age < START) {
            particles(player, ParticleTypes.REVERSE_PORTAL, player.getEyePosition().add(player.getLookAngle()), 6, 0.3, 0.05);
            return true;
        }
        if (age == START) {
            CombatService.sound(player, SoundEvents.ENDER_DRAGON_SHOOT, 0.8F, 0.8F);
            wearWeapon(player, 1);
        }
        Vec3 look = player.getLookAngle();
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(look.scale(REACH));
        HitResult wall = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        end = wall.getLocation();
        if (age % 3 == 0) {
            Vec3 from = eye.add(look.scale(0.9)).add(0, -0.3, 0);
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new BeamPayload(from, end, School.VOID, BeamPayload.BREATH));
            particles(player, ParticleTypes.DRAGON_BREATH, end, 8, 0.5, 0.04);
        }
        if ((age - START) % 4 == 0) {
            for (LivingEntity target : enemies(player, new AABB(eye, end).inflate(WIDTH))) {
                if (reaches(target.getBoundingBox().inflate(WIDTH), eye, end) || isPart(player, target, eye, end)) {
                    hit(player, target, DAMAGE);
                }
            }
        }
        return age < END;
    }

    private static boolean reaches(AABB box, Vec3 from, Vec3 to) {
        return box.contains(from) || box.clip(from, to).isPresent();
    }

    /** Um corpo grande também é ferido pelas partes. */
    private static boolean isPart(ServerPlayer player, LivingEntity target, Vec3 from, Vec3 to) {
        return player.serverLevel().getPartEntities().stream().anyMatch(part -> body(part) == target && reaches(part.getBoundingBox().inflate(WIDTH), from, to));
    }
}
