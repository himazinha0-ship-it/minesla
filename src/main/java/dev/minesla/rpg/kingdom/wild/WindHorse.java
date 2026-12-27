package dev.minesla.rpg.kingdom.wild;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Cavalo dos Ventos: domado, selado e montado como o cavalo do jogo, mas mais rápido, com pulo mais alto e quedas mais leves. */
public final class WindHorse extends AbstractHorse implements Wild {
    private static final double JUMP = 0.9;
    private static final double SAFE_FALL = 14;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final WildFight fight = new WildFight(this, WildKind.WIND_HORSE);

    public WindHorse(EntityType<? extends WindHorse> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        WildKind kind = WildKind.WIND_HORSE;
        return createBaseHorseAttributes().add(Attributes.MAX_HEALTH, kind.health).add(Attributes.MOVEMENT_SPEED, kind.speed)
                .add(Attributes.JUMP_STRENGTH, JUMP).add(Attributes.SAFE_FALL_DISTANCE, SAFE_FALL);
    }

    @Override
    public WildKind kind() {
        return WildKind.WIND_HORSE;
    }

    @Override
    public WildFight fight() {
        return fight;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(kind().food);
    }

    /** Alimentar vem antes de montar, e quem ainda não foi domado recusa itens. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean opensInventory = !isBaby() && isTamed() && player.isSecondaryUseActive();
        if (!isVehicle() && !opensInventory && !stack.isEmpty()) {
            if (isFood(stack)) {
                return fedFood(player, stack);
            }
            if (!isTamed()) {
                makeMad();
                return InteractionResult.sidedSuccess(level().isClientSide);
            }
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public boolean canMate(Animal other) {
        return other != this && other instanceof WindHorse horse && canParent() && horse.canParent();
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return (AgeableMob) getType().create(level);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return kind().voice.ambient;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return kind().voice.hurt;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return kind().voice.death;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * kind().pitch;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        Wild.addController(this, controllers);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
