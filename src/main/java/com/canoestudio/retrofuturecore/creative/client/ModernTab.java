package com.canoestudio.retrofuturecore.creative.client;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class ModernTab extends CreativeTabs {

    private final ModernTabs.Def def;

    ModernTab(ModernTabs.Def def) {
        super("retrofuturecore." + def.id);
        this.def = def;
    }

    public ModernTabs.Def def() {
        return this.def;
    }

    @Override
    public void displayAllRelevantItems(NonNullList<ItemStack> items) {
        items.addAll(ModernTabs.list(this.def));
    }

    @Override
    public ItemStack createIcon() {
        return ModernTabs.icon(this.def);
    }

    @Override
    public String getTranslationKey() {
        return this.def.langKey;
    }

    @Override
    public int getColumn() {
        return this.def.column;
    }

    @Override
    public boolean isOnTopRow() {
        return this.def.top;
    }

    @Override
    public boolean isAlignedRight() {
        return this.def.alignedRight;
    }

    @Override
    public int getTabPage() {
        return ModernTabs.active() && ModernTabs.shown(this.def) ? 0 : -1;
    }
}
