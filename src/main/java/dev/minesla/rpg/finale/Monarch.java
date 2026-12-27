package dev.minesla.rpg.finale;

import dev.minesla.rpg.kingdom.adventure.Fighter;
import dev.minesla.rpg.kingdom.adventure.Style;
import dev.minesla.rpg.kingdom.court.Court;
import dev.minesla.rpg.kingdom.people.Gesture;
import dev.minesla.rpg.kingdom.people.Names;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.network.SpeechPayload;
import java.util.Comparator;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Um dos seis reis, fora do trono. Luta e ajuda, mas nunca morre: sem vida, ajoelha por um tempo e se levanta. */
public final class Monarch extends Fighter {
    public static final int KNEEL_TICKS = 400;

    private Country country = Country.NEVARIA;
    private int kneeling;
    private int posing;
    private boolean peaceful = true;
    private @Nullable Vec3 goal;
    private double pace = 1;

    public Monarch(EntityType<? extends Monarch> type, Level level) {
        super(type, level);
    }

    void become(Country country, int level) {
        this.country = country;
        Style style = switch (country) {
            case NEVARIA -> Style.ICE_MAGE;
            case TROVALIA -> Style.WARRIOR;
            case SOLARIA -> Style.DUELIST;
            case UMBRALIA -> Style.CLERIC;
            case CINDARIA -> Style.BERSERKER;
            case ESTELARIA -> Style.VOID_MAGE;
        };
        train(level, style, new ItemStack(Court.treasure(country)), null);
        setSkin(country.id() + "_ruler_0");
        setCustomName(Component.literal(Names.ruler(country)));
    }

    public Country country() {
        return country;
    }

    public boolean isKneeling() {
        return kneeling > 0;
    }

    /** Nas cenas, ele só anda e faz gestos. */
    void setPeaceful(boolean peaceful) {
        this.peaceful = peaceful;
    }

    void walkTo(Vec3 place, double pace) {
        goal = place;
        this.pace = pace;
    }

    /** Larga o golpe em andamento. */
    void hush() {
        standDown();
    }

    void say(String line) {
        SpeechPayload.say(this, Component.translatable("finale.minesla." + country.id() + "." + line));
    }

    /** De pé e com toda a vida, para a comemoração. */
    void recover() {
        kneeling = 0;
        setHealth(getMaxHealth());
        setGesture(Gesture.NONE);
    }

    /** Faz um gesto por algum tempo, acima dos golpes. */
    void pose(Gesture gesture, int ticks) {
        posing = ticks;
        setGesture(gesture);
    }

    @Override
    public boolean isFoe(LivingEntity target) {
        return !peaceful && kneeling == 0 && target != this && target.isAlive() && target instanceof Enemy && target.canBeSeenAsEnemy();
    }

    @Override
    protected @Nullable LivingEntity seek() {
        return peaceful || kneeling > 0 ? null : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(42, 12, 42), this::isFoe).stream()
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    @Override
    protected void customServerAiStep() {
        if (kneeling > 0) {
            getNavigation().stop();
            setGesture(Gesture.KNEEL);
            if (--kneeling == 0) {
                setHealth(getMaxHealth());
                setGesture(Gesture.NONE);
                ((ServerLevel) level()).sendParticles(ParticleTypes.TOTEM_OF_UNDYING, getX(), getY() + 1, getZ(), 40, 0.4, 0.8, 0.4, 0.2);
                level().playSound(null, blockPosition(), SoundEvents.TOTEM_USE, SoundSource.NEUTRAL, 0.6F, 1.2F);
                say("rise");
            }
            return;
        }
        if (posing > 0 && --posing == 0) {
            setGesture(Gesture.NONE);
        }
        if (posing == 0) {
            super.customServerAiStep();
        }
        if (getTarget() == null && goal != null && posing == 0) {
            Vec3 way = goal.subtract(position()).multiply(1, 0, 1);
            if (way.length() > 0.3) {
                getMoveControl().setWantedPosition(goal.x, goal.y, goal.z, pace);
            }
        }
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || kneeling > 0 || peaceful || source.getEntity() instanceof Player) {
            return false;
        }
        boolean hurt = super.hurt(source, Math.min(amount, Math.max(0, getHealth() - 1)));
        if (getHealth() <= 1.5F) {
            kneeling = KNEEL_TICKS;
            standDown();
            setTarget(null);
            say("kneel");
        }
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        // Nem o vazio nem um comando: quem tira um rei do mundo é a própria batalha.
        setHealth(1);
        dead = false;
        kneeling = KNEEL_TICKS;
    }
}
