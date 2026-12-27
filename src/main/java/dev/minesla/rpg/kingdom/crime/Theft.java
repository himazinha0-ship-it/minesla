package dev.minesla.rpg.kingdom.crime;

import dev.minesla.rpg.gear.BossWeaponItem;
import dev.minesla.rpg.gear.KingdomWeaponItem;
import dev.minesla.rpg.gear.WeaponItem;
import dev.minesla.rpg.kingdom.people.Citizen;
import dev.minesla.rpg.kingdom.people.Job;
import dev.minesla.rpg.kingdom.people.Resident;
import dev.minesla.rpg.kingdom.trade.CrownItem;
import dev.minesla.rpg.magic.StaffItem;
import dev.minesla.rpg.network.SpeechPayload;
import dev.minesla.rpg.stats.Stat;
import dev.minesla.rpg.stats.StatService;
import dev.minesla.rpg.utility.FeltBootsItem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;

/**
 * Roubar gente. Agachado e de mãos vazias, pelas costas, é um furto: sem ninguém perceber, não custa nada. Agachado e com uma arma, é uma
 * ameaça: a pessoa entrega tudo, e isso custa reputação. Ser pego furtando custa mais que ameaçar.
 */
public final class Theft {
    public static final int THREATENED = -15;
    public static final int CAUGHT = -25;

    /** Quanto tempo a pessoa fica distraída enquanto alguém mexe no bolso dela. */
    private static final int PATIENCE = 240;
    /** Até onde alguém percebe um roubo. Agachado, a metade. */
    private static final double SIGHT = 12;
    private static final float RISK = 0.3F;
    /** Quanto a Destreza no máximo tira do risco. */
    private static final float NIMBLE = 0.2F;
    private static final float QUIET = 0.08F;
    private static final float HIDDEN = 0.15F;
    private static final float WATCHFUL = 0.15F;
    private static final float LOWEST_RISK = 0.02F;

    private Theft() {}

    /** Um clique em alguém. Devolve falso se era só para conversar. */
    public static boolean start(ServerPlayer player, Citizen victim) {
        if (!player.isSecondaryUseActive()) {
            return false;
        }
        Job job = victim.resident().job();
        if (job == Job.RULER || job == Job.EMISSARY || job == Job.SENTINEL) {
            return false;
        }
        if (isWeapon(player.getMainHandItem())) {
            threaten(player, victim);
            return true;
        }
        if (!player.getMainHandItem().isEmpty()) {
            return false;
        }
        if (victim.sees(player)) {
            hint(player, "message.minesla.theft.watching");
            return true;
        }
        List<ItemStack> things = Pockets.of(player.serverLevel(), victim.resident());
        if (things.stream().allMatch(ItemStack::isEmpty)) {
            hint(player, "message.minesla.theft.empty");
            return true;
        }
        victim.pauseFor(PATIENCE);
        player.openMenu(new SimpleMenuProvider((id, inventory, opener) -> new PocketMenu(id, inventory, victim, things, PATIENCE),
                Component.translatable("gui.minesla.pocket", victim.resident().name())));
        return true;
    }

    /** Tenta tirar uma coisa do bolso. Devolve falso se alguém percebeu. */
    static boolean take(ServerPlayer player, Citizen victim, int slot, ItemStack thing) {
        Citizen witness = witness(player, victim);
        if (witness != null) {
            caught(player, witness);
            return false;
        }
        if (victim.sees(player) || player.getRandom().nextFloat() < risk(player, victim)) {
            caught(player, victim);
            return false;
        }
        CrimeData.of(player.serverLevel()).pick(victim.resident().key(), slot, CrimeData.today(player.serverLevel()));
        player.getInventory().placeItemBackInInventory(thing.copy());
        player.playNotifySound(thing.getItem() instanceof CrownItem ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4F, 0.8F);
        return true;
    }

    /** A chance de a própria vítima perceber cada coisa que sai do bolso. */
    public static float risk(Player player, Citizen victim) {
        float risk = RISK - NIMBLE * StatService.get(player).points(Stat.DEXTERITY) / Stat.MAX_POINTS;
        risk -= wearsFelt(player) ? QUIET : 0;
        risk -= player.isInvisible() ? HIDDEN : 0;
        risk += victim.resident().job() == Job.GUARD ? WATCHFUL : 0;
        return Math.max(LOWEST_RISK, risk);
    }

    static boolean wearsFelt(Player player) {
        return player.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof FeltBootsItem;
    }

    /** Quem está vendo aquilo, ou {@code null}. */
    static Citizen witness(ServerPlayer player, Citizen except) {
        if (player.isInvisible()) {
            return null;
        }
        double reach = SIGHT * (player.isCrouching() ? 0.5 : 1) * (wearsFelt(player) ? 0.75 : 1);
        return player.serverLevel().getEntitiesOfClass(Citizen.class, player.getBoundingBox().inflate(reach),
                other -> other != except && other.isAlive() && other.resident() != null && other.sees(player)).stream().findFirst().orElse(null);
    }

    /** O barulho de arrombar: dentro do alcance, todos ouvem, até de costas. */
    static Citizen listener(ServerPlayer player) {
        return player.serverLevel().getEntitiesOfClass(Citizen.class, player.getBoundingBox().inflate(SIGHT * 1.5, 5, SIGHT * 1.5),
                other -> other.isAlive() && other.resident() != null).stream().findFirst().orElse(null);
    }

    static void caught(ServerPlayer player, Citizen witness) {
        witness.denounce(player, CAUGHT);
        SpeechPayload.say(witness, Component.translatable("talk.minesla.thief." + player.getRandom().nextInt(4)));
    }

    private static void threaten(ServerPlayer player, Citizen victim) {
        Resident person = victim.resident();
        RandomSource random = player.getRandom();
        if (person.job() == Job.GUARD || person.job().staysPut()) {
            // Quem tem lugar fixo não entrega nada: chama a guarda.
            victim.denounce(player, THREATENED);
            SpeechPayload.say(victim, Component.translatable("talk.minesla.defy." + random.nextInt(3)));
            return;
        }
        ServerLevel level = player.serverLevel();
        List<ItemStack> things = Pockets.of(level, person);
        if (things.stream().allMatch(ItemStack::isEmpty)) {
            SpeechPayload.say(victim, Component.translatable("talk.minesla.nothing_left"));
            victim.fleeFrom(player);
            return;
        }
        for (int i = 0; i < things.size(); i++) {
            if (!things.get(i).isEmpty()) {
                CrimeData.of(level).pick(person.key(), i, CrimeData.today(level));
                player.getInventory().placeItemBackInInventory(things.get(i).copy());
            }
        }
        victim.report(player, THREATENED);
        SpeechPayload.say(victim, Component.translatable("talk.minesla.surrender." + random.nextInt(4)));
        level.playSound(null, victim.blockPosition(), SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.NEUTRAL, 1, 0.9F);
        victim.fleeFrom(player);
    }

    private static boolean isWeapon(ItemStack stack) {
        return stack.getItem() instanceof WeaponItem || stack.getItem() instanceof BossWeaponItem || stack.getItem() instanceof KingdomWeaponItem
                || stack.getItem() instanceof SwordItem || stack.getItem() instanceof AxeItem || stack.getItem() instanceof TridentItem
                || stack.getItem() instanceof MaceItem || stack.getItem() instanceof ProjectileWeaponItem || stack.getItem() instanceof StaffItem;
    }

    static void hint(ServerPlayer player, String key, Object... values) {
        player.displayClientMessage(Component.translatable(key, values).withStyle(ChatFormatting.YELLOW), true);
    }
}
