package dev.minesla.rpg.utility;

import dev.minesla.rpg.boss.BossEntity;
import dev.minesla.rpg.dungeon.quest.QuestDungeons;
import dev.minesla.rpg.finale.Arena;
import dev.minesla.rpg.kingdom.people.Citizen;
import dev.minesla.rpg.kingdom.travel.Arrival;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Um {@link Gadget} usado com o botão direito. Gazua, chave arcana e cadeado agem em {@link dev.minesla.rpg.kingdom.crime.Locks}. */
public final class GadgetItem extends Item {
    private static final int SMOKE_RADIUS = 12;
    private static final int SMOKE_TICKS = 120;
    private static final int NOISE_REACH = 24;
    private static final int NOISE_RADIUS = 18;
    private static final int NOISE_TICKS = 140;
    private static final int HOOK_REACH = 28;
    private static final int BANDAGE_TICKS = 40;
    /** Parte da vida máxima que uma bandagem devolve. */
    private static final float BANDAGE_HEAL = 0.2F;
    private static final int SCROLL_TICKS = 60;
    /** Um boss a esta distância prende o pergaminho. */
    private static final int BOSS_RANGE = 48;
    /** Parte da durabilidade que um kit devolve. */
    private static final float REPAIR = 0.3F;

    private final Gadget gadget;

    GadgetItem(Gadget gadget, Properties properties) {
        super(properties);
        this.gadget = gadget;
    }

    public Gadget gadget() {
        return gadget;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        return switch (gadget) {
            case LOCKPICK, ARCANE_KEY, PADLOCK, FELT_BOOTS -> InteractionResultHolder.pass(stack);
            case BANDAGE, RETURN_SCROLL -> {
                if (gadget == Gadget.BANDAGE && player.getHealth() >= player.getMaxHealth()) {
                    yield InteractionResultHolder.fail(stack);
                }
                player.startUsingItem(hand);
                yield InteractionResultHolder.consume(stack);
            }
            case REPAIR_KIT -> repair(level, player, hand, stack);
            case GRAPPLING_HOOK -> hook(level, player, hand, stack);
            case SMOKE_BOMB -> {
                if (level instanceof ServerLevel server) {
                    smoke(server, player);
                }
                yield spend(level, player, stack, 100);
            }
            case NOISE_MAKER -> {
                if (level instanceof ServerLevel server) {
                    noise(server, player);
                }
                yield spend(level, player, stack, 20);
            }
        };
    }

    private InteractionResultHolder<ItemStack> spend(Level level, Player player, ItemStack stack, int cooldown) {
        player.getCooldowns().addCooldown(this, cooldown);
        player.awardStat(Stats.ITEM_USED.get(this));
        stack.consume(1, player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** O jogador some por alguns segundos e quem o perseguia desiste. Bosses não se enganam. */
    private static void smoke(ServerLevel level, Player player) {
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, player.getX(), player.getY() + 1, player.getZ(), 90, 1.6, 0.8, 1.6, 0.01);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getY() + 1, player.getZ(), 120, 1.4, 0.7, 1.4, 0.02);
        play(level, player.position(), SoundEvents.FIRE_EXTINGUISH, 0.6F);
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, SMOKE_TICKS, 0, false, false, true));
        for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(SMOKE_RADIUS), mob -> !(mob instanceof BossEntity))) {
            if (mob instanceof Citizen citizen) {
                citizen.loseTrack();
                citizen.distract(player.position(), SMOKE_TICKS);
            } else if (mob.getTarget() == player) {
                mob.setTarget(null);
                mob.setLastHurtByMob(null);
                mob.getNavigation().stop();
            }
        }
    }

    /** Estala onde o jogador mira. */
    private static void noise(ServerLevel level, Player player) {
        Vec3 at = aim(level, player, NOISE_REACH).getLocation();
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y + 0.2, at.z, 20, 0.2, 0.2, 0.2, 0.3);
        play(level, at, SoundEvents.FIREWORK_ROCKET_BLAST, 1.4F);
        level.getEntitiesOfClass(Citizen.class, player.getBoundingBox().move(at.subtract(player.position())).inflate(NOISE_RADIUS), citizen -> citizen.getTarget() == null)
                .forEach(citizen -> citizen.distract(at, NOISE_TICKS));
        level.getEntitiesOfClass(Mob.class, player.getBoundingBox().move(at.subtract(player.position())).inflate(NOISE_RADIUS),
                mob -> !(mob instanceof Citizen) && !(mob instanceof BossEntity) && mob.getTarget() == null).forEach(mob -> mob.getNavigation().moveTo(at.x, at.y, at.z, 1));
    }

    private static BlockHitResult aim(Level level, Player player, int reach) {
        Vec3 eye = player.getEyePosition();
        return level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(reach)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
    }

    private InteractionResultHolder<ItemStack> hook(Level level, Player player, InteractionHand hand, ItemStack stack) {
        BlockHitResult hit = aim(level, player, HOOK_REACH);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return InteractionResultHolder.fail(stack);
        }
        // Os dois lados fazem a mesma conta: é o cliente quem move o próprio jogador.
        Vec3 way = hit.getLocation().subtract(player.position());
        double far = way.horizontalDistance();
        // Sobe o bastante para passar da altura do gancho (a gravidade do jogo é 0,08) e avança o que o ar não segura.
        double lift = Math.clamp(1.1 * Math.sqrt(0.16 * Math.max(0, way.y + 1.5)), 0.35, 2.6);
        double push = 0.1 * far;
        Vec3 flat = far < 0.01 ? Vec3.ZERO : new Vec3(way.x / far, 0, way.z / far).scale(push);
        player.setDeltaMovement(flat.x, lift, flat.z);
        player.hasImpulse = true;
        player.resetFallDistance();
        player.getCooldowns().addCooldown(this, 25);
        if (level instanceof ServerLevel server) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 30, 0, false, false, false));
            play(server, player.position(), SoundEvents.TRIDENT_THROW.value(), 1.3F);
            play(server, hit.getLocation(), SoundEvents.CHAIN_PLACE, 1.2F);
            Vec3 from = player.getEyePosition();
            for (int i = 1; i < 16; i++) {
                Vec3 at = from.lerp(hit.getLocation(), i / 16.0);
                server.sendParticles(ParticleTypes.CRIT, at.x, at.y - 0.3, at.z, 1, 0, 0, 0, 0);
            }
            stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private InteractionResultHolder<ItemStack> repair(Level level, Player player, InteractionHand hand, ItemStack stack) {
        ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (!other.isDamaged()) {
            if (player instanceof ServerPlayer server) {
                server.displayClientMessage(Component.translatable("message.minesla.repair_kit.nothing").withStyle(ChatFormatting.YELLOW), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        other.setDamageValue(other.getDamageValue() - Math.max(1, Math.round(other.getMaxDamage() * REPAIR)));
        player.playSound(SoundEvents.SMITHING_TABLE_USE, 0.8F, 1.2F);
        return spend(level, player, stack, 20);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return gadget == Gadget.BANDAGE || gadget == Gadget.RETURN_SCROLL ? UseAnim.BOW : UseAnim.NONE;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return gadget == Gadget.BANDAGE ? BANDAGE_TICKS : gadget == Gadget.RETURN_SCROLL ? SCROLL_TICKS : 0;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int left) {
        if (gadget == Gadget.RETURN_SCROLL && level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.PORTAL, user.getX(), user.getY() + 1, user.getZ(), 6, 0.4, 0.6, 0.4, 0.4);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (user instanceof ServerPlayer player) {
            if (gadget == Gadget.BANDAGE) {
                player.heal(player.getMaxHealth() * BANDAGE_HEAL);
                play(player.serverLevel(), player.position(), SoundEvents.WOOL_PLACE, 1.2F);
                spend(level, player, stack, 200);
            } else if (gadget == Gadget.RETURN_SCROLL && returnHome(player)) {
                spend(level, player, stack, 100);
            }
        }
        return stack;
    }

    /** À cama ou ao ponto de partida. Não é uma saída de emergência: perto de um boss e dentro das dungeons da guilda, não funciona. */
    private static boolean returnHome(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        boolean trapped = level.dimension() == Arena.DIMENSION || QuestDungeons.isInside(level, player.blockPosition())
                || !level.getEntitiesOfClass(BossEntity.class, player.getBoundingBox().inflate(BOSS_RANGE)).isEmpty();
        if (trapped) {
            player.displayClientMessage(Component.translatable("message.minesla.return_scroll.trapped").withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        DimensionTransition home = player.findRespawnPositionAndUseSpawnBlock(false, DimensionTransition.DO_NOTHING);
        Arrival.go(player, home.newLevel(), home.pos(), home.yRot(), null);
        return true;
    }

    private static void play(ServerLevel level, Vec3 at, SoundEvent sound, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, 1, pitch);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.minesla." + gadget.id() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
