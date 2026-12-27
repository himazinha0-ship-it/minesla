package dev.minesla.rpg.artifact;

import dev.minesla.rpg.registry.ModComponents;
import dev.minesla.rpg.registry.ModMenus;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Tela dos artefatos: cinco lugares, uma bandeja com os que serão gastos e o inventário. Cada troca vale na hora. */
public final class ArtifactMenu extends AbstractContainerMenu {
    public static final int TRAY = 5;
    /** Botões: de 0 a 4 escolhem o artefato a melhorar. */
    public static final int FEED = 5;
    public static final int SPEND_XP = 6;

    public static final int ROWS_TOP = 22;
    public static final int ROW = 21;
    public static final int TRAY_LEFT = 184;
    public static final int TRAY_TOP = 158;
    private static final int INVENTORY_TOP = 158;

    private final Player player;
    private final SimpleContainer worn = new SimpleContainer(Artifacts.SLOTS);
    private final SimpleContainer tray = new SimpleContainer(TRAY);
    private final DataSlot selected = addDataSlot(DataSlot.standalone());

    public ArtifactMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(id, inventory);
    }

    public ArtifactMenu(int id, Inventory inventory) {
        super(ModMenus.ARTIFACTS.get(), id);
        player = inventory.player;
        for (int i = 0; i < Artifacts.SLOTS; i++) {
            worn.setItem(i, Artifacts.worn(player).get(i).copy());
        }
        // Só depois de encher, para a leitura não disparar a gravação.
        worn.addListener(container -> save());
        for (ArtifactSlot place : ArtifactSlot.values()) {
            addSlot(new Slot(worn, place.ordinal(), 11, ROWS_TOP + 2 + place.ordinal() * ROW) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof ArtifactItem item && item.slot() == place && ArtifactItem.data(stack) != null;
                }
            });
        }
        for (int i = 0; i < TRAY; i++) {
            addSlot(new Slot(tray, i, TRAY_LEFT + 1 + i * 18, TRAY_TOP) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return ArtifactItem.data(stack) != null;
                }
            });
        }
        for (int i = 0; i < 27; i++) {
            addSlot(new Slot(inventory, 9 + i, 11 + i % 9 * 18, INVENTORY_TOP + i / 9 * 18));
        }
        for (int i = 0; i < 9; i++) {
            addSlot(new Slot(inventory, i, 11 + i * 18, INVENTORY_TOP + 58));
        }
        for (int i = Artifacts.SLOTS - 1; i >= 0; i--) {
            if (!worn.getItem(i).isEmpty()) {
                selected.set(i);
            }
        }
    }

    public int selected() {
        return Mth.clamp(selected.get(), 0, Artifacts.SLOTS - 1);
    }

    public ItemStack worn(int index) {
        return worn.getItem(index);
    }

    public java.util.List<ItemStack> worn() {
        return worn.getItems();
    }

    /** XP que a bandeja inteira daria. */
    public int trayWorth() {
        int worth = 0;
        for (ItemStack stack : tray.getItems()) {
            Artifact artifact = ArtifactItem.data(stack);
            worth += artifact == null ? 0 : artifact.worth();
        }
        return worth;
    }

    private void save() {
        if (player instanceof ServerPlayer owner) {
            Artifacts.wear(owner, worn.getItems());
        }
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        super.clicked(slot, button, type, player);
        // Alguns cliques mudam a pilha sem avisar o recipiente.
        save();
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (button >= 0 && button < Artifacts.SLOTS) {
            selected.set(button);
            return true;
        }
        ItemStack stack = worn.getItem(selected());
        Artifact artifact = ArtifactItem.data(stack);
        if (!(player instanceof ServerPlayer owner) || artifact == null || artifact.isMaxLevel()) {
            return false;
        }
        Artifact better = switch (button) {
            case FEED -> feed(owner, artifact);
            case SPEND_XP -> spendXp(owner, artifact);
            default -> artifact;
        };
        if (better.equals(artifact)) {
            return false;
        }
        // Uma pilha nova, para a comparação com a que está equipada enxergar a mudança.
        ItemStack upgraded = stack.copy();
        upgraded.set(ModComponents.ARTIFACT, better);
        worn.setItem(selected(), upgraded);
        owner.playNotifySound(better.level() > artifact.level() ? SoundEvents.PLAYER_LEVELUP : SoundEvents.AMETHYST_BLOCK_CHIME,
                net.minecraft.sounds.SoundSource.PLAYERS, 0.6F, 1.4F);
        return true;
    }

    /** Gasta os da bandeja, na ordem, e para no nível máximo: os que sobrarem ficam. */
    private Artifact feed(ServerPlayer owner, Artifact artifact) {
        Artifact better = artifact;
        for (int i = 0; i < TRAY && !better.isMaxLevel(); i++) {
            Artifact food = ArtifactItem.data(tray.getItem(i));
            if (food != null) {
                better = better.withXp(food.worth(), owner.getRandom());
                tray.setItem(i, ItemStack.EMPTY);
            }
        }
        return better;
    }

    /** Sobe um nível com o XP do jogo ou, se não houver o bastante, gasta o que houver. */
    private static Artifact spendXp(ServerPlayer owner, Artifact artifact) {
        int amount = owner.getAbilities().instabuild ? artifact.missing() : Math.min(artifact.missing(), experience(owner));
        if (!owner.getAbilities().instabuild && amount > 0) {
            owner.giveExperiencePoints(-amount);
        }
        return artifact.withXp(amount, owner.getRandom());
    }

    /** Os pontos de XP que o jogador tem agora. {@code totalExperience} não serve: encantar não o diminui. */
    public static int experience(Player player) {
        int level = player.experienceLevel;
        double below = level <= 16 ? level * level + 6 * level
                : level <= 31 ? 2.5 * level * level - 40.5 * level + 360 : 4.5 * level * level - 162.5 * level + 2220;
        return (int) below + Mth.floor(player.experienceProgress * player.getXpNeededForNextLevel() + 1.0E-3F);
    }

    /** Do inventário, equipa se o lugar estiver livre; se não, vai para a bandeja. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        int own = Artifacts.SLOTS + TRAY;
        if (!(index < own ? moveItemStackTo(stack, own, slots.size(), true) : moveItemStackTo(stack, 0, own, false))) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (player.level().isClientSide) {
            return;
        }
        for (int i = 0; i < TRAY; i++) {
            ItemStack stack = tray.removeItemNoUpdate(i);
            if (!stack.isEmpty() && !(player.isAlive() && player.getInventory().add(stack))) {
                player.drop(stack, false);
            }
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return player.isAlive();
    }
}
