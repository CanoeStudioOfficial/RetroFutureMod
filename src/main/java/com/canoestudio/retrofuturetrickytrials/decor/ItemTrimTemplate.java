package com.canoestudio.retrofuturetrickytrials.decor;

import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;

import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/**
 * An armor trim smithing template (Flow, Bolt): "Smithing Template" with 1.21's four lines below it.
 *
 * <p>{@code DecorContent} registers each pattern with Core's {@code ArmorTrims}, which applies the trim at the smithing
 * table and draws it from {@code retrofuturetrickytrials:textures/trims/models/armor/<pattern>[_leggings].png}. The
 * smithing table is Trails &amp; Tales'; without it the template does nothing, but duplicates.
 */
public class ItemTrimTemplate extends Item {

    private final String namespace;
    private final String pattern;

    ItemTrimTemplate(String pattern) {
        this(RetroFutureTrickyTrials.MOD_ID, pattern);
    }

    /** A trim template of another namespace: its tooltip uses {@code trim_pattern.<namespace>.<pattern>}. */
    public ItemTrimTemplate(String namespace, String pattern) {
        this.namespace = namespace;
        this.pattern = pattern;
    }

    /** @return the namespace its pattern and tooltip keys live in */
    public String namespace() {
        return this.namespace;
    }

    /** @return the trim pattern's name, such as {@code flow} */
    public String pattern() {
        return this.pattern;
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.UNCOMMON;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        String key = "item." + this.namespace + ".smithing_template";
        tooltip.add(TextFormatting.GRAY + I18n.format("trim_pattern." + this.namespace + "." + this.pattern));
        tooltip.add("");
        tooltip.add(TextFormatting.GRAY + I18n.format(key + ".applies_to"));
        tooltip.add(" " + TextFormatting.BLUE + I18n.format(key + ".armor_trim.applies_to"));
        tooltip.add(TextFormatting.GRAY + I18n.format(key + ".ingredients"));
        tooltip.add(" " + TextFormatting.BLUE + I18n.format(key + ".armor_trim.ingredients"));
    }
}
