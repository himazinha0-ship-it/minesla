package dev.minesla.rpg.kingdom.festival;

import dev.minesla.rpg.entity.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Uma peça de um jogo da festa: alvo, argola, vaga-lume, brasa, estrela ou gongo. Só o jogo a move, e ela nunca é salva. */
public final class Token extends Entity {
    public enum Kind {
        /** Boneco de neve de papel que recebe bolas de neve. */
        TARGET(1.3F, true),
        /** Argola em pé, para atravessar. */
        RING(3, false),
        FIREFLY(0.7F, true),
        /** Brasa que cai; {@link #power} vai de 0 (lá no alto) a 1 (no chão). */
        EMBER(1, false),
        /** Estrela que acende na cor dela. */
        STAR(1.4F, true),
        GONG(1.6F, true),
        /** Faísca que sobe e desce pelo mastro do gongo. */
        SPARK(0.4F, false);

        public final float size;
        public final boolean solid;

        Kind(float size, boolean solid) {
            this.size = size;
            this.solid = solid;
        }
    }

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(Token.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(Token.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> POWER = SynchedEntityData.defineId(Token.class, EntityDataSerializers.FLOAT);

    private @Nullable Game game;
    /** Qual peça do jogo ela é. */
    int index;
    /** Para onde vai, se se mexe sozinha. */
    Vec3 motion = Vec3.ZERO;

    public Token(EntityType<? extends Token> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    Token(Game game, Kind kind, Vec3 at, int color, int index) {
        this(ModEntities.TOKEN.get(), game.level());
        this.game = game;
        this.index = index;
        entityData.set(KIND, kind.ordinal());
        entityData.set(COLOR, color);
        setPos(at);
    }

    public Kind kind() {
        return Kind.values()[entityData.get(KIND)];
    }

    public int color() {
        return entityData.get(COLOR);
    }

    /** O brilho, a altura ou a pressa, conforme a peça. */
    public float power() {
        return entityData.get(POWER);
    }

    void setPower(float power) {
        entityData.set(POWER, power);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0).define(COLOR, 0xFFFFFF).define(POWER, 0F);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (KIND.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.fixed(kind().size, kind().size);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && (game == null || game.isOver())) {
            discard();
        }
    }

    @Override
    public boolean isPickable() {
        return kind().solid;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (game != null && source.getEntity() instanceof ServerPlayer player) {
            game.touched(player, this, source.getDirectEntity());
        }
        return false;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && game != null && player instanceof ServerPlayer server) {
            game.touched(server, this, player);
        }
        return kind().solid ? InteractionResult.sidedSuccess(level().isClientSide) : InteractionResult.PASS;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
