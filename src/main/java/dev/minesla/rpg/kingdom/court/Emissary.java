package dev.minesla.rpg.kingdom.court;

import dev.minesla.rpg.backpack.Backpacks;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.people.Citizen;
import dev.minesla.rpg.kingdom.people.Dialogue;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.network.SpeechPayload;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** O emissário fica fora da muralha e atende qualquer um: é por ele que um procurado limpa o nome. */
public final class Emissary {
    /** Coroas por ponto de reputação. */
    public static final int FINE = 2;
    public static final int PARDON = 50;
    public static final int PARDONS_PER_DAY = 3;

    private record Gift(Item item, int count) {}

    /** Coisas que se acham em qualquer lugar, porque o procurado não pode entrar na cidade. */
    private static final List<Gift> GIFTS = List.of(new Gift(Items.IRON_INGOT, 12), new Gift(Items.GOLD_INGOT, 6), new Gift(Items.BREAD, 16),
            new Gift(Items.LEATHER, 12), new Gift(Items.COAL, 32), new Gift(Items.ARROW, 32), new Gift(Items.WHITE_WOOL, 16),
            new Gift(Items.COOKED_BEEF, 12), new Gift(Items.GUNPOWDER, 8), new Gift(Items.LAPIS_LAZULI, 16), new Gift(Items.BONE, 24),
            new Gift(Items.STRING, 20));

    private Emissary() {}

    private static List<Gift> today(ServerPlayer player, Country country) {
        List<Gift> all = new ArrayList<>(GIFTS);
        Collections.shuffle(all, new Random(Journey.today(player) * 31 + country.ordinal()));
        return all.subList(0, PARDONS_PER_DAY);
    }

    private static String used(Country country, int index) {
        return "pardon:" + country.id() + ":" + index;
    }

    public static void open(ServerPlayer player, Citizen emissary) {
        Country country = emissary.resident().site().country();
        int points = Reputation.of(player).in(country);
        if (points >= 0) {
            new Dialogue(emissary, role(country), Component.translatable("talk.minesla.emissary.clean", country.displayName(), points)).open(player);
            return;
        }
        int coins = Journey.get(player).coins();
        int bought = Math.min(-points, coins / FINE);
        Dialogue dialogue = new Dialogue(emissary, role(country), Component.translatable("talk.minesla.emissary.wanted", country.displayName(), points));
        dialogue.choice("fine", "", bought == -points || bought == 0 ? Component.translatable("talk.minesla.emissary.fine", -points * FINE)
                : Component.translatable("talk.minesla.emissary.fine_part", bought * FINE, bought), bought > 0);
        List<Gift> gifts = today(player, country);
        for (int i = 0; i < gifts.size(); i++) {
            Gift gift = gifts.get(i);
            boolean done = Journey.get(player).count(used(country, i), Journey.today(player)) > 0;
            Component item = new ItemStack(gift.item).getHoverName();
            dialogue.choice("pardon", String.valueOf(i), done ? Component.translatable("talk.minesla.emissary.pardon_done", gift.count, item)
                    : Component.translatable("talk.minesla.emissary.pardon", gift.count, item, PARDON), !done && held(player, gift) >= gift.count);
        }
        dialogue.open(player);
    }

    private static Component role(Country country) {
        return Component.translatable("job.minesla.emissary.of", country.displayName());
    }

    private static int held(ServerPlayer player, Gift gift) {
        return Backpacks.held(player, stack -> stack.is(gift.item));
    }

    public static void act(ServerPlayer player, Citizen emissary, String action, String detail) {
        Country country = emissary.resident().site().country();
        int points = Reputation.of(player).in(country);
        if (points >= 0) {
            open(player, emissary);
            return;
        }
        if (action.equals("fine")) {
            int bought = Math.min(-points, Journey.get(player).coins() / FINE);
            if (bought > 0) {
                Journey.change(player, before -> before.withCoins(-bought * FINE));
                forgive(player, emissary, country, bought);
            }
        } else if (action.equals("pardon") && detail.matches("[0-2]")) {
            int index = Integer.parseInt(detail);
            Gift gift = today(player, country).get(index);
            long day = Journey.today(player);
            if (Journey.get(player).count(used(country, index), day) == 0 && held(player, gift) >= gift.count) {
                Backpacks.take(player, stack -> stack.is(gift.item), gift.count);
                Journey.change(player, before -> before.counted(used(country, index), 1, day));
                forgive(player, emissary, country, Math.min(-points, PARDON));
            }
        }
        open(player, emissary);
    }

    private static void forgive(ServerPlayer player, Citizen emissary, Country country, int points) {
        Reputation.add(player, country, points);
        player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 1);
        if (!Reputation.isWanted(player, country)) {
            SpeechPayload.say(emissary, Component.translatable("talk.minesla.emissary.thanks"));
        }
    }
}
