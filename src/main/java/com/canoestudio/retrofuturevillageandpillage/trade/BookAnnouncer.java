package com.canoestudio.retrofuturevillageandpillage.trade;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.event.ClickEvent;
import net.minecraft.util.text.event.HoverEvent;
import net.minecraft.village.MerchantRecipeList;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class BookAnnouncer {

    private static final double HEARING_RANGE = 32.0D;

    private BookAnnouncer() {
    }

    public static void announce(EntityVillager villager, MerchantRecipeList recipes, int from) {
        if (!ModConfig.display.announceEnchantedBooks || recipes == null || villager.world.isRemote) {
            return;
        }

        // A villager can be offering the same book twice - two trades, two prices, one enchantment -
        // and reading the same line twice tells you nothing you did not know from the first.
        Set<String> said = new HashSet<String>();

        for (int index = Math.max(0, from); index < recipes.size(); index++) {
            ItemStack sold = recipes.get(index).getItemToSell();

            if (sold.isEmpty() || sold.getItem() != Items.ENCHANTED_BOOK) {
                continue;
            }

            ITextComponent name = nameOf(sold);
            if (name != null && said.add(name.getSiblings().toString())) {
                tell(villager, rolled(name));
            }
        }
    }

    private static ITextComponent rolled(ITextComponent name) {
        ITextComponent message = new TextComponentString("Rolled: ");
        message.getStyle().setColor(TextFormatting.GRAY);
        message.appendSibling(name);

        // Hovering says how to be rid of the line, and clicking does it - for this player only, so a
        // player who is not rerolling anything needs neither the config nor an operator.
        ITextComponent hint = new TextComponentString("Click to stop these messages for you.");
        hint.getStyle().setColor(TextFormatting.YELLOW);
        ITextComponent how = new TextComponentString("\nTurn them back on with /" + RollMessagesCommand.NAME + " on."
                + "\nTo turn them off for everyone, set announceEnchantedBooks to false in the"
                + " mod's config (Display).");
        how.getStyle().setColor(TextFormatting.GRAY);
        hint.appendSibling(how);
        message.getStyle()
                .setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, hint))
                .setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/" + RollMessagesCommand.NAME + " off"));

        return message;
    }

    private static ITextComponent nameOf(ItemStack book) {
        ITextComponent line = new TextComponentString("");
        boolean first = true;

        for (Map.Entry<Enchantment, Integer> entry : EnchantmentHelper.getEnchantments(book).entrySet()) {
            Enchantment enchantment = entry.getKey();
            if (enchantment == null) {
                continue;
            }

            if (!first) {
                line.appendText(", ");
            }
            first = false;

            line.appendSibling(new TextComponentTranslation(enchantment.getName()));

            // Vanilla writes level one enchantments without a numeral, and everything else with the
            // roman numeral its own translation supplies.
            int level = entry.getValue() == null ? 1 : entry.getValue();
            if (level != 1) {
                line.appendText(" ");
                line.appendSibling(new TextComponentTranslation("enchantment.level." + level));
            }
        }

        if (first) {
            // An enchanted book carrying nothing is not worth a line.
            return null;
        }

        line.getStyle().setColor(TextFormatting.AQUA);
        return line;
    }

    private static void tell(EntityVillager villager, ITextComponent message) {
        if (message == null) {
            return;
        }

        for (EntityPlayer player : villager.world.playerEntities) {
            if (player.getDistanceSq(villager) <= HEARING_RANGE * HEARING_RANGE
                    && RollMessagesCommand.wantsMessages(player)) {
                player.sendMessage(message);
            }
        }
    }
}
