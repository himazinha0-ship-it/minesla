package dev.minesla.rpg.decor;

import dev.minesla.rpg.entity.ModEntities;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Boneco de treino: aguenta qualquer golpe, volta ao normal na hora e diz o dano e a média por segundo. Shift + clique direito o guarda. */
public final class TrainingDummy extends LivingEntity {
    private static final float HEALTH = 1_000_000;
    /** A média conta os últimos 5 segundos. */
    private static final int WINDOW = 100;

    private record Blow(long tick, float damage) {}

    private final Deque<Blow> blows = new ArrayDeque<>();

    public TrainingDummy(EntityType<? extends TrainingDummy> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return LivingEntity.createLivingAttributes().add(Attributes.MAX_HEALTH, HEALTH).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && getHealth() < getMaxHealth()) {
            setHealth(getMaxHealth());
        }
    }

    /** Conta um golpe já com tudo somado e devolve a média por segundo. */
    public float count(float damage) {
        long now = level().getGameTime();
        blows.addLast(new Blow(now, damage));
        while (blows.getFirst().tick < now - WINDOW) {
            blows.removeFirst();
        }
        float total = (float) blows.stream().mapToDouble(Blow::damage).sum();
        return total / Math.max(1, (now - blows.getFirst().tick) / 20F);
    }

    void report(Player player, float damage) {
        player.displayClientMessage(Component.translatable("message.minesla.dummy", number(damage), number(count(damage))), true);
    }

    private static String number(float value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_DROWNING) || source.is(DamageTypeTags.IS_FIRE)
                && source.getEntity() == null;
    }

    @Override
    public void die(DamageSource source) {
        // Só o /kill e o vazio acabam com ele.
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            super.die(source);
        } else {
            setHealth(getMaxHealth());
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!player.isSecondaryUseActive() || !player.mayBuild()) {
            return InteractionResult.PASS;
        }
        if (level() instanceof ServerLevel) {
            discard();
            player.getInventory().placeItemBackInInventory(new ItemStack(DecorBlocks.item("training_dummy")));
            level().playSound(null, blockPosition(), SoundEvents.ARMOR_STAND_BREAK, SoundSource.BLOCKS, 1, 1);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {}

    @Override
    public void knockback(double strength, double x, double z) {}

    @Override
    public boolean shouldDropExperience() {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ARMOR_STAND_HIT;
    }

    @Override
    public Iterable<ItemStack> getArmorSlots() {
        return List.of();
    }

    @Override
    public ItemStack getItemBySlot(EquipmentSlot slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void setItemSlot(EquipmentSlot slot, ItemStack stack) {}

    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }

    /** O item que põe o boneco de pé, virado para quem o colocou. */
    public static final class Kit extends Item {
        public Kit(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResult useOn(UseOnContext context) {
            BlockPos pos = context.getLevel().getBlockState(context.getClickedPos()).canBeReplaced() ? context.getClickedPos()
                    : context.getClickedPos().relative(context.getClickedFace());
            AABB room = ModEntities.TRAINING_DUMMY.get().getDimensions().makeBoundingBox(Vec3.atBottomCenterOf(pos));
            if (context.getClickedFace() == Direction.DOWN || !context.getLevel().noCollision(null, room)) {
                return InteractionResult.FAIL;
            }
            if (context.getLevel() instanceof ServerLevel level) {
                TrainingDummy dummy = new TrainingDummy(ModEntities.TRAINING_DUMMY.get(), level);
                float turn = context.getHorizontalDirection().getOpposite().toYRot();
                dummy.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, turn, 0);
                dummy.setYBodyRot(turn);
                dummy.setYHeadRot(turn);
                level.addFreshEntity(dummy);
                level.playSound(null, pos, SoundEvents.ARMOR_STAND_PLACE, SoundSource.BLOCKS, 0.75F, 0.8F);
            }
            context.getItemInHand().consume(1, context.getPlayer());
            return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
        }
    }
}
