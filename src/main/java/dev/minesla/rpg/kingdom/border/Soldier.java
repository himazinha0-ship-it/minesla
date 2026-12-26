package dev.minesla.rpg.kingdom.border;

import dev.minesla.rpg.kingdom.adventure.Fighter;
import dev.minesla.rpg.kingdom.adventure.Style;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.people.Arms;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.stats.PlayerStats;
import dev.minesla.rpg.stats.StatService;
import java.util.Comparator;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Gente a serviço de um país fora das cidades: guardas, comandantes, mercadores, mensageiros e soldados em batalha. Nunca é salva. */
public final class Soldier extends Fighter {
    public enum Duty {
        ESCORT, GARRISON, COMMANDER, MERCHANT, VENDOR, MESSENGER, WARRIOR,
        /** Gente dos festivais. */
        HOST, CHEF, MUSICIAN, REVELER,
        /** Da tropa que segue os reis contra o Dragão do Vazio. */
        ALLY;

        boolean fights() {
            return this == ESCORT || this == GARRISON || this == COMMANDER || this == WARRIOR || this == ALLY;
        }
    }

    private static final Style[] STYLES = {Style.WARRIOR, Style.LANCER, Style.GUARDIAN, Style.ARCHER};
    private static final int GRUDGE_TICKS = 600;
    /** Batalhas entre soldados não podem durar uma tarde inteira. */
    private static final float WAR_DAMAGE = 1.1F;
    private static final int KILLED = -15;

    private Country country = Country.NEVARIA;
    private Duty duty;
    /** A caravana ou o posto dele. */
    private int unit;
    private Vec3 spot = Vec3.ZERO;
    private @Nullable UUID offender;
    private int grudge;
    private int reported = -1000;

    public Soldier(EntityType<? extends Soldier> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 7));
    }

    /** @param number muda a aparência, a arma e o jeito de lutar */
    public void become(Country country, Duty duty, int unit, int level, int number) {
        this.country = country;
        this.duty = duty;
        this.unit = unit;
        Style style = duty == Duty.COMMANDER ? Style.GUARDIAN : STYLES[number % (duty == Duty.WARRIOR || duty == Duty.ALLY ? 4 : 3)];
        ItemStack weapon = !duty.fights() ? ItemStack.EMPTY : style == Style.ARCHER ? new ItemStack(Items.BOW) : new ItemStack(Arms.weapon(country, number));
        train(level, style, weapon, null);
        if (!duty.fights()) {
            setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        }
        String look = switch (duty) {
            case MERCHANT, VENDOR, CHEF -> "shopkeeper";
            case MESSENGER -> "emissary";
            case COMMANDER, HOST -> "noble";
            case MUSICIAN -> "mage";
            case REVELER -> number % 2 == 0 ? "farmer" : "miner";
            default -> "guard";
        };
        setSkin(country.id() + "_" + look + "_" + number % 4);
        setCustomName(Component.translatable("border.minesla.duty." + duty.name().toLowerCase(java.util.Locale.ROOT), country.displayName()));
        spot = position();
    }

    public Country country() {
        return country;
    }

    public Duty duty() {
        return duty;
    }

    public int unit() {
        return unit;
    }

    /** O nível de quem serve perto daquele jogador: um pouco abaixo do dele. */
    static int levelFor(Player player) {
        return Math.clamp((int) (StatService.get(player).level() * 0.8F), 20, PlayerStats.MAX_LEVEL * 4 / 5);
    }

    /** Onde ele deve ficar quando não está lutando. */
    public void stationAt(Vec3 place) {
        spot = place;
    }

    @Override
    public boolean isFoe(LivingEntity target) {
        if (target == this || !target.isAlive() || duty == null || !duty.fights()
                || target instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
        }
        if (target.getUUID().equals(offender) && grudge > 0) {
            return true;
        }
        if (duty == Duty.WARRIOR) {
            if (target instanceof Soldier other) {
                return other.duty == Duty.WARRIOR && other.country != country;
            }
            if (target instanceof ServerPlayer player) {
                War war = BorderData.of(player.serverLevel()).war();
                Country side = war == null ? null : war.side(player.getUUID());
                return side != null && side != country;
            }
        }
        return target instanceof Enemy && target.canBeSeenAsEnemy();
    }

    @Override
    protected @Nullable LivingEntity seek() {
        if (duty == null || !duty.fights()) {
            return null;
        }
        if (grudge > 0 && offender != null && level().getPlayerByUUID(offender) instanceof Player player && isFoe(player) && distanceToSqr(player) < 30 * 30) {
            return player;
        }
        double reach = duty == Duty.ALLY ? 42 : duty == Duty.WARRIOR ? 36 : 16;
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(reach, 8, reach), this::isFoe).stream()
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    @Override
    protected void customServerAiStep() {
        if (duty == null) {
            discard();
            return;
        }
        super.customServerAiStep();
        if (grudge > 0) {
            grudge--;
        }
        if (getTarget() == null && !isPassenger() && tickCount % 5 == 0) {
            double away = position().distanceTo(spot);
            if (away > (duty == Duty.ESCORT ? 1.2 : 1)) {
                getNavigation().moveTo(spot.x, spot.y, spot.z, duty == Duty.ESCORT ? Math.clamp(0.45 + away * 0.12, 0.5, 1.5) : away > 8 ? 1.2 : 0.7);
            }
            if (getHealth() < getMaxHealth() && tickCount % 20 == 0) {
                heal(getMaxHealth() * 0.02F);
            }
        }
    }

    /** Alguém fez mal a um deles: os companheiros por perto também reagem. */
    void resent(Player player) {
        offender = player.getUUID();
        grudge = GRUDGE_TICKS;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (duty != null && !duty.fights() && duty.ordinal() >= Duty.HOST.ordinal() || duty == Duty.ALLY && source.getEntity() instanceof Player) {
            // Em festa, ninguém leva a mal um esbarrão. Contra o dragão, todos estão do mesmo lado.
            return false;
        }
        if (source.getEntity() instanceof Soldier other && other.duty == Duty.WARRIOR && duty == Duty.WARRIOR) {
            if (other.country == country) {
                return false;
            }
            amount *= WAR_DAMAGE;
        }
        if (source.getEntity() instanceof ServerPlayer player && !player.isCreative() && !isFoe(player)) {
            // Uma flecha perdida de um aliado não machuca nem ofende.
            War war = BorderData.of(player.serverLevel()).war();
            if (duty == Duty.WARRIOR && war != null && war.side(player.getUUID()) == country) {
                return false;
            }
            offend(player);
        }
        return duty != null && duty.fights() && super.hurt(source, amount);
    }

    @Override
    public boolean isAttackable() {
        return duty != Duty.ALLY;
    }

    private void offend(ServerPlayer player) {
        if (tickCount - reported > 100) {
            reported = tickCount;
            Reputation.add(player, country, Reputation.HURT_SOMEONE);
        }
        for (Soldier friend : level().getEntitiesOfClass(Soldier.class, getBoundingBox().inflate(24), each -> each.country == country)) {
            friend.resent(player);
        }
        if (duty == Duty.ESCORT || duty == Duty.MERCHANT) {
            Convoys.attacked(player, unit);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (dead && level() instanceof ServerLevel && source.getEntity() instanceof ServerPlayer player && !player.isCreative()) {
            War war = BorderData.of(player.serverLevel()).war();
            if (duty == Duty.WARRIOR && war != null && war.side(player.getUUID()) == war.against(country)) {
                war.foes.merge(player.getUUID(), 1, Integer::sum);
            } else {
                Reputation.add(player, country, KILLED);
            }
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer server && getTarget() == null) {
            BorderTalk.open(server, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected int potions() {
        return 0;
    }
}
