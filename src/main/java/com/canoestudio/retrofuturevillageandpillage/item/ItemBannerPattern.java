package com.canoestudio.retrofuturevillageandpillage.item;

import com.canoestudio.retrofuturevillageandpillage.block.Names;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.BannerPattern;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;

import java.util.List;

public class ItemBannerPattern extends Item {

    private final BannerPattern pattern;
    private final String fallbackDescription;

    public ItemBannerPattern(BannerPattern pattern, String fallbackDescription) {
        this.pattern = pattern;
        this.fallbackDescription = fallbackDescription;

        setMaxStackSize(1);
    }

    public BannerPattern getPattern() {
        return this.pattern;
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        return Names.translateOr(getTranslationKey(stack) + ".name", "Banner Pattern");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        tooltip.add(TextFormatting.GRAY + Names.translateOr(
                getTranslationKey(stack) + ".desc", this.fallbackDescription));
    }
}
