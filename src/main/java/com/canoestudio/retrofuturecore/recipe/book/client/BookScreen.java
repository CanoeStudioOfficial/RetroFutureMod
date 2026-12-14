package com.canoestudio.retrofuturecore.recipe.book.client;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public interface BookScreen {

    SmeltingBookGui smeltingBook();
}
